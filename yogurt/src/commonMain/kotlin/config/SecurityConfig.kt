package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class SecurityConfig(
    val skipOnLaunchListenAddressCheck: Boolean = false,
)
