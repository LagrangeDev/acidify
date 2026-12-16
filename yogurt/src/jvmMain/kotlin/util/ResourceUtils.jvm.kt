package org.ntqqrev.yogurt.util

import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory
import java.nio.file.Files

actual fun createTempFile(kind: String, ext: String): Path = Path(
    Files.createTempFile(
        java.nio.file.Path.of(SystemTemporaryDirectory.toString()),
        "yogurt-$kind-",
        ".$ext",
    ).toString(),
)

actual fun realPathOrNull(path: Path): Path? = try {
    // canonicalPath 会解析已存在前缀中的符号链接，且不要求叶子路径存在
    Path(java.io.File(path.toString()).canonicalPath)
} catch (_: java.io.IOException) {
    null
}
