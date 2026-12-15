package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.qzone.QWebReq
import org.ntqqrev.acidify.internal.proto.qzone.QWebRsp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import kotlin.random.Random
import kotlin.uuid.Uuid

internal abstract class QzoneQWebService<T, R>(
    cmd: String,
) : Service<T, R>(cmd) {
    override val ssoReservedMsgTypeOverride: Int = 0

    // QZone QWeb services use the QZone module's QUA independently of the SSO client.
    protected open val qua: String = DEFAULT_QUA

    protected open val extInfo: Map<String, String> = DEFAULT_EXT_INFO

    protected open fun traceId(ctx: ServiceContext, payload: T): String = Uuid.random().toString()

    protected abstract fun buildQWeb(ctx: ServiceContext, payload: T): ByteArray

    protected abstract fun parseQWeb(ctx: ServiceContext, payload: ByteArray): R

    final override fun build(ctx: ServiceContext, payload: T): ByteArray = QWebReq(
        seq = Random.nextLong(1, Int.MAX_VALUE.toLong()),
        qua = qua,
        busiBuff = buildQWeb(ctx, payload),
        traceId = traceId(ctx, payload),
        extInfo = extInfo,
    ).pbEncode()

    final override fun parse(ctx: ServiceContext, payload: ByteArray): R {
        val response = payload.pbDecode<QWebRsp>()
        if (response.retCode != 0L) {
            throw ServiceInternalException(
                service = this,
                retCode = response.retCode.toInt(),
                retMsg = response.errMsg.decodeToString(),
            )
        }
        return parseQWeb(ctx, response.busiBuff)
    }

    companion object {
        internal const val DEFAULT_QUA = "V1_AND_SQ_9.3.85_16920_YYB_D"
        internal val DEFAULT_EXT_INFO = mapOf("fc-appid" to "101")
    }
}

internal abstract class NoInputQzoneQWebService<R>(
    cmd: String,
) : QzoneQWebService<Unit, R>(cmd)

internal abstract class NoOutputQzoneQWebService<T>(
    cmd: String,
) : QzoneQWebService<T, Unit>(cmd) {
    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray) = Unit
}
