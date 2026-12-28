package org.ntqqrev.acidify.internal.util

import org.ntqqrev.acidify.internal.proto.message.media.FileId
import kotlin.io.encoding.Base64

internal fun decodeFileId(resourceId: String): FileId {
    val remainder = resourceId.length % 4
    val actualLength = if (remainder == 0) {
        resourceId.length
    } else {
        resourceId.length + (4 - remainder)
    }
    val normalizedBase64 = resourceId
        .replace('-', '+')
        .replace('_', '/')
        .padEnd(actualLength, '=')
    return Base64.decode(normalizedBase64).pbDecode()
}

internal fun decodeFileIdOrNull(resourceId: String): FileId? {
    if (resourceId.isBlank()) return null
    return runCatching { decodeFileId(resourceId) }.getOrNull()
}
