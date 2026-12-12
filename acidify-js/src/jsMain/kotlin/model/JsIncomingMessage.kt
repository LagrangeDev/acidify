package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.message.IncomingMessage

@JsExport
@JsName("MessageExtraInfo")
public class JsMessageExtraInfo internal constructor(
    public val nick: String,
    public val groupCard: String,
    public val role: String,
    public val specialTitle: String,
    public val level: Int,
)

@JsExport
@JsName("MessageReaction")
public class JsMessageReaction internal constructor(
    public val faceId: String,
    public val type: Int,
    public val count: Int,
    public val isAdded: Boolean,
)

@JsExport
@JsName("IncomingMessage")
public class JsIncomingMessage internal constructor(
    public val peer: JsPeer,
    public val scene: String,
    public val peerUin: Long,
    public val peerUid: String,
    public val sequence: Long,
    public val timestamp: Long,
    public val senderUin: Long,
    public val senderUid: String,
    public val clientSequence: Long,
    public val random: Int,
    public val messageUid: Long,
    public val segments: Array<JsIncomingSegment>,
    public val extraInfo: JsMessageExtraInfo?,
    public val reactions: Array<JsMessageReaction>,
    public val inlineKeyboard: JsInlineKeyboard?,
)

internal fun IncomingMessage.toJs(): JsIncomingMessage = JsIncomingMessage(
    peer = peer.toJs(),
    scene = scene.name.lowercase(),
    peerUin = peerUin,
    peerUid = peerUid,
    sequence = sequence,
    timestamp = timestamp,
    senderUin = senderUin,
    senderUid = senderUid,
    clientSequence = clientSequence,
    random = random,
    messageUid = messageUid,
    segments = segments.map { it.toJs() }.toTypedArray(),
    extraInfo = extraInfo?.let {
        JsMessageExtraInfo(
            nick = it.nick,
            groupCard = it.groupCard,
            role = it.role.toJs(),
            specialTitle = it.specialTitle,
            level = it.level,
        )
    },
    reactions = reactions.map {
        JsMessageReaction(
            faceId = it.faceId,
            type = it.type,
            count = it.count,
            isAdded = it.isAdded,
        )
    }.toTypedArray(),
    inlineKeyboard = inlineKeyboard?.toJs(),
)
