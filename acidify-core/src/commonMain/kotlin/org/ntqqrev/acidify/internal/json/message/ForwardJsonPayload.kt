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
    val desc: String = "[聊天记录]", // 怎么还能有协议端发合并转发的时候缺个字段的, 见了鬼了
    val extra: JsonElement = JsonPrimitive(""),
    val prompt: String = "",
    val ver: String = "0.0.0.5",
    val view: String = "contact",
) {
    @Serializable
    class Meta(
        val detail: Detail = Detail(),
    ) {
        @Serializable
        class Detail(
            val news: List<NewsItem> = emptyList(),
            val resid: String = "",
            val source: String = "",
            val summary: String = "",
            val uniseq: String = "",
        ) {
            @Serializable
            class NewsItem(
                val text: String = "",
            )
        }
    }
}