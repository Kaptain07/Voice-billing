package com.voicegst.feature.invoice

import androidx.lifecycle.ViewModel
import com.voicegst.domain.model.BillItem
import com.voicegst.domain.model.Invoice
import com.voicegst.domain.model.Product
import com.voicegst.domain.usecase.BuildInvoiceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Invoice preview/confirm (C3). Recomputes GST live via the shared engine whenever the
 * user edits quantities. B2C by default; B2B adds buyer GSTIN.
 */
data class EditableLine(val product: Product, val qty: BigDecimal)

data class InvoicePreviewState(
    val lines: List<EditableLine> = emptyList(),
    val isB2B: Boolean = false,
    val buyerGstin: String = "",
    val invoice: Invoice? = null,
)

@HiltViewModel
class InvoicePreviewViewModel @Inject constructor() : ViewModel() {
    private val build = BuildInvoiceUseCase()
    private val _state = MutableStateFlow(InvoicePreviewState())
    val state: StateFlow<InvoicePreviewState> = _state.asStateFlow()

    fun load(lines: List<EditableLine>) {
        _state.value = _state.value.copy(lines = lines)
        recompute()
    }

    fun setQty(index: Int, qty: BigDecimal) {
        val updated = _state.value.lines.toMutableList()
        if (index in updated.indices) {
            updated[index] = updated[index].copy(qty = qty.max(BigDecimal.ZERO))
            _state.value = _state.value.copy(lines = updated)
            recompute()
        }
    }

    fun setB2B(on: Boolean) { _state.value = _state.value.copy(isB2B = on); }
    fun setBuyerGstin(g: String) { _state.value = _state.value.copy(buyerGstin = g) }

    private fun recompute() {
        val items = _state.value.lines
            .filter { it.qty > BigDecimal.ZERO }
            .map { BillItem(it.product, it.qty) }
        _state.value = _state.value.copy(invoice = if (items.isEmpty()) null else build(items))
    }
}
