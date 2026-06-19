package com.voicegst.feature.voicebilling

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Hero screen (implementguide.md §15): giant mic -> live transcript -> item chips.
 * STT capture is wired by the host; here we demo with a sample transcript button.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceBillingScreen(vm: VoiceBillingViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text("VoiceGST — Billing") }) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            FloatingActionButton(
                onClick = {
                    // In production: start SpeechRecognizer / upload audio. Demo: sample phrase.
                    vm.onTranscript("ek kilo aata aur do sabun cash mein")
                },
                shape = CircleShape,
                modifier = Modifier.size(120.dp),
            ) { Icon(Icons.Filled.Mic, contentDescription = "Speak", modifier = Modifier.size(56.dp)) }

            Spacer(Modifier.height(24.dp))
            if (state.processing) CircularProgressIndicator()
            if (state.transcript.isNotEmpty()) {
                Text("\"${state.transcript}\"", style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.items.forEach { item ->
                    AssistChip(onClick = {}, label = { Text("${item.qty} ${item.unit} ${item.raw}") })
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.weight(1f))
            if (state.items.isNotEmpty()) {
                Button(onClick = { /* navigate to invoice preview */ }, Modifier.fillMaxWidth()) {
                    Text("Finalize Invoice (${state.paymentMode})")
                }
            }
        }
    }
}
