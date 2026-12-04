package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class GroupReactionExtra(
    @ProtoNumber(1) val body: Body = Body(),
) {
    @Serializable
    internal class Body(
        @ProtoNumber(1) val header: Header = Header(),
        @ProtoNumber(2) val faceInfos: List<FaceInfo> = emptyList(),
    ) {
        @Serializable
        internal class Header(
            @ProtoNumber(1) val field1: Int = 0,
            @ProtoNumber(2) val field2: Int = 0,
        )

        @Serializable
        internal class FaceInfo(
            @ProtoNumber(1) val faceId: String = "",
            @ProtoNumber(2) val type: Int = 0,
            @ProtoNumber(3) val count: Int = 0,
            @ProtoNumber(4) val isAdded: Int = 0,
        )
    }
}
