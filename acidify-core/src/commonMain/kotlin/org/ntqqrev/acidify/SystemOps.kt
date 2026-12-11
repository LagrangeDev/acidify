package org.ntqqrev.acidify

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.common.MediaSource.Companion.toMediaSource
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.json.MarketFacePackageJson
import org.ntqqrev.acidify.internal.proto.message.action.SsoBatchGetC2cMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.SsoSyncGroupMsgReq
import org.ntqqrev.acidify.internal.proto.misc.UserInfoKey
import org.ntqqrev.acidify.internal.service.friend.FetchFriends
import org.ntqqrev.acidify.internal.service.group.FetchGroupMembers
import org.ntqqrev.acidify.internal.service.group.FetchGroups
import org.ntqqrev.acidify.internal.service.message.BatchSyncFriendMessages
import org.ntqqrev.acidify.internal.service.message.BatchSyncGroupMessages
import org.ntqqrev.acidify.internal.service.system.*
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.message.BotIncomingMessage
import org.ntqqrev.acidify.message.internal.parseMessage
import org.ntqqrev.acidify.struct.*
import org.ntqqrev.acidify.struct.sync.BotFriendSyncRange
import org.ntqqrev.acidify.struct.sync.BotGroupSyncRange
import org.ntqqrev.acidify.struct.sync.BotInfoSyncResult
import org.ntqqrev.acidify.struct.sync.BotOnlineDevice
import org.ntqqrev.acidify.struct.sync.BotSyncCursor
import org.ntqqrev.acidify.struct.sync.BotSyncFriendMessages
import org.ntqqrev.acidify.struct.sync.BotSyncFriendSession
import org.ntqqrev.acidify.struct.sync.BotSyncGroupMessages
import org.ntqqrev.acidify.struct.sync.BotSyncGroupNode
import kotlin.random.Random
import kotlin.time.Duration.Companion.hours

/**
 * 尝试使用现有的 Session 信息上线。
 * 请优先调用 [login]，该方法会在现有 Session 失效时自动调用 [qrCodeLogin] 或 [passwordLogin]。
 * 若确定 Session 有效且不希望进行二维码登录，可调用此方法。
 * @param preloadContacts 是否预加载好友和群信息以初始化内存缓存
 */
suspend fun AbstractBot.online(preloadContacts: Boolean = false) = loginMutex.withLock {
    onlineInternal(preloadContacts)
}

internal suspend fun AbstractBot.onlineInternal(preloadContacts: Boolean = false) {
    client.sendOnlinePacket()
    logger.i { "发送上线包成功" }
    client.doPostOnlineLogic()
    completeOnline(preloadContacts)
}

internal suspend fun AbstractBot.completeOnline(preloadContacts: Boolean = false) {
    isLoggedIn = true
    if (eventCollectJob?.isActive != true) eventCollectJob = launch {
        while (currentCoroutineContext().isActive) {
            val sso = client.pushChannel.receive()
            if (client.infoSyncContext.handlePush(sso.command, sso.response)) {
                continue
            }
            val transformer = transformers[sso.command]
            if (transformer != null) {
                try {
                    val parsed = transformer.parse(this@completeOnline, sso.response)
                    logger.v { "由推送 ${sso.command} 解析出事件：$parsed" }
                    parsed.forEach { sharedEventFlow.emit(it) }
                } catch (e: Exception) {
                    if (e is CancellationException) {
                        ensureActive()
                    }
                    logger.e(e) { "处理推送 ${sso.command} 时出现错误" }
                }
            }
        }
    }

    if (faceDetailRefreshJob?.isActive != true) {
        refreshFaceDetailsMap()
        faceDetailRefreshJob = launch {
            while (currentCoroutineContext().isActive) {
                delay(1.hours)
                logger.d { "开始定时刷新表情信息" }
                refreshFaceDetailsMap()
            }
        }
    }

    if (preloadContacts) {
        // Preload friends, groups and group members to initialize in-memory cache
        val friendCount = getFriends().size
        val groups = getGroups()
        val groupCount = groups.size
        val groupMemberCount = groups.sumOf { it.getMembers().size }
        logger.d { "加载了 $friendCount 个好友, $groupCount 个群和 $groupMemberCount 个群成员" }
    }

    logger.i { "用户 $uin 已上线" }
}

/**
 * 下线 Bot，释放资源。
 */
