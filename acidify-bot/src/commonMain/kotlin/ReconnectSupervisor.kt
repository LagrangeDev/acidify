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

public class ReconnectSupervisor internal constructor(
    private val bot: Bot<*>,
) {
    private val logger = bot.client.createLogger("ReconnectSupervisor")
    private val shutdownRequested = atomic(false)
    private val wasOnline = atomic(false)
    private val internalDisconnectDepth = atomic(0)
    private val stateMonitorJob = atomic<Job?>(null)
    private val eventMonitorJob = atomic<Job?>(null)
    private val reconnectJob = atomic<Job?>(null)
    private val pendingDisconnect = atomic<ProtocolEvent.Disconnected?>(null)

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

    public suspend fun stop() {
        shutdownRequested.value = true
        pendingDisconnect.value = null
        reconnectJob.getAndSet(null)?.cancelAndJoin()
        eventMonitorJob.getAndSet(null)?.cancelAndJoin()
        stateMonitorJob.getAndSet(null)?.cancelAndJoin()
    }

    private suspend fun onDisconnected(
        scope: CoroutineScope,
        event: ProtocolEvent.Disconnected,
    ) {
        if (shutdownRequested.value || internalDisconnectDepth.value > 0) return

        val policy = bot.botConfig.reconnectPolicy
        if (!event.reconnectable || !wasOnline.value || !policy.enabled) {
            wasOnline.value = false
            reconnectJob.getAndSet(null)?.cancel()
            bot.emitEvent(BotEvent.Offline(event.reason, event.cause, event.kickInfo))
            return
        }

        if (reconnectJob.value?.isActive == true) {
            pendingDisconnect.value = event
            if (reconnectJob.value?.isActive == true) return
            if (pendingDisconnect.getAndSet(null) == null) return
        }

        val job = scope.launch {
            runReconnectLoop(event.reason, event.cause)
        }
        job.invokeOnCompletion { cause ->
            // 仅当重连成功恢复在线状态（wasOnline 仍为 true）且收尾瞬间又发生新掉线时才补处理；
            // 若重连以 PermanentFailure 或耗尽次数终止（wasOnline 已置 false），绝不再重启循环。
            if (cause == null && !shutdownRequested.value && wasOnline.value) {
                val pending = pendingDisconnect.getAndSet(null)
                if (pending != null) {
                    val _ = scope.launch { onDisconnected(scope, pending) }
                }
            }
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
                wasOnline.value = false
                pendingDisconnect.value = null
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
                    val pending = pendingDisconnect.getAndSet(null)
                    if (pending != null && !shutdownRequested.value) {
                        if (!pending.reconnectable || !wasOnline.value || !policy.enabled) {
                            wasOnline.value = false
                            bot.emitEvent(BotEvent.Offline(pending.reason, pending.cause, pending.kickInfo))
                            return
                        }
                        if (bot.client.connectionState.value is ConnectionState.Disconnected) {
                            lastReason = pending.reason
                            lastCause = pending.cause
                            attempt = 0
                            nextDelay = policy.initialDelay
                            continue
                        }
                    }
                    return
                }

                is ReconnectOutcome.PermanentFailure -> {
                    wasOnline.value = false
                    pendingDisconnect.value = null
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

    private suspend fun disconnectSilently(reason: String) {
        val _ = internalDisconnectDepth.incrementAndGet()
        try {
            if (bot.client.connectionState.value !is ConnectionState.Disconnected) {
                // emitEvent=false：内部清理断开不再发出 Disconnected 事件。
                // 旧实现依赖 depth 时间窗守卫，但事件经缓冲 SharedFlow 异步消费，
                // 处理时 depth 几乎必然已归零，会把内部断开当成用户主动下线，
                // 取消正在运行的重连循环并发出假 Offline。从源头不发事件即无此竞态。
                bot.client.disconnect(reason, emitEvent = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            val _ = internalDisconnectDepth.decrementAndGet()
        }
    }

    private suspend fun attemptReconnect(): ReconnectOutcome {
        val client = bot.client
        return try {
            disconnectSilently("Reconnecting")
            client.connect()
            val outcome = when (val auth = client.auth) {
                is PcAuthApi -> reconnectPc(client, auth)
                is AndroidAuthApi -> reconnectAndroid(client, auth)
            }
            if (outcome !is ReconnectOutcome.Success) {
                disconnectSilently("Reconnect auth failed")
            }
            outcome
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            disconnectSilently("Reconnect failed")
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
            } catch (_: ServiceException) {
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
