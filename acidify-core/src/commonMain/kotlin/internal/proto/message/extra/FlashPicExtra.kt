package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Payload of `CommonElem(serviceType = 3)` (`MsgElemInfo_servtype3`), carrying legacy flash picture data.
 * - Field 1: `flash_troop_pic` (`CustomFace` wire bytes)
 * - Field 2: `flash_c2c_pic` (`NotOnlineImage` wire bytes)
 */
@Serializable
internal class FlashPicExtra(
    @ProtoNumber(1) val flashTroopPic: ByteArray? = null,
    @ProtoNumber(2) val flashC2cPic: ByteArray? = null,
)
