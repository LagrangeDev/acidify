package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.message.media.FetchHighwayInfoReq
import org.ntqqrev.acidify.internal.proto.message.media.FetchHighwayInfoResp
import org.ntqqrev.acidify.internal.service.NoInputService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.toIpString

internal object FetchHighwayInfo : NoInputService<FetchHighwayInfo.Resp>("HttpConn.0x6ff_501") {
    class Resp(
        val sigSession: ByteArray,
        val servers: Map<Int, List<Pair<String, Int>>>,
    )

    override fun build(ctx: ServiceContext, payload: Unit): ByteArray = FetchHighwayInfoReq(
        reqBody = FetchHighwayInfoReq.SubCmd0x501ReqBody(
            uin = ctx.uin,
            idcId = 0,
            appid = 16,
            loginSigType = 1,
            loginSigTicket = ctx.session.a2,
            requestFlag = 3,
            serviceTypes = listOf(1, 5, 10, 21),
            bid = 2,
            term = 9,
            plat = 8,
            net = 0,
            version = "1.0.1",
        ),
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): Resp {
        val rsp = payload.pbDecode<FetchHighwayInfoResp>().respBody
        val sigSession = rsp.sigSession
        val servers = mutableMapOf<Int, List<Pair<String, Int>>>()

        rsp.addrs.forEach { srvAddresses ->
            val serviceType = srvAddresses.serviceType
            servers[serviceType] = srvAddresses.addrs.map { ipAddr ->
                ipAddr.ip.toIpString() to ipAddr.port
            }
        }

        return Resp(sigSession, servers)
    }
}
