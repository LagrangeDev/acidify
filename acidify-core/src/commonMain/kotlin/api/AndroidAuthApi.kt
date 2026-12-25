package org.ntqqrev.acidify.api

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.context.AndroidProtocolDriver
import org.ntqqrev.acidify.internal.crypto.pow.POW
import org.ntqqrev.acidify.internal.crypto.tea.TEA
import org.ntqqrev.acidify.internal.proto.system.AndroidThirdPartyLoginResponse
import org.ntqqrev.acidify.internal.service.system.AndroidOnline
import org.ntqqrev.acidify.internal.service.system.Offline
import org.ntqqrev.acidify.internal.service.system.WtLogin
import org.ntqqrev.acidify.internal.util.Prefix
import org.ntqqrev.acidify.internal.util.parseTlv
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.reader
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore

/**
 * Step-driven authentication primitives for Android / Harmony accounts.
 */
public class AndroidAuthApi internal constructor(
    private val client: AcidifyClient<*>,
) : AuthApi {
    private val androidDriver: AndroidProtocolDriver
        get() = client.driver as AndroidProtocolDriver

    private val androidAppInfo: AndroidAppInfo
        get() = androidDriver.appInfo

    private val androidSession: AndroidSessionStore
        get() = androidDriver.session

    public suspend fun startPasswordLogin(): PasswordLoginStep {
        val resp = client.callService(
            WtLogin.AndroidLogin.Tgtgt,
            WtLogin.AndroidLogin.Tgtgt.Req(
                energy = getEnergyFor(WtLogin.AndroidLogin.Tgtgt),
                debugXwid = getDebugXwidFor(WtLogin.AndroidLogin.Tgtgt),
            ),
            authenticating = true,
        )
        return interpretResponse(resp)
    }

    public suspend fun submitCaptcha(ticket: String): PasswordLoginStep {
        val resp = client.callService(
            WtLogin.AndroidLogin.SubmitCaptchaTicket,
            WtLogin.AndroidLogin.SubmitCaptchaTicket.Req(
                energy = getEnergyFor(WtLogin.AndroidLogin.SubmitCaptchaTicket),
                debugXwid = getDebugXwidFor(WtLogin.AndroidLogin.SubmitCaptchaTicket),
                ticket = ticket,
            ),
            authenticating = true,
        )
        return interpretResponse(resp)
    }

    public suspend fun requestSmsCode(): PasswordLoginStep {
        val resp = client.callService(
            WtLogin.AndroidLogin.FetchSMSCode,
            WtLogin.AndroidLogin.FetchSMSCode.Req(
                debugXwid = getDebugXwidFor(WtLogin.AndroidLogin.FetchSMSCode),
            ),
            authenticating = true,
        )
        return interpretResponse(resp)
    }

    public suspend fun submitSmsCode(smsCode: String): PasswordLoginStep {
        val resp = if (smsCode.isNotEmpty()) {
            client.callService(
                WtLogin.AndroidLogin.SubmitSMSCode,
                WtLogin.AndroidLogin.SubmitSMSCode.Req(
                    energy = getEnergyFor(WtLogin.AndroidLogin.SubmitSMSCode),
                    debugXwid = getDebugXwidFor(WtLogin.AndroidLogin.SubmitSMSCode),
                    smsCode = smsCode,
                ),
                authenticating = true,
            )
        } else {
            client.callService(
                WtLogin.AndroidLogin.Tgtgt,
                WtLogin.AndroidLogin.Tgtgt.Req(
                    energy = getEnergyFor(WtLogin.AndroidLogin.Tgtgt),
                    debugXwid = getDebugXwidFor(WtLogin.AndroidLogin.Tgtgt),
                ),
                authenticating = true,
            )
        }
        return interpretResponse(resp)
    }

    override suspend fun online() {
        client.callService(AndroidOnline)
        client.markOnline()
    }

    override suspend fun offline() {
        try {
            client.stopHeartbeat()
            client.callService(Offline, Offline.Req(userTrigger = true))
        } finally {
            withContext(NonCancellable) {
                client.markOffline()
            }
        }
    }

    private suspend fun interpretResponse(resp: WtLogin.AndroidLogin.Resp): PasswordLoginStep =
        when (resp.state.toInt()) {
            0 -> {
                commitLoginTlvs(resp.tlvPack)
                PasswordLoginStep.Success(androidSession)
            }

            2 -> {
                resp.tlvPack[0x104u]?.let { androidSession.state.tlv104 = it }
                resp.tlvPack[0x546u]?.let { androidSession.state.tlv547 = POW.generateTlv547(it) }
                val captchaUrl = resp.tlvPack[0x192u]?.decodeToString().orEmpty()
                PasswordLoginStep.NeedCaptcha(captchaUrl)
            }

            160 -> {
                resp.tlvPack[0x104u]?.let { androidSession.state.tlv104 = it }
                val [countryCode, phone, smsUrl] = resp.readSmsInfo()
                PasswordLoginStep.NeedSms(countryCode, phone, smsUrl)
            }

            239 -> {
                resp.tlvPack[0x104u]?.let { androidSession.state.tlv104 = it }
                resp.tlvPack[0x174u]?.let { androidSession.state.tlv174 = it }
                val [countryCode, phone, smsUrl] = resp.readSmsInfo()
                PasswordLoginStep.NeedDeviceLock(countryCode, phone, smsUrl)
            }

            else -> PasswordLoginStep.Failed(state = resp.state.toInt())
        }

    private suspend fun commitLoginTlvs(tlvPack: Map<UShort, ByteArray>) {
        val internalTlvPack = TEA.decrypt(tlvPack[0x119u]!!, androidSession.wloginSigs.tgtgtKey).parseTlv()
        withContext(NonCancellable) {
            androidSession.apply {
                internalTlvPack[0x103u]?.let { wloginSigs.stWeb = it }
                internalTlvPack[0x143u]?.let { wloginSigs.d2 = it }
                internalTlvPack[0x108u]?.let { wloginSigs.ksid = it }
                internalTlvPack[0x10Au]?.let { wloginSigs.a2 = it }
                internalTlvPack[0x10Cu]?.let { wloginSigs.a1Key = it }
                internalTlvPack[0x10Du]?.let { wloginSigs.a2Key = it }
                internalTlvPack[0x10Eu]?.let { wloginSigs.stKey = it }
                internalTlvPack[0x114u]?.let { wloginSigs.st = it }
                internalTlvPack[0x120u]?.let { wloginSigs.sKey = it }
                internalTlvPack[0x133u]?.let { wloginSigs.wtSessionTicket = it }
                internalTlvPack[0x134u]?.let { wloginSigs.wtSessionTicketKey = it }
                internalTlvPack[0x305u]?.let { wloginSigs.d2Key = it }
                internalTlvPack[0x106u]?.let { wloginSigs.a1 = it }
                internalTlvPack[0x16Au]?.let { wloginSigs.noPicSig = it }
                internalTlvPack[0x16Du]?.let { wloginSigs.superKey = it }
                internalTlvPack[0x512u]?.let { raw ->
                    val map = mutableMapOf<String, String>()
                    val reader = raw.reader()
                    val domainCount = reader.readUShort().toInt()
                    repeat(domainCount) {
                        val domain = reader.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                        val key = reader.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                        reader.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY) // pt4Token
                        map[domain] = key
                    }
                    wloginSigs.psKey = map
                }
                internalTlvPack[0x543u]?.let { raw ->
                    uid = raw.pbDecode<AndroidThirdPartyLoginResponse>().commonInfo.rspNT.uid
                }
            }
            client.emitSessionUpdated()
        }
    }

    private suspend fun getEnergyFor(service: WtLogin.AndroidLogin<*>): ByteArray =
        androidDriver.signProvider.energy(
            uin = androidSession.uin,
            data = "${service.wtLoginSubCmd.toString(16)}_${service.internalCmd.toString(16)}",
            guid = androidSession.guid.toHexString(),
            ver = androidAppInfo.sdkInfo.sdkVersion,
            version = androidAppInfo.ptVersion,
            qua = androidAppInfo.qua,
        )

    private suspend fun getDebugXwidFor(service: WtLogin.AndroidLogin<*>): ByteArray =
        androidDriver.signProvider.debugXwid(
            uin = androidSession.uin,
            data = "${service.wtLoginSubCmd.toString(16)}_${service.internalCmd.toString(16)}",
            guid = androidSession.guid.toHexString(),
            version = androidAppInfo.ptVersion,
            qua = androidAppInfo.qua,
        )
}
