package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FavEmojiUploadApplyReq(
    @ProtoNumber(1) val netType: Int,
    @ProtoNumber(2) val subCmd: Int,
    @ProtoNumber(3) val tryUpImgReq: List<TryUpImgReq>,
    @ProtoNumber(7) val commandId: Int,
    @ProtoNumber(1001) val extension: ByteArray,
) {
    @Serializable
    internal class TryUpImgReq(
        @ProtoNumber(1) val groupCode: Long,
        @ProtoNumber(2) val srcUin: Long,
        @ProtoNumber(3) val fileId: Long,
        @ProtoNumber(4) val fileMd5: ByteArray,
        @ProtoNumber(5) val fileSize: Long,
        @ProtoNumber(7) val srcTerm: Int,
        @ProtoNumber(8) val platformType: Int,
        @ProtoNumber(9) val buType: Int,
        @ProtoNumber(13) val buildVer: String,
        @ProtoNumber(16) val addressBook: Boolean,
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

@Serializable
internal class FavEmojiUploadApplyResp(
    @ProtoNumber(3) val tryUpImgRsp: List<TryUpImgRsp> = emptyList(),
) {
    @Serializable
    internal class TryUpImgRsp(
        @ProtoNumber(2) val result: Int = 0,
        @ProtoNumber(3) val failMsg: String = "",
        @ProtoNumber(4) val fileExists: Boolean = false,
        @ProtoNumber(8) val upUkey: ByteArray = byteArrayOf(),
        @ProtoNumber(1001) val extInfo: ExtInfo = ExtInfo(),
    )

    @Serializable
    internal class ExtInfo(
        @ProtoNumber(5) val svrResId: String = "",
    )
}

@Serializable
internal class FavEmojiBdhExtInfo(
    @ProtoNumber(1) val svrResId: String,
)
