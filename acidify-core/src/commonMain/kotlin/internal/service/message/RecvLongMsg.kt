package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.action.*
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.gzipUncompress
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object RecvLongMsg :
    Service<RecvLongMsg.Req, Map<String, List<CommonMessage>>>("trpc.group.long_msg_interface.MsgService.SsoRecvLongMsg") {
    internal const val ROOT_FILE_NAME = "MultiMsg"
    private const val NESTED_RES_ID_SEPARATOR = ':'

    class Req(val resId: String, val isGroup: Boolean = true)

    /**
     * Encodes the outer real `resId` and an inner [PbMultiMsgItem.fileName] into a stateless composite `resId`.
     * Raw QQ `resId` values use the Base64 alphabet and do not contain `:`, so splitting on the first `:`
     * safely supports arbitrary nesting depths without changing the public API.
     */
    internal fun encodeNestedResId(outerResId: String, fileName: String): String =
        "$outerResId$NESTED_RES_ID_SEPARATOR$fileName"

    /**
     * Parses a composite or plain `resId` into `(outerRealResId, nestedFileName)`.
     * A plain `resId` without `:` leaves `nestedFileName` as `null` to resolve the root item.
     */
    internal fun decodeResId(resId: String): Pair<String, String?> {
        val sepIndex = resId.indexOf(NESTED_RES_ID_SEPARATOR)
        return if (sepIndex > 0 && sepIndex < resId.lastIndex) {
            resId.substring(0, sepIndex) to resId.substring(sepIndex + 1)
        } else {
            resId to null
        }
    }

    /**
     * Selects the target message list from a parsed `PbMultiMsgTransmit` item map:
     * - Nested composite resIds (`nestedFileName != null`) require an exact key match.
     * - Root resIds prefer [ROOT_FILE_NAME] (`"MultiMsg"`, standard multi-forward), then
     *   `outerResId` (single-message LongMsg wrappers), and finally the sole item if only one exists.
     */
    internal fun resolveTargetMessages(
        items: Map<String, List<CommonMessage>>,
        outerResId: String,
        nestedFileName: String?,
    ): List<CommonMessage>? {
        if (nestedFileName != null) return items[nestedFileName]
        return items[ROOT_FILE_NAME]
            ?: items[outerResId]
            ?: items.values.singleOrNull()
    }

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        return LongMsgInterfaceReq(
            recvReq = LongMsgRecvReq(
                peerInfo = LongMsgPeerInfo(peerUid = ctx.uid),
                resId = payload.resId,
                msgType = if (payload.isGroup) 3 else 1,
            ),
            attr = buildLongMsgAttr(ctx, subCmd = 2),
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): Map<String, List<CommonMessage>> {
        val resp = payload.pbDecode<LongMsgInterfaceResp>()
        val compressedPayload = resp.recvResp?.payload
            ?: throw IllegalStateException("No payload in LongMsgInterfaceResp")

        val decompressed = gzipUncompress(compressedPayload)
        val content = decompressed.pbDecode<PbMultiMsgTransmit>()

        // In QQ multi-forward packages, the outer messages live in the item with fileName == "MultiMsg",
        // while nested forwarded messages are packed as additional items keyed by their fileName.
        // Preserve the full item map so callers can resolve any nesting level on demand.
        return buildMap {
            content.items.forEach { item ->
                val messages = item.buffer?.msg ?: return@forEach
                if (item.fileName.isNotEmpty()) {
                    this[item.fileName] = messages
                }
            }
            if (ROOT_FILE_NAME !in this && content.messages.isNotEmpty()) {
                this[ROOT_FILE_NAME] = content.messages
            }
        }
    }
}

internal fun buildLongMsgAttr(context: ServiceContext, subCmd: Int): LongMsgAttr =
    buildLongMsgAttr(context.appInfo.os, subCmd)

internal fun buildLongMsgAttr(os: String, subCmd: Int): LongMsgAttr = LongMsgAttr(
    subCmd = subCmd,
    clientType = when (os) {
        "Windows", "Linux", "Mac" -> 1
        "AndroidPhone" -> 2
        // 3 for iOS, 4 for iPadOS
        "AndroidPad" -> 5
        else -> 0
    },
    platform = when (os) {
        "Windows" -> 3
        "Linux" -> 6
        "Mac" -> 7
        // 8 for iOS
        "AndroidPhone", "AndroidPad" -> 9
        else -> 0
    },
    proxyType = 0,
)
