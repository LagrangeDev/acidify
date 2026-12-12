package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.ProtocolCapabilities
import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("ProtocolCapabilities")
public class JsProtocolCapabilities internal constructor(
    public val kind: String,
    public val supportsQrLogin: Boolean,
    public val supportsPasswordLogin: Boolean,
    public val supportsEasyLogin: Boolean,
    public val supportsInfoSync: Boolean,
) {
    internal constructor(capabilities: ProtocolCapabilities) : this(
        kind = capabilities.kind.name.lowercase(),
        supportsQrLogin = capabilities.supportsQrLogin,
        supportsPasswordLogin = capabilities.supportsPasswordLogin,
        supportsEasyLogin = capabilities.supportsEasyLogin,
        supportsInfoSync = capabilities.supportsInfoSync,
    )
}
