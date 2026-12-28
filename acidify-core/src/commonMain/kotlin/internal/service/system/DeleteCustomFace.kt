package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.misc.FaceRoamRequest
import org.ntqqrev.acidify.internal.proto.misc.FaceRoamResponse
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object DeleteCustomFace : Service<List<String>, Unit>("Faceroam.OpReq") {
    override fun build(ctx: ServiceContext, payload: List<String>): ByteArray = FaceRoamRequest(
        comm = FaceRoamRequest.PlatInfo(
            imPlat = ctx.faceRoamImPlat(),
            osVersion = "",
        ),
        selfUin = ctx.uin,
        subCmd = 2,
        reqDeleteItem = FaceRoamRequest.ReqDeleteItem(
            fileName = payload,
        ),
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray) {
        val resp = payload.pbDecode<FaceRoamResponse>()
        if (resp.retCode != 0L) {
            throw ServiceInternalException(this, resp.retCode.toInt(), resp.errMsg)
        }
    }
}
