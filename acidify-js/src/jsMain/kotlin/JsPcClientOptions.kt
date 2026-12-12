package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.js.spi.JsIdentityResolver
import org.ntqqrev.acidify.js.spi.JsSignProvider
import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("PcClientOptions")
public external interface JsPcClientOptions {
    public val appInfoJson: String
    public val sessionJson: String?
    public val signProvider: JsSignProvider
    public val scope: JsCoroutineScope
    public val identityResolver: JsIdentityResolver?
}