suspend fun AbstractBot.offline() = loginMutex.withLock {
    try {
        client.doPreOfflineLogic()
        client.callService(BotOffline)
        logger.i { "用户 $uin 已下线" }
    } finally {
        isLoggedIn = false
        withContext(NonCancellable) {
            client.infoSyncContext.cancelAll()
            eventCollectJob?.cancelAndJoin()
            eventCollectJob = null
            faceDetailRefreshJob?.cancelAndJoin()
            faceDetailRefreshJob = null
            client.packetContext.closeConnection()
        }
    }
}

/**
 * 通过 QQ 号获取用户信息。
 */
suspend fun AbstractBot.fetchUserInfoByUin(uin: Long): BotUserInfo {
    val userInfo = client.callService(FetchUserInfo.ByUin, uin)
    if (userInfo.avatarUrl.isNotEmpty()) {
        avatarCacheMutex.withLock {
            uin2avatarUrlMap[userInfo.uin.takeIf { it > 0L } ?: uin] = userInfo.avatarUrl
        }
    }
    return userInfo
}

/**
 * 通过 uid 获取用户信息。
 */
suspend fun AbstractBot.fetchUserInfoByUid(uid: String): BotUserInfo {
    val userInfo = client.callService(FetchUserInfo.ByUid, uid)
    idMapQueryMutex.withLock {
        uin2uidMap[userInfo.uin] = uid
        uid2uinMap[uid] = userInfo.uin
    }
    if (userInfo.avatarUrl.isNotEmpty() && userInfo.uin > 0L) {
        avatarCacheMutex.withLock {
            uin2avatarUrlMap[userInfo.uin] = userInfo.avatarUrl
        }
    }
    return userInfo
}

/**
 * 解析用户的混淆头像 URL（通过 `Oidb 0xfe1` key=101，带内存缓存）。
 * 查询失败或无混淆头像时返回空字符串，绝不回退为含明文 QQ 号的直链。
 */
internal suspend fun AbstractBot.resolveObfuscatedAvatarUrl(uin: Long): String {
    if (uin <= 0L) return ""
    avatarCacheMutex.withLock { uin2avatarUrlMap[uin] }?.let { return it }
    val url = try {
        client.callService(FetchUserInfo.AvatarByUin, uin)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.w(e) { "获取用户 $uin 的混淆头像失败" }
        ""
    }
    if (url.isNotEmpty()) {
        avatarCacheMutex.withLock {
            uin2avatarUrlMap[uin] = url
        }
    }
    return url
}

/**
 * 拉取好友与好友分组信息。此操作不会被缓存。
 */
suspend fun AbstractBot.fetchFriends(): List<BotFriendData> {
    var nextUin: Long? = null
    val rawFriendDataList = mutableListOf<BotFriendData>()
    val categories = mutableMapOf<Int, String>()
    do {
        val resp = client.callService(FetchFriends, FetchFriends.Req(nextUin))
        nextUin = resp.nextUin
        rawFriendDataList.addAll(resp.friendDataList)
        resp.categories.forEach { (id, name) ->
            if (name.isNotEmpty() || id !in categories) {
                categories[id] = name
            }
        }
    } while (nextUin != null)
    val friendDataResult = rawFriendDataList.map { data ->
        val resolvedCategoryName = categories[data.categoryId]
        if (resolvedCategoryName != null && resolvedCategoryName != data.categoryName) {
            data.copy(categoryName = resolvedCategoryName)
        } else {
            data
        }
    }
    idMapQueryMutex.withLock {
        friendDataResult.forEach { data ->
            uin2uidMap[data.uin] = data.uid
            uid2uinMap[data.uid] = data.uin
        }
    }
    return friendDataResult
}

/**
 * 拉取群信息。此操作不会被缓存。
 */
suspend fun AbstractBot.fetchGroups(): List<BotGroupData> {
    return client.callService(FetchGroups)
}

/**
 * 拉取指定群的成员信息。此操作不会被缓存。
 */
suspend fun AbstractBot.fetchGroupMembers(groupUin: Long): List<BotGroupMemberData> {
    var cookie: ByteArray? = null
    val memberDataResult = mutableListOf<BotGroupMemberData>()
    do {
        val resp = client.callService(FetchGroupMembers, FetchGroupMembers.Req(groupUin, cookie))
        cookie = resp.cookie
        memberDataResult.addAll(resp.memberDataList)
    } while (cookie != null)
    idMapQueryMutex.withLock {
        memberDataResult.forEach { data ->
            uin2uidMap[data.uin] = data.uid
            uid2uinMap[data.uid] = data.uin
        }
    }
    return memberDataResult
}

