package com.voicegst.domain.repository

import com.voicegst.domain.model.Invoice
import com.voicegst.domain.model.Product
import com.voicegst.domain.model.VoiceExtraction
import kotlinx.coroutines.flow.Flow

/**
 * Repository interfaces live in :domain. Implementations live in :data.
 * Features depend on these interfaces only -> swappable, testable, isolated.
 */
interface InventoryRepository {
    fun observeProducts(): Flow<List<Product>>
    suspend fun match(term: String): List<Product>
    suspend fun upsert(product: Product)
}

interface VoiceRepository {
    /** Online: server STT+LLM. Offline: on-device fallback. */
    suspend fun extract(transcript: String): VoiceExtraction
}

interface InvoiceRepository {
    fun observeInvoices(): Flow<List<Invoice>>
    suspend fun create(invoice: Invoice): Invoice
    suspend fun get(clientUuid: String): Invoice?
}
