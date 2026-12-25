package org.ntqqrev.acidify.internal.dataline

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.model.message.OutgoingSegment

/**
 * Encodes outgoing Dataline text and system face segments into wire chunks
 * for `MsgType0x211_SubMsgType0x7.GenericSubCmd` (`sub_cmd = 4`, `type = 1`).
 *
 * Matches NTQQ `DatalineMgr::SendTextMsg` (`0x1fca670`):
 * - System faces are encoded inline as two bytes: `0x14 <faceId:uint8>`.
 * - Payloads exceeding [MAX_UNITS_PER_PACKET] (`160`) units are split on safe
 *   codepoint / surrogate-pair / face-escape boundaries so no UTF-8 sequence or
 *   `0x14 <faceId>` escape is ever torn across packets.
 */
internal object DatalineTextEncoder {
    internal const val MAX_UNITS_PER_PACKET: Int = 160
    private const val FACE_ESCAPE_BYTE: Byte = 0x14

    internal fun encodeChunks(
        segments: List<OutgoingSegment>,
        maxUnitsPerPacket: Int = MAX_UNITS_PER_PACKET,
    ): List<ByteArray> {
        require(maxUnitsPerPacket >= 2) { "maxUnitsPerPacket must be at least 2: $maxUnitsPerPacket" }
        require(segments.isNotEmpty()) { "Dataline message segments must not be empty" }

        val chunks = mutableListOf<ByteArray>()
        var current = Buffer()
        var currentUnits = 0

        fun flush() {
            if (current.size > 0L) {
                chunks += current.readByteArray()
                current = Buffer()
                currentUnits = 0
            }
        }

        for (segment in segments) {
            when (segment) {
                is OutgoingSegment.Text -> {
                    val text = segment.text
                    var i = 0
                    while (i < text.length) {
                        val c = text[i]
                        val step = if (c.isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()) {
                            2
                        } else {
                            1
                        }
                        if (currentUnits > 0 && currentUnits + step > maxUnitsPerPacket) {
                            flush()
                        }
                        val piece = text.substring(i, i + step).encodeToByteArray()
                        current.write(piece)
                        currentUnits += step
                        i += step
                    }
                }

                is OutgoingSegment.Face -> {
                    require(segment.faceId in 0..255) {
                        "Dataline system faceId must be in 0..255, got ${segment.faceId}"
                    }
                    if (currentUnits > 0 && currentUnits + 2 > maxUnitsPerPacket) {
                        flush()
                    }
                    current.writeByte(FACE_ESCAPE_BYTE)
                    current.writeByte(segment.faceId.toByte())
                    currentUnits += 2
                }

                else -> throw IllegalArgumentException(
                    "Dataline messages only support Text and Face segments, got ${segment::class.simpleName}. " +
                            "Use sendFile() to send files.",
                )
            }
        }

        flush()
        require(chunks.isNotEmpty()) { "Dataline message content must not be empty" }
        return chunks
    }
}
