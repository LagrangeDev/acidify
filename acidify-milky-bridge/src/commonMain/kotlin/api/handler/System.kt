package org.ntqqrev.acidify.milky.api.handler

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.ntqqrev.acidify.milky.api.MilkyApiException
import org.ntqqrev.acidify.milky.api.MilkyApiHandler
import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toMilkyEntity
import org.ntqqrev.acidify.milky.transform.toMilkyOutput
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.milky.*

internal val GetLoginInfo: MilkyApiHandler<GetLoginInfoInput, GetLoginInfoOutput> =
    ApiEndpoint.GetLoginInfo.define {
        GetLoginInfoOutput(
            uin = bot.uin,
            nickname = bot.client.contacts.fetchUserInfo(bot.uid).nickname,
        )
    }

internal val GetImplInfo: MilkyApiHandler<GetImplInfoInput, GetImplInfoOutput> =
    ApiEndpoint.GetImplInfo.define {
        GetImplInfoOutput(
            implName = implName,
            implVersion = implVersion,
            qqProtocolVersion = when (val appInfo = bot.client.appInfo) {
                is PcAppInfo -> appInfo.currentVersion
                is AndroidAppInfo -> appInfo.ptVersion
            },
            qqProtocolType = when (protocolOs) {
                "Windows" -> "windows"
                "Linux" -> "linux"
                "Mac" -> "macos"
                "AndroidPhone" -> "android_phone"
                "AndroidPad" -> "android_pad"
                "Harmony" -> "harmony"
                else -> throw MilkyApiException(-400, "Unknown protocol OS: $protocolOs")
            },
            milkyVersion = milkyVersion,
        )
    }

internal val GetUserProfile: MilkyApiHandler<GetUserProfileInput, GetUserProfileOutput> =
    ApiEndpoint.GetUserProfile.define {
        bot.client.contacts.fetchUserInfo(it.userId).toMilkyOutput()
    }

internal val GetFriendList: MilkyApiHandler<GetFriendListInput, GetFriendListOutput> =
    ApiEndpoint.GetFriendList.define {
        val friends = bot.getFriends(forceUpdate = it.noCache)
        GetFriendListOutput(
            friends = friends.map { friend -> friend.toMilkyEntity() },
        )
    }

internal val GetFriendInfo: MilkyApiHandler<GetFriendInfoInput, GetFriendInfoOutput> =
    ApiEndpoint.GetFriendInfo.define {
        val friend = bot.getFriend(it.userId, forceUpdate = it.noCache)
            ?: throw MilkyApiException(-404, "Friend not found")
        GetFriendInfoOutput(
            friend = friend.toMilkyEntity(),
        )
    }

internal val GetGroupList: MilkyApiHandler<GetGroupListInput, GetGroupListOutput> =
    ApiEndpoint.GetGroupList.define {
        val groups = bot.getGroups(forceUpdate = it.noCache)
        GetGroupListOutput(
            groups = groups.map { group -> group.toMilkyEntity() },
        )
    }

internal val GetGroupInfo: MilkyApiHandler<GetGroupInfoInput, GetGroupInfoOutput> =
    ApiEndpoint.GetGroupInfo.define {
        val group = bot.getGroup(it.groupId, forceUpdate = it.noCache)
            ?: throw MilkyApiException(-404, "Group not found")
        GetGroupInfoOutput(
            group = group.toMilkyEntity(),
        )
    }

internal val GetGroupMemberList: MilkyApiHandler<GetGroupMemberListInput, GetGroupMemberListOutput> =
    ApiEndpoint.GetGroupMemberList.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        val members = group.getMembers(forceUpdate = it.noCache)
        GetGroupMemberListOutput(
            members = members.map { member -> member.toMilkyEntity() },
        )
    }

internal val GetGroupMemberInfo: MilkyApiHandler<GetGroupMemberInfoInput, GetGroupMemberInfoOutput> =
    ApiEndpoint.GetGroupMemberInfo.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        val member = group.getMember(it.userId, forceUpdate = it.noCache)
            ?: throw MilkyApiException(-404, "Group member not found")
        GetGroupMemberInfoOutput(
            member = member.toMilkyEntity(),
        )
    }

internal val GetPeerPins: MilkyApiHandler<GetPeerPinsInput, GetPeerPinsOutput> =
    ApiEndpoint.GetPeerPins.define {
        val pins = bot.client.contacts.fetchPins()
        GetPeerPinsOutput(
            friends = coroutineScope {
                pins.friendUins.map { friendUin ->
                    async { bot.getFriend(friendUin)?.toMilkyEntity() }
                }.awaitAll().filterNotNull()
            },
            groups = coroutineScope {
                pins.groupUins.map { groupUin ->
                    async { bot.getGroup(groupUin)?.toMilkyEntity() }
                }.awaitAll().filterNotNull()
            },
        )
    }

internal val SetPeerPin: MilkyApiHandler<SetPeerPinInput, SetPeerPinOutput> =
    ApiEndpoint.SetPeerPin.define {
        val peer = when (it.messageScene) {
            "friend" -> Peer.Friend(it.peerId)
            "group" -> Peer.Group(it.peerId)
            else -> throw MilkyApiException(-400, "Unknown message scene: ${it.messageScene}")
        }
        bot.client.contacts.setPinned(peer, it.isPinned)
        SetPeerPinOutput()
    }

internal val SetAvatar: MilkyApiHandler<SetAvatarInput, SetAvatarOutput> =
    ApiEndpoint.SetAvatar.define {
        bot.client.contacts.setAvatar(resolveUri(it.uri))
        SetAvatarOutput()
    }

internal val SetNickname: MilkyApiHandler<SetNicknameInput, SetNicknameOutput> =
    ApiEndpoint.SetNickname.define {
        bot.client.contacts.setNickname(it.newNickname)
        SetNicknameOutput()
    }

internal val SetBio: MilkyApiHandler<SetBioInput, SetBioOutput> =
    ApiEndpoint.SetBio.define {
        bot.client.contacts.setBio(it.newBio)
        SetBioOutput()
    }

internal val GetCustomFaceUrlList: MilkyApiHandler<GetCustomFaceUrlListInput, GetCustomFaceUrlListOutput> =
    ApiEndpoint.GetCustomFaceUrlList.define {
        GetCustomFaceUrlListOutput(
            urls = bot.client.faces.fetchCustomFaces().map { it.url },
        )
    }

internal val GetCookies: MilkyApiHandler<GetCookiesInput, GetCookiesOutput> =
    ApiEndpoint.GetCookies.define {
        GetCookiesOutput(
            cookies = bot.client.web.getCookies(it.domain).entries
                .joinToString("; ") { entry -> "${entry.key}=${entry.value}" },
        )
    }

internal val GetCsrfToken: MilkyApiHandler<GetCsrfTokenInput, GetCsrfTokenOutput> =
    ApiEndpoint.GetCsrfToken.define {
        GetCsrfTokenOutput(
            csrfToken = bot.client.web.getCsrfToken().toString(),
        )
    }
