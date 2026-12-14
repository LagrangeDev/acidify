package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable

/**
 * Structured kick-offline metadata decoded from `StatusService.KickNT`.
 *
 * @property uin The kicked account UIN.
 * @property sameDevice Whether the kicking client is on the same device.
 * @property title Server-supplied dialog title.
 * @property tip Server-supplied dialog description.
 * @property appId AppID of the kicking client.
 * @property instanceId Instance ID of the kicking client.
 * @property kickedType Kick category enum.
 * @property securityKickedType Security kick sub-type (`0` for non-security kicks).
 */
@Serializable
public data class KickInfo(
    public val uin: Long,
    public val sameDevice: Boolean,
    public val title: String,
    public val tip: String,
    public val appId: Int,
    public val instanceId: Int,
    public val kickedType: KickedType,
    public val securityKickedType: Int,
)
