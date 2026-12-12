package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.crypto.aes.AesGcmProvider
import org.ntqqrev.acidify.internal.proto.login.*
import org.ntqqrev.acidify.internal.service.EncryptType
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.PcSessionStore

internal abstract class NTLogin<T, R>(cmd: String) : Service<T, R>(cmd) {
    override val ssoEncryptType: EncryptType = EncryptType.WithEmptyKey

    final override fun build(ctx: ServiceContext, payload: T): ByteArray {
        val driver = ctx.driver
        val sessionTicket = requireNotNull(driver.ntLoginSessionTicket) {
            "NTLogin session ticket is not initialized"
        }
        val sessionKey = requireNotNull(driver.ntLoginSessionKey) {
            "NTLogin session key is not initialized"
        }
        val common = NTLoginCommon(
            head = NTLoginHead(
                userInfo = NTLoginUserInfo(account = ctx.uin.toString()),
                clientInfo = NTLoginClientInfo(
                    deviceType = driver.ntLoginDeviceType,
                    deviceName = ctx.session.deviceName,
                    platform = driver.ntLoginPlatform,
                    guid = ctx.session.guid,
                ),
                appInfo = NTLoginAppInfo(
                    version = driver.ntLoginVersion,
                    appId = ctx.appInfo.appId,
                    appName = ctx.appInfo.packageName,
                    qua = ctx.appInfo.qua,
                ),
                cookie = NTLoginCookie(
                    cookieContent = driver.ntLoginCookie.orEmpty(),
                ),
                sdkInfo = NTLoginSdkInfo(version = 1u),
            ),
            body = buildBody(ctx, payload),
        )
        return NTLoginForwardRequest(
            sessionTicket = sessionTicket,
            buffer = AesGcmProvider.encrypt(common.pbEncode(), sessionKey),
            type = 1u,
        ).pbEncode()
    }

    final override fun parse(ctx: ServiceContext, payload: ByteArray): R {
        val driver = ctx.driver
        val sessionKey = requireNotNull(driver.ntLoginSessionKey) {
            "NTLogin session key is not initialized"
        }
        val forward = payload.pbDecode<NTLoginForwardRequest>()
        val common = AesGcmProvider.decrypt(forward.buffer, sessionKey)
            .pbDecode<NTLoginCommon>()
        common.head.cookie.cookieContent.takeIf(String::isNotEmpty)?.let {
            driver.ntLoginCookie = it
        }
        return parseBody(ctx, common)
    }

    protected abstract fun buildBody(ctx: ServiceContext, payload: T): ByteArray

    protected abstract fun parseBody(ctx: ServiceContext, payload: NTLoginCommon): R

    object EasyLogin : NTLogin<Unit, EasyLogin.Result>("trpc.login.ecdh.EcdhService.SsoNTLoginEasyLogin") {
        private const val UNUSUAL_DEVICE = 140022011uL

        sealed class Result {
            class Success(val tickets: NTLoginTickets) : Result()
            class UnusualDevice(val unusualSig: ByteArray) : Result()
            class Failure(val error: NTLoginErrorInfo) : Result()
        }

        override fun buildBody(ctx: ServiceContext, payload: Unit): ByteArray {
            val session = ctx.session as PcSessionStore
            require(session.encryptedA1.isNotEmpty()) { "A1 is not initialized" }
            return NTLoginEasyLoginReqBody(session.encryptedA1).pbEncode()
        }

        override fun parseBody(ctx: ServiceContext, payload: NTLoginCommon): Result {
            val error = payload.head.errorInfo ?: NTLoginErrorInfo()
            if (error.errCode == 0uL) {
                val response = payload.body.pbDecode<NTLoginEasyLoginRspBody>()
                return Result.Success(response.tickets)
            }
            if (error.errCode == UNUSUAL_DEVICE) {
                val response = payload.body.pbDecode<NTLoginEasyLoginRspBody>()
                val unusualSig = response.secProtect.unusualDeviceCheckSig
                if (unusualSig.isNotEmpty()) return Result.UnusualDevice(unusualSig)
            }
            return Result.Failure(error)
        }
    }

    object UnusualEasyLogin :
        NTLogin<Unit, UnusualEasyLogin.Result>("trpc.login.ecdh.EcdhService.SsoNTLoginEasyLoginUnusualDevice") {
        sealed class Result {
            class Success(val tickets: NTLoginTickets) : Result()
            class Failure(val error: NTLoginErrorInfo) : Result()
        }

        override fun buildBody(ctx: ServiceContext, payload: Unit): ByteArray {
            val session = ctx.session as PcSessionStore
            require(session.encryptedA1.isNotEmpty()) { "A1 is not initialized" }
            return NTLoginEasyLoginUnusualDeviceReqBody(a1 = session.encryptedA1).pbEncode()
        }

        override fun parseBody(ctx: ServiceContext, payload: NTLoginCommon): Result {
            val error = payload.head.errorInfo ?: NTLoginErrorInfo()
            if (error.errCode != 0uL) return Result.Failure(error)
            val response = payload.body.pbDecode<NTLoginEasyLoginUnusualDeviceRspBody>()
            return Result.Success(response.tickets)
        }
    }
}