/**
 * 获取所有好友实体。
 * @param forceUpdate 是否强制更新缓存
 */
suspend fun AbstractBot.getFriends(forceUpdate: Boolean = false) = friendCache.getAll(forceUpdate)

/**
 * 根据 uin 获取好友实体。
 * @param uin 好友的 QQ 号
 * @param forceUpdate 是否强制更新缓存
 */
suspend fun AbstractBot.getFriend(uin: Long, forceUpdate: Boolean = false) = friendCache.get(uin, forceUpdate)

/**
 * 获取所有群实体。
 * @param forceUpdate 是否强制更新缓存
 */
suspend fun AbstractBot.getGroups(forceUpdate: Boolean = false) = groupCache.getAll(forceUpdate)

/**
 * 根据 uin 获取群实体。
 * @param uin 群号
 * @param forceUpdate 是否强制更新缓存
 */
suspend fun AbstractBot.getGroup(uin: Long, forceUpdate: Boolean = false) = groupCache.get(uin, forceUpdate)

/**
 * 获取指定群的所有群成员实体。
 * @param groupUin 群号
 * @param forceUpdate 是否强制更新缓存
 */
suspend fun AbstractBot.getGroupMembers(groupUin: Long, forceUpdate: Boolean = false) =
    getGroup(groupUin)?.getMembers(forceUpdate)

/**
 * 根据 uin 获取指定群的群成员实体。
 * @param groupUin 群号
 * @param memberUin 群成员的 QQ 号
 */
suspend fun AbstractBot.getGroupMember(groupUin: Long, memberUin: Long, forceUpdate: Boolean = false) =
    getGroup(groupUin)?.getMember(memberUin, forceUpdate)

/**
 * 解析 uid 到 QQ 号。
 * 如果之前未解析过该 uid，会发起网络请求获取用户信息。
 */
suspend fun AbstractBot.getUinByUid(uid: String): Long =
    idMapQueryMutex.withLock { uid2uinMap[uid] } ?: run {
        fetchUserInfoByUid(uid)
        idMapQueryMutex.withLock { uid2uinMap[uid]!! }
    }

/**
 * 解析 QQ 号到 uid，该过程可能失败，此时抛出 [NoSuchElementException]。
 * 若 [mayComeFromGroupUin] 非空且在缓存中未找到对应 uid，会尝试从该群的成员列表中查找；
 * 否则，会尝试从好友列表中查找。
 */
suspend fun AbstractBot.getUidByUin(uin: Long, mayComeFromGroupUin: Long? = null): String {
    if (uin == this.uin && uid.isNotEmpty()) return uid
    return idMapQueryMutex.withLock { uin2uidMap[uin] } ?: run {
        if (mayComeFromGroupUin != null) {
            fetchGroupMembers(mayComeFromGroupUin)
        } else {
            fetchFriends()
        }
        idMapQueryMutex.withLock { uin2uidMap[uin] }
    } ?: throw NoSuchElementException("无法解析 uin $uin 对应的 uid")
}

/**
 * 刷新 [faceDetailMap]，从服务器获取最新的表情信息并更新内存缓存
 */
suspend fun AbstractBot.refreshFaceDetailsMap() {
    try {
        faceDetailMapMut = client.callService(FetchFaceDetails).associateBy { it.qSid }
        logger.d { "加载了 ${faceDetailMap.size} 条表情信息" }
    } catch (e: Exception) {
        if (e is CancellationException) {
            ensureActive()
        }
        logger.w(e) { "刷新表情信息失败" }
    }
}

/**
 * 按表情 ID 从服务器拉取单个表情详情（如未出现在面板全量列表中的历史/隐藏表情）。此操作不会读写 [faceDetailMap] 缓存。
 * @param faceId 表情 ID（即 [BotFaceDetail.qSid]，如 `"148"`）
 */
suspend fun AbstractBot.getFaceDetail(faceId: String): BotFaceDetail? =
    client.callService(FetchFaceDetail, faceId)

/**
 * 获取收藏表情夹中的表情列表（包含普通自定义收藏表情与收藏的单个市场表情）
 */
suspend fun AbstractBot.getCustomFaces(): List<BotCustomFace> = client.callService(FetchCustomFace)

/**
 * 获取收藏表情的直链 URL 列表
 */
