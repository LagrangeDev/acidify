package org.ntqqrev.acidify.message.internal

import org.ntqqrev.acidify.AbstractBot
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.message.MessageScene

internal class MessageParsingContext(
    val scene: MessageScene,
    val elems: List<Elem>,
    val bot: AbstractBot,
    /**
     * 解析合并转发消息体时，最外层转发包对应的真实 resId。
     * 当内层嵌套转发卡片缺少独立 resid 时，结合 [forwardAvailableFileNames] 合成复合 resId。
     */
    val forwardOuterResId: String? = null,
    /**
     * 当前合并转发包（`PbMultiMsgTransmit.items`）中所有可用的 `fileName` 集合。
     */
    val forwardAvailableFileNames: Set<String> = emptySet(),
) {
    /**
     * 当前消息是否包含 Markdown 元素。
     * QQ 为兼容不支持 Markdown 的旧版客户端，会在 Markdown 消息中附带纯文本与提及（`Elem.text`）作为降级回退，
     * 存在 Markdown 元素时应统一忽略这些回退 `text` / `mention` 元素。
     */
    val hasMarkdown: Boolean =
        elems.any { it.commonElem?.let { it.serviceType == 45 && it.businessType == 1 && it.pbElem.isNotEmpty() } == true }

    var currentIndex = 0

    val remainingCount: Int
        get() = elems.size - currentIndex

    fun hasNext(): Boolean = currentIndex < elems.size

    fun peek(): Elem = elems[currentIndex]

    inline fun <T> tryPeekType(typeProvider: Elem.() -> T?): T? =
        if (hasNext()) peek().typeProvider() else null

    fun skip(count: Int = 1) {
        if (currentIndex + count > elems.size) {
            throw IndexOutOfBoundsException("Cannot skip $count elements from index $currentIndex, size is ${elems.size}")
        }
        currentIndex += count
    }

    fun consume() = skip(1)
}
