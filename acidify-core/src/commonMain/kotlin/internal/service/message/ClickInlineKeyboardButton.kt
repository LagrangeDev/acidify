package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.internal.proto.oidb.ClickInlineKeyboardButtonReq
import org.ntqqrev.acidify.internal.proto.oidb.ClickInlineKeyboardButtonResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.message.InlineKeyboardClickResult

internal object ClickInlineKeyboardButton :
    OidbService<ClickInlineKeyboardButton.Req, InlineKeyboardClickResult>(0x112e, 1) {
    class Req(
        val chatType: Int,
        val groupUin: Long? = null,
        val sequence: Long,
        val botAppId: Long,
        val buttonId: String,
        val callbackData: String,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        ClickInlineKeyboardButtonReq(
            botAppId = payload.botAppId,
            msgSeq = payload.sequence,
            buttonId = payload.buttonId,
            callbackData = payload.callbackData,
            isPrivateChannel = 0,
            groupId = payload.groupUin,
            chatType = payload.chatType,
        ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): InlineKeyboardClickResult {
        val resp = payload.pbDecode<ClickInlineKeyboardButtonResp>()
        return InlineKeyboardClickResult(
            status = resp.status,
            promptText = resp.promptText,
            promptType = resp.promptType,
            promptIcon = resp.promptIcon,
        )
    }
}
