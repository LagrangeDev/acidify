package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionGroupMappingPage(
    public val items: List<Mapping>,
    public val nextTime: Int,
    public val hasMore: Boolean,
) {
    @Serializable
    public data class Mapping(
        public val cid: String,
        public val groupId: Int,
        public val modifyTime: Long,
    )
}
