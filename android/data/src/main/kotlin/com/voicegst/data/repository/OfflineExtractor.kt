package com.voicegst.data.repository

import com.voicegst.domain.model.ExtractedItem
import com.voicegst.domain.model.VoiceExtraction
import javax.inject.Inject

/**
 * On-device NLU fallback (implementguide.md §4 offline path).
 * Same simple Hindi/Hinglish parsing as the backend stub so the loop works with no network.
 */
class OfflineExtractor @Inject constructor() {
    private val num = mapOf("ek" to 1, "do" to 2, "teen" to 3, "char" to 4, "paanch" to 5,
        "one" to 1, "two" to 2, "three" to 3)
    private val units = mapOf("kilo" to "kg", "kg" to "kg", "packet" to "pcs")
    private val payment = mapOf("cash" to "cash", "upi" to "upi", "udhaar" to "credit")
    private val stop = setOf("aur", "and", "mein", "me", "pe", "par")

    fun extract(transcript: String): VoiceExtraction {
        val words = Regex("[a-zA-Z\\u0900-\\u097F]+").findAll(transcript.lowercase()).map { it.value }.toList()
        var mode = "cash"
        words.forEach { if (payment.containsKey(it)) mode = payment[it]!! }
        val items = mutableListOf<ExtractedItem>()
        var i = 0
        while (i < words.size) {
            val w = words[i]
            if (num.containsKey(w)) {
                val qty = num[w]!!; var unit = "pcs"; val name = mutableListOf<String>(); var j = i + 1
                while (j < words.size) {
                    val nx = words[j]
                    if (num.containsKey(nx) || payment.containsKey(nx)) break
                    if (units.containsKey(nx)) unit = units[nx]!!
                    else if (stop.contains(nx)) { if (name.isNotEmpty()) break }
                    else name.add(nx)
                    j++
                }
                if (name.isNotEmpty()) items.add(ExtractedItem(name.joinToString(" "), qty, unit))
                i = j
            } else i++
        }
        return VoiceExtraction("CREATE_INVOICE", mode, items, transcript)
    }
}
