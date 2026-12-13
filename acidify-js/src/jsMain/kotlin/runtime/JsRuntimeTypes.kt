package org.ntqqrev.acidify.js.runtime

@JsExport
@JsName("StringEntry")
public class JsStringEntry(
    public val key: String,
    public val value: String,
)

@JsExport
@JsName("Pair")
public class JsPair<out A, out B>(
    public val first: A,
    public val second: B,
)
