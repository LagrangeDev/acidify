package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.GroupAnnouncement

@JsExport
@JsName("GroupAnnouncement")
public class JsGroupAnnouncement internal constructor(
    public val groupUin: Long,
    public val announcementId: String,
    public val senderId: Long,
    public val time: Long,
    public val content: String,
    public val imageUrl: String?,
    public val showEditCard: Boolean,
    public val showTipWindow: Boolean,
    public val confirmRequired: Boolean,
    public val isPinned: Boolean,
    public val showToNewMember: Boolean,
)

internal fun GroupAnnouncement.toJs(): JsGroupAnnouncement = JsGroupAnnouncement(
    groupUin = groupUin,
    announcementId = announcementId,
    senderId = senderId,
    time = time,
    content = content,
    imageUrl = imageUrl,
    showEditCard = showEditCard,
    showTipWindow = showTipWindow,
    confirmRequired = confirmRequired,
    isPinned = isPinned,
    showToNewMember = showToNewMember,
)
