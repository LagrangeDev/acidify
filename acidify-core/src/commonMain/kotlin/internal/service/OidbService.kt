package org.ntqqrev.acidify.internal.service

import org.ntqqrev.acidify.exception.OidbException
import org.ntqqrev.acidify.internal.proto.oidb.Oidb
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal abstract class OidbService<T, R>(
    val oidbCommand: Int,
    val oidbService: Int,
    val isReserved: Boolean = false,
) : Service<T, R>("OidbSvcTrpcTcp.0x${oidbCommand.toString(16)}_$oidbService") {
    abstract fun buildOidb(ctx: ServiceContext, payload: T): ByteArray
    abstract fun parseOidb(ctx: ServiceContext, payload: ByteArray): R

    override fun build(ctx: ServiceContext, payload: T): ByteArray = Oidb(
        command = oidbCommand,
        service = oidbService,
        body = buildOidb(ctx, payload),
        reserved = isReserved,
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): R {
        val response = payload.pbDecode<Oidb>()
        if (response.result != 0) {
            throw OidbException(oidbCommand, oidbService, response.result, response.message)
        }
        return parseOidb(ctx, response.body)
    }
}

internal abstract class NoInputOidbService<R>(
    oidbCmd: Int,
    oidbSubCmd: Int,
    useReserved: Boolean = false,
) : OidbService<Unit, R>(oidbCmd, oidbSubCmd, useReserved)

internal abstract class NoOutputOidbService<T>(
    oidbCmd: Int,
    oidbSubCmd: Int,
    useReserved: Boolean = false,
) : OidbService<T, Unit>(oidbCmd, oidbSubCmd, useReserved) {
    override fun parseOidb(ctx: ServiceContext, payload: ByteArray) = Unit
}
