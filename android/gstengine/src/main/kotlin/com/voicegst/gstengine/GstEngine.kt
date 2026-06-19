package com.voicegst.gstengine

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure, deterministic GST engine (implementguide.md §5).
 * Mirrors the backend engine so offline device math == server math.
 */
enum class GstScheme { REGULAR, COMPOSITION, EXEMPT, ZERO_RATED }

data class TaxLine(
    val taxable: BigDecimal,
    val cgst: BigDecimal,
    val sgst: BigDecimal,
    val igst: BigDecimal,
    val cess: BigDecimal,
    val rate: BigDecimal,
    val total: BigDecimal,
    val reverseCharge: Boolean = false,
    val ruleVersionId: String = GstEngine.RULE_VERSION_ID,
)

object GstEngine {
    const val RULE_VERSION_ID = "gstv-2026-01"
    private val TWO = BigDecimal("0.01")
    private val VALID = setOf("0", "0.25", "3", "5", "12", "18", "28").map { BigDecimal(it) }.toSet()
    private val HUNDRED = BigDecimal("100")

    private fun q(v: BigDecimal): BigDecimal = v.setScale(2, RoundingMode.HALF_UP)

    fun computeTax(
        taxableValue: BigDecimal,
        gstRate: BigDecimal,
        supplierState: String,
        placeOfSupply: String,
        scheme: GstScheme = GstScheme.REGULAR,
        reverseCharge: Boolean = false,
        cessRate: BigDecimal = BigDecimal.ZERO,
    ): TaxLine {
        require(gstRate in VALID) { "Invalid GST rate: $gstRate" }
        val zero = BigDecimal.ZERO

        if (scheme == GstScheme.COMPOSITION || scheme == GstScheme.EXEMPT || scheme == GstScheme.ZERO_RATED) {
            return TaxLine(q(taxableValue), zero, zero, zero, zero, BigDecimal.ZERO, q(taxableValue), reverseCharge)
        }

        val cess = q(taxableValue * cessRate / HUNDRED)
        val intra = supplierState == placeOfSupply
        val cgst: BigDecimal; val sgst: BigDecimal; val igst: BigDecimal
        if (intra) {
            val half = gstRate / BigDecimal("2")
            cgst = q(taxableValue * half / HUNDRED)
            sgst = q(taxableValue * half / HUNDRED)
            igst = zero
        } else {
            cgst = zero; sgst = zero
            igst = q(taxableValue * gstRate / HUNDRED)
        }
        val total = q(taxableValue + cgst + sgst + igst + cess)
        return TaxLine(q(taxableValue), cgst, sgst, igst, cess, gstRate, total, reverseCharge)
    }
}