@Deprecated(
    "请使用 getCustomFaces() 获取完整的 BotCustomFace 对象列表",
    ReplaceWith("getCustomFaces().map { it.url }")
)
suspend fun AbstractBot.getCustomFaceUrl(): List<String> = getCustomFaces().map { it.url }

/**
 * 获取当前账号已添加的市场表情包（套图）列表
 */
suspend fun AbstractBot.getMarketFacePackages(): List<BotMarketFacePackage> {
    val result = mutableListOf<BotMarketFacePackage>()
    var segmentFlag = 0
    var sameSegmentTimes = 0
    while (sameSegmentTimes < 4 && segmentFlag != -1) {
        val resp = client.callService(
            FetchMarketFacePackages,
            FetchMarketFacePackages.Req(segmentFlag = segmentFlag),
        )
        result += resp.packages
        if (resp.segmentFlag == segmentFlag) {
            sameSegmentTimes += 1
        } else {
            sameSegmentTimes = 0
        }
        segmentFlag = resp.segmentFlag
    }
    return result.distinctBy { it.emojiPackageId }
}

/**
 * 批量获取指定市场表情包下若干市场表情的发送/解密 key
 * @param emojiPackageId 市场表情包（套图）ID
 * @param emojiIds 市场表情唯一 ID（十六进制字符串）列表
 * @return 以 `emojiId` 为键、对应 `key` 为值的映射
 */
suspend fun AbstractBot.getMarketFaceKeys(
    emojiPackageId: Int,
    emojiIds: List<String>,
): Map<String, String> {
    if (emojiIds.isEmpty()) return emptyMap()
    val keys = client.callService(
        FetchMarketFaceKeys,
        FetchMarketFaceKeys.Req(
            emojiPackageId = emojiPackageId,
            emojiIds = emojiIds,
        ),
    )
    return emojiIds.zip(keys).toMap()
}

private val marketFacePackageJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/**
 * 获取指定市场表情包下的全部单张市场表情条目
 * @param emojiPackageId 市场表情包（套图）ID
 * @param fetchKeys 是否一并通过 `BQMallSvc.TabOpReq` 拉取每张表情的发送/解密 key，默认为 `true`
 */
suspend fun AbstractBot.getMarketFaces(
    emojiPackageId: Int,
    fetchKeys: Boolean = true,
): List<BotMarketFace> {
    val shard = ((emojiPackageId % 10) + 10) % 10
    val url = "https://i.gtimg.cn/club/item/parcel/$shard/${emojiPackageId}_android.json"
    val response = httpClient.get(url)
    if (!response.status.isSuccess()) {
        throw WebApiException("获取市场表情包 $emojiPackageId 详情失败", response.status.value)
    }
    val packageJson = marketFacePackageJson.decodeFromString<MarketFacePackageJson>(response.bodyAsText())
    val validImgs = packageJson.imgs.filter { it.id.isNotEmpty() }
    val keyMap = if (fetchKeys && validImgs.isNotEmpty()) {
        getMarketFaceKeys(emojiPackageId, validImgs.map { it.id })
    } else {
        emptyMap()
    }
    val packageIsApng = packageJson.isApng != 0
    return validImgs.map { img ->
        BotMarketFace(
            emojiPackageId = emojiPackageId,
            emojiId = img.id,
            name = img.name,
            key = keyMap[img.id].orEmpty(),
            width = img.widthInPhone,
            height = img.heightInPhone,
            isApng = packageIsApng,
            url = "https://gxh.vip.qq.com/club/item/parcel/item/${img.id.take(2)}/${img.id}/raw300.gif",
        )
    }
}

/**
 * 获取当前置顶的好友与群聊
 */
suspend fun AbstractBot.getPins(): BotPinnedChats {
    val resp = client.callService(FetchPins)
    val friendUins = resp.friendUids.map {
        async { runCatching { getUinByUid(it) } }
    }.awaitAll().mapNotNull { it.getOrNull() }
    return BotPinnedChats(
        friendUins = friendUins,
        groupUins = resp.groupUins
    )
}

/**
 * 设置好友置顶状态
 * @param friendUin 好友 QQ 号
 * @param isPinned 是否置顶
 */
suspend fun AbstractBot.setFriendPin(friendUin: Long, isPinned: Boolean) =
    client.callService(SetFriendPin, SetFriendPin.Req(getUidByUin(friendUin), isPinned))

/**
 * 设置群聊置顶状态
 * @param groupUin 群号
 * @param isPinned 是否置顶
 */
