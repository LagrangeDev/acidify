package org.ntqqrev.acidify.internal.proto.message.media

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.trpc.qqgroup.GroupFace$UploadReq
@Serializable
internal class GroupAvatarExtra(
    @ProtoNumber(1) val protoVer: Int = 0,
    @ProtoNumber(2) val groupUin: Long = 0L,
    @ProtoNumber(3) val info: NewGroupFaceInfo = NewGroupFaceInfo(),
    @ProtoNumber(4) val groupSign: ByteArray? = null,
    @ProtoNumber(5) val imgType: Int = 0,
    @ProtoNumber(6) val isFromPc: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.trpc.qqgroup.GroupFace$NewGroupFaceInfo
@Serializable
internal class NewGroupFaceInfo(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val clipInfo: GroupFaceClipInfo? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.trpc.qqgroup.GroupFace$ClipInfo
@Serializable
internal class GroupFaceClipInfo(
    @ProtoNumber(1) val leftX: Int? = null,
    @ProtoNumber(2) val leftY: Int? = null,
    @ProtoNumber(3) val rightX: Int? = null,
    @ProtoNumber(4) val rightY: Int? = null,
)
