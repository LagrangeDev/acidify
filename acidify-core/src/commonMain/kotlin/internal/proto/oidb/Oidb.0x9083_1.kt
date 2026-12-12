package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FetchGroupMessageReactionUsersReq(
    @ProtoNumber(2) val groupCode: Long = 0L,
    @ProtoNumber(3) val sequence: Long = 0L,
    @ProtoNumber(4) val type: Int = 0,
    @ProtoNumber(5) val code: String = "",
    @ProtoNumber(6) val cookie: String? = null,
    @ProtoNumber(8) val count: Int = 0,
)

@Serializable
internal class FetchGroupMessageReactionUsersResp(
    @ProtoNumber(1) val users: List<User> = emptyList(),
    @ProtoNumber(2) val cookie: String = "",
    @ProtoNumber(3) val isLast: Boolean? = null,
    @ProtoNumber(4) val isFirst: Boolean = false,
) {
    @Serializable
    internal class User(
        @ProtoNumber(1) val uin: Long = 0L,
        @ProtoNumber(2) val nick: String = "",
        @ProtoNumber(3) val headUrl: String = "",
    )
}
