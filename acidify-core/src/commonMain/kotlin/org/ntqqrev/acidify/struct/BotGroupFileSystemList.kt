package org.ntqqrev.acidify.struct

import kotlin.js.JsExport

/**
 * 群文件系统列表结果
 *
 * @property files 文件列表
 * @property folders 文件夹列表
 * @property isEnd 是否已到达列表末尾
 */
@JsExport
data class BotGroupFileSystemList internal constructor(
    val files: List<BotGroupFileEntry>,
    val folders: List<BotGroupFolderEntry>,
    val isEnd: Boolean,
)