package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class MilkyConfig(
    val http: HttpConfig = HttpConfig(),
    val webhook: WebhookConfig = WebhookConfig(),
    val reportSelfMessage: Boolean = true,
    val preloadContacts: Boolean = false,
    val ffmpegPath: String = "",
)
