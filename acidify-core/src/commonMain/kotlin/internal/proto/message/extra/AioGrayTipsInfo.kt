package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$AIOGrayTipsInfo
@Serializable
internal class AioGrayTipsInfo(
    @ProtoNumber(2) val content: String = "",
    @ProtoNumber(5) val uin: Long = 0L,
) {
    internal companion object {
        // A flat JSON object inside <...>; quoted names and titles may themselves contain }>.
        internal val noticeTag = Regex("""<(\{(?:[^{}"\\]|"(?:\\.|[^"\\])*")*\})>""")
    }
}
