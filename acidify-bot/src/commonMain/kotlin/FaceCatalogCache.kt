package org.ntqqrev.acidify.bot

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.model.face.FaceDetail
import org.ntqqrev.acidify.model.face.SystemFaceCatalog
import org.ntqqrev.acidify.model.face.SystemFacePullMoment
import org.ntqqrev.acidify.spi.FaceDetailProvider
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Mutex-protected in-memory [FaceDetailProvider] backed by [org.ntqqrev.acidify.api.FaceApi.fetchSystemFaceCatalog],
 * with optional periodic background refresh and single-face fallback caching.
 */
public class FaceCatalogCache(
    private val refreshInterval: Duration? = 1.hours,
) : FaceDetailProvider {
    public constructor(
        client: AcidifyClient<*>,
        refreshInterval: Duration? = 1.hours,
    ) : this(refreshInterval) {
        attach(client)
    }

    private val clientRef = atomic<AcidifyClient<*>?>(null)
    private val mutex = Mutex()
    private val updating = atomic(false)
    private val initialized = atomic(false)
    private val catalog = atomic<SystemFaceCatalog?>(null)
    private val entries = atomic<Map<String, FaceDetail>>(emptyMap())
    private val refreshJob = atomic<Job?>(null)

    public fun attach(client: AcidifyClient<*>) {
        clientRef.value = client
    }

    override suspend fun getFaceDetail(faceId: String): FaceDetail? {
        if (!initialized.value) {
            val client = clientRef.value
            if (client != null && client.connectionState.value is ConnectionState.Online) {
                try {
                    refresh()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort lazy initialization; core falls back to FetchFaceDetail if needed.
                }
            }
        }
        return entries.value[faceId]
    }

    /**
     * Fetches a single system face via `OidbSvcTrpcTcp.0x9155_1`, caches it locally, and triggers
     * a full catalog refresh with [SystemFacePullMoment.SINGLE_PULL_NOTIFY] if the server sets
     * `needRefreshPanel = true`.
     */
    public suspend fun fetchFaceDetail(faceId: String): FaceDetail? {
        val client = clientRef.value ?: return null
        val result = client.faces.fetchSystemFaceDetail(faceId)
        val face = result.face
        if (face != null) {
            mutex.withLock {
                entries.value = entries.value + (face.qSid to face)
            }
        }
        if (result.needRefreshPanel) {
            try {
                refresh(pullMoment = SystemFacePullMoment.SINGLE_PULL_NOTIFY)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                client.createLogger("FaceCatalogCache").w(e) {
                    "Failed to refresh system face catalog after needRefreshPanel hint"
                }
            }
        }
        return face
    }

    public suspend fun getCatalog(forceUpdate: Boolean = false): SystemFaceCatalog? {
        if (forceUpdate || !initialized.value) {
            refresh()
        }
        return catalog.value
    }

    public suspend fun getAll(forceUpdate: Boolean = false): List<FaceDetail> {
        if (forceUpdate || !initialized.value) {
            refresh()
        }
        return entries.value.values.toList()
    }

    public suspend fun getMap(forceUpdate: Boolean = false): Map<String, FaceDetail> {
        if (forceUpdate || !initialized.value) {
            refresh()
        }
        return entries.value
    }

    public suspend fun refresh(
        pullMoment: SystemFacePullMoment = SystemFacePullMoment.REINSTALL,
        pullType: Int = 7,
        expKey: String? = null,
    ) {
        val client = clientRef.value ?: return
        if (!updating.compareAndSet(expect = false, update = true)) {
            mutex.withLock { }
            return
        }
        mutex.withLock {
            try {
                val fetched = client.faces.fetchSystemFaceCatalog(
                    pullMoment = pullMoment,
                    pullType = pullType,
                    expKey = expKey,
                )
                val mapped = fetched.allFaces().associateBy { it.qSid }
                catalog.value = fetched
                entries.value = mapped
                initialized.value = true
            } finally {
                updating.value = false
            }
        }
    }

    public fun start(scope: CoroutineScope) {
        val interval = refreshInterval ?: return
        if (interval <= Duration.ZERO) return
        if (refreshJob.value?.isActive == true) return
        val job = scope.launch {
            while (isActive) {
                delay(interval)
                val client = clientRef.value ?: continue
                if (client.connectionState.value is ConnectionState.Online) {
                    try {
                        refresh()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        client.createLogger("FaceCatalogCache").w(e) { "Failed to refresh system faces" }
                    }
                }
            }
        }
        refreshJob.getAndSet(job)?.cancel()
    }

    public fun stop() {
        refreshJob.getAndSet(null)?.cancel()
    }

    internal suspend fun warmUp() {
        val client = clientRef.value ?: return
        try {
            refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            client.createLogger("FaceCatalogCache").w(e) { "Failed to warm up system faces" }
        }
    }
}
