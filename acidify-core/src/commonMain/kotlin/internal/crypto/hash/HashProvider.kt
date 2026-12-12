package org.ntqqrev.acidify.internal.crypto.hash

/**
 * Incremental hash stream producing a fixed-size digest.
 */
internal interface HashStream {
    fun update(data: ByteArray, startIndex: Int = 0, len: Int = data.size - startIndex)
    fun digest(): ByteArray
}

internal class PureMd5HashStream : HashStream {
    private val stream = MD5Stream()

    override fun update(data: ByteArray, startIndex: Int, len: Int) {
        stream.update(data, startIndex, len)
    }

    override fun digest(): ByteArray = ByteArray(MD5Stream.Md5DigestSize).also(stream::final)
}

internal class PureSha1HashStream : HashStream {
    private val stream = SHA1Stream()

    override fun update(data: ByteArray, startIndex: Int, len: Int) {
        stream.update(data, startIndex, len)
    }

    override fun digest(): ByteArray = ByteArray(SHA1Stream.Sha1DigestSize).also(stream::final)
}

internal expect fun createMd5Stream(): HashStream

internal expect fun createSha1Stream(): HashStream

internal expect fun md5Hash(data: ByteArray): ByteArray

internal expect fun sha1Hash(data: ByteArray): ByteArray
