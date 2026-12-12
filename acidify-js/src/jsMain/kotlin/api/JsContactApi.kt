package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsFriendInfo
import org.ntqqrev.acidify.js.model.JsFriendRequest
import org.ntqqrev.acidify.js.model.JsPeerInput
import org.ntqqrev.acidify.js.model.JsPinnedChats
import org.ntqqrev.acidify.js.model.JsUserInfo
import org.ntqqrev.acidify.js.model.toFriendPeer
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.model.toKotlin
import org.ntqqrev.acidify.js.spi.JsMediaSource
import org.ntqqrev.acidify.js.spi.asKotlin
import kotlin.js.Promise

@JsExport
@JsName("ContactApi")
public class JsContactApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun fetchFriends(): Promise<Array<JsFriendInfo>> = scope.promise {
        client.contacts.fetchFriends().map { it.toJs() }.toTypedArray()
    }

    public fun fetchUserInfoByUin(uin: Long): Promise<JsUserInfo> = scope.promise {
        client.contacts.fetchUserInfo(uin).toJs()
    }

    public fun fetchUserInfoByUid(uid: String): Promise<JsUserInfo> = scope.promise {
        client.contacts.fetchUserInfo(uid).toJs()
    }

    public fun fetchAvatarUrlByUin(uin: Long): Promise<String> = scope.promise {
        client.contacts.fetchAvatarUrl(uin)
    }

    public fun fetchAvatarUrlByUid(uid: String): Promise<String> = scope.promise {
        client.contacts.fetchAvatarUrl(uid)
    }

    public fun setFriendRemark(peer: JsPeerInput, remark: String): Promise<Unit> = scope.promise {
        client.contacts.setFriendRemark(peer.toFriendPeer(), remark)
    }

    public fun setFriendCategory(peer: JsPeerInput, categoryId: Int): Promise<Unit> = scope.promise {
        client.contacts.setFriendCategory(peer.toFriendPeer(), categoryId)
    }

    public fun deleteFriend(peer: JsPeerInput, block: Boolean = false): Promise<Unit> = scope.promise {
        client.contacts.deleteFriend(peer.toFriendPeer(), block)
    }

    public fun sendProfileLike(targetUin: Long, count: Int = 1): Promise<Unit> = scope.promise {
        client.contacts.sendProfileLike(targetUin, count)
    }

    public fun sendProfileLikeToPeer(peer: JsPeerInput, count: Int = 1): Promise<Unit> = scope.promise {
        client.contacts.sendProfileLike(peer.toFriendPeer(), count)
    }

    public fun sendFriendNudge(friendUin: Long, isSelf: Boolean = false): Promise<Unit> = scope.promise {
        client.contacts.sendFriendNudge(friendUin, isSelf)
    }

    public fun fetchFriendRequests(
        isFiltered: Boolean = false,
        limit: Int = 20,
    ): Promise<Array<JsFriendRequest>> = scope.promise {
        client.contacts.fetchFriendRequests(isFiltered, limit).map { it.toJs() }.toTypedArray()
    }

    public fun acceptFriendRequest(initiatorUid: String, isFiltered: Boolean = false): Promise<Unit> = scope.promise {
        client.contacts.acceptFriendRequest(initiatorUid, isFiltered)
    }

    public fun rejectFriendRequest(initiatorUid: String, isFiltered: Boolean = false): Promise<Unit> = scope.promise {
        client.contacts.rejectFriendRequest(initiatorUid, isFiltered)
    }

    public fun fetchPins(): Promise<JsPinnedChats> = scope.promise {
        client.contacts.fetchPins().toJs()
    }

    public fun setPinned(peer: JsPeerInput, isPinned: Boolean): Promise<Unit> = scope.promise {
        client.contacts.setPinned(peer.toKotlin(), isPinned)
    }

    public fun setNickname(nickname: String): Promise<Unit> = scope.promise {
        client.contacts.setNickname(nickname)
    }

    public fun setBio(bio: String): Promise<Unit> = scope.promise {
        client.contacts.setBio(bio)
    }

    public fun setAvatar(source: JsMediaSource): Promise<Unit> = scope.promise {
        client.contacts.setAvatar(source.asKotlin())
    }
}
