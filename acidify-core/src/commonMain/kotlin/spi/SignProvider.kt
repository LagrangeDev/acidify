package org.ntqqrev.acidify.spi

public fun interface SignProvider {
    public suspend fun sign(request: SignRequest): SignResult?
}
