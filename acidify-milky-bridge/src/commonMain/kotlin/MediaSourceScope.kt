package org.ntqqrev.acidify.milky

import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.loop
import org.ntqqrev.acidify.spi.MediaSource

public class MediaSourceScope(
    private val onDisposeFailure: (source: MediaSource, exception: Exception) -> Unit = { _, _ -> },
) {
    // Segments may be transformed concurrently; null means the scope has been disposed.
    private val trackedSources = atomic<List<MediaSource>?>(emptyList())

    public fun <T : MediaSource> track(source: T): T {
        trackedSources.loop { current ->
            if (current == null) {
                // Late arrivals would otherwise never be released.
                disposeSafely(source)
                return source
            }
            if (trackedSources.compareAndSet(current, current + source)) return source
        }
    }

    public fun disposeAll() {
        trackedSources.getAndSet(null)?.forEach(::disposeSafely)
    }

    private fun disposeSafely(source: MediaSource) {
        try {
            source.dispose()
        } catch (e: Exception) {
            onDisposeFailure(source, e)
        }
    }
}

public suspend inline fun <R> withMediaSourceScope(
    noinline onDisposeFailure: (source: MediaSource, exception: Exception) -> Unit = { _, _ -> },
    block: context(MediaSourceScope) () -> R,
): R {
    val scope = MediaSourceScope(onDisposeFailure)
    try {
        return context(scope) {
            block()
        }
    } finally {
        scope.disposeAll()
    }
}

context(scope: MediaSourceScope)
public inline fun <T : MediaSource> tracked(block: () -> T): T =
    scope.track(block())
