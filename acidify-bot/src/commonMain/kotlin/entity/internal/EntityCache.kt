package org.ntqqrev.acidify.bot.entity.internal

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class EntityCache<K, V>(
    private val fetchAll: suspend () -> Map<K, V>,
) {
    private val mutex = Mutex()
    private val updating = atomic(false)
    private val initialized = atomic(false)
    private val entries = atomic<Map<K, V>>(emptyMap())

    fun isInitialized(): Boolean = initialized.value

    fun getCached(key: K): V? = entries.value[key]

    fun getAllCached(): List<V> = entries.value.values.toList()

    suspend fun get(key: K, forceUpdate: Boolean = false): V? {
        if (forceUpdate || !initialized.value || key !in entries.value) {
            update()
        }
        return entries.value[key]
    }

    suspend fun getAll(forceUpdate: Boolean = false): List<V> {
        if (forceUpdate || !initialized.value) {
            update()
        }
        return entries.value.values.toList()
    }

    suspend fun update() {
        if (!updating.compareAndSet(expect = false, update = true)) {
            mutex.withLock { }
            return
        }
        mutex.withLock {
            try {
                val fetched = fetchAll()
                entries.value = fetched
                initialized.value = true
            } finally {
                updating.value = false
            }
        }
    }

    suspend fun refresh() {
        update()
    }

    suspend fun invalidate() {
        mutex.withLock {
            entries.value = emptyMap()
            initialized.value = false
        }
    }

    suspend fun invalidateKey(key: K) {
        mutex.withLock {
            val current = entries.value
            if (key in current) {
                entries.value = current - key
            }
        }
    }

    suspend fun mutate(key: K, transform: (V?) -> V?) {
        mutex.withLock {
            val current = entries.value
            val updated = transform(current[key])
            val next = if (updated == null) {
                current - key
            } else {
                current + (key to updated)
            }
            entries.value = next
        }
    }
}
