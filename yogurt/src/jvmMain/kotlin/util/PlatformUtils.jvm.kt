package org.ntqqrev.yogurt.util

import kotlinx.io.files.Path
import org.ntqqrev.ktfs.withFs
import java.io.File
import java.net.InetAddress
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

private val isWindows: Boolean = File.separatorChar == '\\'

internal actual fun normalizeFileUriPath(path: String): String =
    if (isWindows) stripWindowsDrivePrefix(path) else path

actual fun getEnvValue(name: String): String? = System.getenv(name)

actual fun restrictFilePermissions(path: Path) {
    val file = File(path.toString())
    if (!file.exists()) return
    runCatching {
        Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString("rw-------"))
    }.onFailure {
        runCatching {
            val _ = file.setReadable(false, false)
            val _ = file.setReadable(true, true)
            val _ = file.setWritable(false, false)
            val _ = file.setWritable(true, true)
        }
    }
}

actual fun resolveHostAddresses(host: String): List<String>? =
    runCatching {
        InetAddress.getAllByName(host).mapNotNull { it.hostAddress }
    }.getOrNull()

actual fun executeCommand(vararg args: String): CommandResult = withFs {
    withCommandTempFile { stdout, stderr ->
        require(args.isNotEmpty()) { "Command arguments must not be empty." }

        try {
            val process = ProcessBuilder(args.toList())
                .redirectOutput(File(stdout.toString()))
                .redirectError(File(stderr.toString()))
                .start()

            CommandResult(
                errorCode = process.waitFor(),
                stdout = stdout.readText(),
                stderr = stderr.readText(),
            )
        } catch (e: Exception) {
            CommandResult(
                errorCode = -1,
                stdout = "",
                stderr = e.message ?: e.toString(),
            )
        }
    }
}
