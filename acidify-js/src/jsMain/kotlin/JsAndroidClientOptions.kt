package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.js.spi.JsAndroidSignProvider
import org.ntqqrev.acidify.js.spi.JsIdentityResolver
import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("AndroidClientOptions")
public external interface JsAndroidClientOptions {
    public val appInfoJson: String
    public val sessionJson: String?
    public val uin: Long?
    public val password: String?
    public val signProvider: JsAndroidSignProvider
    public val scope: JsCoroutineScope
    public val identityResolver: JsIdentityResolver?
}
