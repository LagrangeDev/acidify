package org.ntqqrev.acidify.bot.entity.internal

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class EntityCache<K, V>(
    private val fetchAll: suspend () -> Map<K, V>,
) {
    private val mutex = Mutex()
    private val updating = atomic(false)
    private var entries: Map<K, V> = emptyMap()

    fun getCached(key: K): V? = entries[key]

    suspend fun get(key: K, forceUpdate: Boolean = false): V? {
        if (forceUpdate || key !in entries) {
            refresh()
        }
        return entries[key]
    }

    suspend fun getAll(forceUpdate: Boolean = false): List<V> {
        if (forceUpdate || entries.isEmpty()) {
            refresh()
        }
        return entries.values.toList()
    }

    suspend fun refresh() {
        if (!updating.compareAndSet(expect = false, update = true)) {
            mutex.withLock { }
            return
        }
        mutex.withLock {
            try {
                entries = fetchAll()
            } finally {
                updating.value = false
            }
        }
    }
}
