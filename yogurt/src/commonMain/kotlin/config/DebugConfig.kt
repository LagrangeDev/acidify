package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class DebugConfig(
    val enableFaceDetailsApi: Boolean = false,
    val revealSecrets: Boolean = false,
)

