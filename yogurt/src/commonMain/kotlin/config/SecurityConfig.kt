package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class SecurityConfig(
    val skipOnLaunchListenAddressCheck: Boolean = false,
    val allowLocalFileUri: Boolean = true,
    val allowedLocalFileDirs: List<String> = emptyList(),
    val allowPrivateNetworkMediaUrls: Boolean = false,
)

