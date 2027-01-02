package org.ntqqrev.acidify.internal.util

import org.ntqqrev.acidify.internal.proto.message.media.PttWaveform

internal fun encodePttWaveform(amplitudes: List<Int>): ByteArray {
    if (amplitudes.isEmpty()) return byteArrayOf()
    val bytes = ByteArray(amplitudes.size) { i ->
        amplitudes[i].coerceIn(0, 255).toByte()
    }
    return PttWaveform(
        waveCnt = bytes.size,
        waveAmplitudes = bytes,
    ).pbEncode()
}

internal fun decodePttWaveformOrEmpty(bytes: ByteArray): List<Int> {
    if (bytes.isEmpty()) return emptyList()
    val parsed = runCatching { bytes.pbDecode<PttWaveform>() }.getOrNull() ?: return emptyList()
    if (parsed.waveCnt <= 0 || parsed.waveAmplitudes.size != parsed.waveCnt) {
        return emptyList()
    }
    return List(parsed.waveAmplitudes.size) { i ->
        parsed.waveAmplitudes[i].toInt() and 0xFF
    }
}
