package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoPacked

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$ReqBody
@Serializable
internal class FaceRoamRequest(
    @ProtoNumber(1) val comm: PlatInfo = PlatInfo(),
    @ProtoNumber(2) val selfUin: Long = 0L,
    @ProtoNumber(3) val subCmd: Int = 0,
    @ProtoNumber(4) val reqUserInfo: ReqUserInfo? = null,
    @ProtoNumber(5) val reqDeleteItem: ReqDeleteItem? = null,
    @ProtoNumber(6) val capacityIncr: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$PlatInfo
    @Serializable
    internal class PlatInfo(
        @ProtoNumber(1) val imPlat: Long = 0L,
        @ProtoNumber(2) val osVersion: String = "",
        @ProtoNumber(3) val qVersion: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$ReqUserInfo
    @Serializable
    internal class ReqUserInfo(
        @ProtoNumber(1) val useEmojiItem: Boolean? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$ReqDeleteItem
    @Serializable
    internal class ReqDeleteItem(
        @ProtoNumber(1) val fileName: List<String> = emptyList(),
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$RspBody
@Serializable
internal class FaceRoamResponse(
    @ProtoNumber(1) val retCode: Long = 0L,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val subCmd: Int = 0,
    @ProtoNumber(4) val userInfo: RspUserInfo = RspUserInfo(),
    @ProtoNumber(5) val rspDeleteItem: RspDeleteItem? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$RspUserInfo
    @Serializable
    internal class RspUserInfo(
        @ProtoNumber(1) val fileName: List<String> = emptyList(),
        @ProtoNumber(2) val deleteFile: List<String> = emptyList(),
        @ProtoNumber(3) val bid: String = "",
        @ProtoNumber(4) val maxRoamSize: Int = 0,
        @ProtoNumber(5) @ProtoPacked val emojiType: List<Int> = emptyList(),
        @ProtoNumber(6) val emojiItems: List<EmojiItem> = emptyList(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$EmojiItem
    @Serializable
    internal class EmojiItem(
        @ProtoNumber(1) val fileId: String = "",
        @ProtoNumber(2) val md5: String = "",
        @ProtoNumber(3) val downloadUrl: String = "",
        @ProtoNumber(4) val fileType: Int = 0,
        @ProtoNumber(5) val flag: Int = 0,
        @ProtoNumber(6) val pkgId: Int = 0,
        @ProtoNumber(7) val picId: String = "",
        @ProtoNumber(8) val jumpId: Int = 0,
        @ProtoNumber(9) val size: Int = 0,
        @ProtoNumber(10) val width: Int = 0,
        @ProtoNumber(11) val height: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.faceroam_sso.faceroam_sso$RspDeleteItem
    @Serializable
    internal class RspDeleteItem(
        @ProtoNumber(1) val fileName: List<String> = emptyList(),
        @ProtoNumber(2) val ret: List<Long> = emptyList(),
    )
}
