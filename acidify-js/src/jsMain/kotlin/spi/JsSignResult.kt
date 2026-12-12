package org.ntqqrev.acidify.js.spi

import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("SignResult")
public class JsSignResult(
    public val sign: ByteArray,
    public val token: ByteArray,
    public val extra: ByteArray,
)
