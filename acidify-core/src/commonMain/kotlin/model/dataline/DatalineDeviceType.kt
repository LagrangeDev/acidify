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
    /** "我的手机" (`terType = 1`). */
    PHONE(1, "u_rK7NMsbv2ZjEGPdCuOiCfw"),

    /** "我的Pad" (`terType = 2`). */
    PAD(2, "u_Wcc5rknRRqRO8y5gxMD6sA"),

    /** "我的电脑" (`terType = 3`). */
    PC(3, "u_l7jpPIZxQo0mzJwoEt-SKw"),

    /** Unrecognized or unspecified device terminal. */
    UNKNOWN(0, "");

    public companion object {
        public fun fromTerminalType(terminalType: Int): DatalineDeviceType = when (terminalType) {
            1 -> PHONE
            2 -> PAD
            3 -> PC
            else -> UNKNOWN
        }

        public fun fromClientType(clientType: Int): DatalineDeviceType = when (clientType) {
            1, 5, 15 -> PHONE
            2, 3, 4, 6, 7, 12 -> PAD
            8, 9, 10, 11, 13 -> PC
            else -> UNKNOWN
        }

        public fun fromAppId(appId: Int): DatalineDeviceType = when (appId) {
            1 -> PHONE
            1001 -> PAD
            else -> UNKNOWN
        }

        public fun fromVirtualUid(uid: String): DatalineDeviceType =
            entries.firstOrNull { it.virtualUid.isNotEmpty() && it.virtualUid == uid } ?: UNKNOWN
    }
}
