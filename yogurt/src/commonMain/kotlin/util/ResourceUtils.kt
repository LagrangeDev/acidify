package org.ntqqrev.yogurt.util

import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.utils.io.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSource
import kotlinx.io.buffered
import kotlinx.io.files.Path
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.Paths
import org.ntqqrev.yogurt.YogurtApp.config
import kotlin.io.encoding.Base64

private const val MAX_HTTP_DOWNLOAD_BYTES: Long = 100L * 1024 * 1024
private const val MAX_BASE64_MEDIA_BYTES: Long = 50L * 1024 * 1024
private const val MAX_BASE64_CHARS: Int = ((MAX_BASE64_MEDIA_BYTES + 2) / 3 * 4 + 4096).toInt()
private const val MAX_HTTP_REDIRECTS: Int = 5

private val httpClient = HttpClient {
    followRedirects = false
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        socketTimeoutMillis = 60_000
        requestTimeoutMillis = 300_000
    }
}

suspend fun resolveUri(uri: String): MediaSource = withContext(Dispatchers.IO) {
    when {
        uri.startsWith("file://") -> withFs {
            if (!config.security.allowLocalFileUri) {
                throw IOException("file:// 本地文件访问已被禁用 (security.allowLocalFileUri = false)")
            }
            val filePath = Path(normalizeFileUriPath(uri.removePrefix("file://").decodeURLPart()))
            val allowedRoots = buildList {
                add(Paths.media)
                config.security.allowedLocalFileDirs
                    .filter { it.isNotBlank() }
                    .forEach { add(Path(it)) }
            }
            if (allowedRoots.none { root -> isWithinDirectory(filePath, root) }) {
                throw IOException("file:// 仅允许访问白名单目录（$allowedRoots）内的文件: $filePath")
            }
            if (!filePath.exists) {
                throw IOException("File not found: $filePath")
            }
            LocalFileMediaSource(filePath)
        }

        uri.startsWith("http://") || uri.startsWith("https://") -> {
            downloadHttpMediaSafely(uri)
        }

        uri.startsWith("base64://") -> {
            val base64Data = uri.removePrefix("base64://")
            if (base64Data.length > MAX_BASE64_CHARS) {
                throw IOException("base64:// 媒体大小超过上限 (${MAX_BASE64_MEDIA_BYTES / 1024 / 1024} MiB)")
            }
            val cleaned = base64Data.filterNot { it.isWhitespace() }
            Base64.decode(cleaned).toMediaSource()
        }

        else -> throw IllegalArgumentException("Unsupported URI scheme: $uri")
    }
}

private suspend fun downloadHttpMediaSafely(initialUri: String): MediaSource {
    var currentUrl = try {
        Url(initialUri)
    } catch (e: Throwable) {
        throw IOException("非法媒体 URL: $initialUri", e)
    }

    val allowPrivate = config.security.allowPrivateNetworkMediaUrls
    for (hop in 0..MAX_HTTP_REDIRECTS) {
        validateMediaTargetUrl(currentUrl, allowPrivate)
        val response = httpClient.get(currentUrl)
        val status = response.status.value
        if (status in listOf(301, 302, 303, 307, 308)) {
            val location = response.headers[HttpHeaders.Location]
            response.cancel()
            if (location.isNullOrBlank()) {
                throw IOException("HTTP 重定向缺少 Location 头: $currentUrl")
            }
            if (hop == MAX_HTTP_REDIRECTS) {
                throw IOException("HTTP 重定向次数过多 (> $MAX_HTTP_REDIRECTS): $initialUri")
            }
            currentUrl = URLBuilder(currentUrl).takeFrom(location).build()
            continue
        }
        if (!response.status.isSuccess()) {
            response.cancel()
            throw IOException("Failed to download HTTP URL $currentUrl: ${response.status}")
        }
        val contentLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
        if (contentLength != null && contentLength > MAX_HTTP_DOWNLOAD_BYTES) {
            response.cancel()
            throw IOException("HTTP URL $currentUrl exceeds size limit ($contentLength > $MAX_HTTP_DOWNLOAD_BYTES bytes)")
        }
        return try {
            TempFileMediaSource(
                kind = "http-cache",
                initialRawSource = response.bodyAsChannel().asSource(),
                maxBytes = MAX_HTTP_DOWNLOAD_BYTES,
            )
        } catch (e: Throwable) {
            response.cancel()
            throw e
        }
    }
    throw IOException("HTTP 重定向异常: $initialUri")
}

