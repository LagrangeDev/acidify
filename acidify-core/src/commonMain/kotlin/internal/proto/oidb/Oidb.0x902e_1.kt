package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xdc4.FavEmotionOcr$PicInfo
@Serializable
internal class FavEmojiPicInfo(
    @ProtoNumber(1) val resId: String = "",
    @ProtoNumber(2) val md5: String = "",
    @ProtoNumber(3) val imgWidth: Int? = null,
    @ProtoNumber(5) val imgHeight: Int? = null,
    @ProtoNumber(6) val imgSize: Long? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xdc4.FavEmotionOcr$ReqBody
@Serializable
internal class FavEmojiDescReq(
    @ProtoNumber(1) val srcTerm: Int,
    @ProtoNumber(2) val clientVersion: String = "",
    @ProtoNumber(3) val opType: Int,
    @ProtoNumber(4) val queryList: List<FavEmojiPicInfo> = emptyList(),
    @ProtoNumber(5) val modifyList: List<ModifyReq> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xdc4.FavEmotionOcr$ModifyReq
    @Serializable
    internal class ModifyReq(
        @ProtoNumber(1) val key: FavEmojiPicInfo,
        @ProtoNumber(2) val desc: String,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xdc4.FavEmotionOcr$RspBody
@Serializable
internal class FavEmojiDescResp(
    @ProtoNumber(1) val retCode: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val opType: Int = 0,
    @ProtoNumber(4) val items: List<OcrInfo> = emptyList(),
    @ProtoNumber(5) val modifyResults: List<ModifyRsp> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xdc4.FavEmotionOcr$OcrInfo
    @Serializable
    internal class OcrInfo(
        @ProtoNumber(1) val key: FavEmojiPicInfo = FavEmojiPicInfo(),
        @ProtoNumber(2) val defaultDesc: String = "",
        @ProtoNumber(3) val customDesc: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xdc4.FavEmotionOcr$ModifyRsp
    @Serializable
    internal class ModifyRsp(
        @ProtoNumber(1) val key: FavEmojiPicInfo? = null,
        @ProtoNumber(2) val retCode: Int = 0,
        @ProtoNumber(3) val errMsg: String = "",
    )
}
