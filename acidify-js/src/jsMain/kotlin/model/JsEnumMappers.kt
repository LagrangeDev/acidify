package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.api.QrCodeStatus
import org.ntqqrev.acidify.logging.LogHandler
import org.ntqqrev.acidify.logging.LogLevel
import org.ntqqrev.acidify.model.GroupMemberRole
import org.ntqqrev.acidify.model.GroupMsgMask
import org.ntqqrev.acidify.model.RequestState
import org.ntqqrev.acidify.model.UserGender
import org.ntqqrev.acidify.model.face.MarketFaceTabType
import org.ntqqrev.acidify.model.message.ImageFormat
import org.ntqqrev.acidify.model.message.ImageSubType
import org.ntqqrev.acidify.model.message.RecordFormat

internal fun UserGender.toJs(): String = name.lowercase()

internal fun GroupMemberRole.toJs(): String = name.lowercase()

internal fun GroupMsgMask.toJs(): String = name.lowercase()

internal fun String.toGroupMsgMask(): GroupMsgMask = when (lowercase()) {
    "receive_and_notify", "receiveandnotify" -> GroupMsgMask.RECEIVE_AND_NOTIFY
    "receive_silent", "receivesilent" -> GroupMsgMask.RECEIVE_SILENT
    "block" -> GroupMsgMask.BLOCK
    "receive_folded", "receivefolded" -> GroupMsgMask.RECEIVE_FOLDED
    else -> throw IllegalArgumentException("Unsupported group message mask: $this")
}

internal fun RequestState.toJs(): String = name.lowercase()

internal fun QrCodeStatus.toJs(): String = name.lowercase()

internal fun ImageSubType.toJs(): String = name.lowercase()

internal fun String.toImageSubType(): ImageSubType = when (lowercase()) {
    "normal" -> ImageSubType.NORMAL
    "sticker" -> ImageSubType.STICKER
    else -> throw IllegalArgumentException("Unsupported image subtype: $this")
}

internal fun String.toImageFormat(): ImageFormat = when (lowercase()) {
    "jpeg", "jpg" -> ImageFormat.JPEG
    "png" -> ImageFormat.PNG
    "gif" -> ImageFormat.GIF
    "bmp" -> ImageFormat.BMP
    "webp" -> ImageFormat.WEBP
    "tiff" -> ImageFormat.TIFF
    else -> throw IllegalArgumentException("Unsupported image format: $this")
}

internal fun String.toRecordFormat(): RecordFormat = when (lowercase()) {
    "original_silk", "originalsilk" -> RecordFormat.ORIGINAL_SILK
    "transcoded_amr", "transcodedamr" -> RecordFormat.TRANSCODED_AMR
    else -> throw IllegalArgumentException("Unsupported record format: $this")
}

internal fun MarketFaceTabType.toJs(): String = name.lowercase()

internal fun String.toMarketFaceTabType(): MarketFaceTabType = when (lowercase()) {
    "normal" -> MarketFaceTabType.NORMAL
    "magic" -> MarketFaceTabType.MAGIC
    "small" -> MarketFaceTabType.SMALL
    "h5_magic", "h5magic" -> MarketFaceTabType.H5_MAGIC
    "official" -> MarketFaceTabType.OFFICIAL
    "unknown" -> MarketFaceTabType.UNKNOWN
    else -> throw IllegalArgumentException("Unsupported market face tab type: $this")
}

internal fun String?.toLogLevel(): LogLevel = when (this?.lowercase()) {
    null, "info" -> LogLevel.INFO
    "verbose" -> LogLevel.VERBOSE
    "debug" -> LogLevel.DEBUG
    "warn", "warning" -> LogLevel.WARN
    "error" -> LogLevel.ERROR
    else -> throw IllegalArgumentException("Unsupported log level: $this")
}

internal fun ((String, String, String, String?) -> Unit)?.toLogHandler(): LogHandler =
    if (this == null) {
        LogHandler.Noop
    } else {
        LogHandler { level, tag, message, throwable ->
            this(level.name.lowercase(), tag, message, throwable?.message ?: throwable?.toString())
        }
    }
