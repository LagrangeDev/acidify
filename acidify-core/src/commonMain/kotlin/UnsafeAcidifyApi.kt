package org.ntqqrev.acidify

/**
 * Marks low-level protocol APIs (such as sending raw SSO packets) that bypass high-level invariants.
 */
@RequiresOptIn(
    message = "This API bypasses Acidify's high-level protocol guarantees. Ensure you know what you are doing.",
    level = RequiresOptIn.Level.WARNING,
)
@Retention(AnnotationRetention.BINARY)
public annotation class UnsafeAcidifyApi
