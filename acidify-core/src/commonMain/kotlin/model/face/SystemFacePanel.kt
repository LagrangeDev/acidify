package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * A single system face panel returned by `OidbSvcTrpcTcp.0x9154_1` (`BasePanelResult`).
 */
@Serializable
public data class SystemFacePanel(
    public val category: SystemFacePanelCategory,
    public val groups: List<SystemFaceGroup>,
    public val baseUrl: String = "",
    public val advUrl: String = "",
)
