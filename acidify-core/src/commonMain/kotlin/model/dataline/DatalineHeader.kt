package org.ntqqrev.acidify.model.dataline

/**
 * Routing header embedded inside a `0x211_0x7` Dataline payload (`MsgHeader`).
 */
public data class DatalineHeader(
    public val srcAppId: Int,
    public val srcInstId: Int,
    public val dstAppId: Int,
    public val dstInstId: Int,
    public val srcTerminalType: Int,
    public val dstTerminalType: Int,
    public val srcDevice: DatalineDeviceType,
    public val dstDevice: DatalineDeviceType,
)
