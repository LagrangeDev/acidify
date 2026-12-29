package org.ntqqrev.acidify.js

import kotlinx.js.JsPlainObject
import org.ntqqrev.acidify.js.generated.JsSsoEncryptType
import org.ntqqrev.acidify.js.generated.JsSsoRequestType

@JsExport
@JsPlainObject
@JsName("SendPacketOptions")
public external interface JsSendPacketOptions {
    public val timeoutMillis: Int?
    public val requestType: JsSsoRequestType?
    public val encryptType: JsSsoEncryptType?
    public val authenticating: Boolean?
    public val ssoReservedMsgType: Int?
}
