package org.ntqqrev.acidify.model

/**
 * Group member permission role.
 */
public enum class GroupMemberRole(public val value: Int) {
    MEMBER(0),
    ADMIN(2),
    OWNER(1), // Protocol encodes OWNER as 1 and ADMIN as 2.
    ;

    public companion object {
        public fun from(value: Int): GroupMemberRole =
            entries.firstOrNull { it.value == value } ?: MEMBER
    }
}
