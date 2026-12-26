package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Result of a single-face lookup via `OidbSvcTrpcTcp.0x9155_1`.
 */
@Serializable
public data class SystemFaceDetailResult(
    public val face: FaceDetail?,
    public val needRefreshPanel: Boolean = false,
)
