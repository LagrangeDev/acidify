package org.ntqqrev.acidify.exception

import kotlin.js.JsExport

/**
 * 登录用户 QQ 号与预期不匹配异常
 * @property expectedUin 预期的 QQ 号
 * @property actualUin 实际检测到或登录的 QQ 号
 */
@JsExport
class UnexpectedUinException internal constructor(
    val expectedUin: Long,
    val actualUin: Long,
) : IllegalStateException(
    "实际登录的 uin $actualUin 与预期的 uin $expectedUin 不匹配"
)
