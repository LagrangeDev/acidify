package org.ntqqrev.acidify.internal.util

internal class BinaryReader(val bytes: ByteArray) {
    private var position = 0

    val current: Int
        get() = position
    val remaining: Int
        get() = bytes.size - position

    fun readByte(): Byte = bytes[position++]

    fun readUByte(): UByte = bytes[position++].toUByte()

    fun readShort(): Short = (
            (bytes[position++].toInt() shl 8) or
                    (bytes[position++].toInt() and 0xff)
            ).toShort()

    fun readUShort(): UShort = (
            (bytes[position++].toInt() shl 8) or
                    (bytes[position++].toInt() and 0xff)
            ).toUShort()

    fun readInt(): Int =
        (bytes[position++].toInt() shl 24) or
                ((bytes[position++].toInt() and 0xff) shl 16) or
                ((bytes[position++].toInt() and 0xff) shl 8) or
                (bytes[position++].toInt() and 0xff)

    fun readUInt(): UInt = readInt().toUInt()

    fun readLong(): Long =
        (bytes[position++].toLong() shl 56) or
                ((bytes[position++].toLong() and 0xff) shl 48) or
                ((bytes[position++].toLong() and 0xff) shl 40) or
                ((bytes[position++].toLong() and 0xff) shl 32) or
                ((bytes[position++].toLong() and 0xff) shl 24) or
                ((bytes[position++].toLong() and 0xff) shl 16) or
                ((bytes[position++].toLong() and 0xff) shl 8) or
                (bytes[position++].toLong() and 0xff)

    fun readULong(): ULong = readLong().toULong()

    fun readBytes(length: Int): ByteArray =
        bytes.copyOfRange(position, position + length).also { position += length }

    fun readBytes(): ByteArray = readBytes(remaining)

    fun readByteArray(length: Int): ByteArray = readBytes(length)

    fun readByteArray(): ByteArray = readBytes(remaining)

    fun readString(length: Int): String = readBytes(length).decodeToString()

    fun skip(length: Int) {
        position += length
    }

    fun discard(length: Int) {
        position += length
    }

    private fun readLength(prefix: Prefix): UInt {
        val prefixLength = prefix.getPrefixLength()
        val includePrefix = prefix.isIncludePrefix()
        return when (prefixLength) {
            1 -> readByte().toUInt() - (if (includePrefix) prefixLength else 0).toUInt()
            2 -> readUShort().toUInt() - (if (includePrefix) prefixLength else 0).toUInt()
            4 -> readUInt() - (if (includePrefix) prefixLength else 0).toUInt()
            else -> 0u
        }
    }

    fun readPrefixedBytes(prefix: Prefix): ByteArray {
        val length = readLength(prefix)
        return readBytes(length.toInt())
    }

    fun readPrefixedString(prefix: Prefix): String {
        val length = readLength(prefix)
        return readBytes(length.toInt()).decodeToString()
    }
}
