package org.ntqqrev.acidify.internal.proto.system

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class UnRegisterInfo(
    @ProtoNumber(1) val regType: Int,
    @ProtoNumber(2) val device: DeviceInfo,
    @ProtoNumber(3) val triggerType: Int,
)
