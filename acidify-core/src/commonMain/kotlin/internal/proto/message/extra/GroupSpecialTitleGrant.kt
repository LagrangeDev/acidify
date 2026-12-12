package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class GroupSpecialTitleGrant(
    @ProtoNumber(2) val notice: String = "",
    @ProtoNumber(5) val userUin: Long = 0L,
) {
    internal companion object {
        // A flat JSON object inside <...>; quoted names and titles may themselves contain }>.
        internal val noticeTag = Regex("""<(\{(?:[^{}"\\]|"(?:\\.|[^"\\])*")*\})>""")
    }
}
