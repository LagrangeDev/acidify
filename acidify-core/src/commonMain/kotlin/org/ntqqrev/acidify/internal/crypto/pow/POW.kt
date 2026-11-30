package org.ntqqrev.acidify.internal.crypto.pow

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeUShort
import org.ntqqrev.acidify.internal.crypto.hash.SHA256
import org.ntqqrev.acidify.internal.util.Prefix
import org.ntqqrev.acidify.internal.util.reader
import org.ntqqrev.acidify.internal.util.writeBytes
import kotlin.random.Random
import kotlin.time.TimeSource

internal object POW {
    private fun normalizeBigEndian(bytes: ByteArray): ByteArray {
        val firstNonZero = bytes.indexOfFirst { it != 0.toByte() }
        return when {
            firstNonZero < 0 -> byteArrayOf(0)
            firstNonZero == 0 -> bytes.copyOf()
            else -> bytes.copyOfRange(firstNonZero, bytes.size)
        }
    }

    private fun incrementBigEndian(bytes: ByteArray): ByteArray {
        for (i in bytes.lastIndex downTo 0) {
            val next = (bytes[i].toInt() and 0xFF) + 1
            if (next <= 0xFF) {
                bytes[i] = next.toByte()
                return bytes
            }
            bytes[i] = 0
        }
        return ByteArray(bytes.size + 1).also { it[0] = 1 }
    }

    private fun addBigEndian(bytes: ByteArray, addend: Int): ByteArray {
        val result = normalizeBigEndian(bytes)
        var carry = addend
        for (i in result.lastIndex downTo 0) {
            if (carry == 0) return result
            val sum = (result[i].toInt() and 0xFF) + carry
            result[i] = (sum and 0xFF).toByte()
            carry = sum ushr 8
        }
        if (carry == 0) return result
        val extra = ByteArray(4)
        var extraLen = 0
        while (carry != 0) {
            extra[extraLen++] = (carry and 0xFF).toByte()
            carry = carry ushr 8
        }
        return ByteArray(extraLen + result.size).also { out ->
            for (i in 0 until extraLen) {
                out[i] = extra[extraLen - 1 - i]
            }
            result.copyInto(out, extraLen)
        }
    }

    fun generateTlv547(tlv546: ByteArray): ByteArray {
        val reader = tlv546.reader()

        val version = reader.readByte()
        val typ = reader.readByte()
        val hashType = reader.readByte()
        var ok = reader.readByte().toInt() == 0
        val maxIndex = reader.readUShort()
        val reserved = reader.readByteArray(2)

        val src = reader.readPrefixedBytes(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        val tgt = reader.readPrefixedBytes(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        val cpy = reader.readPrefixedBytes(Prefix.UINT_16 or Prefix.LENGTH_ONLY)

        val dst: ByteArray
        val elapsed: Int
        var cnt = 0

        var input = normalizeBigEndian(src)
        if (tgt.size == 32) {
            val mark = TimeSource.Monotonic.markNow()
            var hash = SHA256.hash(input)

            while (!hash.contentEquals(tgt)) {
                input = incrementBigEndian(input)
                hash = SHA256.hash(input)
                cnt++

                if (cnt > 6_000_000) {
                    throw IllegalStateException("Calculating PoW cost too much time, maybe something wrong")
                }
            }

            ok = true
            dst = input
            elapsed = mark.elapsedNow().inWholeMilliseconds.toInt()
        } else {
            throw IllegalStateException("Only support SHA256 PoW")
        }

        return Buffer().apply {
            writeByte(version)
            writeByte(typ)
            writeByte(hashType)
            writeByte((if (ok) 1 else 0))
            writeUShort(maxIndex)
            writeBytes(reserved)
            writeBytes(src, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeBytes(tgt, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeBytes(cpy, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeBytes(dst, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeInt(elapsed)
            writeInt(cnt)
        }.readByteArray()
    }

    fun generateTlv548(): ByteArray {
        val src = Random.nextBytes(128).also { it[0] = 21 }

        val cnt = 10_000
        val dst = addBigEndian(src, cnt)
        val tgt = SHA256.hash(dst)

        val header = Buffer().apply {
            writeByte(1) // version
            writeByte(2) // typ
            writeByte(1) // hashType
            writeByte(2) // ok
            writeUShort(10u) // maxIndex
            writeBytes(ByteArray(2)) // reserveBytes
            writeBytes(src, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeBytes(tgt, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        }.readByteArray()

        val tlv546 = Buffer().apply {
            writeBytes(header)
            writeBytes(header, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        }.readByteArray()

        return generateTlv547(tlv546)
    }
}
