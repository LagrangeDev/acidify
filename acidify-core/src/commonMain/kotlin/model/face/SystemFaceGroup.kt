package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * A named group of system faces within a [SystemFacePanel] (`SysEmojiGroup`).
 *
 * Time-limited / holiday groups have [groupType] == [SystemFaceGroupType.LIMITED_EMOJI]
 * with Unix timestamps in [startTime] and [endTime].
 */
@Serializable
public data class SystemFaceGroup(
    public val groupName: String,
    public val emojis: List<FaceDetail>,
    public val extButton: SystemFaceExtButton? = null,
    public val startTime: Long = 0L,
    public val endTime: Long = 0L,
    public val groupType: SystemFaceGroupType = SystemFaceGroupType.UNSPECIFIED,
)