private fun validateMediaTargetUrl(url: Url, allowPrivate: Boolean) {
    if (url.protocol != URLProtocol.HTTP && url.protocol != URLProtocol.HTTPS) {
        throw IOException("仅支持 http/https 媒体 URL: $url")
    }
    if (url.user != null || url.password != null) {
        throw IOException("媒体 URL 不允许携带认证信息: $url")
    }
    val rawHost = url.host.trim().removeSurrounding("[", "]").substringBefore('%').lowercase()
    if (rawHost.isEmpty()) {
        throw IOException("媒体 URL 缺少主机名: $url")
    }

    // 云厂商元数据地址无论如何一律禁止
    if (rawHost == "169.254.169.254" || rawHost == "metadata.google.internal" || rawHost == "fd00:ec2::254") {
        throw IOException("拒绝访问云元数据地址: $rawHost")
    }

    if (!allowPrivate) {
        if (isDisallowedHostOrIp(rawHost)) {
            throw IOException(
                "安全策略拒绝下载内网/本机媒体地址: $rawHost（如需允许可在 config.json 设置 security.allowPrivateNetworkMediaUrls = true）",
            )
        }
        // fail-closed：解析失败或无结果一律拒绝，避免空桩/故障时绕过内网检查
        val resolvedIps = resolveHostAddresses(rawHost)
        if (resolvedIps.isNullOrEmpty()) {
            throw IOException("无法解析域名 $rawHost，按安全策略拒绝请求（fail-closed）")
        }
        for (resolvedIp in resolvedIps) {
            val cleanIp = resolvedIp.trim().removeSurrounding("[", "]").substringBefore('%').lowercase()
            if (isDisallowedHostOrIp(cleanIp)) {
                throw IOException("域名 $rawHost 解析到受限内网/本机地址 $cleanIp，已拒绝请求")
            }
        }
    }
}

private fun isDisallowedHostOrIp(host: String): Boolean {
    if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".internal")) {
        return true
    }
    // 常见 DNS Rebinding 服务后缀
    if (
        host.endsWith(".nip.io") ||
        host.endsWith(".sslip.io") ||
        host.endsWith(".xip.io") ||
        host.endsWith(".lvh.me") ||
        host.endsWith(".localtest.me")
    ) {
        return true
    }
    parseIpv4ToUInt(host)?.let { return isRestrictedIpv4(it) }
    if (':' in host) {
        return isRestrictedIpv6(host)
    }
    // 无点号的单标签主机名（例如 Docker 内部服务名 redis / db）视为内网主机
    if ('.' !in host) return true
    return false
}

private fun parseIpv4ToUInt(host: String): UInt? {
    // inet_aton 语义：支持 1~4 段（127.1 / 127.0.1 / 127.0.0.1），
    // 每段可为十进制 / 0x 十六进制 / 前导 0 八进制；
    // 前 n-1 段各占 1 字节，末段填满剩余字节。
    val parts = host.split('.')
    if (parts.size !in 1..4 || parts.any { it.isEmpty() }) return null
    val nums = parts.map { p ->
        when {
            p.startsWith("0x") || p.startsWith("0X") -> p.drop(2).toULongOrNull(16)
            p.length > 1 && p.startsWith("0") -> p.drop(1).toULongOrNull(8)
            else -> p.toULongOrNull(10)
        } ?: return null
    }
    for (i in 0 until nums.size - 1) {
        if (nums[i] > 255uL) return null
    }
    val lastBits = 8 * (5 - nums.size)
    if (nums.last() >= (1uL shl lastBits)) return null
    var acc = 0uL
    for (i in 0 until nums.size - 1) {
        acc = (acc shl 8) or nums[i]
    }
    acc = (acc shl lastBits) or nums.last()
    return acc.toUInt()
}

private fun isRestrictedIpv4(ip: UInt): Boolean {
    val b0 = (ip shr 24) and 0xFFu
    val b1 = (ip shr 16) and 0xFFu
    return when {
        b0 == 0u -> true // 0.0.0.0/8
        b0 == 10u -> true // 10.0.0.0/8
        b0 == 127u -> true // 127.0.0.0/8
        b0 == 169u && b1 == 254u -> true // 169.254.0.0/16
        b0 == 172u && b1 in 16u..31u -> true // 172.16.0.0/12
        b0 == 192u && b1 == 168u -> true // 192.168.0.0/16
        b0 == 100u && b1 in 64u..127u -> true // 100.64.0.0/10 (CGNAT)
        b0 >= 224u -> true // Multicast / Reserved / Broadcast
        else -> false
    }
}

private fun isRestrictedIpv6(host: String): Boolean {
    // 完整展开为 8 组后判断，覆盖 ::1 的各种写法（0::1、0:0::1 等）
    // 与全展开 IPv4 映射/兼容地址；无法解析按受限处理（fail-closed）
    val groups = expandIpv6Groups(host.lowercase()) ?: return true
    if (groups.all { it == 0u }) return true // ::
    if (groups.take(7).all { it == 0u } && groups[7] == 1u) return true // ::1
    val embedded: UInt? = when {
        // ::ffff:a.b.c.d（IPv4-mapped）
        groups.take(5).all { it == 0u } && groups[5] == 0xFFFFu -> (groups[6] shl 16) or groups[7]
        // ::a.b.c.d（IPv4-compatible，:: 与 ::1 已在上面排除）
        groups.take(6).all { it == 0u } -> (groups[6] shl 16) or groups[7]
        else -> null
    }
    if (embedded != null) return isRestrictedIpv4(embedded)
    val firstGroup = groups[0]
    // fc00::/7 (ULA), fe80::/10 (Link-Local), ff00::/8 (Multicast)
    if ((firstGroup and 0xFE00u) == 0xFC00u) return true
    if ((firstGroup and 0xFFC0u) == 0xFE80u) return true
    if ((firstGroup and 0xFF00u) == 0xFF00u) return true
    return false
}

