package org.ntqqrev.acidify.spi

import org.ntqqrev.acidify.model.face.FaceDetail

/**
 * Supplies system face metadata when building outgoing face segments, without requiring
 * the core client to own a background face-refresh timer.
 */
public fun interface FaceDetailProvider {
    public suspend fun getFaceDetail(faceId: String): FaceDetail?

    public companion object {
        public val Noop: FaceDetailProvider = FaceDetailProvider { null }
    }
}
