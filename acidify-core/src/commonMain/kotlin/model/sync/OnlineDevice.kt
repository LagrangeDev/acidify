package org.ntqqrev.acidify.model.sync

import kotlinx.serialization.Serializable

/**
 * Active online device entry for the current account (from `PushParams`).
 */
@Serializable
public data class OnlineDevice(
    public val instanceId: Int,
    public val clientType: Int,
    public val newClientType: Int,
    public val platformId: Int,
    public val state: Int,
    public val lockStatus: Int,
    public val deviceName: String,
    public val subInfo: String,
)
