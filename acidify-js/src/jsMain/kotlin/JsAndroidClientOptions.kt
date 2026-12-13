package org.ntqqrev.acidify.js

import kotlinx.js.JsPlainObject
import org.ntqqrev.acidify.js.spi.JsAndroidSignProvider
import org.ntqqrev.acidify.js.spi.JsFaceDetailProvider
import org.ntqqrev.acidify.js.spi.JsIdentityResolver

@JsExport
@JsPlainObject
@JsName("AndroidClientOptions")
public external interface JsAndroidClientOptions {
    public val appInfoJson: String
    public val sessionJson: String?
    public val uin: Long?
    public val password: String?
    public val signProvider: JsAndroidSignProvider
    public val scope: JsCoroutineScope
    public val identityResolver: JsIdentityResolver?
    public val faceDetailProvider: JsFaceDetailProvider?
    public val minLogLevel: String?
    public val onLog: ((String, String, String, String?) -> Unit)?
}
