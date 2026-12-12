package org.ntqqrev.acidify.js.spi

import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("SignRequest")
public class JsSignRequest(
    public val uin: Long,
    public val cmd: String,
    public val seq: Int,
    public val payload: ByteArray,
    public val guid: ByteArray,
    public val version: String,
    public val qua: String,
)
