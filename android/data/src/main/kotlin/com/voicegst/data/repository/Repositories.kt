package com.voicegst.data.repository

import com.voicegst.core.database.ProductDao
import com.voicegst.core.network.VoiceGstApi
import com.voicegst.core.network.ExtractRequest
import com.voicegst.domain.model.*
import com.voicegst.domain.repository.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Offline-first impl: UI always reads Room; network is a background detail.
 * On match/extract we try network, fall back to local on failure.
 */
class InventoryRepositoryImpl @Inject constructor(
    private val dao: ProductDao,
    private val api: VoiceGstApi,
) : InventoryRepository {
    override fun observeProducts(): Flow<List<Product>> =
        dao.observeAll().map { list ->
            list.map { Product(it.id, it.name, it.hsn, it.unit, BigDecimal(it.salePrice.toString()), BigDecimal(it.gstRate.toString())) }
        }

    override suspend fun match(term: String): List<Product> =
        dao.search(term).map { Product(it.id, it.name, it.hsn, it.unit, BigDecimal(it.salePrice.toString()), BigDecimal(it.gstRate.toString())) }

    override suspend fun upsert(product: Product) {
        dao.upsert(com.voicegst.core.database.ProductEntity(
            product.id, product.name, product.hsn, product.unit,
            product.salePrice.toDouble(), product.gstRate.toDouble()))
    }
}

class VoiceRepositoryImpl @Inject constructor(
    private val api: VoiceGstApi,
    private val offline: OfflineExtractor,
) : VoiceRepository {
    override suspend fun extract(transcript: String): VoiceExtraction = try {
        val r = api.extract(ExtractRequest(transcript))
        VoiceExtraction(r.intent, r.payment_mode,
            r.items.map { ExtractedItem(it.raw, it.qty, it.unit) }, r.transcript)
    } catch (e: Exception) {
        offline.extract(transcript) // graceful degradation
    }
}
