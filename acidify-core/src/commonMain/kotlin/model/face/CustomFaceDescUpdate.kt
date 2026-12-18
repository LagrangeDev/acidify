package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Input entry for modifying a favorited custom face's remark/description.
 *
 * When [md5] is left blank, it is automatically extracted from the 7-segment [resId].
 */
@Serializable
public data class CustomFaceDescUpdate(
    public val resId: String,
    public val desc: String,
    public val md5: String = "",
)
