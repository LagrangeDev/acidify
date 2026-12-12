package org.ntqqrev.acidify.exception

public class UnexpectedUinException internal constructor(
    public val expectedUin: Long,
    public val actualUin: Long,
) : IllegalStateException("Actual uin $actualUin does not match expected uin $expectedUin")
