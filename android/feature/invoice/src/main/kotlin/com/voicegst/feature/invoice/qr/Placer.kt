package com.voicegst.feature.invoice.qr

/**
 * Places codewords + function patterns into the QR matrix and applies mask 0.
 * Kept simple and allocation-light (single matrix, byte arrays reused).
 */
internal class Placer(private val size: Int, private val version: Int) {
    private val modules = Array(size) { BooleanArray(size) }
    private val reserved = Array(size) { BooleanArray(size) }

    fun place(codewords: IntArray): Array<BooleanArray> {
        finder(0, 0); finder(size - 7, 0); finder(0, size - 7)
        timing()
        alignment()
        darkModule()
        placeData(codewords)
        applyMask0()
        return modules
    }

    private fun setF(r: Int, c: Int, v: Boolean) { modules[r][c] = v; reserved[r][c] = true }

    private fun finder(r: Int, c: Int) {
        for (i in -1..7) for (j in -1..7) {
            val rr = r + i; val cc = c + j
            if (rr !in 0 until size || cc !in 0 until size) continue
            val on = (i in 0..6 && (j == 0 || j == 6)) ||
                     (j in 0..6 && (i == 0 || i == 6)) ||
                     (i in 2..4 && j in 2..4)
            setF(rr, cc, on)
        }
    }

    private fun timing() {
        for (i in 8 until size - 8) {
            val v = i % 2 == 0
            if (!reserved[6][i]) setF(6, i, v)
            if (!reserved[i][6]) setF(i, 6, v)
        }
    }

    private fun alignment() {
        val pos = when (version) { 10 -> intArrayOf(6, 28, 50); else -> intArrayOf(6, 34, 62, 90) }
        for (r in pos) for (c in pos) {
            if ((r == 6 && c == 6) || (r == 6 && c == size - 7) || (r == size - 7 && c == 6)) continue
            for (i in -2..2) for (j in -2..2) {
                val on = i == -2 || i == 2 || j == -2 || j == 2 || (i == 0 && j == 0)
                if (r + i in 0 until size && c + j in 0 until size) setF(r + i, c + j, on)
            }
        }
    }

    private fun darkModule() { setF(size - 8, 8, true) }

    private fun placeData(cw: IntArray) {
        var bitIndex = 0
        val totalBits = cw.size * 8
        var col = size - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            val range = if (upward) (size - 1 downTo 0) else (0 until size)
            for (row in range) for (c in intArrayOf(col, col - 1)) {
                if (reserved[row][c]) continue
                val bit = if (bitIndex < totalBits) {
                    val byte = cw[bitIndex / 8]; ((byte ushr (7 - bitIndex % 8)) and 1) == 1
                } else false
                modules[row][c] = bit
                bitIndex++
            }
            col -= 2
            upward = !upward
        }
    }

    private fun applyMask0() {
        for (r in 0 until size) for (c in 0 until size) {
            if (reserved[r][c]) continue
            if ((r + c) % 2 == 0) modules[r][c] = !modules[r][c]
        }
    }
}