suspend fun AbstractBot.setGroupPin(groupUin: Long, isPinned: Boolean) =
    client.callService(SetGroupPin, SetGroupPin.Req(groupUin, isPinned))

/**
 * 设置账号头像
 * @param imageSource 头像数据源
 */
suspend fun AbstractBot.setAvatar(imageSource: MediaSource) {
    val metadata = MediaSourceMetadata.from(imageSource)
    client.highwayContext.uploadAvatar(imageSource, metadata.md5)
}

/**
 * 设置账号头像
 * @param imageData 头像原始字节数据
 */
suspend fun AbstractBot.setAvatar(imageData: ByteArray) = setAvatar(imageData.toMediaSource())

/**
 * 设置账号昵称
 */
suspend fun AbstractBot.setNickname(nickname: String) =
    client.callService(
        SetUserProfile, SetUserProfile.Req(
            stringProps = mapOf(
                UserInfoKey.NICKNAME to nickname
            )
        )
    )

/**
 * 设置账号个性签名
 */
suspend fun AbstractBot.setBio(bio: String) =
    client.callService(
        SetUserProfile, SetUserProfile.Req(
            stringProps = mapOf(
                UserInfoKey.BIO to bio
            )
        )
    )

/**
 * 获取 s_key，用于组成 Cookie。
 */
suspend fun AbstractBot.getSKey() = client.ticketContext.getSKey()

/**
 * 获取给定域名的 p_skey，用于组成 Cookie。
 */
suspend fun AbstractBot.getPSKey(domain: String) = client.ticketContext.getPSKey(domain)

/**
 * 获取指定域名的 Cookie 键值对。
 */
suspend fun AbstractBot.getCookies(domain: String) = mapOf(
    "p_uin" to "o$uin",
    "p_skey" to getPSKey(domain),
    "skey" to getSKey(),
    "uin" to uin.toString(),
)

/**
 * 获取 CSRF Token。
 */
suspend fun AbstractBot.getCsrfToken() = client.ticketContext.getCsrfToken()

private const val SYNC_FLAG_PUSH_PARAMS = 0x001L
private const val SYNC_FLAG_GROUP_NODES = 0x002L
private const val SYNC_FLAG_GROUP_MSGS = 0x004L
private const val SYNC_FLAG_C2C_MSGS = 0x008L
private const val SYNC_FLAG_FRIEND_SEQ_AND_BUSI = 0x080L
private const val SYNC_FLAG_TOP_INFOS = 0x200L
private const val SYNC_FLAG_FIRST_VIEW_EXT = 0x400L

/**
 * 发起一次 RegisterProxy 信息与离线消息同步（`SsoInfoSync` + 聚合 `InfoSyncPush` / `PushParams`）。
 *
 * 不会把离线消息混入实时 [AbstractBot.eventFlow]；调用方可自行决定落库、会话排序与未读数校准逻辑，
 * 并在落库完成后持久化返回的 [BotInfoSyncResult.cursor] 供下次增量同步使用。
 *
 * @param cursor 上次同步保存的游标；首次冷启动传默认 [BotSyncCursor]
 * @param includePinned 是否同步服务端置顶会话（`InfoSyncPush` f12）
 * @param includeOnlineDevices 是否请求多端在线设备与云端留存参数（`PushParams`）
 * @param timeoutMillis 等待服务端推送分片聚合完成的超时时间（毫秒）
 */
