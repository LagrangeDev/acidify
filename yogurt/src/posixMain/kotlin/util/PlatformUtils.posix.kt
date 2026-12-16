@file:OptIn(ExperimentalForeignApi::class)

package org.ntqqrev.yogurt.util

import kotlinx.cinterop.*
import kotlinx.io.files.Path
import org.ntqqrev.ktfs.withFs
import platform.posix.*

internal actual fun normalizeFileUriPath(path: String): String = path

actual fun getEnvValue(name: String): String? = getenv(name)?.toKString()

actual fun restrictFilePermissions(path: Path) {
    val _ = chmod(path.toString(), (S_IRUSR or S_IWUSR).convert<mode_t>())
}

actual fun resolveHostAddresses(host: String): List<String>? = memScoped {
    val hints = alloc<addrinfo>()
    hints.ai_family = AF_UNSPEC
    hints.ai_socktype = SOCK_STREAM
    val resultPtr = allocPointerTo<addrinfo>()
    if (getaddrinfo(host, null, hints.ptr, resultPtr.ptr) != 0) return@memScoped null
    val head = resultPtr.value ?: return@memScoped null
    val out = mutableListOf<String>()
    var node: CPointer<addrinfo>? = head
    while (node != null) {
        val info = node.pointed
        val sa = info.ai_addr
        if (sa != null) {
            // getnameinfo(NI_NUMERICHOST) 对 IPv4/IPv6 通用，且在 linux/macos 的
            // platform.posix（netdb.h）中均可用；inet_ntop 不在 linux 平台库头文件内
            val buf = allocArray<ByteVar>(NI_MAXHOST)
            if (getnameinfo(sa, info.ai_addrlen, buf, NI_MAXHOST.convert(), null, 0u.convert(), NI_NUMERICHOST) == 0) {
                out += buf.toKString()
            }
        }
        node = info.ai_next
    }
    freeaddrinfo(head)
    out
}

actual fun executeCommand(vararg args: String): CommandResult = withFs {
    withCommandTempFile { stdout, stderr ->
        require(args.isNotEmpty()) { "Command arguments must not be empty." }

        val status = system(buildPosixRedirectedCommand(args, stdout.toString(), stderr.toString()))
        if (status < 0) {
            return CommandResult(-1, "", strerror(errno)?.toKString() ?: "Failed to execute command.")
        }

        CommandResult(
            errorCode = exitCodeFromStatus(status),
            stdout = stdout.readText(),
            stderr = stderr.readText(),
        )
    }
}

private fun exitCodeFromStatus(status: Int): Int = when {
    (status and 0x7f) == 0 -> (status ushr 8) and 0xff
    (status and 0x7f) != 0x7f -> 128 + (status and 0x7f)
    else -> -1
}
