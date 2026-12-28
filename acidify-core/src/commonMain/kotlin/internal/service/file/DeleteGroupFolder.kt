package org.ntqqrev.acidify.internal.service.file

import org.ntqqrev.acidify.internal.proto.oidb.Oidb0x6D7Req
import org.ntqqrev.acidify.internal.proto.oidb.Oidb0x6D7Resp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object DeleteGroupFolder : OidbService<DeleteGroupFolder.Req, Unit>(0x6d7, 1, true) {
    class Req(
        val groupUin: Long,
        val folderId: String,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        Oidb0x6D7Req(
            deleteFolder = Oidb0x6D7Req.DeleteFolderReqBody(
                groupUin = payload.groupUin,
                folderId = payload.folderId,
            ),
        ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray) {
        val resp = payload.pbDecode<Oidb0x6D7Resp>().deleteFolder
        checkRetCode(resp.retCode, resp.retMsg)
    }
}
