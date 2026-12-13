package org.ntqqrev.acidify.model

import org.ntqqrev.acidify.UnsafeAcidifyApi

/**
 * Raw SSO protocol packet observed at the transport boundary.
 */
@UnsafeAcidifyApi
public sealed interface RawSsoPacket {
    public val command: String
    public val sequence: Int
    public val payload: ByteArray

    /**
     * Outgoing request packet sent by the client.
     */
    public class Outgoing(
        public override val command: String,
        public override val sequence: Int,
        public override val payload: ByteArray,
    ) : RawSsoPacket {
        override fun toString(): String =
            "RawSsoPacket.Outgoing(command=$command, sequence=$sequence, bytes=${payload.size})"
    }

    /**
     * Direct reply matched to an in-flight outgoing request sequence.
     */
    public class Response(
        public override val command: String,
        public override val sequence: Int,
        public override val payload: ByteArray,
        public val retCode: Int,
        public val extra: String? = null,
    ) : RawSsoPacket {
        override fun toString(): String =
            "RawSsoPacket.Response(command=$command, sequence=$sequence, retCode=$retCode, bytes=${payload.size})"
    }

    /**
     * Unsolicited server push (including cross-command async callbacks such as RegisterProxy.*).
     */
    public class Push(
        public override val command: String,
        public override val sequence: Int,
        public override val payload: ByteArray,
        public val handledInternally: Boolean = false,
    ) : RawSsoPacket {
        override fun toString(): String =
            "RawSsoPacket.Push(command=$command, sequence=$sequence, bytes=${payload.size}, handledInternally=$handledInternally)"
    }
}
