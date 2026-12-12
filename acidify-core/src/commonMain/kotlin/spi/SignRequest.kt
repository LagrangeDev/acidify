package org.ntqqrev.acidify.spi

/**
 * Uniform signing request passed to [SignProvider] across both PC and Android protocols.
 */
public data class SignRequest(
    public val uin: Long,
    public val cmd: String,
    public val seq: Int,
    public val payload: ByteArray,
    public val guid: ByteArray,
    public val version: String,
    public val qua: String,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SignRequest) return false
        return uin == other.uin &&
                cmd == other.cmd &&
                seq == other.seq &&
                payload.contentEquals(other.payload) &&
                guid.contentEquals(other.guid) &&
                version == other.version &&
                qua == other.qua
    }

    override fun hashCode(): Int {
        var result = uin.hashCode()
        result = 31 * result + cmd.hashCode()
        result = 31 * result + seq
        result = 31 * result + payload.contentHashCode()
        result = 31 * result + guid.contentHashCode()
        result = 31 * result + version.hashCode()
        result = 31 * result + qua.hashCode()
        return result
    }
}
