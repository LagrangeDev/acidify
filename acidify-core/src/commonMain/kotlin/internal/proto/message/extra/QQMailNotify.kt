package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Real-time QQ Mail push payload (`0x210_0x172`, `sys_msg_0x210_0x172_mgr` -> `QQEmailService::OnMailInfoChange`).
 */
@Serializable
internal class QQMailNotify(
    @ProtoNumber(1) val uin: Long = 0L,
    @ProtoNumber(2) val id: String = "",
    @ProtoNumber(3) val type: Int = 0,
    @ProtoNumber(4) val mailboxId: Int = 0,
    @ProtoNumber(5) val senderInfo: String = "",
    @ProtoNumber(6) val senderName: String = "",
    @ProtoNumber(7) val senderEmail: String = "",
    @ProtoNumber(8) val senderTime: Long = 0L,
    @ProtoNumber(9) val senderZone: Int = 0,
    @ProtoNumber(10) val receiverEmail: String = "",
    @ProtoNumber(11) val size: Int = 0,
    @ProtoNumber(12) val status: Int = 0,
    @ProtoNumber(13) val title: String = "",
    @ProtoNumber(14) val brief: String = "",
    @ProtoNumber(15) val receiverName: String = "",
    @ProtoNumber(16) val readUrl: String = "",
    @ProtoNumber(17) val senderLogo: String = "",
    @ProtoNumber(18) val readUrlByCode: String = "",
)
