package org.ntqqrev.acidify.internal.message

import kotlinx.coroutines.CancellationException
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.model.face.FaceDetail
import org.ntqqrev.acidify.model.message.MessageScene

internal class MessageParsingContext(
    val client: AcidifyClient<*>,
    val scene: MessageScene,
    val elems: List<Elem>,
    /**
     * Real resId of the outermost forward bundle when parsing forwarded messages.
     * Used with [forwardAvailableFileNames] to synthesize composite resIds for nested forwards
     * that omit an independent resId.
     */
    val forwardOuterResId: String? = null,
    /**
     * Available `fileName` keys in the current `PbMultiMsgTransmit.items` bundle.
     */
    val forwardAvailableFileNames: Set<String> = emptySet(),
) {
    /**
     * Whether the current message contains a Markdown element.
     * QQ attaches fallback plain text and mention (`Elem.text`) elements alongside Markdown
     * for older clients; those fallback elements are ignored when Markdown is present.
     */
    val hasMarkdown: Boolean =
        elems.any {
            it.commonElem?.let { common ->
                common.serviceType == 45 && common.businessType == 1 && common.pbElem.isNotEmpty()
            } == true
        }

    var currentIndex: Int = 0

    val remainingCount: Int
        get() = elems.size - currentIndex

    fun hasNext(): Boolean = currentIndex < elems.size

    fun peek(): Elem = elems[currentIndex]

    inline fun <T> tryPeekType(typeProvider: Elem.() -> T?): T? =
        if (hasNext()) peek().typeProvider() else null

    fun skip(count: Int = 1) {
        if (currentIndex + count > elems.size) {
            throw IndexOutOfBoundsException(
                "Cannot skip $count elements from index $currentIndex, size is ${elems.size}"
            )
        }
        currentIndex += count
    }

    fun consume() = skip(1)

    suspend fun getFaceDetail(faceId: Int): FaceDetail? = try {
        client.config.faceDetailProvider.getFaceDetail(faceId.toString())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