/** 将任意合法 IPv6 文本展开为 8 个 16 位组；非法返回 null。支持 :: 压缩与内嵌 IPv4 尾部。 */
private fun expandIpv6Groups(ip: String): List<UInt>? {
    if (ip.isEmpty()) return null
    val doubleColon = ip.indexOf("::")
    if (doubleColon >= 0 && ip.indexOf("::", doubleColon + 1) >= 0) return null

    fun parseSide(side: String): List<UInt>? {
        if (side.isEmpty()) return emptyList()
        val parts = side.split(':')
        val out = mutableListOf<UInt>()
        for ((i, p) in parts.withIndex()) {
            if (p.isEmpty()) return null
            if ('.' in p) {
                if (i != parts.size - 1) return null
                val v4 = parseIpv4ToUInt(p) ?: return null
                out += listOf(v4 shr 16, v4 and 0xFFFFu)
            } else {
                val v = p.toUIntOrNull(16) ?: return null
                if (v > 0xFFFFu) return null
                out += v
            }
        }
        return out
    }

    if (doubleColon >= 0) {
        val left = parseSide(ip.substring(0, doubleColon)) ?: return null
        val right = parseSide(ip.substring(doubleColon + 2)) ?: return null
        if (left.size + right.size > 7) return null
        return left + List(8 - left.size - right.size) { 0u } + right
    }
    return parseSide(ip)?.takeIf { it.size == 8 }
}

private fun isWithinDirectory(filePath: Path, allowedDir: Path): Boolean = withFs {
    val rootPath = allowedDir.absolute
    val fileAbs = filePath.absolute
    val rootRaw = (realPathOrNull(rootPath) ?: rootPath).toString()
    val fileRaw = (realPathOrNull(fileAbs) ?: fileAbs).toString()
    val rootSegments = canonicalPathSegments(rootRaw)
    val fileSegments = canonicalPathSegments(fileRaw)
    if (fileSegments.size <= rootSegments.size) return@withFs false
    val ignoreCase = rootRaw.length >= 2 && rootRaw[0].isLetter() && rootRaw[1] == ':'
    for (i in rootSegments.indices) {
        if (!fileSegments[i].equals(rootSegments[i], ignoreCase = ignoreCase)) return@withFs false
    }
    true
}

private fun canonicalPathSegments(path: String): List<String> {
    val result = mutableListOf<String>()
    for (segment in path.split('/', '\\')) {
        when (segment) {
            "", "." -> {}
            ".." -> if (result.isNotEmpty()) result.removeAt(result.size - 1)
            else -> result.add(segment)
        }
    }
    return result
}

expect fun createTempFile(kind: String, ext: String = "tmp"): Path

expect fun realPathOrNull(path: Path): Path?

abstract class LazyMediaSource : MediaSource() {
    private val lazyData: ByteArray by lazy {
        super.readByteArray()
    }

    override fun readByteArray(): ByteArray = lazyData
}

class LocalFileMediaSource(val path: Path) : LazyMediaSource() {
    override val size: Long = withFs {
        path.metadataOrNull?.size ?: throw IOException("File not found: $path")
    }

    override fun openRawSource(): RawSource = withFs {
        source(path)
    }

    override fun dispose() {
        // No-op
    }

    override fun toString(): String = "LocalFileMediaSource(path=$path)"
}

class TempFileMediaSource(
    kind: String,
    ext: String = "tmp",
    initialRawSource: RawSource? = null,
    private val maxBytes: Long? = null,
) : LazyMediaSource() {
    val path: Path = createTempFile(kind, ext)
    private var _size: Long = 0

    init {
        withFs {
            try {
                sink(path).buffered().use { sink ->
                    initialRawSource?.use { source ->
                        val buffer = Buffer()
                        var total = 0L
                        while (true) {
                            val read = source.readAtMostTo(buffer, 8192L)
                            if (read == -1L) break
                            total += read
                            if (maxBytes != null && total > maxBytes) {
                                throw IOException("Media stream exceeds size limit of $maxBytes bytes")
                            }
                            sink.transferFrom(buffer)
                        }
                        _size = total
                    }
                }
            } catch (e: Throwable) {
                runCatching { initialRawSource?.close() }
                delete(path, mustExist = false)
                throw e
            }
        }
    }

    override val size: Long
        get() = withFs { path.metadataOrNull?.size ?: _size }

    override fun openRawSource(): RawSource = withFs {
        source(path)
    }

    override fun dispose() = withFs {
        delete(path, mustExist = false)
    }

    override fun toString(): String = "TempFileMediaSource(path=$path)"
}
