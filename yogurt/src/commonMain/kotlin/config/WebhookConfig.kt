package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class WebhookConfig(
    val endpoints: List<WebhookEndpoint> = emptyList(),
)