suspend fun AbstractBot.syncInfo(
    cursor: BotSyncCursor = BotSyncCursor(),
    includePinned: Boolean = true,
    includeOnlineDevices: Boolean = true,
    timeoutMillis: Long = 15_000L,
): BotInfoSyncResult = client.infoSyncContext.infoSyncMutex.withLock {
    var syncFlag = SYNC_FLAG_GROUP_NODES or
            SYNC_FLAG_GROUP_MSGS or
            SYNC_FLAG_C2C_MSGS or
            SYNC_FLAG_FRIEND_SEQ_AND_BUSI or
            SYNC_FLAG_FIRST_VIEW_EXT
    if (includeOnlineDevices) syncFlag = syncFlag or SYNC_FLAG_PUSH_PARAMS
    if (includePinned) syncFlag = syncFlag or SYNC_FLAG_TOP_INFOS

    val reqRandom = Random.nextInt(1, Int.MAX_VALUE)
    val c2cCookieBytes = cursor.c2cCookie
        ?.takeIf { it.isNotEmpty() }
        ?.hexToByteArray()
        ?: ByteArray(0)
    val lastC2cCookieBytes = cursor.lastC2cCookie
        ?.takeIf { it.isNotEmpty() }
        ?.hexToByteArray()
        ?: ByteArray(0)

    val pending = client.infoSyncContext.registerInfoSync(reqRandom)
    try {
        val resp = client.callService(
            SendInfoSync,
            SendInfoSync.Req(
                syncFlag = syncFlag,
                reqRandom = reqRandom,
                groupLastMsgTime = cursor.groupLastMsgTime,
                c2cMsgCookie = c2cCookieBytes,
                c2cLastMsgTime = cursor.c2cLastMsgTime,
                lastC2cMsgCookie = lastC2cCookieBytes,
                syncScene = 1L,
            )
        )

        val acc = withTimeout(timeoutMillis) {
            pending.done.await()
        }

        // 先用本次同步拿到的私聊 (uin, uid) 预热映射缓存
        idMapQueryMutex.withLock {
            acc.c2cUinPairs.forEach { pair ->
                if (pair.peerUin > 0L && pair.peerUid.isNotEmpty()) {
                    uin2uidMap[pair.peerUin] = pair.peerUid
                    uid2uinMap[pair.peerUid] = pair.peerUin
                }
            }
        }

        // 群会话节点去重（保留最后收到的最新节点）
        val groupNodeMap = linkedMapOf<Long, BotSyncGroupNode>()
        acc.groupNodes.forEach { node ->
            if (node.groupCode > 0L) {
                groupNodeMap[node.groupCode] = BotSyncGroupNode(
                    groupUin = node.groupCode,
                    groupName = node.groupName,
                    lastMsgSeq = node.msgSeq,
                    totalSeq = node.totalSeq,
                    lastMsgTime = node.msgTime,
                    readSeq = node.readSeq,
                    msgMask = GroupMsgMask.from(node.mask.toInt()),
                    allMsgExpired = node.allMsgExpired,
                    noFurtherMsgs = node.noFurtherMsgs,
                    serviceMaxEventSeq = node.serviceMaxEventSeq,
                    needCheckSeqOnOpen = node.needCheckSeqOnAioOpen,
                )
            }
        }
        val groupNodes = groupNodeMap.values.toList()

        // 合并群首屏消息（同一个群可能跨分片出现）
        val groupMessages = mergeGroupMsgItems(acc.groupMsgItems)

        // 合并私聊会话与消息
        val friendSessionMap = linkedMapOf<String, MutableFriendSession>()
        acc.c2cUinPairs.forEach { pair ->
            val key = pair.peerUid.ifEmpty { pair.peerUin.toString() }
            val parsed = pair.messages.mapNotNull { parseMessage(it) }
            val existing = friendSessionMap[key]
            if (existing == null) {
                friendSessionMap[key] = MutableFriendSession(
                    peerUin = pair.peerUin,
                    peerUid = pair.peerUid,
                    lastMsgSeq = pair.lastMsgSeq,
                    lastMsgTime = pair.lastMsgTime,
                    lastReadSeq = pair.lastReadSeq,
                    lastReadTime = pair.lastReadTime,
                    isComplete = pair.isComplete != 0,
                    c2cType = pair.c2cType,
                    serviceType = pair.serviceType,
                    messages = parsed.toMutableList(),
                )
            } else {
                if (existing.peerUin == 0L && pair.peerUin > 0L) existing.peerUin = pair.peerUin
                if (existing.peerUid.isEmpty() && pair.peerUid.isNotEmpty()) existing.peerUid = pair.peerUid
                existing.lastMsgSeq = maxOf(existing.lastMsgSeq, pair.lastMsgSeq)
                existing.lastMsgTime = maxOf(existing.lastMsgTime, pair.lastMsgTime)
                existing.lastReadSeq = maxOf(existing.lastReadSeq, pair.lastReadSeq)
                existing.lastReadTime = maxOf(existing.lastReadTime, pair.lastReadTime)
                existing.isComplete = existing.isComplete && (pair.isComplete != 0)
                existing.messages += parsed
            }
        }
        val friendSessions = friendSessionMap.values.map { session ->
            val deduped = session.messages
                .distinctBy { it.sequence }
                .sortedBy { it.sequence }
            val resolvedUin = if (session.peerUin > 0L) {
                session.peerUin
            } else {
                deduped.firstOrNull()?.peerUin ?: 0L
            }
            BotSyncFriendSession(
                peerUin = resolvedUin,
                peerUid = session.peerUid,
                lastMsgSeq = session.lastMsgSeq,
                lastMsgTime = session.lastMsgTime,
                lastReadSeq = session.lastReadSeq,
                lastReadTime = session.lastReadTime,
                isComplete = session.isComplete,
                c2cType = session.c2cType,
                serviceType = session.serviceType,
                messages = deduped,
            )
        }

        // 解析置顶列表
        val pinnedChats = acc.topInfos?.let { top ->
            val friendUins = top.friends
                .map { it.uid }
                .filter { it.isNotEmpty() }
                .map { uid -> async { runCatching { getUinByUid(uid) } } }
                .awaitAll()
                .mapNotNull { it.getOrNull() }
            val groupUins = top.groups.map { it.groupUin }.filter { it > 0L }
            BotPinnedChats(
                friendUins = friendUins,
                groupUins = groupUins,
            )
        }

        // 解析在线设备
        val onlineDevices = acc.onlineDevices.map { dev ->
            BotOnlineDevice(
                instanceId = dev.instanceId,
                clientType = dev.clientType,
                newClientType = dev.newClientType,
                platformId = dev.platformId,
                state = dev.state,
                lockStatus = dev.lockStatus,
                deviceName = dev.deviceName,
                subInfo = dev.subInfo,
            )
        }

        // 计算推进后的新游标
        val nextC2cLastMsgTime = maxOf(
            cursor.c2cLastMsgTime,
            friendSessions.maxOfOrNull { it.lastMsgTime } ?: 0L,
            friendSessions.flatMap { it.messages }.maxOfOrNull { it.timestamp } ?: 0L,
        )
        val nextGroupLastMsgTime = maxOf(
            cursor.groupLastMsgTime,
            groupNodes.maxOfOrNull { it.lastMsgTime } ?: 0L,
            groupMessages.flatMap { it.messages }.maxOfOrNull { it.timestamp } ?: 0L,
        )
        val nextCursor = BotSyncCursor(
            c2cCookie = acc.c2cMsgCookie?.toHexString() ?: cursor.c2cCookie,
            lastC2cCookie = acc.lastC2cMsgCookie?.toHexString() ?: cursor.lastC2cCookie,
            c2cLastMsgTime = nextC2cLastMsgTime,
            groupLastMsgTime = nextGroupLastMsgTime,
        )

        BotInfoSyncResult(
            cursor = nextCursor,
            groupNodes = groupNodes,
            groupMessages = groupMessages,
            friendSessions = friendSessions,
            pinnedChats = pinnedChats,
            onlineDevices = onlineDevices,
            suggestSyncInterval = resp.syncInterval,
            groupReplenishLimit = resp.groupReplenishNum,
            friendListSmallSeq = resp.friendListSmallSeq,
            friendListBigSeq = resp.friendListBigSeq,
            groupMsgStorageTime = acc.groupMsgStorageTime,
        )
    } finally {
        client.infoSyncContext.unregisterInfoSync(pending)
    }
}

