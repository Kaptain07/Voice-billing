package com.voicegst.feature.voicebilling

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicegst.domain.model.ExtractedItem
import com.voicegst.domain.repository.VoiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState pattern (implementguide.md §3 state management). */
data class VoiceBillingUiState(
    val recording: Boolean = false,
    val processing: Boolean = false,
    val transcript: String = "",
    val items: List<ExtractedItem> = emptyList(),
    val paymentMode: String = "cash",
    val error: String? = null,
)

@HiltViewModel
class VoiceBillingViewModel @Inject constructor(
    private val voiceRepo: VoiceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(VoiceBillingUiState())
    val state: StateFlow<VoiceBillingUiState> = _state.asStateFlow()

    /** Called when STT (online or on-device) returns a transcript. */
    fun onTranscript(text: String) {
        _state.value = _state.value.copy(transcript = text, processing = true, error = null)
        viewModelScope.launch {
            try {
                val ex = voiceRepo.extract(text)
                _state.value = _state.value.copy(
                    processing = false, items = ex.items, paymentMode = ex.paymentMode)
            } catch (e: Exception) {
                _state.value = _state.value.copy(processing = false, error = e.message ?: "Extraction failed")
            }
        }
    }

    fun setRecording(on: Boolean) { _state.value = _state.value.copy(recording = on) }
    fun setError(msg: String) { _state.value = _state.value.copy(error = msg) }
}
