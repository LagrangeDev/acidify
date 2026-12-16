package org.ntqqrev.acidify.internal.util

import dev.karmakrafts.kompress.deflating
import dev.karmakrafts.kompress.inflating
import kotlinx.io.*

private const val GZIP_ID1: Byte = 0x1f
private const val GZIP_ID2: Byte = 0x8b.toByte()
private const val GZIP_CM_DEFLATE: Byte = 0x08

private const val FHCRC = 1 shl 1
private const val FEXTRA = 1 shl 2
private const val FNAME = 1 shl 3
private const val FCOMMENT = 1 shl 4

internal const val DEFAULT_MAX_DECOMPRESSED_BYTES: Int = 32 * 1024 * 1024

internal fun gzipCompress(input: ByteArray): ByteArray {
    val crc = Crc32()
    crc.update(input)
    val crcValue = crc.value()

    val deflated = Buffer().apply { writeBytes(input) }.deflating()
    val out = Buffer().apply {
        writeByte(GZIP_ID1)
        writeByte(GZIP_ID2)
        writeByte(GZIP_CM_DEFLATE)
        writeByte(0)
        writeIntLe(0)
        writeByte(0)
        writeByte(0xff.toByte())
        transferFrom(deflated)
        writeIntLe(crcValue)
        writeIntLe(input.size)
    }

    return out.readByteArray()
}

internal fun gzipUncompress(
    gz: ByteArray,
    maxBytes: Int = DEFAULT_MAX_DECOMPRESSED_BYTES,
): ByteArray {
    require(gz.size >= 18) { "Not a valid gzip stream (too short: ${gz.size})" }
    val gzBuf = Buffer().apply { writeBytes(gz) }
    val id1 = gzBuf.readByte()
    val id2 = gzBuf.readByte()

    if (id1 != GZIP_ID1 || id2 != GZIP_ID2) {
        throw IllegalArgumentException("Not a gzip stream (bad magic)")
    }

    val cm = gzBuf.readByte()
    if (cm != GZIP_CM_DEFLATE) {
        throw IllegalArgumentException("Unsupported compression method: $cm")
    }

    val flg = gzBuf.readByte().toInt()
    gzBuf.skip(6)

    if ((flg and FEXTRA) != 0) {
        val xlen = gzBuf.readUShortLe().toLong()
        require(gzBuf.size >= xlen + 8) { "Truncated gzip FEXTRA" }
        gzBuf.skip(xlen)
    }
    if ((flg and FNAME) != 0) {
        gzBuf.skipUntilZero()
    }
    if ((flg and FCOMMENT) != 0) {
        gzBuf.skipUntilZero()
    }
    if ((flg and FHCRC) != 0) {
        require(gzBuf.size >= 10) { "Truncated gzip FHCRC" }
        gzBuf.skip(2)
    }

    require(gzBuf.size >= 8) { "Truncated gzip trailer" }
    val compressed = Buffer()
    gzBuf.readTo(compressed, byteCount = gzBuf.size - 8)
    val uncompressed = inflateRawBounded(compressed, maxBytes)

    val expectedCrc = gzBuf.readIntLe()
    val expectedISize = gzBuf.readIntLe()

    val crc = Crc32()
    crc.update(uncompressed)
    val actualCrc = crc.value()
    if (actualCrc != expectedCrc) {
        throw IllegalArgumentException(
            "GZip CRC32 mismatch: expected=0x${expectedCrc.toUInt().toString(16)}, actual=0x${
                actualCrc.toUInt().toString(16)
            }"
        )
    }

    if (uncompressed.size != expectedISize) {
        throw IllegalArgumentException(
            "GZip ISIZE mismatch: expected=$expectedISize, actual=${uncompressed.size}"
        )
    }

    return uncompressed
}

/**
 * 带最大输出上限的 RFC 1950 Zlib 解压（防止对端构造压缩炸弹触发 OOM）。
 */
internal fun zlibInflateBounded(
    zlibBytes: ByteArray,
    maxBytes: Int = DEFAULT_MAX_DECOMPRESSED_BYTES,
): ByteArray {
    require(zlibBytes.size >= 6) { "Zlib stream too short: ${zlibBytes.size}" }
    val cmf = zlibBytes[0].toInt() and 0xFF
    val flg = zlibBytes[1].toInt() and 0xFF
    require((cmf and 0x0F) == 8 && ((cmf ushr 4) <= 7) && (((cmf shl 8) or flg) % 31 == 0)) {
        "Invalid zlib header"
    }
    require((flg and 0x20) == 0) { "Zlib preset dictionary is not supported" }

    val rawDeflate = Buffer().apply {
        write(zlibBytes, startIndex = 2, endIndex = zlibBytes.size - 4)
    }
    val uncompressed = inflateRawBounded(rawDeflate, maxBytes)

    val expectedAdler = zlibBytes.readUInt32BE(zlibBytes.size - 4).toInt()
    val actualAdler = computeAdler32(uncompressed)
    require(actualAdler == expectedAdler) {
        "Zlib Adler32 mismatch: expected=0x${expectedAdler.toUInt().toString(16)}, actual=0x${
            actualAdler.toUInt().toString(16)
        }"
    }
    return uncompressed
}

private fun inflateRawBounded(compressed: Buffer, maxBytes: Int): ByteArray {
    val out = Buffer()
    var total = 0L
    compressed.inflating().use { source ->
        while (true) {
            val read = source.readAtMostTo(out, 8192L)
            if (read == -1L) break
            total += read
            if (total > maxBytes.toLong()) {
                throw IllegalArgumentException("Decompressed payload exceeds limit ($maxBytes bytes)")
            }
        }
    }
    return out.readByteArray()
}

private fun computeAdler32(data: ByteArray): Int {
    var s1 = 1L
    var s2 = 0L
    for (b in data) {
        s1 = (s1 + (b.toInt() and 0xFF)) % 65521L
        s2 = (s2 + s1) % 65521L
    }
    return ((s2 shl 16) or s1).toInt()
}

private fun Source.skipUntilZero() {
    while (!this.exhausted()) {
        val b = this.readByte()
        if (b == 0.toByte()) return
    }
}

private class Crc32 {
    private var crc: Int = -1

    fun update(data: ByteArray) {
        var c = crc
        for (b in data) {
            val idx = (c xor (b.toInt() and 0xFF)) and 0xFF
            c = (c ushr 8) xor TABLE[idx]
        }
        crc = c
    }

    fun value(): Int = crc xor -1

    companion object {
        private val TABLE: IntArray = IntArray(256).also { table ->
            for (n in 0 until 256) {
                var c = n
                for (k in 0 until 8) {
                    c = if ((c and 1) != 0) 0xEDB88320.toInt() xor (c ushr 1) else (c ushr 1)
                }
                table[n] = c
            }
        }
    }
}

