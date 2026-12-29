package org.ntqqrev.acidify.model

/**
 * Group member level title table (new Lv1~100 tier titles) and chat display flags.
 */
public data class GroupMemberLevelInfo(
    public val groupUin: Long,
    public val levelNameSeq: Int,
    public val levelNames: List<LevelName>,
    public val sysShowFlag: Int,
    public val userShowFlag: Int,
    public val userShowFlagNew: Int,
    public val showTitle: Boolean,
    public val showLevel: Boolean,
    public val displayMode: DisplayMode,
) {
    /**
     * A single tier entry in the Lv1~100 group level title table.
     */
    public data class LevelName(
        public val level: Int,
        public val name: String,
    )

    /**
     * Group chat display mode for member level and level title badges,
     * derived from `userShowFlag` (title) and `userShowFlagNew` (level, inverted).
     */
    public enum class DisplayMode {
        /** Hide both level and title (`userShowFlag == 0`, `userShowFlagNew != 0`). */
        NONE,

        /** Show numeric level only (`userShowFlag == 0`, `userShowFlagNew == 0`). */
        LEVEL_ONLY,

        /** Show level title only (`userShowFlag != 0`, `userShowFlagNew != 0`). */
        TITLE_ONLY,

        /** Show both numeric level and title (`userShowFlag != 0`, `userShowFlagNew == 0`). */
        LEVEL_AND_TITLE,
    }
}
