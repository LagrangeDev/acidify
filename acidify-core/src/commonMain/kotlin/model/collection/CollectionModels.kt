package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable
import org.ntqqrev.acidify.spi.MediaSource

/**
 * Type of a QQ collection item (`CollectionInfo.type`).
 */
@Serializable
public enum class CollectionType(public val rawValue: Int) {
    UNKNOWN(0),
    TEXT(1),
    LINK(2),
    GALLERY(3),
    AUDIO(4),
    VIDEO(5),
    FILE(6),
    LOCATION(7),
    RICH_MEDIA(8);

    public companion object {
        public fun fromRawValue(value: Int): CollectionType =
            entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
    }
}

/**
 * Ordering direction for `GetCollectionList` (`cmd 20000`).
 */
@Serializable
public enum class CollectionOrderType(public val rawValue: Int) {
    /** Pull newer items starting from a known top timestamp. */
    ASCENDING(0),

    /** Pull items from newest to oldest (`startTime = -1L` for the first page). */
    DESCENDING(2),
}

@Serializable
public data class CollectionAuthor(
    public val type: Int,
    public val numId: Long,
    public val strId: String,
    public val groupId: Long,
    public val groupName: String,
    public val uid: String,
)

@Serializable
public data class CollectionPicInfo(
    public val uri: String,
    public val md5: String,
    public val sha1: String,
    public val name: String,
    public val note: String,
    public val width: Int,
    public val height: Int,
    public val size: Int,
    public val type: Int,
    public val owner: CollectionAuthor?,
    public val picId: String,
)

@Serializable
public data class CollectionFileInfo(
    public val src: Int,
    public val uid: Long,
    public val bid: Int,
    public val fid: String,
    public val name: String,
    public val size: Long,
    public val md5: String,
    public val sha1: String,
    public val category: Int,
    public val ntUid: String,
)

@Serializable
public data class CollectionTextSummary(
    public val brief: String,
    public val hasEmoji: Boolean,
)

@Serializable
public data class CollectionLinkSummary(
    public val url: String,
    public val title: String,
    public val publisher: String,
    public val brief: String,
    public val picList: List<CollectionPicInfo>,
    public val type: Int,
    public val resourceUrl: String,
)

@Serializable
public data class CollectionGallerySummary(
    public val picList: List<CollectionPicInfo>,
    public val notes: String,
)

@Serializable
public data class CollectionAudioSummary(
    public val duration: Int,
    public val stt: String,
    public val note: String,
)

@Serializable
public data class CollectionVideoSummary(
    public val title: String,
    public val duration: Int,
    public val format: Int,
    public val category: Int,
    public val previewType: Int,
    public val previewPicInfo: CollectionPicInfo?,
    public val storeType: Int,
    public val storeFileInfo: CollectionFileInfo?,
)

@Serializable
public data class CollectionFileSummary(
    public val fileInfo: CollectionFileInfo?,
    public val srcFileInfo: CollectionFileInfo?,
)

@Serializable
public data class CollectionLocationSummary(
    public val name: String,
    public val latitude: Double,
    public val longitude: Double,
    public val altitude: Double,
    public val address: String,
    public val note: String,
)

@Serializable
public data class CollectionRichMediaSummary(
    public val title: String,
    public val subTitle: String,
    public val brief: String,
    public val picList: List<CollectionPicInfo>,
    public val contentType: Int,
    public val originalUri: String,
    public val publisher: String,
    public val richMediaVersion: Int,
)

@Serializable
public data class CollectionSummary(
    public val text: CollectionTextSummary? = null,
    public val link: CollectionLinkSummary? = null,
    public val gallery: CollectionGallerySummary? = null,
    public val audio: CollectionAudioSummary? = null,
    public val video: CollectionVideoSummary? = null,
    public val file: CollectionFileSummary? = null,
    public val location: CollectionLocationSummary? = null,
    public val richMedia: CollectionRichMediaSummary? = null,
)

@Serializable
public data class CollectionItem(
    public val cid: String,
    public val type: CollectionType,
    public val rawType: Int,
    public val status: Int,
    public val author: CollectionAuthor,
    public val bid: Int,
    public val category: Int,
    public val createTime: Long,
    public val collectTime: Long,
    public val modifyTime: Long,
    public val sequence: Long,
    public val bizKey: String,
    public val bizDataList: List<String>,
    public val summary: CollectionSummary?,
    public val shareUrl: String,
    public val customGroupId: Int,
    public val securityBeat: Boolean,
    public val qzoneUgcKey: String,
)

@Serializable
public data class CollectionPage(
    public val items: List<CollectionItem>,
    public val totalCount: Int,
    public val hasMore: Boolean,
    public val nextStartTime: Long?,
)

