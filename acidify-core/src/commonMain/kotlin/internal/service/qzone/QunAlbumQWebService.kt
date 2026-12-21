package org.ntqqrev.acidify.internal.service.qzone

/**
 * Base QWeb service for NTQQ Group Album (`QunAlbum.trpc.qzone.*`) commands.
 * Unlike personal QZone (`fc-appid = "101"`), Group Album requires `fc-appid = "100"`.
 */
internal abstract class QunAlbumQWebService<T, R>(
    cmd: String,
) : QzoneQWebService<T, R>(cmd) {
    override val extInfo: Map<String, String> = QUN_ALBUM_EXT_INFO

    companion object {
        internal val QUN_ALBUM_EXT_INFO = mapOf("fc-appid" to "100")
    }
}
