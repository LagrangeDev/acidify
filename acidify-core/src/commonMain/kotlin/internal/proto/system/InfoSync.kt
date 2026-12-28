package org.ntqqrev.acidify.internal.proto.system

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.CommonMessage

@Serializable
internal class InfoSyncReq(
    @ProtoNumber(1) val syncFlag: Long,
    @ProtoNumber(2) val reqRandom: Int,
    @ProtoNumber(4) val curActiveStatus: Int,
    @ProtoNumber(5) val groupLastMsgTime: Long,
    @ProtoNumber(6) val c2cSyncInfo: C2CSyncInfo,
    @ProtoNumber(8) val normalConfig: NormalConfig = NormalConfig(),
    @ProtoNumber(11) val appState: CurAppState,
    @ProtoNumber(12) val syncScene: Long? = null,
) {
    @Serializable
    internal class C2CSyncInfo(
        @ProtoNumber(1) val c2cMsgCookie: ByteArray,
        @ProtoNumber(2) val c2cLastMsgTime: Long,
        @ProtoNumber(3) val lastC2cMsgCookie: ByteArray,
    )

    @Serializable
    internal class NormalConfig(
        @ProtoNumber(1) val intCfg: Map<Int, Int> = emptyMap(),
    )

    @Serializable
    internal class CurAppState(
        @ProtoNumber(1) val isDelayRequest: Int,
        @ProtoNumber(2) val appStatus: Int,
        @ProtoNumber(3) val silenceStatus: Int,
    )
}

@Serializable
internal class InfoSyncResp(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val rspRandom: Int = 0,
    @ProtoNumber(4) val syncInterval: Int = 0,
    @ProtoNumber(5) val groupCount: Int = 0,
    @ProtoNumber(6) val friendListSmallSeq: Int = 0,
    @ProtoNumber(7) val registerInfoResponse: RegisterInfoResponse? = null,
    @ProtoNumber(8) val groupReplenishNum: Int = 0,
    @ProtoNumber(9) val friendListBigSeq: Int = 0,
    @ProtoNumber(10) val delayReq: DelayReq? = null,
    @ProtoNumber(11) val strangerRemarkUpdateTime: Long = 0L,
    @ProtoNumber(12) val isSwitchFrontMsgSync: Boolean = false,
    @ProtoNumber(13) val switchFrontMsgSyncInterval: Int = 0,
    @ProtoNumber(14) val isSwitchFrontGuildMsgSync: Boolean = false,
    @ProtoNumber(15) val busiUpdateNotifyList: List<BusiUpdateNotify> = emptyList(),
    @ProtoNumber(16) val enableMsfWakeDupReqOpt: Boolean = false,
) {
    @Serializable
    internal class DelayReq(
        @ProtoNumber(1) val needDelay: Int = 0,
        @ProtoNumber(2) val delaySeconds: Int = 0,
    )

    @Serializable
    internal class BusiUpdateNotify(
        @ProtoNumber(1) val busiType: String = "",
        @ProtoNumber(2) val payload: ByteArray = ByteArray(0),
    )
}

