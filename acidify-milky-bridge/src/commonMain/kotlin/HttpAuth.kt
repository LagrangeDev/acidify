package org.ntqqrev.acidify.milky

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

context(ctx: MilkyContext)
public fun Route.configureHttpAuth(allowQueryToken: Boolean = false) {
    val _ = install(createRouteScopedPlugin("MilkyHttpAuth") {
        onCall { call ->
            val bot = ctx.botOrNull
            if (bot == null) {
                call.respond(HttpStatusCode.ServiceUnavailable)
                return@onCall
            }
            val logger = bot.client.createLogger("HttpAuthPlugin")
            if (ctx.httpAccessToken.isNotEmpty()) {
                val provided = call.request.headers[HttpHeaders.Authorization].orEmpty()
                val headerOk = constantTimeEquals(provided, "Bearer ${ctx.httpAccessToken}")
                val queryOk = allowQueryToken && constantTimeEquals(
                    call.request.queryParameters["access_token"].orEmpty(),
                    ctx.httpAccessToken,
                )
                if (!headerOk && !queryOk) {
                    logger.i { "${call.request.local.remoteAddress} 未携带正确的 access token，拒绝访问" }
                    call.respond(HttpStatusCode.Unauthorized)
                }
            } else if (!isLocalHostRequest(call) || !isSameOriginRequest(call)) {
                logger.i {
                    "${call.request.local.remoteAddress} 非本机回环或跨域请求被拒绝（未配置 accessToken 时仅允许 127.0.0.1/::1 同源访问；跨机或 Docker 映射请配置 accessToken）"
                }
                call.respond(HttpStatusCode.Forbidden)
            }
        }
    })
}

internal fun constantTimeEquals(a: String, b: String): Boolean {
    val ab = a.encodeToByteArray()
    val bb = b.encodeToByteArray()
    var diff = ab.size xor bb.size
    for (i in 0 until maxOf(ab.size, bb.size)) {
        val x = if (i < ab.size) ab[i].toInt() else 0
        val y = if (i < bb.size) bb[i].toInt() else 0
        diff = diff or (x xor y)
    }
    return diff == 0
}

private fun isSameOriginRequest(call: ApplicationCall): Boolean {
    val origin = call.request.headers[HttpHeaders.Origin] ?: return true
    if (origin == "null") return false
    val originUrl = try {
        Url(origin)
    } catch (_: Throwable) {
        return false
    }
    if (originUrl.protocol != URLProtocol.HTTP && originUrl.protocol != URLProtocol.HTTPS) return false
    val hostHeader = call.request.headers[HttpHeaders.Host] ?: return false
    val requestDefaultPort = if (call.request.local.scheme == "https") 443 else 80
    val requestAuthority = normalizeAuthority(hostHeader, requestDefaultPort) ?: return false
    val originAuthority = normalizeAuthority(
        if (originUrl.port == originUrl.protocol.defaultPort) originUrl.host
        else "${originUrl.host}:${originUrl.port}",
        originUrl.protocol.defaultPort,
    ) ?: return false
    return requestAuthority == originAuthority
}

private fun isLocalHostRequest(call: ApplicationCall): Boolean {
    // 必须同时满足：1. 真实 TCP 对端 IP 属于本机回环；2. Host 头属于本机回环（防浏览器 DNS rebinding）
    if (!isLoopbackSocketAddress(call.request.local.remoteAddress)) return false
    val hostHeader = call.request.headers[HttpHeaders.Host] ?: return false
    val host = extractHostname(hostHeader)?.lowercase() ?: return false
    if (host == "localhost" || host.endsWith(".localhost")) return true
    return isLoopbackIpLiteral(host)
}

private fun isLoopbackSocketAddress(rawAddress: String): Boolean {
    val trimmed = rawAddress.trim().removePrefix("/")
    if (trimmed.isEmpty()) return false
    val ipPart = when {
        trimmed.startsWith("[") -> {
            val end = trimmed.indexOf(']')
            if (end < 0) return false
            trimmed.substring(1, end)
        }

        trimmed.count { it == ':' } == 1 -> trimmed.substringBefore(':')
        else -> trimmed
    }.substringBefore('%').lowercase()

    return isLoopbackIpLiteral(ipPart)
}

private fun isLoopbackIpLiteral(ip: String): Boolean {
    if (isIpv4Loopback(ip)) return true
    // 完整展开 IPv6 后再判断，覆盖 ::1 的各种合法写法（0::1、::0:1 等）
    // 与展开式 IPv4 映射地址（0:0:0:0:0:ffff:7f00:1，双栈监听时的常见形态）
    val groups = expandIpv6Groups(ip) ?: return false
    if (groups.take(7).all { it == 0u } && groups[7] == 1u) return true
    if (groups.take(5).all { it == 0u } && groups[5] == 0xFFFFu) {
        return (groups[6] shr 8) == 127u
    }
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
                val v4 = parts4ToWords(p) ?: return null
                out += v4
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

private fun parts4ToWords(ip: String): List<UInt>? {
    val parts = ip.split('.')
    if (parts.size != 4) return null
    val bytes = parts.map { it.toIntOrNull()?.takeIf { v -> v in 0..255 } ?: return null }
    return listOf(
        ((bytes[0] shl 8) or bytes[1]).toUInt(),
        ((bytes[2] shl 8) or bytes[3]).toUInt(),
    )
}

private fun isIpv4Loopback(ip: String): Boolean {
    val parts = ip.split(".")
    return parts.size == 4 && parts[0] == "127" &&
        parts.all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }
}

private fun extractHostname(authority: String): String? {
    if (authority.startsWith("[")) {
        val end = authority.indexOf(']')
        if (end < 0) return null
        val rest = authority.substring(end + 1)
        if (rest.isNotEmpty() &&
            (!rest.startsWith(":") || rest.substring(1).toIntOrNull() == null)
        ) return null
        return authority.substring(1, end).takeIf { it.isNotEmpty() }
    }
    val idx = authority.lastIndexOf(':')
    if (idx >= 0) {
        if (authority.substring(idx + 1).toIntOrNull() == null) return null
        return authority.substring(0, idx).takeIf { it.isNotEmpty() }
    }
    return authority.takeIf { it.isNotEmpty() }
}

private fun normalizeAuthority(authority: String, defaultPort: Int): String? {
    val host: String
    val port: Int
    if (authority.startsWith("[")) {
        val end = authority.indexOf(']')
        if (end < 0) return null
        host = authority.substring(0, end + 1)
        val rest = authority.substring(end + 1)
        port = when {
            rest.isEmpty() -> defaultPort
            rest.startsWith(":") -> rest.substring(1).toIntOrNull() ?: return null
            else -> return null
        }
    } else {
        val idx = authority.lastIndexOf(':')
        if (idx >= 0) {
            host = authority.substring(0, idx)
            port = authority.substring(idx + 1).toIntOrNull() ?: return null
        } else {
            host = authority
            port = defaultPort
        }
    }
    if (host.isEmpty()) return null
    return if (port == defaultPort) host.lowercase() else "${host.lowercase()}:$port"
}
