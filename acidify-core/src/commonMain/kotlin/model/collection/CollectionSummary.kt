package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionSummary(
    public val text: Text? = null,
    public val link: Link? = null,
    public val gallery: Gallery? = null,
    public val audio: Audio? = null,
    public val video: Video? = null,
    public val file: File? = null,
    public val location: Location? = null,
    public val richMedia: RichMedia? = null,
) {
    @Serializable
    public data class Text(
        public val brief: String,
        public val hasEmoji: Boolean,
    )

    @Serializable
    public data class Link(
        public val url: String,
        public val title: String,
        public val publisher: String,
        public val brief: String,
        public val picList: List<CollectionPicInfo>,
        public val type: Int,
        public val resourceUrl: String,
    )

    @Serializable
    public data class Gallery(
        public val picList: List<CollectionPicInfo>,
        public val notes: String,
    )

    @Serializable
    public data class Audio(
        public val duration: Int,
        public val stt: String,
        public val note: String,
    )

    @Serializable
    public data class Video(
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
    public data class File(
        public val fileInfo: CollectionFileInfo?,
        public val srcFileInfo: CollectionFileInfo?,
    )

    @Serializable
    public data class Location(
        public val name: String,
        public val latitude: Double,
        public val longitude: Double,
        public val altitude: Double,
        public val address: String,
        public val note: String,
    )

    @Serializable
    public data class RichMedia(
        public val title: String,
        public val subTitle: String,
        public val brief: String,
        public val picList: List<CollectionPicInfo>,
        public val contentType: Int,
        public val originalUri: String,
        public val publisher: String,
        public val richMediaVersion: Int,
    )
}
