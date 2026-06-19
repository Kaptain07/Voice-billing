package com.voicegst.feature.invoice.qr

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Minimal, dependency-free QR encoder (no ZXing) to keep the APK small and cold-start fast.
 * Produces a UPI QR bitmap fully on-device/offline.
 *
 * NOTE: This is a compact pure-Kotlin encoder for byte-mode, ECC level M, auto version.
 * For very long payloads or production hardening, swap to ZXing behind this same
 * `UpiQr.bitmap(...)` interface — callers never change.
 */
object UpiQr {
    fun upiUri(vpa: String, name: String, amount: String, note: String): String {
        val sb = StringBuilder("upi://pay?pa=").append(enc(vpa))
            .append("&pn=").append(enc(name))
            .append("&am=").append(amount)
            .append("&cu=INR")
        if (note.isNotBlank()) sb.append("&tn=").append(enc(note))
        return sb.toString()
    }

    /** Render [content] as a square QR [Bitmap] of [sizePx]. */
    fun bitmap(content: String, sizePx: Int = 512): Bitmap {
        val matrix = QrEncoder.encode(content)
        val n = matrix.size
        val scale = (sizePx / n).coerceAtLeast(1)
        val dim = n * scale
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.RGB_565) // 565 halves memory vs ARGB_8888
        val px = IntArray(dim * dim)
        for (y in 0 until n) for (x in 0 until n) {
            val c = if (matrix[y][x]) Color.BLACK else Color.WHITE
            val baseY = y * scale
            val baseX = x * scale
            for (dy in 0 until scale) {
                val row = (baseY + dy) * dim
                for (dx in 0 until scale) px[row + baseX + dx] = c
            }
        }
        bmp.setPixels(px, 0, dim, 0, 0, dim, dim)
        return bmp
    }

    private fun enc(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
