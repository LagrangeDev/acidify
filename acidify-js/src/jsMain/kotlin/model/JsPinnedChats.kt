package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.PinnedChats

@JsExport
@JsName("PinnedChats")
public class JsPinnedChats internal constructor(
    public val friendUins: Array<Long>,
    public val groupUins: Array<Long>,
)

internal fun PinnedChats.toJs(): JsPinnedChats = JsPinnedChats(
    friendUins = friendUins.toTypedArray(),
    groupUins = groupUins.toTypedArray(),
)
