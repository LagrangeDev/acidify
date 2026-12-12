package org.ntqqrev.acidify.exception

public class OidbException internal constructor(
    public val oidbCommand: Int,
    public val oidbService: Int,
    public val oidbResult: Int,
    public val oidbErrorMsg: String,
) : Exception("Oidb(cmd=${oidbCommand.toString(16)}, svc=$oidbService) failed with $oidbResult: $oidbErrorMsg")
