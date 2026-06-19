package com.voicegst.core.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Retrofit contract — mirrors backend /v1 endpoints. */
data class ExtractRequest(val transcript: String)
data class ExtractItemDto(val raw: String, val qty: Int, val unit: String)
data class ExtractResponse(
    val intent: String, val payment_mode: String,
    val items: List<ExtractItemDto>, val transcript: String,
)

data class ProductDto(
    val id: Long, val name: String, val hsn: String,
    val rate: Double, val gst_rate: Double,
)
data class ProductsResponse(val products: List<ProductDto>)

data class InvoiceItemReq(val name: String, val hsn: String, val qty: Double, val rate: Double, val gst_rate: Double)
data class InvoiceRequest(
    val client_uuid: String, val supplier_state: String, val place_of_supply: String,
    val items: List<InvoiceItemReq>,
)

interface VoiceGstApi {
    @POST("v1/voice/extract")
    suspend fun extract(@Body body: ExtractRequest): ExtractResponse

    @GET("v1/inventory")
    suspend fun products(): ProductsResponse

    @POST("v1/invoices")
    suspend fun createInvoice(@Body body: InvoiceRequest): Map<String, Any?>
}
