package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.Peer

@JsExport
@JsName("PeerInput")
public external interface JsPeerInput {
    public val scene: String
    public val uin: Long
    public val uid: String?
    public val groupUin: Long?
}

@JsExport
@JsName("Peer")
public class JsPeer internal constructor(
    public val scene: String,
    public val uin: Long,
    public val uid: String? = null,
    public val groupUin: Long? = null,
)

internal fun JsPeerInput.toKotlin(): Peer = when (scene) {
    "friend" -> Peer.Friend(uin = uin, uid = uid)
    "group" -> Peer.Group(uin = uin)
    "temp" -> Peer.Temp(
        groupUin = requireNotNull(groupUin) { "groupUin is required for temp peer" },
        uin = uin,
        uid = uid,
    )

    else -> throw IllegalArgumentException("Unsupported peer scene: $scene")
}

internal fun JsPeerInput.toFriendPeer(): Peer.Friend {
    require(scene == "friend") { "Expected friend peer, got: $scene" }
    return Peer.Friend(uin = uin, uid = uid)
}

internal fun Peer.toJs(): JsPeer = when (this) {
    is Peer.Friend -> JsPeer(scene = "friend", uin = uin, uid = uid)
    is Peer.Group -> JsPeer(scene = "group", uin = uin)
    is Peer.Temp -> JsPeer(scene = "temp", uin = uin, uid = uid, groupUin = groupUin)
}
