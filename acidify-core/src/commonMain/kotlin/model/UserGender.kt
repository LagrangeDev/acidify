package org.ntqqrev.acidify.model

/**
 * User gender enumeration.
 */
public enum class UserGender(public val value: Int) {
    /** Not set. */
    UNSET(0),

    /** Male. */
    MALE(1),

    /** Female. */
    FEMALE(2),

    /** Unknown. */
    UNKNOWN(255),
    ;

    public companion object {
        public fun from(value: Int): UserGender =
            entries.firstOrNull { it.value == value } ?: UNKNOWN
    }
}
