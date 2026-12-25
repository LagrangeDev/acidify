package org.ntqqrev.acidify.spi

/**
 * Pluggable uin <-> uid mapping provider.
 */
public interface IdentityResolver {
    public suspend fun resolveUid(uin: Long, groupHint: Long? = null): String?
    public suspend fun resolveUin(uid: String): Long?
    public suspend fun record(uin: Long, uid: String)

    public suspend fun recordAll(pairs: Collection<Pair<Long, String>>) {
        for ([uin, uid] in pairs) {
            if (uin > 0L && uid.isNotEmpty()) {
                record(uin, uid)
            }
        }
    }
}
