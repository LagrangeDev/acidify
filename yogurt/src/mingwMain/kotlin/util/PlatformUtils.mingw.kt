@file:OptIn(ExperimentalForeignApi::class)

package org.ntqqrev.yogurt.util

import kotlinx.cinterop.*
import kotlinx.io.files.Path
import org.ntqqrev.ktfs.withFs
import platform.windows.*
import platform.windows.CloseHandle as closeHandle

internal actual fun normalizeFileUriPath(path: String): String = stripWindowsDrivePrefix(path)

actual fun getEnvValue(name: String): String? = memScoped {
    val bufSize = 4096u
    val buf = allocArray<WCHARVar>(bufSize.toInt())
    val len = GetEnvironmentVariableW(name, buf, bufSize)
    if (len == 0u || len >= bufSize) null else buf.reinterpret<ShortVar>().toKString()
}

actual fun restrictFilePermissions(path: Path) {
    // Windows 用户目录下默认继承当前用户 ACL
}

actual fun resolveHostAddresses(host: String): List<String>? = memScoped {
    val wsa = alloc<WSADATA>()
    if (WSAStartup(0x0202u.convert(), wsa.ptr) != 0) return@memScoped null
    try {
        val hints = alloc<ADDRINFOW>()
        hints.ai_family = AF_UNSPEC
        hints.ai_socktype = SOCK_STREAM
        val resultPtr = allocPointerTo<ADDRINFOW>()
        if (GetAddrInfoW(host, null, hints.ptr, resultPtr.ptr) != 0) return@memScoped null
        val head = resultPtr.value ?: return@memScoped null
        val out = mutableListOf<String>()
        var node: CPointer<ADDRINFOW>? = head
        while (node != null) {
            val info = node.pointed
            val sa = info.ai_addr
            if (sa != null) {
                // INET6_ADDRSTRLEN = 46（含结尾 NUL）
                val buf = allocArray<WCHARVar>(46)
                val ok = when (sa.pointed.sa_family.toInt()) {
                    AF_INET -> {
                        val sin = sa.reinterpret<SOCKADDR_IN>()
                        InetNtopW(AF_INET, sin.pointed.sin_addr.ptr, buf, 46.convert())
                    }
                    AF_INET6 -> {
                        val sin6 = sa.reinterpret<SOCKADDR_IN6>()
                        InetNtopW(AF_INET6, sin6.pointed.sin6_addr.ptr, buf, 46.convert())
                    }
                    else -> null
                }
                if (ok != null) out += buf.reinterpret<ShortVar>().toKString()
            }
            node = info.ai_next
        }
        FreeAddrInfoW(head)
        out
    } finally {
        WSACleanup()
    }
}

actual fun executeCommand(vararg args: String): CommandResult =
    withCommandTempFile { stdout, stderr ->
        memScoped {
            require(args.isNotEmpty()) { "Command arguments must not be empty." }

            val stdoutPath = stdout.toString()
            val stderrPath = stderr.toString()

            val securityAttributes = alloc<SECURITY_ATTRIBUTES>().apply {
                nLength = sizeOf<SECURITY_ATTRIBUTES>().convert()
                lpSecurityDescriptor = null
                bInheritHandle = TRUE
            }

            val stdoutHandle = CreateFileW(
                stdoutPath,
                GENERIC_WRITE.toUInt(),
                (FILE_SHARE_READ or FILE_SHARE_WRITE).toUInt(),
                securityAttributes.ptr,
                CREATE_ALWAYS.toUInt(),
                FILE_ATTRIBUTE_NORMAL.toUInt(),
                null,
            )
            if (stdoutHandle == INVALID_HANDLE_VALUE) {
                return@memScoped CommandResult(
                    -1,
                    "",
                    "Failed to open stdout temp file (error=${GetLastError()}).",
                )
            }

            val stderrHandle = CreateFileW(
                stderrPath,
                GENERIC_WRITE.toUInt(),
                (FILE_SHARE_READ or FILE_SHARE_WRITE).toUInt(),
                securityAttributes.ptr,
                CREATE_ALWAYS.toUInt(),
                FILE_ATTRIBUTE_NORMAL.toUInt(),
                null,
            )
            if (stderrHandle == INVALID_HANDLE_VALUE) {
                closeHandle(stdoutHandle)
                return@memScoped CommandResult(
                    -1,
                    "",
                    "Failed to open stderr temp file (error=${GetLastError()}).",
                )
            }

            var stdoutHandleOpen = true
            var stderrHandleOpen = true

            try {
                val startupInfo = alloc<STARTUPINFOW>().apply {
                    cb = sizeOf<STARTUPINFOW>().convert()
                    dwFlags = STARTF_USESTDHANDLES.toUInt()
                    hStdInput = GetStdHandle(STD_INPUT_HANDLE)
                    hStdOutput = stdoutHandle
                    hStdError = stderrHandle
                }
                val processInfo = alloc<PROCESS_INFORMATION>()
                val commandLine = buildWindowsCommandLine(args).wcstr.ptr

                if (
                    CreateProcessW(
                        null,
                        commandLine,
                        null,
                        null,
                        TRUE,
                        CREATE_NO_WINDOW.toUInt(),
                        null,
                        null,
                        startupInfo.ptr,
                        processInfo.ptr,
                    ) == 0
                ) {
                    return@memScoped CommandResult(
                        -1,
                        "",
                        "Failed to start process (error=${GetLastError()}).",
                    )
                }

                closeHandle(processInfo.hThread)
                closeHandle(stdoutHandle)
                closeHandle(stderrHandle)
                stdoutHandleOpen = false
                stderrHandleOpen = false

                WaitForSingleObject(processInfo.hProcess, INFINITE)

                val exitCode = alloc<DWORDVar>()
                if (GetExitCodeProcess(processInfo.hProcess, exitCode.ptr) == 0) {
                    closeHandle(processInfo.hProcess)
                    return@memScoped CommandResult(
                        -1,
                        withFs { stdout.readText() },
                        "Failed to read process exit code (error=${GetLastError()}).",
                    )
                }

                closeHandle(processInfo.hProcess)

                CommandResult(
                    errorCode = exitCode.value.toInt(),
                    stdout = withFs { stdout.readText() },
                    stderr = withFs { stderr.readText() },
                )
            } finally {
                if (stdoutHandleOpen) {
                    closeHandle(stdoutHandle)
                }
                if (stderrHandleOpen) {
                    closeHandle(stderrHandle)
                }
            }
        }
    }

private fun buildWindowsCommandLine(args: Array<out String>): String =
    args.joinToString(" ") { quoteWindowsArgument(it) }

private fun quoteWindowsArgument(argument: String): String {
    if (argument.isEmpty() || argument.none { it == ' ' || it == '\t' || it == '"' }) {
        return argument
    }

    val result = StringBuilder("\"")
    var backslashes = 0

    for (ch in argument) {
        when (ch) {
            '\\' -> backslashes++
            '"' -> {
                result.append("\\".repeat(backslashes * 2 + 1))
                result.append('"')
                backslashes = 0
            }

            else -> {
                result.append("\\".repeat(backslashes))
                result.append(ch)
                backslashes = 0
            }
        }
    }

    result.append("\\".repeat(backslashes * 2))
    result.append('"')
    return result.toString()
}
