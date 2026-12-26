package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Full structured system face catalog returned by `OidbSvcTrpcTcp.0x9154_1`.
 */
@Serializable
public data class SystemFaceCatalog(
    public val normalPanel: SystemFacePanel,
    public val superPanel: SystemFacePanel,
    public val redHeartPanel: SystemFacePanel,
) {
    /**
     * Flattens all [FaceDetail] entries across [SystemFaceCatalog.normalPanel],
     * [SystemFaceCatalog.superPanel], and [SystemFaceCatalog.redHeartPanel].
     */
    public fun allFaces(): List<FaceDetail> = buildList {
        normalPanel.groups.flatMapTo(this) { it.emojis }
        superPanel.groups.flatMapTo(this) { it.emojis }
        redHeartPanel.groups.flatMapTo(this) { it.emojis }
    }
}
