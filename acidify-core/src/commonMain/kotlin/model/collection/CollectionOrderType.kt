package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

/**
 * Ordering direction for `GetCollectionList` (`cmd 20000`).
 */
@Serializable
public enum class CollectionOrderType(public val rawValue: Int) {
    /** Pull newer items starting from a known top timestamp. */
    ASCENDING(0),

    /** Pull items from newest to oldest (`startTime = -1L` for the first page). */
    DESCENDING(2),
}
