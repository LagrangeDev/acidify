package org.ntqqrev.acidify.internal.crypto.hash

internal actual fun createMd5Stream(): HashStream = PureMd5HashStream()

internal actual fun createSha1Stream(): HashStream = PureSha1HashStream()

internal actual fun md5Hash(data: ByteArray): ByteArray = MD5.hash(data)

internal actual fun sha1Hash(data: ByteArray): ByteArray = SHA1.hash(data)
