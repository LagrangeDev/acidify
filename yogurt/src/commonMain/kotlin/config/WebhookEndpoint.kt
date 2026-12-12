package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class WebhookEndpoint(
    val url: String = "",
    val accessToken: String = "",
)
