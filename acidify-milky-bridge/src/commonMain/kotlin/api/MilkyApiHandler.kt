package org.ntqqrev.acidify.milky.api

import kotlinx.serialization.json.JsonElement
import org.ntqqrev.acidify.milky.MediaSourceScope
import org.ntqqrev.acidify.milky.MilkyContext

public class MilkyApiHandler<T : Any, R : Any>(
    public val path: String,
    public val transformInput: (JsonElement) -> T,
    public val transformOutput: (R) -> JsonElement,
    public val callHandler: suspend context(MediaSourceScope) MilkyContext.(payload: T) -> R,
) {
    context(ctx: MilkyContext, _: MediaSourceScope)
    public suspend fun handleRaw(input: JsonElement): JsonElement {
        val payload = transformInput(input)
        val result = callHandler(ctx, payload)
        return transformOutput(result)
    }
}
