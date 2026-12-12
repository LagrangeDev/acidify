package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.FriendInfo
import org.ntqqrev.acidify.model.Peer

public class ContactApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun fetchFriends(): List<FriendInfo> =
        TODO("FetchFriends")

    public suspend fun setFriendRemark(peer: Peer.Friend, remark: String): Unit =
        TODO("SetFriendRemark")

    public suspend fun setFriendCategory(peer: Peer.Friend, categoryId: Int): Unit =
        TODO("SetFriendCategory")

    public suspend fun setPinned(peer: Peer, isPinned: Boolean): Unit =
        TODO("SetFriendPin / SetGroupPin")
}
