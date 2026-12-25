package org.ntqqrev.acidify.model.dataline

/**
 * Own-account device category used by QQ Dataline (`0x211_0x7`, `chat_type = 8`).
 *
 * Matches NTQQ `DatalineMsgCodec::GetUidByTerType` and `GetUidByClientType`.
 */
public enum class DatalineDeviceType(
    public val terminalType: Int,
    public val virtualUid: String,
) {
    /** "我的电脑" (`terType = 1`). */
    PC(1, "u_rK7NMsbv2ZjEGPdCuOiCfw"),

    /** "我的手机" (`terType = 2`). */
    PHONE(2, "u_Wcc5rknRRqRO8y5gxMD6sA"),

    /** "我的Pad" (`terType = 3`). */
    PAD(3, "u_l7jpPIZxQo0mzJwoEt-SKw"),

    /** Unrecognized or unspecified device terminal. */
    UNKNOWN(0, "");

    internal val defaultAppId: Int
        get() = when (this) {
            PC -> 1
            PHONE, PAD -> 1001
            UNKNOWN -> 0
        }

    internal val defaultInstId: Int
        get() = when (this) {
            PC -> 1
            PHONE, PAD, UNKNOWN -> 0
        }

    public companion object {
        public fun fromTerminalType(terminalType: Int): DatalineDeviceType = when (terminalType) {
            1 -> PC
            2 -> PHONE
            3 -> PAD
            else -> UNKNOWN
        }

        public fun fromClientType(clientType: Int): DatalineDeviceType = when (clientType) {
            1, 5, 15 -> PC
            2, 3, 4, 6, 7, 12 -> PHONE
            8, 9, 10, 11, 13 -> PAD
            else -> UNKNOWN
        }

        public fun fromAppId(appId: Int): DatalineDeviceType = when (appId) {
            1 -> PC
            1001 -> PHONE
            else -> UNKNOWN
        }

        public fun fromVirtualUid(uid: String): DatalineDeviceType =
            entries.firstOrNull { it.virtualUid.isNotEmpty() && it.virtualUid == uid } ?: UNKNOWN
    }
}
