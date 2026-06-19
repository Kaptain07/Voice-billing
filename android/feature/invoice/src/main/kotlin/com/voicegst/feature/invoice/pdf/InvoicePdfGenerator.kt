package com.voicegst.feature.invoice.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.voicegst.domain.model.Invoice
import com.voicegst.feature.invoice.qr.UpiQr
import java.io.File
import java.math.BigDecimal

/**
 * On-device GST invoice PDF (C4). Fully offline, no network, no heavy libs.
 *
 * Performance/memory notes:
 *  - A4-at-72dpi canvas (595x842) keeps the page light.
 *  - Paint objects are created once and reused (no per-line allocation).
 *  - QR bitmap is recycled right after drawing to free memory immediately.
 *  - Output is streamed to app cache; caller shares via FileProvider.
 */
class InvoicePdfGenerator(private val context: Context) {

    data class ShopHeader(
        val name: String, val gstin: String, val address: String,
        val state: String, val phone: String, val upiVpa: String,
    )

    private val title = Paint().apply { color = Color.BLACK; textSize = 18f; isFakeBoldText = true; isAntiAlias = true }
    private val h = Paint().apply { color = Color.BLACK; textSize = 11f; isFakeBoldText = true; isAntiAlias = true }
    private val p = Paint().apply { color = Color.DKGRAY; textSize = 10f; isAntiAlias = true }
    private val line = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

    fun generate(invoice: Invoice, shop: ShopHeader): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas
        var y = 40f

        c.drawText(shop.name, 40f, y, title); y += 18f
        c.drawText("GSTIN: ${shop.gstin}  |  ${shop.state}", 40f, y, p); y += 14f
        c.drawText("${shop.address}  |  ${shop.phone}", 40f, y, p); y += 20f
        c.drawText("TAX INVOICE  ${invoice.invoiceNo}", 40f, y, h); y += 16f
        c.drawLine(40f, y, 555f, y, line); y += 18f

        c.drawText("Item", 40f, y, h)
        c.drawText("HSN", 280f, y, h)
        c.drawText("Qty", 350f, y, h)
        c.drawText("Rate", 410f, y, h)
        c.drawText("Amount", 490f, y, h)
        y += 6f; c.drawLine(40f, y, 555f, y, line); y += 16f

        for (l in invoice.lines) {
            c.drawText(l.name.take(34), 40f, y, p)
            c.drawText(l.hsn, 280f, y, p)
            c.drawText(l.qty.toPlainString(), 350f, y, p)
            c.drawText("₹${l.rate}", 410f, y, p)
            c.drawText("₹${l.total}", 490f, y, p)
            y += 16f
            if (y > 720f) break // single-page MVP guard
        }
        y += 6f; c.drawLine(40f, y, 555f, y, line); y += 18f

        drawTotal(c, "Taxable", invoice.subtotal, y); y += 14f
        drawTotal(c, "CGST", invoice.totalCgst, y); y += 14f
        drawTotal(c, "SGST", invoice.totalSgst, y); y += 14f
        if (invoice.totalIgst > BigDecimal.ZERO) { drawTotal(c, "IGST", invoice.totalIgst, y); y += 14f }
        c.drawText("GRAND TOTAL", 410f, y, h); c.drawText("₹${invoice.grandTotal}", 490f, y, h); y += 24f

        // UPI QR (offline) — draw then recycle to release memory promptly
        if (shop.upiVpa.isNotBlank()) {
            val uri = UpiQr.upiUri(shop.upiVpa, shop.name, invoice.grandTotal.toPlainString(), invoice.invoiceNo)
            val qr = UpiQr.bitmap(uri, 220)
            c.drawText("Scan to pay (UPI)", 40f, y + 12f, p)
            c.drawBitmap(qr, 40f, y + 18f, null)
            qr.recycle()
        }

        doc.finishPage(page)
        val out = File(context.cacheDir, "${invoice.invoiceNo}.pdf")
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
        return out
    }

    private fun drawTotal(c: android.graphics.Canvas, label: String, value: BigDecimal, y: Float) {
        c.drawText(label, 410f, y, p)
        c.drawText("₹$value", 490f, y, p)
    }
}
