package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.misc.UserInfoKey
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoByUidReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoByUinReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoReqKey
import org.ntqqrev.acidify.internal.proto.oidb.FetchUserInfoResp
import org.ntqqrev.acidify.internal.proto.oidb.UserAvatarInfo
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.struct.BotUserInfo
import org.ntqqrev.acidify.struct.UserInfoGender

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

    private fun parseUserInfo(payload: ByteArray): BotUserInfo {
        val body = payload.pbDecode<FetchUserInfoResp>().body
        val properties = body.properties
        return BotUserInfo(
            uin = body.uin,
            nickname = properties.stringProp(UserInfoKey.NICKNAME),
            bio = properties.stringProp(UserInfoKey.BIO),
            gender = properties.numberProps[UserInfoKey.GENDER.number]?.let { UserInfoGender.from(it) }
                ?: UserInfoGender.UNKNOWN,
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

    internal object ByUin : OidbService<Long, BotUserInfo>(0xfe1, 2, true) {
        override val androidSsoReservedMsgType = 0

        override fun buildOidb(client: AbstractClient, payload: Long): ByteArray = FetchUserInfoByUinReq(
            uin = payload,
            keys = fetchKeys,
        ).pbEncode()

        override fun parseOidb(client: AbstractClient, payload: ByteArray): BotUserInfo =
            parseUserInfo(payload)
    }

    internal object ByUid : OidbService<String, BotUserInfo>(0xfe1, 2) {
        override fun buildOidb(client: AbstractClient, payload: String): ByteArray = FetchUserInfoByUidReq(
            uid = payload,
            keys = fetchKeys,
        ).pbEncode()

        override fun parseOidb(client: AbstractClient, payload: ByteArray): BotUserInfo =
            parseUserInfo(payload)
    }

    internal object AvatarByUin : OidbService<Long, String>(0xfe1, 2, true) {
        override val androidSsoReservedMsgType = 0

        override fun buildOidb(client: AbstractClient, payload: Long): ByteArray = FetchUserInfoByUinReq(
            uin = payload,
            keys = avatarKeys,
        ).pbEncode()

        override fun parseOidb(client: AbstractClient, payload: ByteArray): String =
            parseAvatarUrl(payload.pbDecode<FetchUserInfoResp>().body.properties)
    }

    internal object AvatarByUid : OidbService<String, String>(0xfe1, 2) {
        override fun buildOidb(client: AbstractClient, payload: String): ByteArray = FetchUserInfoByUidReq(
            uid = payload,
            keys = avatarKeys,
        ).pbEncode()

        override fun parseOidb(client: AbstractClient, payload: ByteArray): String =
            parseAvatarUrl(payload.pbDecode<FetchUserInfoResp>().body.properties)
    }
}
