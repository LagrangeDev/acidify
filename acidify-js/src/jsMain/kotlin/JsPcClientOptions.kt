package org.ntqqrev.acidify.js

import kotlinx.js.JsPlainObject
import org.ntqqrev.acidify.js.spi.JsFaceDetailProvider
import org.ntqqrev.acidify.js.spi.JsIdentityResolver
import org.ntqqrev.acidify.js.spi.JsSignProvider

@JsExport
@JsPlainObject
@JsName("PcClientOptions")
public external interface JsPcClientOptions {
    public val appInfoJson: String
    public val sessionJson: String?
    public val signProvider: JsSignProvider
    public val scope: JsCoroutineScope
    public val identityResolver: JsIdentityResolver?
    public val faceDetailProvider: JsFaceDetailProvider?
    public val minLogLevel: String?
    public val onLog: ((String, String, String, String?) -> Unit)?
}
