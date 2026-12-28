package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$ReqBody
@Serializable
internal class Oidb0x6D7Req(
    @ProtoNumber(1) val createFolder: CreateFolderReqBody = CreateFolderReqBody(),
    @ProtoNumber(2) val deleteFolder: DeleteFolderReqBody = DeleteFolderReqBody(),
    @ProtoNumber(3) val renameFolder: RenameFolderReqBody = RenameFolderReqBody(),
    @ProtoNumber(4) val moveFolder: MoveFolderReqBody? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$CreateFolderReqBody
    @Serializable
    internal class CreateFolderReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int? = null,
        @ProtoNumber(3) val rootDirectory: String = "",
        @ProtoNumber(4) val folderName: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$DeleteFolderReqBody
    @Serializable
    internal class DeleteFolderReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int? = null,
        @ProtoNumber(3) val folderId: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$RenameFolderReqBody
    @Serializable
    internal class RenameFolderReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int? = null,
        @ProtoNumber(3) val folderId: String = "",
        @ProtoNumber(4) val newFolderName: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$MoveFolderReqBody
    @Serializable
    internal class MoveFolderReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int? = null,
        @ProtoNumber(3) val folderId: String = "",
        @ProtoNumber(4) val parentFolderId: String = "",
        @ProtoNumber(5) val destFolderId: String = "",
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$RspBody
@Serializable
internal class Oidb0x6D7Resp(
    @ProtoNumber(1) val createFolder: CreateFolderRspBody = CreateFolderRspBody(),
    @ProtoNumber(2) val deleteFolder: SimpleResp = SimpleResp(),
    @ProtoNumber(3) val renameFolder: SimpleResp = SimpleResp(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$CreateFolderRspBody
    @Serializable
    internal class CreateFolderRspBody(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(3) val clientWording: String = "",
        @ProtoNumber(4) val folderInfo: GroupFolderInfo? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d7.oidb_0x6d7$DeleteFolderRspBody
    @Serializable
    internal class SimpleResp(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(3) val clientWording: String = "",
    )
}
