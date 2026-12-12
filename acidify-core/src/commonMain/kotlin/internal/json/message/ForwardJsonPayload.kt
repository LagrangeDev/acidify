package org.ntqqrev.acidify.internal.json.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
internal class ForwardJsonPayload(
    val app: String = "com.tencent.multimsg",
    val config: JsonObject = JsonObject(emptyMap()),
    val meta: Meta = Meta(),
    val desc: String = "[聊天记录]", // Fallback for clients that omit this field in forward payloads
    val extra: JsonElement = JsonPrimitive(""),
    val prompt: String = "",
    val ver: String = "0.0.0.5",
    val view: String = "contact",
) {
    @Serializable
    internal class Meta(
        val detail: Detail = Detail(),
    ) {
        @Serializable
        internal class Detail(
            val news: List<NewsItem> = emptyList(),
            val resid: String = "",
            val source: String = "",
            val summary: String = "",
            val uniseq: String = "",
        ) {
            @Serializable
            internal class NewsItem(
                val text: String = "",
            )
        }
    }
}
