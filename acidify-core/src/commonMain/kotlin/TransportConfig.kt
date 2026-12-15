package org.ntqqrev.acidify

/**
 * Transport endpoint configuration for the MSF TCP socket.
 */
public data class TransportConfig(
    public val host: String = "msfwifi.3g.qq.com",
    public val port: Int = 8080,
    public val connectTimeoutMillis: Long = 10_000L,
) {
    init {
        require(connectTimeoutMillis > 0L) { "connectTimeoutMillis must be > 0" }
    }
}
