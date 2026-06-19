package com.voicegst.feature.voicebilling

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

/**
 * Hero screen (implementguide.md §15): giant mic -> live transcript -> item chips.
 * Tapping the mic now uses the real on-device SpeechRecognizer (with permission flow).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceBillingScreen(
    vm: VoiceBillingViewModel = hiltViewModel(),
    onFinalize: () -> Unit = {},
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val speech = remember { SpeechCapture(context) }
    DisposableEffect(Unit) { onDispose { speech.destroy() } }

    fun listen() {
        vm.setRecording(true)
        speech.start(
            onResult = { vm.onTranscript(it) },
            onError = { vm.setError(it); vm.setRecording(false) },
            onEnd = { vm.setRecording(false) },
        )
    }
    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) listen() else vm.setError("Microphone permission denied") }

    fun onMicTap() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) listen() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }
    Scaffold(topBar = { TopAppBar(title = { Text("VoiceGST — Billing") }) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            FloatingActionButton(
                onClick = { onMicTap() },
                shape = CircleShape,
                modifier = Modifier.size(120.dp),
            ) { Icon(Icons.Filled.Mic, contentDescription = "Speak", modifier = Modifier.size(56.dp)) }
            if (state.recording) { Spacer(Modifier.height(8.dp)); Text("Listening…") }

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
                Button(onClick = onFinalize, Modifier.fillMaxWidth()) {
                    Text("Review & Finalize (${state.paymentMode})")
                }
            }
        }
    }
}
