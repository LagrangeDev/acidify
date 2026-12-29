package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneFeed(
    public val feedId: String,
    public val ugcId: String,
    public val ufKey: String,
    public val appId: Int,
    public val time: Long,
    public val author: QzoneUser,
    public val title: List<QzoneContentPart>,
    public val summary: List<QzoneContentPart>,
    public val media: List<Media>,
    public val origin: QzoneFeed?,
    public val likeCount: Int,
    public val liked: Boolean,
    public val likes: List<QzoneUser>,
    public val commentCount: Int,
    public val comments: List<QzoneComment>,
    public val ref: Ref = Ref(
        feedId = feedId,
        ugcId = ugcId,
        ufKey = ufKey,
    ),
) {
    @Serializable
    public data class Ref(
        public val feedId: String = "",
        public val ugcId: String = "",
        public val ufKey: String = "",
        public val rawUnionId: String? = null,
        public val cellFeedTransfer: String? = null,
    )

    @Serializable
    public data class Media(
        public val images: List<Image>,
        public val isVideo: Boolean,
        public val videoUrl: String,
        public val duration: Long,
    ) {
        @Serializable
        public data class Image(
            public val url: String,
            public val width: Int,
            public val height: Int,
        )
    }
}
