package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Optional extension button metadata attached to a [SystemFaceGroup] (`ExtButtonInfo`).
 */
@Serializable
public data class SystemFaceExtButton(
    public val enableButton: Boolean = false,
    public val iconUrl: String = "",
    public val iconScheme: String = "",
    public val maxLineLength: Int = 0,
)
