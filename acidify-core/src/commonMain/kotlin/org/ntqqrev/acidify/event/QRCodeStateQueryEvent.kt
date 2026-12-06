package org.ntqqrev.acidify.event

import org.ntqqrev.acidify.struct.QRCodeState
import kotlin.js.JsExport

/**
 * 二维码状态查询事件
 * @property state 二维码状态
 * @property uin 扫码用户的 QQ 号，仅在 [QRCodeState.WAITING_FOR_CONFIRMATION] 或 [QRCodeState.CONFIRMED] 且获取到用户信息时非空
 */
@JsExport
data class QRCodeStateQueryEvent internal constructor(
    val state: QRCodeState,
    val uin: Long? = null,
) : AcidifyEvent