@Serializable
public data class CollectionTextContent(
    public val data: String,
    public val hasEmoji: Boolean,
)

@Serializable
public data class CollectionAudioContent(
    public val data: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CollectionAudioContent) return false
        return data.contentEquals(other.data)
    }

    override fun hashCode(): Int = data.contentHashCode()
}

@Serializable
public data class CollectionRichMediaStyle(
    public val style1: String,
    public val style2: String,
    public val style3: String,
    public val style4: String,
)

@Serializable
public data class CollectionParagraph(
    public val text: String,
    public val style: CollectionRichMediaStyle?,
)

@Serializable
public data class CollectionAnchor(
    public val text: String,
    public val url: String,
)

@Serializable
public data class CollectionRichMediaItem(
    public val type: Int,
    public val paragraph: CollectionParagraph?,
    public val anchor: CollectionAnchor?,
    public val picInfo: CollectionPicInfo?,
)

@Serializable
public data class CollectionRichMediaSection(
    public val items: List<CollectionRichMediaItem>,
)

@Serializable
public data class CollectionRichMediaContent(
    public val sections: List<CollectionRichMediaSection>,
    public val rawData: String,
    public val bizDataList: List<String>,
    public val picList: List<CollectionPicInfo>,
    public val fileList: List<CollectionFileInfo>,
)

@Serializable
public data class CollectionContent(
    public val text: CollectionTextContent? = null,
    public val audio: CollectionAudioContent? = null,
    public val richMedia: CollectionRichMediaContent? = null,
)

@Serializable
public data class CollectionFullItem(
    public val item: CollectionItem?,
    public val content: CollectionContent?,
)

@Serializable
public data class CollectionCustomGroup(
    public val groupId: Int,
    public val name: String,
    public val createTime: Long,
    public val modifyTime: Long,
    public val totalCount: Int,
)

@Serializable
public data class CollectionCustomGroupList(
    public val groups: List<CollectionCustomGroup>,
    public val modifyGroupTime: Long,
    public val modifyGroupIdTime: Long,
)

@Serializable
public data class CollectionGroupMapping(
    public val cid: String,
    public val groupId: Int,
    public val modifyTime: Long,
)

@Serializable
public data class CollectionGroupMappingPage(
    public val items: List<CollectionGroupMapping>,
    public val nextTime: Int,
    public val hasMore: Boolean,
)

@Serializable
public data class CollectionUserInfo(
    public val totalSpace: Long,
    public val usedSpace: Long,
)

@Serializable
public data class CollectionFileDownloadInfo(
    public val url: String,
    public val cookie: String,
    public val cookieName: String,
    public val cookieValue: String,
    public val downloadHost: String,
    public val downloadPort: Int,
    public val isHttps: Boolean,
)

/**
 * Local media upload descriptor for creating or editing QQ collections with binary attachments.
 */
public sealed interface CollectionMediaAttachment {
    public val source: MediaSource
    public val fileName: String

    /**
     * Image attachment uploaded via `cmd 20010` + `pic.pieceup.qq.com`.
     */
    public data class Image(
        public override val source: MediaSource,
        public val width: Int,
        public val height: Int,
        public override val fileName: String = "",
        public val note: String = "",
    ) : CollectionMediaAttachment

    /**
     * File attachment uploaded via `cmd 20010` + Weiyun `/ftn_handler`.
     */
    public data class File(
        public override val source: MediaSource,
        public override val fileName: String,
    ) : CollectionMediaAttachment

    /**
     * Video attachment with an optional cover preview image
     * (uploaded via `cmd 20010` + `pic.pieceup.qq.com` and Weiyun `/ftn_handler`).
     */
    public data class Video(
        public override val source: MediaSource,
        public override val fileName: String,
        public val duration: Int,
        public val cover: MediaSource? = null,
        public val coverWidth: Int = 0,
        public val coverHeight: Int = 0,
        public val format: Int = 0,
        public val title: String = "",
    ) : CollectionMediaAttachment

    /**
     * Audio attachment whose raw bytes are inlined directly into `AddAudioCollection` (`cmd 20006`).
     */
    public data class Audio(
        public override val source: MediaSource,
        public val duration: Int,
        public override val fileName: String = "",
        public val note: String = "",
        public val stt: String = "",
    ) : CollectionMediaAttachment
}

@Serializable
public data class CollectionCreateResult(
    public val cid: String,
    public val modifyTime: Long,
    public val shareUrl: String = "",
)

@Serializable
public data class CollectionEditResult(
    public val modifyTime: Long,
)

@Serializable
public data class CollectionDeleteResult(
    public val results: List<Int>,
)
