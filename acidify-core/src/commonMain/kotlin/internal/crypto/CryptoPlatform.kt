package org.ntqqrev.acidify.internal.crypto

/**
 * Platform-accelerated SHA-256 implemented separately for JVM/Native (`nonJsMain`)
 * and Node.js (`jsMain`).
 */
internal expect fun platformSha256(data: ByteArray): ByteArray
