package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against macOS NTQQ 7.0.3-54395 (wrapper.node GroupMemberLevelInfoWorker, 0x13d40c8..0x13d47b4)
// Note: ctor calls base with (0xfe7, 1) then immediately calls SetServiceType(4) at 0x13d4114 -> OidbSvcTrpcTcp.0xfe7_4
@Serializable
internal class FetchGroupMemberLevelInfoReq(
    @ProtoNumber(1) val groupUin: Long,
    @ProtoNumber(2) val scene: Int,
    @ProtoNumber(3) val reqType: Int,
    @ProtoNumber(4) val params: Params,
    @ProtoNumber(5) val members: List<MemberUid>,
) {
    @Serializable
    internal class Params(
        @ProtoNumber(20) val userShowFlag: Int,
        @ProtoNumber(21) val userShowFlagNew: Int,
        @ProtoNumber(22) val field22: Int,
        @ProtoNumber(23) val field23: Int,
        @ProtoNumber(24) val field24: Int,
        @ProtoNumber(25) val field25: Int,
        @ProtoNumber(26) val field26: Int,
    )

    @Serializable
    internal class MemberUid(
        @ProtoNumber(2) val uid: String,
    )
}

@Serializable
internal class FetchGroupMemberLevelInfoResp(
    @ProtoNumber(1) val groupUin: Long = 0L,
    @ProtoNumber(2) val members: List<MemberShowFlag> = emptyList(),
    @ProtoNumber(7) val levelInfo: LevelInfo? = null,
) {
    @Serializable
    internal class MemberShowFlag(
        @ProtoNumber(20) val userShowFlag: Int = 0,
        @ProtoNumber(21) val userShowFlagNew: Int = 0,
    )

    @Serializable
    internal class LevelInfo(
        @ProtoNumber(2) val sysShowFlag: Int = 0,
        @ProtoNumber(4) val levelNameSeq: Int = 0,
        @ProtoNumber(5) val levelNameNewList: List<LevelName> = emptyList(),
    )

    @Serializable
    internal class LevelName(
        @ProtoNumber(1) val level: Int = 0,
        @ProtoNumber(2) val name: String = "",
    )
}
