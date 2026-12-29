@file:OptIn(UnsafeAcidifyApi::class)

package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.UnsafeAcidifyApi
import org.ntqqrev.acidify.api.AndroidAuthApi
import org.ntqqrev.acidify.api.AuthApi
import org.ntqqrev.acidify.api.PcAuthApi
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.model.RawSsoPacket
import org.ntqqrev.acidify.model.SsoEncryptType
import org.ntqqrev.acidify.model.SsoRequestType
import org.ntqqrev.acidify.model.SsoResponse
import org.ntqqrev.acidify.model.face.FaceDetail
import kotlin.reflect.KClass

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
internal annotation class GenerateJsBindings(
    val client: KClass<*>,
    val extraApis: Array<KClass<*>> = [],
    val extraOutputTypes: Array<KClass<*>> = [],
    val extraInputTypes: Array<KClass<*>> = [],
)

@GenerateJsBindings(
    client = AcidifyClient::class,
    extraApis = [
        AuthApi::class,
        PcAuthApi::class,
        AndroidAuthApi::class,
    ],
    extraOutputTypes = [
        ProtocolEvent::class,
        ConnectionState::class,
        ProtocolCapabilities::class,
        RawSsoPacket::class,
        SsoResponse::class,
    ],
    extraInputTypes = [
        FaceDetail::class,
        SsoRequestType::class,
        SsoEncryptType::class,
    ],
)
internal object JsBindingsSpec
