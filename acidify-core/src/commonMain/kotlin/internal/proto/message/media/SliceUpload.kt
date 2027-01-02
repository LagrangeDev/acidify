package org.ntqqrev.acidify.internal.proto.message.media

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class SliceUploadReq(
    @ProtoNumber(1) val cmd: Int,
    @ProtoNumber(2) val appId: Int,
    @ProtoNumber(3) val clientType: Long,
    @ProtoNumber(107) val body: SliceUploadBody,
)

@Serializable
internal class SliceUploadBody(
    @ProtoNumber(1) val fileUuid: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val uKey: String,
    @ProtoNumber(3) val start: Long,
    @ProtoNumber(4) val end: Long,
    @ProtoNumber(5) val sha1: ByteArray,
    @ProtoNumber(6) val sha1StateV: SliceUploadSha1State? = null,
    @ProtoNumber(7) val body: ByteArray,
    @ProtoNumber(100) val extType: Int = 0,
    @ProtoNumber(101) val extBuf: ByteArray = byteArrayOf(),
)

@Serializable
internal class SliceUploadSha1State(
    @ProtoNumber(1) val state: List<ByteArray> = emptyList(),
)

@Serializable
internal class SliceUploadResp(
    @ProtoNumber(1) val cmd: Int = 0,
    @ProtoNumber(2) val appId: Int = 0,
    @ProtoNumber(3) val clientType: Long = 0L,
    @ProtoNumber(4) val retCode: Int = 0,
    @ProtoNumber(5) val retMsg: String = "",
    // Non-zero means retryable; decoded as Long because server may emit non-0/1 varints
    @ProtoNumber(6) val retryable: Long = 0L,
    @ProtoNumber(7) val retryType: Int = 0,
    @ProtoNumber(8) val retryGapMs: Long = 0L,
    @ProtoNumber(107) val body: SliceUploadRespBody = SliceUploadRespBody(),
)

@Serializable
internal class SliceUploadRespBody(
    @ProtoNumber(1) val field1: String = "",
    @ProtoNumber(2) val field2: String = "",
    @ProtoNumber(3) val start: Long = 0L,
    @ProtoNumber(4) val end: Long = 0L,
    @ProtoNumber(5) val sliceBitmap: ByteArray = byteArrayOf(),
    @ProtoNumber(6) val field6: Float = 0f,
    @ProtoNumber(7) val newUkey: String = "",
    @ProtoNumber(8) val isUkeyChanged: Boolean = false,
    @ProtoNumber(100) val extType: Int = 0,
    @ProtoNumber(101) val extBuf: ByteArray = byteArrayOf(),
)
