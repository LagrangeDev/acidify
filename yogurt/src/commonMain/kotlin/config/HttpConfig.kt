package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class HttpConfig(
    val host: String = "127.0.0.1",
    val port: Int = 3000,
    val prefix: String = "",
    val accessToken: String = "",
    val corsOrigins: List<String> = emptyList(),
)
