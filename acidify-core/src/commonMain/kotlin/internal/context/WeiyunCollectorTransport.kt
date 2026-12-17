package org.ntqqrev.acidify.internal.context

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlinx.atomicfu.atomic
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.proto.collection.WeiyunMsgBodyReq
import org.ntqqrev.acidify.internal.proto.collection.WeiyunMsgBodyRsp
import org.ntqqrev.acidify.internal.proto.collection.WeiyunMsgHeadReq
import org.ntqqrev.acidify.internal.proto.collection.WeiyunMsgHeadRsp
import org.ntqqrev.acidify.internal.proto.collection.WeiyunReqMsgBody
import org.ntqqrev.acidify.internal.proto.collection.WeiyunRspMsgBody
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.readUInt32BE

/**
 * Stateless HTTP + binary-framed Protobuf transport for Weiyun Collector (`collector.weiyun.com`).
 *
 * Frame layout (16-byte Big-Endian common head + `WeiyunMsgHead` + `WeiyunMsgBody`):
 * - `[0..3]`   `uint32` magic = `0x20130329`
 * - `[4..5]`   `uint16` version = `1`
 * - `[6..9]`   `uint32` allLen = `16 + headBytes.size + bodyBytes.size`
 * - `[10..13]` `uint32` msgBodyLen = `bodyBytes.size`
 * - `[14..15]` `uint16` reserved = `0`
 */
internal class WeiyunCollectorTransport(
    private val client: AcidifyClient<*>,
) {
    private val seqCounter = atomic(0)

    internal suspend fun request(cmd: Int, reqBody: WeiyunReqMsgBody): WeiyunRspMsgBody {
        val uin = client.uin
        val psKey = client.ticket.getPSKey(WEIYUN_DOMAIN)
        val seq = seqCounter.incrementAndGet()
        val payload = encodeFrame(
            uin = uin,
            seq = seq,
            cmd = cmd,
            psKey = psKey,
            reqBody = reqBody,
        )

        val response = client.httpClient.post(COLLECTOR_URL) {
            header(HttpHeaders.Cookie, "uin=$uin;vt=$LOGIN_TYPE_PSKEY;vi=$psKey;appid=$WEIYUN_APP_ID")
            header(HttpHeaders.Host, COLLECTOR_HOST)
            header(HttpHeaders.Range, "bytes=0-")
            setBody(ByteArrayContent(payload, ContentType.Application.OctetStream))
        }

        if (!response.status.isSuccess()) {
            throw WebApiException("Weiyun collector HTTP request failed for cmd $cmd", response.status.value)
        }

        val rawBytes = response.readRawBytes()
        return decodeFrame(cmd, rawBytes)
    }

    internal companion object {
        internal const val WEIYUN_DOMAIN: String = "weiyun.com"
        internal const val COLLECTOR_HOST: String = "collector.weiyun.com"
        internal const val COLLECTOR_URL: String = "https://collector.weiyun.com/collector.fcg"

        internal const val FRAME_MAGIC: Int = 0x20130329
        internal const val FRAME_VERSION: Short = 1
        internal const val FRAME_HEADER_SIZE: Int = 16

        internal const val WEIYUN_APP_ID: Int = 1600001602
        internal const val WEIYUN_VERSION: Int = 1552
        internal const val WEIYUN_NET_TYPE: Int = 4
        internal const val LOGIN_TYPE_PSKEY: Int = 27
        internal const val WEIYUN_MAJOR_VERSION: Int = 8
        internal const val WEIYUN_MINOR_VERSION: Int = 9

        internal fun encodeFrame(
            uin: Long,
            seq: Int,
            cmd: Int,
            psKey: String,
            reqBody: WeiyunReqMsgBody,
        ): ByteArray {
            val headBytes = WeiyunMsgHeadReq(
                uin = uin,
                seq = seq,
                type = 1,
                cmd = cmd,
                appId = WEIYUN_APP_ID,
                version = WEIYUN_VERSION,
                netType = WEIYUN_NET_TYPE,
                loginType = LOGIN_TYPE_PSKEY,
                loginKey = psKey,
                majorVersion = WEIYUN_MAJOR_VERSION,
                minorVersion = WEIYUN_MINOR_VERSION,
            ).pbEncode()
            val bodyBytes = WeiyunMsgBodyReq(reqMsgBody = reqBody).pbEncode()
            val allLen = FRAME_HEADER_SIZE + headBytes.size + bodyBytes.size

            val buffer = Buffer()
            buffer.writeInt(FRAME_MAGIC)
            buffer.writeShort(FRAME_VERSION)
            buffer.writeInt(allLen)
            buffer.writeInt(bodyBytes.size)
            buffer.writeShort(0)
            buffer.write(headBytes)
            buffer.write(bodyBytes)
            return buffer.readByteArray()
        }

        internal fun decodeFrame(cmd: Int, rawBytes: ByteArray): WeiyunRspMsgBody {
            if (rawBytes.size < FRAME_HEADER_SIZE) {
                throw ServiceException(
                    cmd = "weiyun.collector.$cmd",
                    retCode = -1,
                    extra = "Response too short (${rawBytes.size} bytes)",
                )
            }
            val magic = rawBytes.readUInt32BE(0).toInt()
            if (magic != FRAME_MAGIC) {
                throw ServiceException(
                    cmd = "weiyun.collector.$cmd",
                    retCode = -1,
                    extra = "Invalid Weiyun response magic: 0x${magic.toUInt().toString(16)}",
                )
            }
            val allLen = rawBytes.readUInt32BE(6).toInt()
            val bodyLen = rawBytes.readUInt32BE(10).toInt()
            val headLen = allLen - bodyLen - FRAME_HEADER_SIZE
            if (allLen < FRAME_HEADER_SIZE || bodyLen < 0 || headLen < 0 || allLen > rawBytes.size) {
                throw ServiceException(
                    cmd = "weiyun.collector.$cmd",
                    retCode = -1,
                    extra = "Invalid Weiyun frame lengths: received=${rawBytes.size}, allLen=$allLen, bodyLen=$bodyLen",
                )
            }

            val headBytes = rawBytes.copyOfRange(FRAME_HEADER_SIZE, FRAME_HEADER_SIZE + headLen)
            val rspHead = headBytes.pbDecode<WeiyunMsgHeadRsp>()
            if (rspHead.retCode != 0) {
                throw ServiceException(
                    cmd = "weiyun.collector.$cmd",
                    retCode = rspHead.retCode,
                    extra = rspHead.promptMsg.ifEmpty { rspHead.retMsg },
                )
            }

            val bodyStart = allLen - bodyLen
            val bodyBytes = rawBytes.copyOfRange(bodyStart, allLen)
            val rspEnvelope = bodyBytes.pbDecode<WeiyunMsgBodyRsp>()
            return rspEnvelope.rspMsgBody ?: throw ServiceException(
                cmd = "weiyun.collector.$cmd",
                retCode = -1,
                extra = "Missing Weiyun response body",
            )
        }
    }
}
