package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FavEmojiDescReq(
    @ProtoNumber(1) val field1: Int,
    @ProtoNumber(2) val osVersion: String = "",
    @ProtoNumber(3) val opType: Int,
    @ProtoNumber(4) val queryList: List<EmojiKey> = emptyList(),
    @ProtoNumber(5) val modifyList: List<ModifyItem> = emptyList(),
) {
    @Serializable
    internal class EmojiKey(
        @ProtoNumber(1) val resId: String,
        @ProtoNumber(2) val md5: String = "",
    )

    @Serializable
    internal class ModifyItem(
        @ProtoNumber(1) val key: EmojiKey,
        @ProtoNumber(2) val desc: String,
    )
}

@Serializable
internal class FavEmojiDescResp(
    @ProtoNumber(1) val retCode: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(4) val items: List<DescItem> = emptyList(),
) {
    @Serializable
    internal class DescItem(
        @ProtoNumber(1) val key: EmojiKey = EmojiKey(),
        @ProtoNumber(2) val defaultDesc: String = "",
        @ProtoNumber(3) val customDesc: String = "",
    )

    @Serializable
    internal class EmojiKey(
        @ProtoNumber(1) val resId: String = "",
        @ProtoNumber(2) val md5: String = "",
    )
}
