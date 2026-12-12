package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.misc.UserInfoKey
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoByUidReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoByUinReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoReqKey
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoResp
import org.ntqqrev.acidify.internal.proto.oidb.UserAvatarInfo
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.UserGender
import org.ntqqrev.acidify.model.UserInfo

internal object FetchUserInfo {
    private val fetchKeys = listOf(
        UserInfoKey.AVATAR,
        UserInfoKey.NICKNAME,
        UserInfoKey.BIO,
        UserInfoKey.GENDER,
        UserInfoKey.REMARK,
        UserInfoKey.LEVEL,
        UserInfoKey.COUNTRY,
        UserInfoKey.CITY,
        UserInfoKey.SCHOOL,
        UserInfoKey.REGISTER_TIME,
        UserInfoKey.AGE,
        UserInfoKey.QID,
    ).map { enumKey -> FetchUserInfoReqKey(key = enumKey.number) }

    private val avatarKeys = listOf(
        FetchUserInfoReqKey(key = UserInfoKey.AVATAR.number),
    )

    private fun FetchUserInfoResp.Body.Properties.stringProp(key: UserInfoKey): String =
        bytesProps[key.number]?.decodeToString() ?: ""

    private fun parseAvatarUrl(properties: FetchUserInfoResp.Body.Properties): String {
        val raw = properties.bytesProps[UserInfoKey.AVATAR.number] ?: return ""
        if (raw.isEmpty()) return ""
        val avatarInfo = runCatching { raw.pbDecode<UserAvatarInfo>() }.getOrNull() ?: return ""
        return if (avatarInfo.status == 0) avatarInfo.url else ""
    }

    private fun parseUserInfo(payload: ByteArray): UserInfo {
        val body = payload.pbDecode<FetchUserInfoResp>().body
        val properties = body.properties
        return UserInfo(
            uin = body.uin,
            nickname = properties.stringProp(UserInfoKey.NICKNAME),
            bio = properties.stringProp(UserInfoKey.BIO),
            gender = properties.numberProps[UserInfoKey.GENDER.number]?.let { UserGender.from(it) }
                ?: UserGender.UNKNOWN,
            remark = properties.stringProp(UserInfoKey.REMARK),
            level = properties.numberProps[UserInfoKey.LEVEL.number] ?: 0,
            country = properties.stringProp(UserInfoKey.COUNTRY),
            city = properties.stringProp(UserInfoKey.CITY),
            school = properties.stringProp(UserInfoKey.SCHOOL),
            registerTime = properties.numberProps[UserInfoKey.REGISTER_TIME.number]?.toLong() ?: 0L,
            age = properties.numberProps[UserInfoKey.AGE.number] ?: 0,
            qid = properties.stringProp(UserInfoKey.QID),
            avatarUrl = parseAvatarUrl(properties),
        )
    }

    internal object ByUin : OidbService<Long, UserInfo>(0xfe1, 2, true) {
        override val ssoReservedMsgTypeOverride: Int = 0

        override fun buildOidb(ctx: ServiceContext, payload: Long): ByteArray = FetchUserInfoByUinReq(
            uin = payload,
            keys = fetchKeys,
        ).pbEncode()

        override fun parseOidb(ctx: ServiceContext, payload: ByteArray): UserInfo =
            parseUserInfo(payload)
    }

    internal object ByUid : OidbService<String, UserInfo>(0xfe1, 2) {
        override fun buildOidb(ctx: ServiceContext, payload: String): ByteArray = FetchUserInfoByUidReq(
            uid = payload,
            keys = fetchKeys,
        ).pbEncode()

        override fun parseOidb(ctx: ServiceContext, payload: ByteArray): UserInfo =
            parseUserInfo(payload)
    }

    internal object AvatarByUin : OidbService<Long, String>(0xfe1, 2, true) {
        override val ssoReservedMsgTypeOverride: Int = 0

        override fun buildOidb(ctx: ServiceContext, payload: Long): ByteArray = FetchUserInfoByUinReq(
            uin = payload,
            keys = avatarKeys,
        ).pbEncode()

        override fun parseOidb(ctx: ServiceContext, payload: ByteArray): String =
            parseAvatarUrl(payload.pbDecode<FetchUserInfoResp>().body.properties)
    }

    internal object AvatarByUid : OidbService<String, String>(0xfe1, 2) {
        override fun buildOidb(ctx: ServiceContext, payload: String): ByteArray = FetchUserInfoByUidReq(
            uid = payload,
            keys = avatarKeys,
        ).pbEncode()

        override fun parseOidb(ctx: ServiceContext, payload: ByteArray): String =
            parseAvatarUrl(payload.pbDecode<FetchUserInfoResp>().body.properties)
    }
}
