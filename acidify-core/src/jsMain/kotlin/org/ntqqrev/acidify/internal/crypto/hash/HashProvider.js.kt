package org.ntqqrev.acidify.internal.crypto.hash

import org.khronos.webgl.ArrayBufferView
import org.khronos.webgl.Int8Array
import org.khronos.webgl.Uint8Array

internal external interface NodeHash {
    fun update(data: ArrayBufferView): NodeHash
    fun digest(): Uint8Array
}

private var nodeMd5Supported = true
private var nodeSha1Supported = true

private fun tryCreateNodeHash(algorithm: String): NodeHash? {
    val supported = when (algorithm) {
        "md5" -> nodeMd5Supported
        "sha1" -> nodeSha1Supported
        else -> true
    }
    if (!supported) return null
    return try {
        createHash(algorithm)
    } catch (_: Throwable) {
        when (algorithm) {
            "md5" -> nodeMd5Supported = false
            "sha1" -> nodeSha1Supported = false
        }
        null
    }
}

private class NodeHashStream(
    private val hash: NodeHash,
) : HashStream {
    override fun update(data: ByteArray, startIndex: Int, len: Int) {
        require(startIndex >= 0 && len >= 0 && startIndex + len <= data.size) {
            "Invalid range startIndex=$startIndex, len=$len, size=${data.size}"
        }
        if (len == 0) return
        val full = data.unsafeCast<Int8Array>()
        val view = if (startIndex == 0 && len == data.size) {
            full
        } else {
            full.subarray(startIndex, startIndex + len)
        }
        hash.update(view)
    }

    override fun digest(): ByteArray = hash.digest().toByteArray()
}

private fun Uint8Array.toByteArray(): ByteArray =
    Int8Array(buffer, byteOffset, byteLength).unsafeCast<ByteArray>().copyOf()

internal actual fun createMd5Stream(): HashStream =
    tryCreateNodeHash("md5")?.let(::NodeHashStream) ?: PureMd5HashStream()

internal actual fun createSha1Stream(): HashStream =
    tryCreateNodeHash("sha1")?.let(::NodeHashStream) ?: PureSha1HashStream()

internal actual fun md5Hash(data: ByteArray): ByteArray {
    val hash = tryCreateNodeHash("md5") ?: return MD5.hash(data)
    hash.update(data.unsafeCast<Int8Array>())
    return hash.digest().toByteArray()
}

internal actual fun sha1Hash(data: ByteArray): ByteArray {
    val hash = tryCreateNodeHash("sha1") ?: return SHA1.hash(data)
    hash.update(data.unsafeCast<Int8Array>())
    return hash.digest().toByteArray()
}
