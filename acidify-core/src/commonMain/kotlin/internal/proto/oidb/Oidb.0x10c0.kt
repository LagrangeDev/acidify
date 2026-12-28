package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FetchGroupNotificationsReq(
    @ProtoNumber(1) val count: Int = 0,
    @ProtoNumber(2) val startSeq: Long = 0L,
)

@Serializable
internal class FetchGroupNotificationsResp(
    @ProtoNumber(1) val notifications: List<GroupNotification> = emptyList(),
    @ProtoNumber(2) val nextStartSeq: Long = 0L,
    @ProtoNumber(3) val latestUpdateSeq: Long = 0L,
    @ProtoNumber(4) val isEnd: Int = 0,
    @ProtoNumber(5) val oldestUnreadSeq: Long = 0L,
    @ProtoNumber(6) val unreadCount: Int = 0,
    @ProtoNumber(7) val listTemplate: String = "",
    @ProtoNumber(8) val detailTemplate: String = "",
)

@Serializable
internal class GroupNotification(
    @ProtoNumber(1) val sequence: Long = 0L,
    @ProtoNumber(2) val notifyType: Int = 0,
    @ProtoNumber(3) val requestState: Int = 0,
    @ProtoNumber(4) val group: Group = Group(),
    @ProtoNumber(5) val user1: User = User(),
    @ProtoNumber(6) val user2: User? = null,
    @ProtoNumber(7) val user3: User? = null,
    @ProtoNumber(8) val time: Long = 0L,
    @ProtoNumber(9) val invitationExt: MsgInviteExt? = null,
    @ProtoNumber(10) val comment: String = "",
    @ProtoNumber(11) val warningTips: String = "",
    @ProtoNumber(12) val templateSeq: Int = 0,
    @ProtoNumber(13) val joinGroupTransInfo: ByteArray = byteArrayOf(),
    @ProtoNumber(14) val operateTransInfo: ByteArray = byteArrayOf(),
    @ProtoNumber(15) val showModuleMsg: String = "",
    @ProtoNumber(16) val generalApprovalKey: String = "",
) {
    @Serializable
    internal class User(
        @ProtoNumber(1) val uid: String = "",
        @ProtoNumber(2) val nickname: String = "",
    )

    @Serializable
    internal class Group(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val groupName: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.mobileim.structmsg.structmsg$MsgInviteExt
    @Serializable
    internal class MsgInviteExt(
        @ProtoNumber(1) val srcType: Int = 0,
        @ProtoNumber(2) val groupUin: Long = 0L,
        @ProtoNumber(3) val waitStatus: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.mobileim.structmsg.structmsg$GroupNotifyTransInfo
    @Serializable
    internal class GroupNotifyTransInfo(
        @ProtoNumber(1) val suspiciousCode: Long = 0L,
    )
}
