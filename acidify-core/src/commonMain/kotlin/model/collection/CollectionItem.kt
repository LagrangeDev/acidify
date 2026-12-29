package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionItem(
    public val cid: String,
    public val type: Type,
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
) {
    /**
     * Type of a QQ collection item (`CollectionInfo.type`).
     */
    @Serializable
    public enum class Type(public val rawValue: Int) {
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
            public fun fromRawValue(value: Int): Type =
                entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
        }
    }
}