/**
 * 批量补拉多个群指定序列号区间的消息（`SsoSyncGroupMsg` + 聚合 `GroupMsgPush`）。
 *
 * @param ranges 需要补拉的群与 `[beginSeq, endSeq]` 区间列表
 * @param timeoutMillis 等待 `GroupMsgPush` 推送完成的超时时间（毫秒）
 */
suspend fun AbstractBot.batchSyncGroupMessages(
    ranges: List<BotGroupSyncRange>,
    timeoutMillis: Long = 15_000L,
): List<BotSyncGroupMessages> {
    if (ranges.isEmpty()) return emptyList()
    val reqRandom = Random.nextInt(1, Int.MAX_VALUE)
    val pending = client.infoSyncContext.registerGroupSync(reqRandom)
    try {
        client.callService(
            BatchSyncGroupMessages,
            BatchSyncGroupMessages.Req(
                items = ranges.map {
                    SsoSyncGroupMsgReq.Item(
                        groupCode = it.groupUin,
                        beginSeq = it.beginSeq,
                        endSeq = it.endSeq,
                    )
                },
                reqRandom = reqRandom,
            )
        )
        val rawItems = withTimeout(timeoutMillis) {
            pending.done.await()
        }
        return mergeGroupMsgItems(rawItems)
    } finally {
        client.infoSyncContext.unregisterGroupSync(pending)
    }
}

