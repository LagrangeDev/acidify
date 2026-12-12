package org.ntqqrev.acidify.js.spi

@JsExport
@JsName("SignResult")
public class JsSignResult(
    public val sign: ByteArray,
    public val token: ByteArray,
    public val extra: ByteArray,
)
