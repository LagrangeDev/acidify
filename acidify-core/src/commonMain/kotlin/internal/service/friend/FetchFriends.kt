package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.misc.UserInfoKey
import org.ntqqrev.acidify.internal.proto.oidb.FetchFriendsCookie
import org.ntqqrev.acidify.internal.proto.oidb.IncPull
import org.ntqqrev.acidify.internal.proto.oidb.IncPullResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.FriendInfo
import org.ntqqrev.acidify.model.UserGender

internal object FetchFriends : OidbService<FetchFriends.Req, FetchFriends.Resp>(0xfd4, 1) {
    class Req(val nextUin: Long?)
    class Resp(
        val nextUin: Long?,
        val friendDataList: List<FriendInfo>,
        val categories: Map<Int, String>,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = IncPull(
        reqCount = 300,
        cookie = FetchFriendsCookie(nextUin = payload.nextUin),
        flag = 1,
        requestBiz = listOf(
            IncPull.Biz(
                bizType = 1,
                bizData = IncPull.Biz.Busi(
                    extBusi = listOf(
                        UserInfoKey.BIO,
                        UserInfoKey.REMARK,
                        UserInfoKey.NICKNAME,
                        UserInfoKey.QID,
                        UserInfoKey.AGE,
                        UserInfoKey.GENDER,
                    ).map { key -> key.number },
                ),
            ),
            IncPull.Biz(
                bizType = 4,
                bizData = IncPull.Biz.Busi(
                    extBusi = listOf(100, 101, 102),
                ),
            ),
        ),
        extSnsFlagKey = listOf(13572, 13573, 13579, 13580),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Resp {
        val resp = payload.pbDecode<IncPullResp>()
        val categories = buildMap {
            resp.category.forEach {
                if (it.categoryName.isNotEmpty() || it.categoryId !in this) {
                    this[it.categoryId] = it.categoryName
                }
            }
        }
        return Resp(
            nextUin = resp.cookie?.nextUin,
            friendDataList = resp.friendList.map { friend ->
                val subBiz = friend.subBizMap
                    .find { it.key == 1 }!!
                    .value
                val doNotDisturbRaw = friend.extSnsFlagMap
                    .lastOrNull { it.key == 13579 }
                    ?.value
                val isDoNotDisturb = doNotDisturbRaw != null &&
                    (4 until doNotDisturbRaw.size).any { doNotDisturbRaw[it] == 0xff.toByte() }
                val isSpecialCare = friend.extSnsFlagMap
                    .lastOrNull { it.key == 13573 }
                    ?.value
                    ?.isNotEmpty() == true
                val isSpecialCareZone = friend.extSnsFlagMap
                    .lastOrNull { it.key == 13572 }
                    ?.value
                    ?.isNotEmpty() == true
                val specialCareRingId = decodeRingId(
                    friend.extSnsFlagMap
                        .lastOrNull { it.key == 13580 }
                        ?.value
                )
                FriendInfo(
                    uin = friend.uin,
                    uid = friend.uid,
                    nickname = subBiz.stringProps[UserInfoKey.NICKNAME.number] ?: "",
                    remark = subBiz.stringProps[UserInfoKey.REMARK.number] ?: "",
                    bio = subBiz.stringProps[UserInfoKey.BIO.number] ?: "",
                    qid = subBiz.stringProps[UserInfoKey.QID.number] ?: "",
                    age = subBiz.numberProps[UserInfoKey.AGE.number] ?: 0,
                    gender = subBiz.numberProps[UserInfoKey.GENDER.number]?.let { UserGender.from(it) }
                        ?: UserGender.UNKNOWN,
                    categoryId = friend.categoryId,
                    categoryName = categories[friend.categoryId] ?: "",
                    isDoNotDisturb = isDoNotDisturb,
                    isSpecialCare = isSpecialCare,
                    isSpecialCareZone = isSpecialCareZone,
                    specialCareRingId = specialCareRingId,
                )
            },
            categories = categories,
        )
    }

    private fun decodeRingId(raw: ByteArray?): String {
        if (raw == null || raw.isEmpty()) return ""
        if (raw.size < 4) return "0"
        val value = ((raw[0].toInt() and 0xff).toUInt() shl 24) or
            ((raw[1].toInt() and 0xff).toUInt() shl 16) or
            ((raw[2].toInt() and 0xff).toUInt() shl 8) or
            (raw[3].toInt() and 0xff).toUInt()
        return value.toString()
    }
}