/**
 * 批量补拉多个好友指定序列号区间的私聊消息（`SsoBatchGetC2cMsg` + 聚合 `C2cMsgPush`）。
 *
 * @param ranges 需要补拉的好友与 `[beginSeq, endSeq]` 区间列表
 * @param timeoutMillis 等待 `C2cMsgPush` 推送完成的超时时间（毫秒）
 */
suspend fun AbstractBot.batchSyncFriendMessages(
    ranges: List<BotFriendSyncRange>,
    timeoutMillis: Long = 15_000L,
): List<BotSyncFriendMessages> {
    if (ranges.isEmpty()) return emptyList()
    val resolvedItems = ranges.map { range ->
        val uid = getUidByUin(range.friendUin)
        range.friendUin to SsoBatchGetC2cMsgReq.Item(
            peerUid = uid,
            beginSeq = range.beginSeq,
            endSeq = range.endSeq,
        )
    }
    val uidToRequestedUin = resolvedItems.associate { (uin, item) -> item.peerUid to uin }

    val reqRandom = Random.nextInt(1, Int.MAX_VALUE)
    val pending = client.infoSyncContext.registerC2cSync(reqRandom)
    try {
        client.callService(
            BatchSyncFriendMessages,
            BatchSyncFriendMessages.Req(
                items = resolvedItems.map { it.second },
                reqRandom = reqRandom,
            )
        )
        val rawItems = withTimeout(timeoutMillis) {
            pending.done.await()
        }
        val grouped = linkedMapOf<String, MutableList<BotIncomingMessage>>()
        rawItems.forEach { item ->
            val parsed = item.messages.mapNotNull { parseMessage(it) }
            val key = item.peerUid.ifEmpty { parsed.firstOrNull()?.peerUid.orEmpty() }
            if (key.isNotEmpty()) {
                grouped.getOrPut(key) { mutableListOf() } += parsed
            }
        }
        return grouped.map { (peerUid, msgs) ->
            val deduped = msgs.distinctBy { it.sequence }.sortedBy { it.sequence }
            val peerUin = uidToRequestedUin[peerUid]
                ?: deduped.firstOrNull()?.peerUin
                ?: runCatching { getUinByUid(peerUid) }.getOrDefault(0L)
            BotSyncFriendMessages(
                peerUin = peerUin,
                peerUid = peerUid,
                messages = deduped,
            )
        }
    } finally {
        client.infoSyncContext.unregisterC2cSync(pending)
    }
}

private fun AbstractBot.mergeGroupMsgItems(
    rawItems: List<org.ntqqrev.acidify.internal.proto.system.InfoSyncPush.GroupMsgItem>,
): List<BotSyncGroupMessages> {
    val grouped = linkedMapOf<Long, MutableGroupBatch>()
    rawItems.forEach { item ->
        if (item.groupCode <= 0L) return@forEach
        val parsed = item.messages.mapNotNull { parseMessage(it) }
        val existing = grouped[item.groupCode]
        if (existing == null) {
            grouped[item.groupCode] = MutableGroupBatch(
                groupUin = item.groupCode,
                beginSeq = item.beginSeq,
                endSeq = item.endSeq,
                messages = parsed.toMutableList(),
            )
        } else {
            if (item.beginSeq > 0L && (existing.beginSeq == 0L || item.beginSeq < existing.beginSeq)) {
                existing.beginSeq = item.beginSeq
            }
            existing.endSeq = maxOf(existing.endSeq, item.endSeq)
            existing.messages += parsed
        }
    }
    return grouped.values.map { batch ->
        BotSyncGroupMessages(
            groupUin = batch.groupUin,
            beginSeq = batch.beginSeq,
            endSeq = batch.endSeq,
            messages = batch.messages.distinctBy { it.sequence }.sortedBy { it.sequence },
        )
    }
}

private class MutableGroupBatch(
    val groupUin: Long,
    var beginSeq: Long,
    var endSeq: Long,
    val messages: MutableList<BotIncomingMessage>,
)

private class MutableFriendSession(
    var peerUin: Long,
    var peerUid: String,
    var lastMsgSeq: Long,
    var lastMsgTime: Long,
    var lastReadSeq: Long,
    var lastReadTime: Long,
    var isComplete: Boolean,
    val c2cType: Int,
    val serviceType: Int,
    val messages: MutableList<BotIncomingMessage>,
)