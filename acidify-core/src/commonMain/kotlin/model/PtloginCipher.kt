package org.ntqqrev.acidify.model

/**
 * Channel encryption key and ticket returned by `OidbSvcTrpcTcp.0x773_0` (`flag = 255`)
 * for the desktop web quick-login (`localhost.ptlogin2.qq.com`) relay channel.
 *
 * @property aesKey 16-byte AES-128-CBC key used to encrypt the PVAList preamble.
 * @property cipherTicket Opaque server-side encryption context ticket.
 */
public class PtloginCipher(
    public val aesKey: ByteArray,
    public val cipherTicket: ByteArray,
)
