package org.ntqqrev.acidify.internal.context

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.UnsafeAcidifyApi
import org.ntqqrev.acidify.internal.proto.message.action.C2cMsgPush
import org.ntqqrev.acidify.internal.proto.message.action.GroupMsgPush
import org.ntqqrev.acidify.internal.proto.system.InfoSyncPush
import org.ntqqrev.acidify.internal.proto.system.InfoSyncPushParams
import org.ntqqrev.acidify.internal.util.pbDecode

internal class InfoSyncContext(
    private val client: AcidifyClient<*>,
) {
    private val logger = client.createLogger("InfoSyncContext")

    internal companion object {
        const val CMD_INFO_SYNC_PUSH = "trpc.msg.register_proxy.RegisterProxy.InfoSyncPush"
        const val CMD_PUSH_PARAMS = "trpc.msg.register_proxy.RegisterProxy.PushParams"
        const val CMD_GROUP_MSG_PUSH = "trpc.msg.register_proxy.RegisterProxy.GroupMsgPush"
        const val CMD_C2C_MSG_PUSH = "trpc.msg.register_proxy.RegisterProxy.C2cMsgPush"

        /**
         * Grace period after receiving `pushFlag == 2` (end of FirstView) to wait for trailing
         * fragments such as `pushFlag == 4` or `PushParams`. Completes immediately if `pushFlag == 4`
         * arrives, or completes normally once the grace period elapses without further fragments.
         */
        private const val FIRST_VIEW_GRACE_MILLIS = 600L
    }

    internal class InfoSyncAccumulator {
        val groupNodes = mutableListOf<InfoSyncPush.GroupNode>()
        val groupMsgItems = mutableListOf<InfoSyncPush.GroupMsgItem>()
        val c2cUinPairs = mutableListOf<InfoSyncPush.C2CUinPair>()
        var c2cMsgCookie: ByteArray? = null
        var lastC2cMsgCookie: ByteArray? = null
        var topInfos: InfoSyncPush.TopInfos? = null
        var onlineDevices: List<InfoSyncPushParams.OnlineInfo> = emptyList()
        var groupMsgStorageTime: Long = 0L
    }

    internal class PendingInfoSync(
        val reqRandom: Int,
        val done: CompletableDeferred<InfoSyncAccumulator> = CompletableDeferred(),
    ) {
        val accumulator = InfoSyncAccumulator()
        var firstViewEnded = false
        var graceJob: Job? = null
    }

    internal class PendingGroupSync(
        val reqRandom: Int,
        val done: CompletableDeferred<List<InfoSyncPush.GroupMsgItem>> = CompletableDeferred(),
    ) {
        val items = mutableListOf<InfoSyncPush.GroupMsgItem>()
    }

    internal class PendingC2cSync(
        val reqRandom: Int,
        val done: CompletableDeferred<List<C2cMsgPush.Item>> = CompletableDeferred(),
    ) {
        val items = mutableListOf<C2cMsgPush.Item>()
    }

    internal val infoSyncMutex = Mutex()
    private val stateMutex = Mutex()
    private var activeInfoSync: PendingInfoSync? = null
    private val pendingGroupSyncs = mutableMapOf<Int, PendingGroupSync>()
    private val pendingC2cSyncs = mutableMapOf<Int, PendingC2cSync>()

    @OptIn(UnsafeAcidifyApi::class)
    internal suspend fun registerWith(pushRouter: PushRouter) {
        pushRouter.registerInternal(CMD_INFO_SYNC_PUSH) { handleInfoSyncPush(it.payload) }
        pushRouter.registerInternal(CMD_PUSH_PARAMS) { handlePushParams(it.payload) }
        pushRouter.registerInternal(CMD_GROUP_MSG_PUSH) { handleGroupMsgPush(it.payload) }
        pushRouter.registerInternal(CMD_C2C_MSG_PUSH) { handleC2cMsgPush(it.payload) }
    }

    internal suspend fun registerInfoSync(reqRandom: Int): PendingInfoSync = stateMutex.withLock {
        val pending = PendingInfoSync(reqRandom)
        activeInfoSync = pending
        pending
    }

    internal suspend fun unregisterInfoSync(pending: PendingInfoSync): Unit = stateMutex.withLock {
        pending.graceJob?.cancel()
        pending.graceJob = null
        if (activeInfoSync === pending) {
            activeInfoSync = null
        }
    }

    internal suspend fun registerGroupSync(reqRandom: Int): PendingGroupSync = stateMutex.withLock {
        val pending = PendingGroupSync(reqRandom)
        pendingGroupSyncs[reqRandom] = pending
        pending
    }

    internal suspend fun unregisterGroupSync(pending: PendingGroupSync): Unit = stateMutex.withLock {
        if (pendingGroupSyncs[pending.reqRandom] === pending) {
            val _ = pendingGroupSyncs.remove(pending.reqRandom)
        }
    }

    internal suspend fun registerC2cSync(reqRandom: Int): PendingC2cSync = stateMutex.withLock {
        val pending = PendingC2cSync(reqRandom)
        pendingC2cSyncs[reqRandom] = pending
        pending
    }

    internal suspend fun unregisterC2cSync(pending: PendingC2cSync): Unit = stateMutex.withLock {
        if (pendingC2cSyncs[pending.reqRandom] === pending) {
            val _ = pendingC2cSyncs.remove(pending.reqRandom)
        }
    }

    internal suspend fun cancelAll(
        cause: CancellationException = CancellationException("Client went offline, cancelling in-progress message sync"),
    ): Unit = stateMutex.withLock {
        activeInfoSync?.let { pending ->
            pending.graceJob?.cancel()
            pending.graceJob = null
            pending.done.cancel(cause)
        }
        activeInfoSync = null
        pendingGroupSyncs.values.forEach { it.done.cancel(cause) }
        pendingGroupSyncs.clear()
        pendingC2cSyncs.values.forEach { it.done.cancel(cause) }
        pendingC2cSyncs.clear()
    }

    /**
     * Attempts to consume a RegisterProxy push packet; returns `true` if the command belongs
     * to RegisterProxy info or message sync pushes.
     */
    internal suspend fun handlePush(cmd: String, payload: ByteArray): Boolean {
        return when (cmd) {
            CMD_INFO_SYNC_PUSH -> {
                handleInfoSyncPush(payload)
                true
            }

            CMD_PUSH_PARAMS -> {
                handlePushParams(payload)
                true
            }

            CMD_GROUP_MSG_PUSH -> {
                handleGroupMsgPush(payload)
                true
            }

            CMD_C2C_MSG_PUSH -> {
                handleC2cMsgPush(payload)
                true
            }

            else -> false
        }
    }

    private suspend fun handleInfoSyncPush(payload: ByteArray) {
        val push = try {
            payload.pbDecode<InfoSyncPush>()
        } catch (e: Exception) {
            logger.w(e) { "Failed to decode InfoSyncPush (length=${payload.size})" }
            return
        }
        stateMutex.withLock {
            val pending = activeInfoSync ?: return
            if (push.pushSeq != pending.reqRandom) {
                logger.v { "Ignoring InfoSyncPush with mismatched pushSeq: pushSeq=${push.pushSeq}, expected=${pending.reqRandom}" }
                return
            }
            val acc = pending.accumulator
            if (push.groupNodes.isNotEmpty()) {
                acc.groupNodes += push.groupNodes
            }
            push.groupMsg?.items?.let { items ->
                if (items.isNotEmpty()) acc.groupMsgItems += items
            }
            push.c2cMsg?.let { c2c ->
                if (c2c.c2cMsgCookie.isNotEmpty()) {
                    acc.c2cMsgCookie = c2c.c2cMsgCookie
                }
                if (c2c.lastC2cMsgCookie.isNotEmpty()) {
                    acc.lastC2cMsgCookie = c2c.lastC2cMsgCookie
                }
                if (c2c.uinPairs.isNotEmpty()) {
                    acc.c2cUinPairs += c2c.uinPairs
                }
            }
            push.topInfos?.let { top ->
                if (top.result != -1) {
                    acc.topInfos = top
                }
            }

            when (push.pushFlag) {
                4 -> {
                    pending.graceJob?.cancel()
                    pending.graceJob = null
                    val _ = pending.done.complete(acc)
                }

                2 -> {
                    pending.firstViewEnded = true
                    scheduleFirstViewGraceCompletion(pending)
                }

                else -> {
                    if (pending.firstViewEnded) {
                        scheduleFirstViewGraceCompletion(pending)
                    }
                }
            }
        }
    }

    private suspend fun handlePushParams(payload: ByteArray) {
        val params = try {
            payload.pbDecode<InfoSyncPushParams>()
        } catch (e: Exception) {
            logger.w(e) { "Failed to decode PushParams (length=${payload.size})" }
            return
        }
        stateMutex.withLock {
            val pending = activeInfoSync ?: return
            if (params.rspSeq != 0 && params.rspSeq != pending.reqRandom) {
                logger.v { "Ignoring PushParams with mismatched rspSeq: rspSeq=${params.rspSeq}, expected=${pending.reqRandom}" }
                return
            }
            val acc = pending.accumulator
            if (params.onlineDevices.isNotEmpty()) {
                acc.onlineDevices = params.onlineDevices
            }
            if (params.groupMsgStorageTime > 0L) {
                acc.groupMsgStorageTime = params.groupMsgStorageTime
            }
            if (pending.firstViewEnded) {
                scheduleFirstViewGraceCompletion(pending)
            }
        }
    }

    private fun scheduleFirstViewGraceCompletion(pending: PendingInfoSync) {
        pending.graceJob?.cancel()
        pending.graceJob = client.scope.launch {
            delay(FIRST_VIEW_GRACE_MILLIS)
            stateMutex.withLock {
                if (activeInfoSync === pending && !pending.done.isCompleted) {
                    val _ = pending.done.complete(pending.accumulator)
                }
            }
        }
    }

    private suspend fun handleGroupMsgPush(payload: ByteArray) {
        val push = try {
            payload.pbDecode<GroupMsgPush>()
        } catch (e: Exception) {
            logger.w(e) { "Failed to decode GroupMsgPush (length=${payload.size})" }
            return
        }
        stateMutex.withLock {
            val pending = pendingGroupSyncs[push.pushRandom] ?: return
            if (push.items.isNotEmpty()) {
                pending.items += push.items
            }
            if (push.pushFlag == 2) {
                val _ = pending.done.complete(pending.items.toList())
            }
        }
    }

    private suspend fun handleC2cMsgPush(payload: ByteArray) {
        val push = try {
            payload.pbDecode<C2cMsgPush>()
        } catch (e: Exception) {
            logger.w(e) { "Failed to decode C2cMsgPush (length=${payload.size})" }
            return
        }
        stateMutex.withLock {
            val pending = pendingC2cSyncs[push.pushRandom] ?: return
            if (push.items.isNotEmpty()) {
                pending.items += push.items
            }
            if (push.pushFlag == 2) {
                val _ = pending.done.complete(pending.items.toList())
            }
        }
    }
}
