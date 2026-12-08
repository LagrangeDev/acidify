package org.ntqqrev.acidify.internal.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal class MarketFacePackageJson(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("isApng") val isApng: Int = 0,
    @SerialName("imgs") val imgs: List<ImgItem> = emptyList(),
) {
    @Serializable
    internal class ImgItem(
        @SerialName("id") val id: String = "",
        @SerialName("name") val name: String = "",
        @SerialName("wWidthInPhone") val widthInPhone: Int = 300,
        @SerialName("wHeightInPhone") val heightInPhone: Int = 300,
    )
}
