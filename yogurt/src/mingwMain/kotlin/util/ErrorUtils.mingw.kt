package org.ntqqrev.yogurt.util

import io.ktor.utils.io.errors.*

actual fun Throwable.isCausedByAddrInUse(): Boolean {
    if (this is PosixException.PosixErrnoException && errno == 10048) return true
    return cause?.isCausedByAddrInUse() ?: false
}
