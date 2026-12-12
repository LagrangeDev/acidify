package org.ntqqrev.acidify.spi

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Pure in-memory [IdentityResolver] that never performs implicit network requests.
 */
public class InMemoryIdentityResolver : IdentityResolver {
    private val mutex = Mutex()
    private val uinToUid = mutableMapOf<Long, String>()
    private val uidToUin = mutableMapOf<String, Long>()

    override suspend fun resolveUid(uin: Long, groupHint: Long?): String? =
        mutex.withLock { uinToUid[uin] }

    override suspend fun resolveUin(uid: String): Long? =
        mutex.withLock { uidToUin[uid] }

    override suspend fun record(uin: Long, uid: String) {
        if (uin <= 0L || uid.isEmpty()) return
        mutex.withLock {
            uinToUid[uin] = uid
            uidToUin[uid] = uin
        }
    }
}
