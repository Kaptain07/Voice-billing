package com.voicegst.gstengine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class GstEngineTest {
    @Test fun intraStateSplitsCgstSgst() {
        val t = GstEngine.computeTax(BigDecimal("1000"), BigDecimal("18"), "KA", "KA")
        assertEquals(BigDecimal("90.00"), t.cgst)
        assertEquals(BigDecimal("90.00"), t.sgst)
        assertEquals(BigDecimal("1180.00"), t.total)
    }

    @Test fun interStateUsesIgst() {
        val t = GstEngine.computeTax(BigDecimal("1000"), BigDecimal("18"), "KA", "MH")
        assertEquals(BigDecimal("180.00"), t.igst)
        assertEquals(BigDecimal("1180.00"), t.total)
    }
}
