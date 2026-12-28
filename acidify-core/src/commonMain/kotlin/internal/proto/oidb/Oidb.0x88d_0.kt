package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x88d.oidb_0x88d$ReqBody
@Serializable
internal class FetchGroupExtraInfoReq(
    @ProtoNumber(1) val appId: Int = 0,
    @ProtoNumber(2) val config: List<ReqGroupInfo> = emptyList(),
    @ProtoNumber(3) val pcClientVersion: Int? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x88d.oidb_0x88d$ReqGroupInfo
    @Serializable
    class ReqGroupInfo(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val flags: Flags = Flags(),
        @ProtoNumber(3) val lastGetGroupNameTime: Long? = null,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.oidb.cmd0x88d.oidb_0x88d$GroupInfo
        @Serializable
        class Flags(
            @ProtoNumber(22) val latestMessageSeq: Boolean = false,
            @ProtoNumber(45) val shutUpAllTimestamp: Boolean = false,
            @ProtoNumber(52) val msgMask: Boolean = false,
        )
    }
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x88d.oidb_0x88d$RspBody
@Serializable
internal class FetchGroupExtraInfoResp(
    @ProtoNumber(1) val info: List<RspGroupInfo> = emptyList(),
    @ProtoNumber(2) val errorInfo: ByteArray = byteArrayOf(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x88d.oidb_0x88d$RspGroupInfo
    @Serializable
    class RspGroupInfo(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val result: Int = 0,
        @ProtoNumber(3) val results: GroupInfo = GroupInfo(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.oidb.cmd0x88d.oidb_0x88d$GroupInfo
        @Serializable
        class GroupInfo(
            @ProtoNumber(1) val groupOwner: Long = 0L,
            @ProtoNumber(6) val memberNum: Int = 0,
            @ProtoNumber(15) val groupName: ByteArray = byteArrayOf(),
            @ProtoNumber(22) val latestMessageSeq: Long = 0L,
            @ProtoNumber(45) val shutUpAllTimestamp: Long = 0L,
            @ProtoNumber(46) val shutUpMeTimestamp: Long = 0L,
            @ProtoNumber(52) val msgMask: Int = 0,
            @ProtoNumber(60) val privilege: Int = 0,
        )
    }
}
