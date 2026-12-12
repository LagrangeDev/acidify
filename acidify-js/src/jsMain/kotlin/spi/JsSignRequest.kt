package org.ntqqrev.acidify.js.spi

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
