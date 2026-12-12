package org.ntqqrev.acidify.milky.api.handler

import org.ntqqrev.acidify.milky.api.MilkyApiHandler
import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toMilkyEntity
import org.ntqqrev.milky.*

internal val SendFriendNudge: MilkyApiHandler<SendFriendNudgeInput, SendFriendNudgeOutput> =
    ApiEndpoint.SendFriendNudge.define {
        bot.client.contacts.sendFriendNudge(it.userId, it.isSelf)
        SendFriendNudgeOutput()
    }

internal val SendProfileLike: MilkyApiHandler<SendProfileLikeInput, SendProfileLikeOutput> =
    ApiEndpoint.SendProfileLike.define {
        bot.client.contacts.sendProfileLike(it.userId, it.count)
        SendProfileLikeOutput()
    }

internal val DeleteFriend: MilkyApiHandler<DeleteFriendInput, DeleteFriendOutput> =
    ApiEndpoint.DeleteFriend.define {
        bot.getFriend(it.userId)?.delete() ?: bot.client.contacts.deleteFriend(it.userId)
        DeleteFriendOutput()
    }

internal val GetFriendRequests: MilkyApiHandler<GetFriendRequestsInput, GetFriendRequestsOutput> =
    ApiEndpoint.GetFriendRequests.define {
        val requests = bot.client.contacts.fetchFriendRequests(it.isFiltered, it.limit)
        GetFriendRequestsOutput(
            requests = requests.map { req -> req.toMilkyEntity() },
        )
    }

internal val AcceptFriendRequest: MilkyApiHandler<AcceptFriendRequestInput, AcceptFriendRequestOutput> =
    ApiEndpoint.AcceptFriendRequest.define {
        bot.client.contacts.acceptFriendRequest(
            initiatorUid = it.initiatorUid,
            isFiltered = it.isFiltered,
        )
        AcceptFriendRequestOutput()
    }

internal val RejectFriendRequest: MilkyApiHandler<RejectFriendRequestInput, RejectFriendRequestOutput> =
    ApiEndpoint.RejectFriendRequest.define {
        bot.client.contacts.rejectFriendRequest(
            initiatorUid = it.initiatorUid,
            isFiltered = it.isFiltered,
        )
        RejectFriendRequestOutput()
    }
