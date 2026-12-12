package org.ntqqrev.acidify.model

import org.ntqqrev.acidify.ProtocolKind

/**
 * Common client fingerprint contract shared across PC, Android, and Harmony protocols.
 */
public sealed interface AppInfo {
    public val protocolKind: ProtocolKind
    public val os: String
    public val vendorOs: String
    public val currentVersion: String
    public val ptVersion: String
    public val ssoVersion: Int
    public val packageName: String
    public val appId: Int
    public val subAppId: Int
    public val appClientVersion: Int
    public val qua: String

    public fun toJson(): String
}
