package org.ntqqrev.acidify.bot

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.api.AndroidAuthApi
import org.ntqqrev.acidify.api.PasswordLoginStep
import org.ntqqrev.acidify.api.PcAuthApi
import org.ntqqrev.acidify.api.TicketRenewalResult
import org.ntqqrev.acidify.bot.event.BotEvent
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.exception.OnlineException
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcSessionStore

/**
 * Supervises transport disconnections on [Bot.client] and performs exponential-backoff
 * reconnection and session reactivation according to [BotConfig.reconnectPolicy].
 */
public class ReconnectSupervisor internal constructor(
    private val bot: Bot<*>,
) {
    private val logger = bot.client.createLogger("ReconnectSupervisor")
    private val shutdownRequested = atomic(false)
    private val wasOnline = atomic(false)
    private val stateMonitorJob = atomic<Job?>(null)
    private val eventMonitorJob = atomic<Job?>(null)
    private val reconnectJob = atomic<Job?>(null)

    public fun start(scope: CoroutineScope) {
        shutdownRequested.value = false
        if (bot.client.connectionState.value is ConnectionState.Online) {
            wasOnline.value = true
        }

        if (stateMonitorJob.value?.isActive != true) {
            val stateJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                bot.client.connectionState.collect { state ->
                    if (state is ConnectionState.Online) {
                        wasOnline.value = true
                    }
                }
            }
            stateMonitorJob.getAndSet(stateJob)?.cancel()
        }

        if (eventMonitorJob.value?.isActive != true) {
            val eventJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                bot.client.events.collect { event ->
                    if (event is ProtocolEvent.Disconnected) {
                        onDisconnected(scope, event)
                    }
                }
            }
            eventMonitorJob.getAndSet(eventJob)?.cancel()
        }
    }

    public fun requestShutdown() {
        shutdownRequested.value = true
    }

    internal fun onManualOffline() {
        wasOnline.value = false
        reconnectJob.getAndSet(null)?.cancel()
    }

    public suspend fun stop() {
        shutdownRequested.value = true
        reconnectJob.getAndSet(null)?.cancelAndJoin()
        eventMonitorJob.getAndSet(null)?.cancelAndJoin()
        stateMonitorJob.getAndSet(null)?.cancelAndJoin()
    }

    private suspend fun onDisconnected(
        scope: CoroutineScope,
        event: ProtocolEvent.Disconnected,
    ) {
        if (shutdownRequested.value) return

        val policy = bot.botConfig.reconnectPolicy
        if (!event.reconnectable || !wasOnline.value || !policy.enabled) {
            wasOnline.value = false
            reconnectJob.getAndSet(null)?.cancel()
            bot.emitEvent(BotEvent.Offline(event.reason, event.cause, event.kickInfo))
            return
        }

        if (reconnectJob.value?.isActive == true) {
            // Reconnect loop is already active; ignore cascading disconnect events from failed attempts.
            return
        }

        val job = scope.launch {
            runReconnectLoop(event.reason, event.cause)
        }
        reconnectJob.getAndSet(job)?.cancel()
    }

    private suspend fun runReconnectLoop(
        initialReason: String,
        initialCause: Throwable?,
    ) {
        val policy = bot.botConfig.reconnectPolicy
        var attempt = 0
        var nextDelay = policy.initialDelay
        var lastReason = initialReason
        var lastCause: Throwable? = initialCause

        while (currentCoroutineContext().isActive && !shutdownRequested.value) {
            val maxAttempts = policy.maxAttempts
            if (maxAttempts != null && attempt >= maxAttempts) {
                logger.e(lastCause) { "Reconnect exhausted $maxAttempts attempts: $lastReason" }
                bot.emitEvent(BotEvent.Offline(lastReason, lastCause))
                return
            }

            attempt++
            logger.w { "Scheduling reconnect attempt $attempt in $nextDelay (reason=$lastReason)" }
            delay(nextDelay)
            if (shutdownRequested.value) return

            nextDelay = (nextDelay * 2).coerceAtMost(policy.maxDelay)

            when (val outcome = attemptReconnect()) {
                is ReconnectOutcome.Success -> {
                    logger.i { "Reconnected successfully on attempt $attempt" }
                    bot.onOnlineCompleted()
                    bot.emitEvent(BotEvent.Reconnected)
                    return
                }

                is ReconnectOutcome.PermanentFailure -> {
                    logger.e(outcome.cause) { "Reconnect aborted: ${outcome.reason}" }
                    bot.emitEvent(BotEvent.Offline(outcome.reason, outcome.cause))
                    return
                }

                is ReconnectOutcome.TransientFailure -> {
                    lastReason = outcome.reason
                    lastCause = outcome.cause
                    logger.w(outcome.cause) { "Reconnect attempt $attempt failed: ${outcome.reason}" }
                }
            }
        }
    }

    private suspend fun attemptReconnect(): ReconnectOutcome {
        val client = bot.client
        return try {
            if (client.connectionState.value !is ConnectionState.Disconnected) {
                client.disconnect("Reconnecting")
            }
            client.connect()
            when (val auth = client.auth) {
                is PcAuthApi -> reconnectPc(client, auth)
                is AndroidAuthApi -> reconnectAndroid(client, auth)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ReconnectOutcome.TransientFailure(
                reason = e.message ?: "Reconnect failed",
                cause = e,
            )
        }
    }

    private suspend fun reconnectPc(
        client: AcidifyClient<*>,
        auth: PcAuthApi,
    ): ReconnectOutcome {
        val session = client.session as PcSessionStore
        if (session.a2.isNotEmpty()) {
            try {
                auth.online()
                return ReconnectOutcome.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (session.encryptedA1.isEmpty()) {
                    return ReconnectOutcome.TransientFailure(
                        reason = e.message ?: "PC online failed",
                        cause = e,
                    )
                }
            }
        }

        if (session.encryptedA1.isEmpty()) {
            return ReconnectOutcome.PermanentFailure("No credentials available for PC reconnection")
        }

        return when (val renewal = auth.renewTickets()) {
            is TicketRenewalResult.Success -> {
                auth.online()
                ReconnectOutcome.Success
            }

            is TicketRenewalResult.UnusualDevice -> {
                ReconnectOutcome.PermanentFailure("Unusual device verification required for reconnection")
            }

            is TicketRenewalResult.Rejected -> {
                ReconnectOutcome.PermanentFailure(
                    "Ticket renewal rejected (${renewal.code}): ${renewal.title} - ${renewal.message}",
                )
            }
        }
    }

    private suspend fun reconnectAndroid(
        client: AcidifyClient<*>,
        auth: AndroidAuthApi,
    ): ReconnectOutcome {
        val session = client.session as AndroidSessionStore
        if (session.wloginSigs.a2.isNotEmpty()) {
            try {
                auth.online()
                return ReconnectOutcome.Success
            } catch (e: CancellationException) {
                throw e
            } catch (_: OnlineException) {
                // Existing A2 rejected; fall through to password login.
            } catch (_: ServiceException) {
                // Existing A2 expired; fall through to password login.
            }
        }

        return when (val step = auth.startPasswordLogin()) {
            is PasswordLoginStep.Success -> {
                auth.online()
                ReconnectOutcome.Success
            }

            is PasswordLoginStep.NeedCaptcha -> {
                ReconnectOutcome.PermanentFailure("Captcha verification required for reconnection")
            }

            is PasswordLoginStep.NeedDeviceLock, is PasswordLoginStep.NeedSms -> {
                ReconnectOutcome.PermanentFailure("SMS verification required for reconnection")
            }

            is PasswordLoginStep.Failed -> {
                ReconnectOutcome.PermanentFailure(
                    "Password login failed (${step.state}): ${step.tag} - ${step.message}",
                )
            }
        }
    }

    private sealed interface ReconnectOutcome {
        data object Success : ReconnectOutcome
        data class TransientFailure(
            val reason: String,
            val cause: Throwable? = null,
        ) : ReconnectOutcome

        data class PermanentFailure(
            val reason: String,
            val cause: Throwable? = null,
        ) : ReconnectOutcome
    }
}
