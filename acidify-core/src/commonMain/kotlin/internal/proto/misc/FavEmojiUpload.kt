package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$ReqBody
@Serializable
internal class FavEmojiUploadApplyReq(
    @ProtoNumber(1) val netType: Int,
    @ProtoNumber(2) val subCmd: Int,
    @ProtoNumber(3) val tryUpImgReq: List<TryUpImgReq>,
    @ProtoNumber(7) val commandId: Int,
    @ProtoNumber(1001) val extension: ByteArray,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$TryUpImgReq
    @Serializable
    internal class TryUpImgReq(
        @ProtoNumber(1) val groupCode: Long,
        @ProtoNumber(2) val srcUin: Long,
        @ProtoNumber(3) val fileId: Long,
        @ProtoNumber(4) val fileMd5: ByteArray,
        @ProtoNumber(5) val fileSize: Long,
        @ProtoNumber(6) val fileName: ByteArray? = null,
        @ProtoNumber(7) val srcTerm: Int,
        @ProtoNumber(8) val platformType: Int,
        @ProtoNumber(9) val buType: Int,
        @ProtoNumber(10) val picWidth: Int? = null,
        @ProtoNumber(11) val picHeight: Int? = null,
        @ProtoNumber(12) val picType: Int? = null,
        @ProtoNumber(13) val buildVer: String,
        @ProtoNumber(16) val originalPic: Int,
    )
}

@Serializable
internal class FavEmojiApplyExt(
    @ProtoNumber(1) val marketFace: MarketFaceExt,
    @ProtoNumber(2) val flag: Int,
) {
    @Serializable
    internal class MarketFaceExt(
        @ProtoNumber(1) val isMarketFace: Int,
        @ProtoNumber(2) val packageId: Int,
        @ProtoNumber(3) val emojiId: String,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$RspBody
@Serializable
internal class FavEmojiUploadApplyResp(
    @ProtoNumber(3) val tryUpImgRsp: List<TryUpImgRsp> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$TryUpImgRsp
    @Serializable
    internal class TryUpImgRsp(
        @ProtoNumber(1) val fileId: Long = 0L,
        @ProtoNumber(2) val result: Int = 0,
        @ProtoNumber(3) val failMsg: String = "",
        @ProtoNumber(4) val fileExists: Boolean = false,
        @ProtoNumber(6) val upIps: List<Int> = emptyList(),
        @ProtoNumber(7) val upPorts: List<Int> = emptyList(),
        @ProtoNumber(8) val upUkey: ByteArray = byteArrayOf(),
        @ProtoNumber(10) val upOffset: Long = 0L,
        @ProtoNumber(11) val blockSize: Long = 0L,
        @ProtoNumber(1001) val extInfo: TryUpInfo4Busi = TryUpInfo4Busi(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$TryUpInfo4Busi
    @Serializable
    internal class TryUpInfo4Busi(
        @ProtoNumber(1) val downDomain: String = "",
        @ProtoNumber(3) val originalDownUrl: String = "",
        @ProtoNumber(5) val svrResId: String = "",
    )
}

@Serializable
internal class FavEmojiBdhExtInfo(
    @ProtoNumber(1) val svrResId: String,
)
