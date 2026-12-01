package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.action.*
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.util.gzipUncompress
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object RecvLongMsg :
    Service<RecvLongMsg.Req, Map<String, List<CommonMessage>>>("trpc.group.long_msg_interface.MsgService.SsoRecvLongMsg") {
    internal const val ROOT_FILE_NAME = "MultiMsg"
    private const val NESTED_RES_ID_SEPARATOR = ':'

    class Req(val resId: String, val isGroup: Boolean = false)

    /**
     * 将外层真实 resId 与同包内层 [PbMultiMsgItem.fileName] 编码为无状态的复合 resId。
     * QQ 原始 resId 为 Base64 字符集，不包含 `:`，因此可安全用首个 `:` 拆分，
     * 从而在不改变公开 API（`BotIncomingSegment.Forward.resId` / `getForwardedMessages`）的前提下支持任意层级嵌套转发。
     */
    internal fun encodeNestedResId(outerResId: String, fileName: String): String =
        "$outerResId$NESTED_RES_ID_SEPARATOR$fileName"

    /**
     * 解析传入的 resId，返回 `(外层真实 resId, 目标 PbMultiMsgItem.fileName)`。
     * 普通 resId（不含 `:`）默认定位到外层 [ROOT_FILE_NAME]（`"MultiMsg"`）。
     */
    internal fun decodeResId(resId: String): Pair<String, String> {
        val sepIndex = resId.indexOf(NESTED_RES_ID_SEPARATOR)
        return if (sepIndex > 0 && sepIndex < resId.lastIndex) {
            resId.substring(0, sepIndex) to resId.substring(sepIndex + 1)
        } else {
            resId to ROOT_FILE_NAME
        }
    }

    override fun build(client: AbstractClient, payload: Req): ByteArray {
        return LongMsgInterfaceReq(
            recvReq = LongMsgRecvReq(
                peerInfo = LongMsgPeerInfo(peerUid = client.uid),
                resId = payload.resId,
                msgType = if (payload.isGroup) 1 else 3,
            ),
            attr = LongMsgAttr(
                subCmd = 2,
                clientType = when (client.os) {
                    "Windows", "Linux", "Mac" -> 1
                    "AndroidPhone" -> 2
                    // 3 for iOS, 4 for iPadOS
                    "AndroidPad" -> 5
                    else -> 0
                },
                platform = when (client.os) {
                    "Windows" -> 3
                    "Linux" -> 6
                    "Mac" -> 7
                    // 8 for iOS
                    "AndroidPhone", "AndroidPad" -> 9
                    else -> 0
                },
                proxyType = 0,
            ),
        ).pbEncode()
    }

    override fun parse(client: AbstractClient, payload: ByteArray): Map<String, List<CommonMessage>> {
        val resp = payload.pbDecode<LongMsgInterfaceResp>()
        val compressedPayload = resp.recvResp?.payload
            ?: throw IllegalStateException("No payload in LongMsgInterfaceResp")

        val decompressed = gzipUncompress(compressedPayload)
        val content = decompressed.pbDecode<PbMultiMsgTransmit>()

        // QQ 合并转发包中，外层消息位于 fileName == "MultiMsg" 的 item，
        // 内层嵌套合并转发则打包在同一个 PbMultiMsgTransmit.items 的其他 item 中（以 fileName 作为 key）。
        // 因此这里保留全部 item 的映射关系，供上层按需定位到对应层级。
        return buildMap {
            content.items.forEach { item ->
                val messages = item.buffer?.msg ?: return@forEach
                if (item.fileName.isNotEmpty()) {
                    put(item.fileName, messages)
                }
            }
            if (ROOT_FILE_NAME !in this && content.messages.isNotEmpty()) {
                put(ROOT_FILE_NAME, content.messages)
            }
        }
    }
}
