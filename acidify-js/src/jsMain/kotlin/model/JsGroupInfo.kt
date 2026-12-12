package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.GroupInfo

@JsExport
@JsName("GroupInfo")
public class JsGroupInfo internal constructor(
    public val uin: Long,
    public val name: String,
    public val memberCount: Int,
    public val capacity: Int,
    public val remark: String,
    public val createdAt: Long,
    public val description: String,
    public val question: String,
    public val announcementPreview: String,
    public val msgMask: String,
)

internal fun GroupInfo.toJs(): JsGroupInfo = JsGroupInfo(
    uin = uin,
    name = name,
    memberCount = memberCount,
    capacity = capacity,
    remark = remark,
    createdAt = createdAt,
    description = description,
    question = question,
    announcementPreview = announcementPreview,
    msgMask = msgMask.toJs(),
)
