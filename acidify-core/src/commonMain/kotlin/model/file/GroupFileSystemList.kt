package org.ntqqrev.acidify.model.file

/**
 * Paginated listing of group files and folders.
 */
public data class GroupFileSystemList(
    public val files: List<GroupFileEntry>,
    public val folders: List<GroupFolderEntry>,
    public val isEnd: Boolean,
)
