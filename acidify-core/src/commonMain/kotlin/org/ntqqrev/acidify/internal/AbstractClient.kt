package org.ntqqrev.acidify.internal

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import org.ntqqrev.acidify.common.SsoResponse
import org.ntqqrev.acidify.event.AcidifyEvent
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.exception.UrlSignException
import org.ntqqrev.acidify.internal.context.FlashTransferContext
import org.ntqqrev.acidify.internal.context.HighwayContext
import org.ntqqrev.acidify.internal.context.InfoSyncContext
import org.ntqqrev.acidify.internal.context.PacketContext
import org.ntqqrev.acidify.internal.context.TicketContext
import org.ntqqrev.acidify.internal.proto.system.SsoSecureInfo
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.logging.Logger
import kotlin.random.Random

internal sealed class AbstractClient(
    val loggerFactory: (Any) -> Logger,
    val eventFlow: MutableSharedFlow<AcidifyEvent>,
    scope: CoroutineScope
) : CoroutineScope by scope {
    abstract val os: String
    abstract val uin: Long
    abstract val uid: String

    abstract val appId: Int
    abstract val subAppId: Int
    abstract val currentVersion: String
    abstract val appClientVersion: Int
    abstract val deviceName: String
    abstract val packageName: String
    abstract val qua: String

    abstract val d2: ByteArray
    abstract val d2Key: ByteArray
    abstract val a2: ByteArray
    abstract val guid: ByteArray

    abstract val ntLoginDeviceType: String
    abstract val ntLoginPlatform: Int
    abstract val ntLoginVersion: String
    abstract val ntLoginSessionTicket: ByteArray?
    abstract val ntLoginSessionKey: ByteArray?
    abstract var ntLoginCookie: String?

    val pushChannel = Channel<SsoResponse>(
        capacity = 15,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val ssoSequence = atomic(Random.nextInt(0x10000, 0x20000))

    val flashTransferContext = FlashTransferContext(this)
    val highwayContext = HighwayContext(this)
    val infoSyncContext = InfoSyncContext(this)
    val packetContext = PacketContext(this)
    val ticketContext = TicketContext(this)

    open val contextCollection = listOf(
        packetContext,
        ticketContext,
        highwayContext,
        flashTransferContext,
        infoSyncContext,
    )

    protected val logger = loggerFactory(this)

    abstract suspend fun getSsoSecureInfo(cmd: String, seq: Int, src: ByteArray): SsoSecureInfo?

    private val criticalCommand = setOf(
        "wtlogin.trans_emp",
        "wtlogin.login",
        "MessageSvc.PbSendMsg",
    )

    suspend fun doPostOnlineLogic() {
        contextCollection.forEach {
            it.postOnline()
        }
    }

    suspend fun doPreOfflineLogic() {
        contextCollection.forEach {
            it.preOffline()
        }
    }

    suspend fun <T, R> callService(service: Service<T, R>, payload: T, timeout: Long = 10_000L): R {
        val sequence = ssoSequence.getAndIncrement()
        val byteArray = service.build(this, payload)
        val resp = packetContext.sendPacket(
            command = service.cmd,
            sequence = sequence,
            payload = byteArray,
            ssoReservedMsgType = service.androidSsoReservedMsgType ?: 32,
            timeoutMillis = timeout,
            requestType = service.ssoRequestType,
            encryptType = service.ssoEncryptType,
            ssoSecureInfo = try {
                getSsoSecureInfo(service.cmd, sequence, byteArray)
            } catch (e: UrlSignException) {
                if (service.cmd in criticalCommand) {
                    // Should fail instantly
                    throw e
                }
                logger.w { "没有成功获取 ${service.cmd} 的签名，该操作可能会失败: ${e.message}" }
                null
            } catch (e: Exception) {
                logger.w(e) { "获取 ${service.cmd} 的签名时发生未知错误，该操作可能会失败" }
                null
            }
        )
        if (resp.retCode != 0) {
            throw ServiceException(
                service.cmd,
                resp.retCode,
                resp.extra ?: ""
            )
        }
        return service.parse(this, resp.response)
    }

    suspend fun <R> callService(service: Service<Unit, R>, timeout: Long = 10_000L): R =
        callService(service, Unit, timeout)

    abstract suspend fun sendOnlinePacket()
}