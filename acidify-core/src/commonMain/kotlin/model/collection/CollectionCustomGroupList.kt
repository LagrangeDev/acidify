package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionCustomGroupList(
    public val groups: List<Group>,
    public val modifyGroupTime: Long,
    public val modifyGroupIdTime: Long,
) {
    @Serializable
    public data class Group(
        public val groupId: Int,
        public val name: String,
        public val createTime: Long,
        public val modifyTime: Long,
        public val totalCount: Int,
    )
}
