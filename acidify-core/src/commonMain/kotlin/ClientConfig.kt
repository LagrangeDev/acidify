package org.ntqqrev.acidify

import io.ktor.client.HttpClient
import org.ntqqrev.acidify.logging.LogHandler
import org.ntqqrev.acidify.logging.LogLevel
import org.ntqqrev.acidify.spi.FaceDetailProvider
import org.ntqqrev.acidify.spi.IdentityResolver
import org.ntqqrev.acidify.spi.InMemoryIdentityResolver

public class ClientConfig(
    public val identityResolver: IdentityResolver = InMemoryIdentityResolver(),
    public val faceDetailProvider: FaceDetailProvider = FaceDetailProvider.Noop,
    public val httpClient: HttpClient? = null,
    public val transport: TransportConfig = TransportConfig(),
    public val eventBuffer: EventBufferConfig = EventBufferConfig(),
    public val minLogLevel: LogLevel = LogLevel.INFO,
    public val logHandler: LogHandler = LogHandler.Noop,
)
