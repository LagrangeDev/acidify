package org.ntqqrev.acidify.bot

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.spi.IdentityResolver
import org.ntqqrev.acidify.spi.InMemoryIdentityResolver

/**
 * Convenience [IdentityResolver] for bots that lazily falls back to fetching friends
 * or group members when a uid is missing from memory.
 */
public class AutoFetchIdentityResolver(
    private val delegate: IdentityResolver = InMemoryIdentityResolver(),
) : IdentityResolver by delegate {
    internal lateinit var client: AcidifyClient<*>

    override suspend fun resolveUid(uin: Long, groupHint: Long?): String? {
        delegate.resolveUid(uin, groupHint)?.let { return it }
        if (!::client.isInitialized) return null

        val pairs = if (groupHint != null) {
            client.groups.fetchMembers(groupHint).map { it.uin to it.uid }
        } else {
            client.contacts.fetchFriends().map { it.uin to it.uid }
        }
        delegate.recordAll(pairs)
        return delegate.resolveUid(uin, groupHint)
    }
}
