package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AppInfo
import org.ntqqrev.acidify.model.PcAppInfo

@JsExport
@JsName("BundledAppInfo")
public class JsBundledAppInfo(
    public val id: String,
    public val os: String,
    public val currentVersion: String,
    public val qua: String,
    public val subAppId: Int,
    public val json: String,
)

@JsExport
@JsName("BundledAppInfos")
public class JsBundledAppInfos private constructor() {
    public companion object {
        @JsStatic
        public fun defaultPcId(): String = PcAppInfo.Bundled.all.entries
            .firstOrNull { it.value == PcAppInfo.Bundled.Linux }
            ?.key
            ?: PcAppInfo.Bundled.all.keys.first()

        @JsStatic
        public fun pc(): Array<JsBundledAppInfo> = PcAppInfo.Bundled.all.entries
            .map { (id, info) -> info.toBundled(id) }
            .toTypedArray()

        @JsStatic
        public fun pcById(id: String): JsBundledAppInfo? = PcAppInfo.Bundled.all[id]?.toBundled(id)

        @JsStatic
        public fun android(): Array<JsBundledAppInfo> = AndroidAppInfo.Bundled.all.entries
            .map { (id, info) -> info.toBundled(id) }
            .toTypedArray()

        @JsStatic
        public fun androidById(id: String): JsBundledAppInfo? = AndroidAppInfo.Bundled.all[id]?.toBundled(id)
    }
}

private fun AppInfo.toBundled(id: String): JsBundledAppInfo = JsBundledAppInfo(
    id = id,
    os = os,
    currentVersion = currentVersion,
    qua = qua,
    subAppId = subAppId,
    json = toJson(),
)
