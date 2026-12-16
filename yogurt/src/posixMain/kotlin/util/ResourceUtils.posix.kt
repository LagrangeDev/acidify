@file:OptIn(ExperimentalForeignApi::class)

package org.ntqqrev.yogurt.util

import kotlinx.cinterop.*
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import platform.posix.*

actual fun createTempFile(kind: String, ext: String): Path {
    while (true) {
        val candidate = Path(SystemTemporaryDirectory, "yogurt-$kind-${secureRandomHex(8)}.$ext")
        val fd = open(candidate.toString(), O_CREAT or O_EXCL or O_WRONLY, (S_IRUSR or S_IWUSR).convert<mode_t>())
        if (fd >= 0) {
            close(fd)
            return candidate
        }
        if (errno != EEXIST) {
            throw IOException("Failed to create temp file $candidate: ${strerror(errno)?.toKString()}")
        }
    }
}

actual fun realPathOrNull(path: Path): Path? {
    val resolved = realpath(path.toString(), null) ?: return null
    try {
        return Path(resolved.toKString())
    } finally {
        free(resolved)
    }
}

private fun secureRandomHex(byteCount: Int): String {
    val fd = open("/dev/urandom", O_RDONLY)
    if (fd < 0) throw IOException("Failed to open /dev/urandom")
    try {
        return memScoped {
            val buf = allocArray<ByteVar>(byteCount)
            var offset = 0
            while (offset < byteCount) {
                val n = read(fd, buf + offset, (byteCount - offset).convert())
                if (n <= 0) throw IOException("Failed to read /dev/urandom")
                offset += n.toInt()
            }
            (0 until byteCount).joinToString("") { (buf[it].toInt() and 0xFF).toString(16).padStart(2, '0') }
        }
    } finally {
        close(fd)
    }
}