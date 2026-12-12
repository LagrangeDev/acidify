package org.ntqqrev.yogurt.util

import org.ntqqrev.acidify.api.QrCodeSession
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.qrmatrix.ErrorCorrectionLevel
import org.ntqqrev.qrmatrix.generateMatrix
import org.ntqqrev.yogurt.Paths
import org.ntqqrev.yogurt.YogurtApp.t

private object QrPalette {
    const val WHITE_WHITE = '\u2588'
    const val WHITE_BLACK = '\u2580'
    const val BLACK_WHITE = '\u2584'
    const val BLACK_BLACK = ' '
}

fun generateTerminalQrCode(data: String): String = buildString {
    val matrix = generateMatrix(data, ErrorCorrectionLevel.LOW)
    val size = matrix.size

    for (row in 0 until size step 2) {
        for (col in 0 until size) {
            val paintUpper = matrix[col][row]
            val paintLower = if (row + 1 < size) matrix[col][row + 1] else false
            val char = when {
                paintUpper && paintLower -> QrPalette.WHITE_WHITE
                paintUpper && !paintLower -> QrPalette.WHITE_BLACK
                !paintUpper && paintLower -> QrPalette.BLACK_WHITE
                else -> QrPalette.BLACK_BLACK
            }
            append(char)
        }
        appendLine()
    }
}

fun displayQrCode(qr: QrCodeSession) {
    t.println("请用手机 QQ 扫描二维码：")
    t.println(generateTerminalQrCode(qr.url))
    t.println(
        """
        或使用以下 URL 生成二维码并扫描：
        ${qr.url}
        """.trimIndent(),
    )
    withFs {
        Paths.qrCode.writeBytes(qr.png)
        t.println("二维码文件已保存至 ${Paths.qrCode.absolute}")
    }
}
