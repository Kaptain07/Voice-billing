package com.voicegst.domain.usecase

import com.voicegst.domain.model.Product
import com.voicegst.gstengine.GstEngine
import com.voicegst.domain.model.BillItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class BuildInvoiceUseCaseTest {
    @Test fun buildsInvoiceWithGstTotals() {
        val atta = Product(1, "Aashirvaad Atta 5kg", "1101", "kg", BigDecimal("250"), BigDecimal("5"))
        val soap = Product(3, "Lifebuoy Soap", "3401", "pcs", BigDecimal("30"), BigDecimal("18"))
        val inv = BuildInvoiceUseCase().invoke(
            listOf(BillItem(atta, BigDecimal("1")), BillItem(soap, BigDecimal("2")))
        )
        // atta: 250 @5% intra -> 12.50 tax; soap: 60 @18% -> 10.80 tax
        assertEquals(BigDecimal("310.00"), inv.subtotal)
        assertEquals(2, inv.lines.size)
    }
}
