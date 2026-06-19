package com.voicegst.domain.model

import java.math.BigDecimal

/** Core domain entities — framework-free, shared across features. */
data class Product(
    val id: Long,
    val name: String,
    val hsn: String,
    val unit: String,
    val salePrice: BigDecimal,
    val gstRate: BigDecimal,
)

data class BillItem(
    val product: Product,
    val qty: BigDecimal,
)

data class InvoiceLine(
    val name: String,
    val hsn: String,
    val qty: BigDecimal,
    val rate: BigDecimal,
    val taxable: BigDecimal,
    val cgst: BigDecimal,
    val sgst: BigDecimal,
    val igst: BigDecimal,
    val total: BigDecimal,
    val ruleVersionId: String,
)

data class Invoice(
    val id: Long,
    val invoiceNo: String,
    val clientUuid: String,
    val lines: List<InvoiceLine>,
    val subtotal: BigDecimal,
    val totalCgst: BigDecimal,
    val totalSgst: BigDecimal,
    val totalIgst: BigDecimal,
    val grandTotal: BigDecimal,
    val paymentStatus: String = "PENDING",
)

/** NLU output contract (matches backend /v1/voice/extract). */
data class ExtractedItem(val raw: String, val qty: Int, val unit: String)
data class VoiceExtraction(
    val intent: String,
    val paymentMode: String,
    val items: List<ExtractedItem>,
    val transcript: String,
)
