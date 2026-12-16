package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class HttpConfig(
    val host: String = "127.0.0.1",
    val port: Int = 3000,
    val prefix: String = "",
    val accessToken: String = "",
    // 是否允许 /event (WebSocket/SSE) 通过 ?access_token= 查询参数鉴权（兼容浏览器原生客户端）
    val allowEventQueryToken: Boolean = true,
    // 为空时不启用 CORS（浏览器无法跨域读取响应），且仅允许同源请求；
    // 显式配置 "*" 才允许任意来源跨域访问
    val corsOrigins: List<String> = emptyList(),
)

