package org.ntqqrev.yogurt.util

import kotlinx.io.files.Path
import org.ntqqrev.ktfs.withFs

val isDockerEnv: Boolean by lazy {
    withFs { Path("/.dockerenv").exists }
}

data class CommandResult(
    val errorCode: Int,
    val stdout: String,
    val stderr: String,
)

internal expect fun normalizeFileUriPath(path: String): String

internal fun stripWindowsDrivePrefix(path: String): String =
    if (
        path.length >= 4 && path[0] == '/' &&
        (path[1] in 'A'..'Z' || path[1] in 'a'..'z') &&
        path[2] == ':' && path[3] == '/'
    ) {
        path.substring(1)
    } else {
        path
    }

expect fun executeCommand(vararg args: String): CommandResult

expect fun getEnvValue(name: String): String?

expect fun restrictFilePermissions(path: Path)

/** 解析主机名的全部地址。返回 null 表示解析失败/不可用（调用方应 fail-closed 拒绝请求）。 */
expect fun resolveHostAddresses(host: String): List<String>?

inline fun <R> withCommandTempFile(
    block: (stdout: Path, stderr: Path) -> R,
): R {
    val stdout = createTempFile("stdout")
    val stderr = createTempFile("stderr")
    try {
        return block(stdout, stderr)
    } finally {
        withFs {
            delete(stdout, mustExist = false)
            delete(stderr, mustExist = false)
        }
    }
}

fun buildPosixRedirectedCommand(
    args: Array<out String>,
    stdoutPath: String,
    stderrPath: String,
): String = buildString {
    append(args.joinToString(" ") { quotePosixArgument(it) })
    append(" > ")
    append(quotePosixArgument(stdoutPath))
    append(" 2> ")
    append(quotePosixArgument(stderrPath))
}

private fun quotePosixArgument(argument: String): String =
    "'" + argument.replace("'", "'\"'\"'") + "'"
