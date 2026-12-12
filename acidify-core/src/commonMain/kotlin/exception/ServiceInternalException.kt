package org.ntqqrev.acidify.exception

import org.ntqqrev.acidify.internal.service.Service

public class ServiceInternalException internal constructor(
    service: Service<*, *>,
    public val retCode: Int,
    public val retMsg: String,
) : Exception("${service::class.simpleName} failed with $retCode: $retMsg") {
    public val serviceName: String? = service::class.simpleName
}
