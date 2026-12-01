package org.ntqqrev.acidify.event

import kotlin.js.JsExport

/**
 * 群成员获授专属头衔事件
 * @property groupUin 群号
 * @property userUin 获授成员的 QQ 号
 * @property specialTitle 获授的专属头衔
 */
@JsExport
data class GroupSpecialTitleGrantEvent internal constructor(
    val groupUin: Long,
    val userUin: Long,
    val specialTitle: String
) : AcidifyEvent