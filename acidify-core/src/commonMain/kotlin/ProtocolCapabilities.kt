package org.ntqqrev.acidify

/**
 * Declares protocol-level capabilities for the active client driver so upper layers
 * (IM UIs or bot frameworks) can branch by capability rather than concrete client type.
 */
public data class ProtocolCapabilities(
    public val kind: ProtocolKind,
    public val supportsQrLogin: Boolean,
    public val supportsPasswordLogin: Boolean,
    public val supportsEasyLogin: Boolean,
    public val supportsInfoSync: Boolean,
)
