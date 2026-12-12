package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.Peer
import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("PeerInput")
public external interface JsPeerInput {
    public val scene: String
    public val uin: Long
    public val uid: String?
    public val groupUin: Long?
}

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
