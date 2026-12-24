package org.ntqqrev.acidify.milky.api.handler

import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toMilkyEntity
import org.ntqqrev.milky.*

internal val SendFriendNudge = ApiEndpoint.SendFriendNudge.define {
    bot.client.contacts.sendFriendNudge(it.userId, it.isSelf)
    SendFriendNudgeOutput()
}

internal val SendProfileLike = ApiEndpoint.SendProfileLike.define {
    bot.client.contacts.sendProfileLike(it.userId, it.count)
    SendProfileLikeOutput()
}

internal val DeleteFriend = ApiEndpoint.DeleteFriend.define {
    bot.getFriend(it.userId)?.delete() ?: bot.client.contacts.deleteFriend(it.userId)
    DeleteFriendOutput()
}

internal val SetFriendDoNotDisturb = ApiEndpoint.SetFriendDoNotDisturb.define {
    bot.getFriend(it.userId)?.setDoNotDisturb(it.isDoNotDisturb)
        ?: bot.client.contacts.setFriendDoNotDisturb(it.userId, it.isDoNotDisturb)
    SetFriendDoNotDisturbOutput()
}

internal val GetFriendRequests = ApiEndpoint.GetFriendRequests.define {
    val requests = bot.client.contacts.fetchFriendRequests(it.isFiltered, it.limit)
    GetFriendRequestsOutput(
        requests = requests.map { req -> req.toMilkyEntity() },
    )
}

internal val AcceptFriendRequest = ApiEndpoint.AcceptFriendRequest.define {
    bot.client.contacts.acceptFriendRequest(
        initiatorUid = it.initiatorUid,
        isFiltered = it.isFiltered,
    )
    AcceptFriendRequestOutput()
}

internal val RejectFriendRequest = ApiEndpoint.RejectFriendRequest.define {
    bot.client.contacts.rejectFriendRequest(
        initiatorUid = it.initiatorUid,
        isFiltered = it.isFiltered,
    )
    RejectFriendRequestOutput()
}
