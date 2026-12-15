package org.ntqqrev.acidify.js

import kotlinx.io.IOException
import org.ntqqrev.acidify.exception.*

@JsExport
@JsName("AcidifyErrorInfo")
public class JsAcidifyErrorInfo(
    public val kind: String,
    public val code: Int?,
    public val message: String,
    public val serviceMessage: String? = null,
)

@JsExport
@JsName("classifyError")
public fun classifyError(error: Any?): JsAcidifyErrorInfo = when (error) {
    is OnlineException -> JsAcidifyErrorInfo("online", null, error.message ?: "")
    is ServiceException -> JsAcidifyErrorInfo("service", error.retCode, error.message ?: "")
    is OidbException -> JsAcidifyErrorInfo("oidb", error.oidbResult, error.message ?: "")
    is ServiceInternalException -> JsAcidifyErrorInfo("service_internal", error.retCode, error.message ?: "", error.retMsg)
    is MessageSendException -> JsAcidifyErrorInfo("message_send", error.resultCode, error.message ?: "")
    is SessionRenewalException -> JsAcidifyErrorInfo("session_renewal", error.code, error.message ?: "")
    is UnexpectedUinException -> JsAcidifyErrorInfo("unexpected_uin", null, error.message ?: "")
    is UnstableNetworkException -> JsAcidifyErrorInfo("unstable_network", error.code, error.message ?: "")
    is WtLoginException -> JsAcidifyErrorInfo("wtlogin", error.code, error.message ?: "")
    is UrlSignException -> JsAcidifyErrorInfo("url_sign", error.code, error.message ?: "")
    is WebApiException -> JsAcidifyErrorInfo("web_api", error.statusCode, error.message ?: "")
    is IOException -> JsAcidifyErrorInfo("network", null, error.message ?: "")
    is Throwable -> JsAcidifyErrorInfo("unknown", null, error.message ?: error.toString())
    else -> JsAcidifyErrorInfo("unknown", null, error?.toString() ?: "")
}
