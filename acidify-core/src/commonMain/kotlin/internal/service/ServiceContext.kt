package org.ntqqrev.acidify.internal.service

import org.ntqqrev.acidify.internal.context.ProtocolDriver
import org.ntqqrev.acidify.model.AppInfo
import org.ntqqrev.acidify.model.SessionStore

/**
 * Minimal read-only protocol context passed to [Service.build] and [Service.parse].
 * Keeps SSO services decoupled from high-level client orchestration, caches, and event flows.
 */
internal interface ServiceContext {
    val driver: ProtocolDriver
    val appInfo: AppInfo get() = driver.appInfo
    val session: SessionStore get() = driver.session
    val uin: Long get() = session.uin
    val uid: String get() = session.uid
}
