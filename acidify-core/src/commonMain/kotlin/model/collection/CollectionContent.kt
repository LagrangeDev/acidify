package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionContent(
    public val text: Text? = null,
    public val audio: Audio? = null,
    public val richMedia: RichMedia? = null,
) {
    @Serializable
    public data class Text(
        public val data: String,
        public val hasEmoji: Boolean,
    )

    @Serializable
    public data class Audio(
        public val data: ByteArray,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Audio) return false
            return data.contentEquals(other.data)
        }

        override fun hashCode(): Int = data.contentHashCode()
    }

    @Serializable
    public data class RichMedia(
        public val sections: List<Section>,
        public val rawData: String,
        public val bizDataList: List<String>,
        public val picList: List<CollectionPicInfo>,
        public val fileList: List<CollectionFileInfo>,
    ) {
        @Serializable
        public data class Section(
            public val items: List<Item>,
        )

        @Serializable
        public data class Item(
            public val type: Int,
            public val paragraph: Paragraph?,
            public val anchor: Anchor?,
            public val picInfo: CollectionPicInfo?,
        )

        @Serializable
        public data class Paragraph(
            public val text: String,
            public val style: Style?,
        )

        @Serializable
        public data class Style(
            public val style1: String,
            public val style2: String,
            public val style3: String,
            public val style4: String,
        )

        @Serializable
        public data class Anchor(
            public val text: String,
            public val url: String,
        )
    }
}
