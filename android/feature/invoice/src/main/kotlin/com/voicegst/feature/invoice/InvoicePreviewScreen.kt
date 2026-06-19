package com.voicegst.feature.invoice

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.math.BigDecimal

/**
 * Confirm screen (C3): editable lines + live CGST/SGST/IGST + total + Finalize.
 * Accuracy target is met by letting the shopkeeper correct before finalizing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePreviewScreen(
    vm: InvoicePreviewViewModel = hiltViewModel(),
    onConfirm: (clientUuid: String) -> Unit = {},
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val inv = state.invoice
    Scaffold(topBar = { TopAppBar(title = { Text("Review Invoice") }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("B2B (buyer GSTIN)"); Spacer(Modifier.width(8.dp))
                Switch(checked = state.isB2B, onCheckedChange = vm::setB2B)
            }
            if (state.isB2B) {
                OutlinedTextField(
                    value = state.buyerGstin, onValueChange = vm::setBuyerGstin,
                    label = { Text("Buyer GSTIN") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(state.lines) { i, line ->
                    ListItem(
                        headlineContent = { Text(line.product.name) },
                        supportingContent = { Text("HSN ${line.product.hsn} · ₹${line.product.salePrice} · GST ${line.product.gstRate}%") },
                        trailingContent = {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                IconButton(onClick = { vm.setQty(i, line.qty - BigDecimal.ONE) }) { Text("−") }
                                Text(line.qty.toPlainString(), fontWeight = FontWeight.Bold)
                                IconButton(onClick = { vm.setQty(i, line.qty + BigDecimal.ONE) }) { Text("+") }
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
            if (inv != null) {
                Spacer(Modifier.height(8.dp))
                TaxRow("Subtotal", inv.subtotal)
                TaxRow("CGST", inv.totalCgst)
                TaxRow("SGST", inv.totalSgst)
                if (inv.totalIgst > BigDecimal.ZERO) TaxRow("IGST", inv.totalIgst)
                TaxRow("Grand Total", inv.grandTotal, bold = true)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onConfirm(inv.clientUuid) }, Modifier.fillMaxWidth()) {
                    Text("Finalize · ₹${inv.grandTotal}")
                }
            } else {
                Text("Add at least one item", color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun TaxRow(label: String, value: BigDecimal, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text("₹${value}", fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}
