package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Result returned after adding an image to the account's favorited custom faces.
 */
@Serializable
public data class AddCustomFaceResult(
    public val resId: String,
    public val alreadyExists: Boolean,
)
