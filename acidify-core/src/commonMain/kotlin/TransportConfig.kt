package org.ntqqrev.acidify

/**
 * Transport endpoint configuration for the MSF TCP socket.
 */
public data class TransportConfig(
    public val host: String = "msfwifi.3g.qq.com",
    public val port: Int = 8080,
)
