package org.ntqqrev.acidify.internal.service.dataline

import org.ntqqrev.acidify.exception.MessageSendException
import org.ntqqrev.acidify.internal.message.DatalineParser
import org.ntqqrev.acidify.internal.proto.message.MessageBody
import org.ntqqrev.acidify.internal.proto.message.SendContentHead
import org.ntqqrev.acidify.internal.proto.message.SendRoutingHead
import org.ntqqrev.acidify.internal.proto.message.Trans211
import org.ntqqrev.acidify.internal.proto.message.action.PbSendMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.PbSendMsgResp
import org.ntqqrev.acidify.internal.proto.message.extra.DatalineSendMsgBody
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.dataline.DatalineDeviceType
import org.ntqqrev.acidify.model.message.SendMessageResult

/**
 * Sends a `0x211_0x7` Dataline packet via `MessageSvc.PbSendMsg`
 * (matches NTQQ `DatalineMgr::SendSSO`).
 */
internal object SendDatalineMessage : Service<SendDatalineMessage.Req, SendMessageResult>("MessageSvc.PbSendMsg") {
    internal const val SUB_CMD_FTN = 1
    internal const val SUB_CMD_GENERIC = 4
    internal const val GENERIC_TYPE_TEXT = 1

    class Req(
        val srcDevice: DatalineDeviceType,
        val dstDevice: DatalineDeviceType,
        val body: DatalineSendMsgBody,
        val clientSequence: Long,
        val random: Int,
    )

    internal fun buildHeader(
        srcDevice: DatalineDeviceType,
        dstDevice: DatalineDeviceType,
    ): DatalineSendMsgBody.MsgHeader = DatalineSendMsgBody.MsgHeader(
        srcAppId = srcDevice.defaultAppId,
        srcInstId = srcDevice.defaultInstId,
        dstAppId = dstDevice.defaultAppId,
        dstInstId = dstDevice.defaultInstId,
        srcTerType = srcDevice.terminalType,
        dstTerType = dstDevice.terminalType,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        val instCtrl = Trans211.InstCtrl(
            msgSendToInst = listOf(
                Trans211.InstInfo(
                    appId = payload.dstDevice.defaultAppId,
                    instId = payload.dstDevice.defaultInstId,
                    platform = payload.dstDevice.terminalType,
                ),
            ),
            fromInst = Trans211.InstInfo(
                appId = ctx.appInfo.subAppId,
                instId = payload.srcDevice.defaultInstId,
                platform = payload.srcDevice.terminalType,
            ),
        )
        return PbSendMsgReq(
            routingHead = SendRoutingHead(
                trans211 = Trans211(
                    ccCmd = DatalineParser.C2C_CMD_DATALINE,
                    instCtrl = instCtrl,
                    uid = ctx.uid,
                ),
            ),
            contentHead = SendContentHead(pkgNum = 1),
            messageBody = MessageBody(
                msgContent = payload.body.pbEncode(),
            ),
            clientSequence = payload.clientSequence,
            random = payload.random,
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): SendMessageResult {
        val resp = payload.pbDecode<PbSendMsgResp>()
        if (resp.result != 0) {
            throw MessageSendException(resp.result, resp.errMsg)
        }
        return SendMessageResult(
            sequence = resp.clientSequence.takeIf { it != 0L } ?: resp.sequence,
            sendTime = resp.sendTime,
        )
    }
}
