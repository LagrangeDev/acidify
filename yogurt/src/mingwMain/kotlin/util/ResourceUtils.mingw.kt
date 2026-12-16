@file:OptIn(ExperimentalForeignApi::class)

package org.ntqqrev.yogurt.util

import kotlinx.cinterop.*
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import platform.windows.*
import platform.windows.CloseHandle as closeHandle

actual fun createTempFile(kind: String, ext: String): Path {
    while (true) {
        val candidate = Path(SystemTemporaryDirectory, "yogurt-$kind-${secureRandomHex(8)}.$ext")
        val handle = CreateFileW(
            candidate.toString(),
            GENERIC_WRITE.toUInt(),
            0u,
            null,
            CREATE_NEW.toUInt(),
            FILE_ATTRIBUTE_NORMAL.toUInt(),
            null,
        )
        if (handle != INVALID_HANDLE_VALUE) {
            closeHandle(handle)
            return candidate
        }
        val error = GetLastError()
        if (error != ERROR_FILE_EXISTS.toUInt() && error != ERROR_ALREADY_EXISTS.toUInt()) {
            throw IOException("Failed to create temp file $candidate (error=$error)")
        }
    }
}

actual fun realPathOrNull(path: Path): Path? = memScoped {
    // dwDesiredAccess=0 仅查询元数据；BACKUP_SEMANTICS 允许打开目录
    val handle = CreateFileW(
        path.toString(),
        0u,
        (FILE_SHARE_READ or FILE_SHARE_WRITE or FILE_SHARE_DELETE).toUInt(),
        null,
        OPEN_EXISTING.toUInt(),
        FILE_FLAG_BACKUP_SEMANTICS.toUInt(),
        null,
    )
    if (handle == INVALID_HANDLE_VALUE) return@memScoped null
    try {
        val bufSize = 32768u
        val buf = allocArray<WCHARVar>(bufSize.toInt())
        val len = GetFinalPathNameByHandleW(handle, buf, bufSize, (FILE_NAME_NORMALIZED or VOLUME_NAME_DOS).toUInt())
        if (len == 0u || len >= bufSize) return@memScoped null
        var result = buf.reinterpret<ShortVar>().toKString()
        // 去掉 \\?\ 扩展长度前缀，恢复常规路径形式
        result = when {
            result.startsWith("\\\\?\\UNC\\") -> "\\\\" + result.removePrefix("\\\\?\\UNC\\")
            result.startsWith("\\\\?\\") -> result.removePrefix("\\\\?\\")
            else -> result
        }
        Path(result)
    } finally {
        closeHandle(handle)
    }
}

private fun secureRandomHex(byteCount: Int): String = memScoped {
    val buf = allocArray<UByteVar>(byteCount)
    val status = BCryptGenRandom(null, buf, byteCount.toUInt(), BCRYPT_USE_SYSTEM_PREFERRED_RNG.toUInt())
    if (status != 0) {
        throw IOException("BCryptGenRandom failed (status=$status)")
    }
    (0 until byteCount).joinToString("") { buf[it].toString(16).padStart(2, '0') }
}