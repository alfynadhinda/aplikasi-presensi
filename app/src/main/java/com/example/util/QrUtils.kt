package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val indoLocale = Locale("id", "ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(indoLocale)
    val prefix = if (amount < 0) "-Rp " else "Rp "
    return prefix + formatter.format(kotlin.math.abs(amount))
}

fun formatDateTime(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", indoLocale).format(Date(millis))
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy", indoLocale).format(Date(millis))
}

fun generateQrBitmap(content: String, sizePx: Int = 600): Bitmap? {
    return try {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.parseColor("#232736") else Color.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    } catch (_: Exception) {
        null
    }
}
