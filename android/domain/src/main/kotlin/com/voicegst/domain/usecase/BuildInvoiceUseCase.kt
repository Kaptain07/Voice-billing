package com.voicegst.domain.usecase

import com.voicegst.domain.model.BillItem
import com.voicegst.domain.model.Invoice
import com.voicegst.domain.model.InvoiceLine
import com.voicegst.gstengine.GstEngine
import java.math.BigDecimal
import java.util.UUID

/**
 * Builds an invoice from bill items using the shared GST engine.
 * Pure logic; no I/O. The hero loop's tax step lives here.
 */
class BuildInvoiceUseCase(
    private val supplierState: String = "KA",
    private val placeOfSupply: String = "KA",
) {
    operator fun invoke(items: List<BillItem>): Invoice {
        var sub = BigDecimal.ZERO; var c = BigDecimal.ZERO
        var s = BigDecimal.ZERO; var ig = BigDecimal.ZERO
        val lines = items.map { bi ->
            val taxable = bi.product.salePrice.multiply(bi.qty)
            val tl = GstEngine.computeTax(taxable, bi.product.gstRate, supplierState, placeOfSupply)
            sub = sub.add(tl.taxable); c = c.add(tl.cgst); s = s.add(tl.sgst); ig = ig.add(tl.igst)
            InvoiceLine(
                name = bi.product.name, hsn = bi.product.hsn, qty = bi.qty,
                rate = bi.product.salePrice, taxable = tl.taxable, cgst = tl.cgst,
                sgst = tl.sgst, igst = tl.igst, total = tl.total, ruleVersionId = tl.ruleVersionId,
            )
        }
        val grand = sub.add(c).add(s).add(ig)
        return Invoice(
            id = 0, invoiceNo = "DRAFT", clientUuid = UUID.randomUUID().toString(),
            lines = lines, subtotal = sub, totalCgst = c, totalSgst = s,
            totalIgst = ig, grandTotal = grand,
        )
    }
}