@Serializable
internal class InfoSyncPush(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val pushFlag: Int = 0,
    @ProtoNumber(4) val pushSeq: Int = 0,
    @ProtoNumber(6) val groupNodes: List<GroupNode> = emptyList(),
    @ProtoNumber(7) val groupMsg: GroupMsg? = null,
    @ProtoNumber(8) val c2cMsg: C2CMsg? = null,
    @ProtoNumber(12) val topInfos: TopInfos? = null,
) {
    @Serializable
    internal class GroupNode(
        @ProtoNumber(1) val groupCode: Long = 0L,
        @ProtoNumber(2) val msgSeq: Long = 0L,
        @ProtoNumber(3) val readSeq: Long = 0L,
        @ProtoNumber(4) val mask: Long = 0L,
        @ProtoNumber(8) val msgTime: Long = 0L,
        @ProtoNumber(9) val groupName: String = "",
        @ProtoNumber(10) val flag: Int = 0,
        @ProtoNumber(11) val extSeq: Long = 0L,
        @ProtoNumber(12) val allMsgExpired: Boolean = false,
        @ProtoNumber(13) val noFurtherMsgs: Boolean = false,
        @ProtoNumber(14) val serviceMaxEventSeq: Long = 0L,
        @ProtoNumber(15) val needCheckSeqOnAioOpen: Boolean = false,
        @ProtoNumber(16) val totalSeq: Long = 0L,
    )

    @Serializable
    internal class GroupMsg(
        @ProtoNumber(1) val result: Int = 0,
        @ProtoNumber(2) val errMsg: String = "",
        @ProtoNumber(3) val items: List<GroupMsgItem> = emptyList(),
    )

    @Serializable
    internal class GroupMsgItem(
        @ProtoNumber(1) val result: Int = 0,
        @ProtoNumber(2) val errMsg: String = "",
        @ProtoNumber(3) val groupCode: Long = 0L,
        @ProtoNumber(4) val beginSeq: Long = 0L,
        @ProtoNumber(5) val endSeq: Long = 0L,
        @ProtoNumber(6) val messages: List<CommonMessage> = emptyList(),
        @ProtoNumber(7) val isFiltered: Int = 0,
    )

    @Serializable
    internal class C2CMsg(
        @ProtoNumber(3) val c2cMsgCookie: ByteArray = ByteArray(0),
        @ProtoNumber(4) val uinPairs: List<C2CUinPair> = emptyList(),
        @ProtoNumber(5) val lastC2cMsgCookie: ByteArray = ByteArray(0),
        @ProtoNumber(6) val oldOfflineMsgFlag: Int = 0,
    )

    @Serializable
    internal class C2CUinPair(
        @ProtoNumber(1) val peerUin: Long = 0L,
        @ProtoNumber(2) val peerUid: String = "",
        @ProtoNumber(3) val lastReadTime: Long = 0L,
        @ProtoNumber(4) val lastReadSeq: Long = 0L,
        @ProtoNumber(5) val lastMsgTime: Long = 0L,
        @ProtoNumber(6) val lastMsgSeq: Long = 0L,
        @ProtoNumber(7) val isComplete: Int = 0,
        @ProtoNumber(8) val messages: List<CommonMessage> = emptyList(),
        @ProtoNumber(9) val c2cType: Int = 0,
        @ProtoNumber(10) val serviceType: Int = 0,
        @ProtoNumber(11) val fromTinyId: Long = 0L,
        @ProtoNumber(12) val toTinyId: Long = 0L,
    )

    @Serializable
    internal class TopInfos(
        @ProtoNumber(1) val friends: List<FriendItem> = emptyList(),
        @ProtoNumber(3) val groups: List<GroupItem> = emptyList(),
        @ProtoNumber(5) val result: Int = 0,
    ) {
        @Serializable
        internal class FriendItem(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(2) val pinTime: Long = 0L,
        )

        @Serializable
        internal class GroupItem(
            @ProtoNumber(1) val groupUin: Long = 0L,
            @ProtoNumber(2) val pinTime: Long = 0L,
        )
    }
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_register_proxy$PushParams
@Serializable
internal class InfoSyncPushParams(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val rspSeq: Int = 0,
    @ProtoNumber(4) val onlineDevices: List<OnlineInfo> = emptyList(),
    @ProtoNumber(5) val pcStatInfo: PCStatInfo? = null,
    @ProtoNumber(6) val switchInfo: UdcFlag? = null,
    @ProtoNumber(7) val snsInfo: SnsInfo? = null,
    @ProtoNumber(9) val groupMsgStorageTime: Long = 0L,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.nt_register_proxy$OnlineInfo
    @Serializable
    internal class OnlineInfo(
        @ProtoNumber(1) val instanceId: Int = 0,
        @ProtoNumber(2) val clientType: Int = 0,
        @ProtoNumber(3) val state: Int = 0,
        @ProtoNumber(4) val platformId: Int = 0,
        @ProtoNumber(5) val subPlatform: String = "",
        @ProtoNumber(6) val newClientType: Int = 0,
        @ProtoNumber(7) val deviceName: String = "",
        @ProtoNumber(8) val encryptGuid: ByteArray = byteArrayOf(),
        @ProtoNumber(9) val loginSigAppid: Int = 0,
        @ProtoNumber(10) val encryptGuidVersion: Int = 0,
        @ProtoNumber(11) val appName: String = "",
        @ProtoNumber(12) val lockStatus: Int = 0,
        @ProtoNumber(13) val systemBitness: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.nt_register_proxy$PCStatInfo
    @Serializable
    internal class PCStatInfo(
        @ProtoNumber(1) val supportDataline: Int = 0,
        @ProtoNumber(2) val supportPrint: Int = 0,
        @ProtoNumber(3) val supportViewPcFile: Int = 0,
        @ProtoNumber(4) val pcVersion: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.nt_register_proxy$UdcFlag
    @Serializable
    internal class UdcFlag(
        @ProtoNumber(1) val guildFlag: Int = 0,
        @ProtoNumber(2) val guildSwitchFlag: Int = 0,
        @ProtoNumber(3) val serviceMessageNoticeFlag: Int = 0,
        @ProtoNumber(4) val c2cRoamMsgFlag: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.nt_register_proxy$SnsInfo
    @Serializable
    internal class SnsInfo(
        @ProtoNumber(1) val notDisturbList: List<Long> = emptyList(),
        @ProtoNumber(2) val hideFriendList: List<Long> = emptyList(),
    )
}
