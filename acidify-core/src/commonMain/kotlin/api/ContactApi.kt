package org.ntqqrev.acidify.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.misc.UserInfoKey
import org.ntqqrev.acidify.internal.proto.oidb.FilteredFriendRequestItem
import org.ntqqrev.acidify.internal.proto.oidb.FriendRequestItem
import org.ntqqrev.acidify.internal.service.friend.*
import org.ntqqrev.acidify.internal.service.message.SendFriendNudge
import org.ntqqrev.acidify.internal.service.system.*
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.model.*
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource

/**
 * Friends, user profiles, friend requests, pinned chats, and self profile management.
 */
public class ContactApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Fetches all friends and resolves their category names.
     */
    public suspend fun fetchFriends(): List<FriendInfo> {
        var nextUin: Long? = null
        val rawFriendDataList = mutableListOf<FriendInfo>()
        val categories = mutableMapOf<Int, String>()
        do {
            val resp = client.callService(FetchFriends, FetchFriends.Req(nextUin))
            nextUin = resp.nextUin
            rawFriendDataList += resp.friendDataList
            resp.categories.forEach { (id, name) ->
                if (name.isNotEmpty() || id !in categories) {
                    categories[id] = name
                }
            }
        } while (nextUin != null)

        val result = rawFriendDataList.map { data ->
            val resolvedCategoryName = categories[data.categoryId]
            if (resolvedCategoryName != null && resolvedCategoryName != data.categoryName) {
                data.copy(categoryName = resolvedCategoryName)
            } else {
                data
            }
        }
        client.config.identityResolver.recordAll(result.map { it.uin to it.uid })
        return result
    }

    /**
     * Fetches user profile information by QQ number ([uin]).
     */
    public suspend fun fetchUserInfo(uin: Long): UserInfo =
        client.callService(FetchUserInfo.ByUin, uin)

    /**
     * Fetches user profile information by [uid], recording the resolved `(uin, uid)` pair.
     */
    public suspend fun fetchUserInfo(uid: String): UserInfo {
        val info = client.callService(FetchUserInfo.ByUid, uid)
        if (info.uin > 0L && uid.isNotEmpty()) {
            client.config.identityResolver.record(info.uin, uid)
        }
        return info
    }

    /**
     * Fetches the obfuscated avatar URL for a user by QQ number ([uin]).
     */
    public suspend fun fetchAvatarUrl(uin: Long): String =
        client.callService(FetchUserInfo.AvatarByUin, uin)

    /**
     * Fetches the obfuscated avatar URL for a user by [uid].
     */
    public suspend fun fetchAvatarUrl(uid: String): String =
        client.callService(FetchUserInfo.AvatarByUid, uid)

    /**
     * Sets the remark for friend [peer]. Passing an empty string clears the remark.
     */
    public suspend fun setFriendRemark(peer: Peer.Friend, remark: String) {
        val targetUid = resolvePeerUid(peer)
        client.callService(SetFriendRemark, SetFriendRemark.Req(targetUid, remark))
    }

    /**
     * Sets the remark for friend [friendUin]. Passing an empty string clears the remark.
     */
    public suspend fun setFriendRemark(friendUin: Long, remark: String) {
        setFriendRemark(Peer.Friend(friendUin), remark)
    }

    /**
     * Fetches all friend categories ordered by [FriendCategory.sortId].
     */
    public suspend fun fetchFriendCategories(): List<FriendCategory> =
        client.callService(FetchFriendCategories)

    /**
     * Creates a new friend category with [name] and returns the created [FriendCategory].
     *
     * When [sortId] is `null`, appends the new category after the current highest `sortId`
     * (matching NTQQ's `max_category_sort_id + 1` behavior).
     */
    public suspend fun createFriendCategory(name: String, sortId: Int? = null): FriendCategory {
        val resolvedSortId = sortId ?: ((fetchFriendCategories().maxOfOrNull { it.sortId } ?: 0) + 1)
        return client.callService(CreateFriendCategory, CreateFriendCategory.Req(name, resolvedSortId))
    }

    /**
     * Deletes the friend category with [categoryId].
     */
    public suspend fun deleteFriendCategory(categoryId: Int) {
        client.callService(DeleteFriendCategory, categoryId)
    }

    /**
     * Reorders friend categories to match the order of [categoryIds] (`sortId = 0, 1, 2, ...`).
     *
     * Existing category names are fetched first and preserved in the update request to match
     * NTQQ's `resortCategory` behavior.
     */
    public suspend fun reorderFriendCategories(categoryIds: List<Int>) {
        if (categoryIds.isEmpty()) return
        val existingNames = fetchFriendCategories().associate { it.id to it.name }
        val items = categoryIds.mapIndexed { index, categoryId ->
            UpdateFriendCategories.Item(
                id = categoryId,
                name = existingNames[categoryId],
                sortId = index,
            )
        }
        client.callService(UpdateFriendCategories, UpdateFriendCategories.Req(items))
    }

    /**
     * Renames the friend category with [categoryId] to [name] without changing its order.
     */
    public suspend fun renameFriendCategory(categoryId: Int, name: String) {
        client.callService(
            UpdateFriendCategories,
            UpdateFriendCategories.Req(
                items = listOf(UpdateFriendCategories.Item(id = categoryId, name = name, sortId = null)),
            ),
        )
    }

    /**
     * Moves friend [peer] to category [categoryId].
     */
    public suspend fun setFriendCategory(peer: Peer.Friend, categoryId: Int) {
        val targetUid = resolvePeerUid(peer)
        client.callService(SetFriendCategory, SetFriendCategory.Req(targetUid, categoryId))
    }

    /**
     * Moves friend [friendUin] to category [categoryId].
     */
    public suspend fun setFriendCategory(friendUin: Long, categoryId: Int) {
        setFriendCategory(Peer.Friend(friendUin), categoryId)
    }

    /**
     * Sets the do-not-disturb state for friend [peer].
     */
    public suspend fun setFriendDoNotDisturb(peer: Peer.Friend, isDoNotDisturb: Boolean) {
        val targetUid = resolvePeerUid(peer)
        client.callService(SetFriendDoNotDisturb, SetFriendDoNotDisturb.Req(targetUid, isDoNotDisturb))
    }

    /**
     * Sets the do-not-disturb state for friend [friendUin].
     */
    public suspend fun setFriendDoNotDisturb(friendUin: Long, isDoNotDisturb: Boolean) {
        setFriendDoNotDisturb(Peer.Friend(friendUin), isDoNotDisturb)
    }

    /**
     * Deletes friend [peer], optionally blocking future requests when [block] is `true`.
     */
    public suspend fun deleteFriend(peer: Peer.Friend, block: Boolean = false) {
        val targetUid = resolvePeerUid(peer)
        client.callService(DeleteFriend, DeleteFriend.Req(targetUid, block))
    }

    /**
     * Deletes friend [friendUin], optionally blocking future requests when [block] is `true`.
     */
    public suspend fun deleteFriend(friendUin: Long, block: Boolean = false) {
        deleteFriend(Peer.Friend(friendUin), block)
    }

    /**
     * Sends [count] profile likes to [targetUin].
     */
    public suspend fun sendProfileLike(targetUin: Long, count: Int = 1) {
        val targetUid = resolveUid(targetUin)
        client.callService(SendProfileLike, SendProfileLike.Req(targetUid, count))
    }

    /**
     * Sends [count] profile likes to friend [peer].
     */
    public suspend fun sendProfileLike(peer: Peer.Friend, count: Int = 1) {
        val targetUid = resolvePeerUid(peer)
        client.callService(SendProfileLike, SendProfileLike.Req(targetUid, count))
    }

    /**
     * Sends a nudge (poke) in a private chat with [friendUin].
     */
    public suspend fun sendFriendNudge(friendUin: Long, isSelf: Boolean = false) {
        client.callService(SendFriendNudge, SendFriendNudge.Req(friendUin, isSelf))
    }

    /**
     * Fetches pending/recent friend requests.
     */
    public suspend fun fetchFriendRequests(
        isFiltered: Boolean = false,
        limit: Int = 20,
    ): List<FriendRequest> = coroutineScope {
        if (isFiltered) {
            client.callService(FetchFriendRequests.Filtered, limit).map { raw ->
                async { parseFilteredFriendRequest(raw) }
            }.awaitAll().filterNotNull()
        } else {
            client.callService(FetchFriendRequests.Normal, limit).map { raw ->
                async { parseFriendRequest(raw) }
            }.awaitAll().filterNotNull()
        }
    }

    /**
     * Accepts a friend request from [initiatorUid].
     */
    public suspend fun acceptFriendRequest(initiatorUid: String, isFiltered: Boolean = false) {
        if (isFiltered) {
            client.callService(SetFilteredFriendRequest, initiatorUid)
        } else {
            client.callService(SetNormalFriendRequest, SetNormalFriendRequest.Req(initiatorUid, accept = true))
        }
    }

    /**
     * Rejects a friend request from [initiatorUid].
     */
    public suspend fun rejectFriendRequest(initiatorUid: String, isFiltered: Boolean = false) {
        if (!isFiltered) {
            client.callService(SetNormalFriendRequest, SetNormalFriendRequest.Req(initiatorUid, accept = false))
        }
    }

    /**
     * Fetches currently pinned friend and group conversations.
     */
    public suspend fun fetchPins(): PinnedChats = coroutineScope {
        val resp = client.callService(FetchPins)
        val friendUins = resp.friendUids
            .filter { it.isNotEmpty() }
            .map { uid ->
                async {
                    try {
                        resolveUin(uid)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
            }
            .awaitAll()
            .filterNotNull()
        PinnedChats(
            friendUins = friendUins,
            groupUins = resp.groupUins,
        )
    }

    /**
     * Pins or unpins a friend or group conversation [peer].
     */
    public suspend fun setPinned(peer: Peer, isPinned: Boolean) {
        when (peer) {
            is Peer.Friend -> {
                val friendUid = resolvePeerUid(peer)
                client.callService(SetFriendPin, SetFriendPin.Req(friendUid, isPinned))
            }

            is Peer.Group -> {
                client.callService(SetGroupPin, SetGroupPin.Req(peer.uin, isPinned))
            }

            is Peer.Temp -> {
                throw IllegalArgumentException("Temporary conversation cannot be pinned")
            }
        }
    }

    /**
     * Updates the current account's nickname.
     */
    public suspend fun setNickname(nickname: String) {
        client.callService(
            SetUserProfile,
            SetUserProfile.Req(
                stringProps = mapOf(UserInfoKey.NICKNAME to nickname),
            ),
        )
    }

    /**
     * Updates the current account's bio (signature).
     */
    public suspend fun setBio(bio: String) {
        client.callService(
            SetUserProfile,
            SetUserProfile.Req(
                stringProps = mapOf(UserInfoKey.BIO to bio),
            ),
        )
    }

    /**
     * Uploads and updates the current account's avatar from [source].
     */
    public suspend fun setAvatar(source: MediaSource) {
        val metadata = MediaSourceMetadata.from(source)
        client.highway.uploadAvatar(source, metadata.md5)
    }

    /**
     * Uploads and updates the current account's avatar from raw [data].
     */
    public suspend fun setAvatar(data: ByteArray) {
        setAvatar(data.toMediaSource())
    }

    internal suspend fun resolvePeerUid(peer: Peer.Friend): String {
        val explicitUid = peer.uid?.takeIf { it.isNotEmpty() }
        if (explicitUid != null) {
            client.config.identityResolver.record(peer.uin, explicitUid)
            return explicitUid
        }
        return resolveUid(peer.uin)
    }

    internal suspend fun resolveUid(uin: Long): String {
        if (uin == client.session.uin && client.session.uid.isNotEmpty()) {
            return client.session.uid
        }
        client.config.identityResolver.resolveUid(uin, groupHint = null)
            ?.takeIf { it.isNotEmpty() }
            ?.let { return it }
        val friends = fetchFriends()
        return friends.firstOrNull { it.uin == uin }?.uid
            ?: client.config.identityResolver.resolveUid(uin, groupHint = null)?.takeIf { it.isNotEmpty() }
            ?: throw NoSuchElementException("Unable to resolve uid for uin $uin")
    }

    internal suspend fun resolveUin(uid: String): Long {
        if (uid.isNotEmpty() && uid == client.session.uid && client.session.uin != 0L) {
            return client.session.uin
        }
        client.config.identityResolver.resolveUin(uid)
            ?.takeIf { it > 0L }
            ?.let { return it }
        val userInfo = fetchUserInfo(uid)
        return userInfo.uin.takeIf { it > 0L }
            ?: throw NoSuchElementException("Unable to resolve uin for uid $uid")
    }

    private suspend fun parseFriendRequest(raw: FriendRequestItem): FriendRequest? {
        if (raw.sourceUid.isEmpty() || raw.targetUid.isEmpty()) return null
        return try {
            FriendRequest(
                time = raw.timestamp,
                initiatorUin = resolveUin(raw.sourceUid),
                initiatorUid = raw.sourceUid,
                targetUserUin = resolveUin(raw.targetUid),
                targetUserUid = raw.targetUid,
                state = when (raw.state) {
                    1 -> RequestState.PENDING
                    3 -> RequestState.ACCEPTED
                    7 -> RequestState.REJECTED
                    else -> RequestState.DEFAULT
                },
                comment = raw.comment.joinToString("\n"),
                via = raw.source,
                isFiltered = false,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun parseFilteredFriendRequest(raw: FilteredFriendRequestItem): FriendRequest? {
        if (raw.sourceUid.isEmpty()) return null
        return try {
            FriendRequest(
                time = raw.timestamp,
                initiatorUin = resolveUin(raw.sourceUid),
                initiatorUid = raw.sourceUid,
                targetUserUin = client.uin,
                targetUserUid = client.uid,
                state = RequestState.PENDING,
                comment = raw.comment,
                via = raw.source,
                isFiltered = true,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
