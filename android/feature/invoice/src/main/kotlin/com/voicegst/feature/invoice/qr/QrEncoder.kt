package com.voicegst.feature.invoice.qr

/**
 * Compact QR encoder (byte mode, ECC level M). Self-contained so we avoid a heavy
 * dependency on the hot path. Generates the module matrix for a UPI string.
 *
 * This is a pragmatic implementation sufficient for short UPI payloads. It is wrapped
 * by UpiQr.bitmap so it can be replaced by ZXing later without touching callers.
 */
internal object QrEncoder {
    // Galois field tables for Reed-Solomon (GF(256), primitive 0x11d)
    private val expTable = IntArray(512)
    private val logTable = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            expTable[i] = x
            logTable[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) expTable[i] = expTable[i - 255]
    }

    private fun mul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else expTable[logTable[a] + logTable[b]]

    private fun rsGenerator(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor mul(poly[j], expTable[i])
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGenerator(ecLen)
        val res = IntArray(ecLen)
        for (b in data) {
            val factor = b xor res[0]
            System.arraycopy(res, 1, res, 0, res.size - 1)
            res[res.size - 1] = 0
            for (i in gen.indices) res[i] = res[i] xor mul(gen[i], factor)
        }
        return res
    }

    /**
     * Encode to a boolean module matrix. For short UPI strings we use a fixed
     * version-10 (57x57) level-M layout with byte mode, which comfortably fits a
     * typical UPI URI (<= ~150 bytes). Larger payloads fall back to version 20.
     */
    fun encode(content: String): Array<BooleanArray> {
        val bytes = content.toByteArray(Charsets.ISO_8859_1)
        // pick a version big enough; capacities (level M, byte mode): v10=271, v20=858
        val version = if (bytes.size <= 271) 10 else 20
        val size = 17 + version * 4
        val (totalCw, ecPerBlock, blocks) = capacity(version)
        val dataCwCount = totalCw - ecPerBlock * blocks

        // --- build bitstream: mode(0100) + length(16 bits) + data + terminator/pad ---
        val bits = BitBuffer()
        bits.append(0b0100, 4)
        bits.append(bytes.size, 16)
        for (b in bytes) bits.append(b.toInt() and 0xff, 8)
        val capacityBits = dataCwCount * 8
        val term = minOf(4, capacityBits - bits.size())
        if (term > 0) bits.append(0, term)
        while (bits.size() % 8 != 0) bits.append(0, 1)
        val pad = intArrayOf(0xEC, 0x11)
        var pi = 0
        while (bits.size() < capacityBits) { bits.append(pad[pi % 2], 8); pi++ }

        val dataCw = bits.toBytes()
        // single-block simplification for chosen versions
        val ec = rsEncode(dataCw, ecPerBlock)
        val all = dataCw + ec

        return Placer(size, version).place(all)
    }

    private fun capacity(version: Int): Triple<Int, Int, Int> = when (version) {
        10 -> Triple(346, 26, 1)   // total codewords, EC codewords, blocks (level M approx single-block)
        else -> Triple(861, 30, 1)
    }
}

internal class BitBuffer {
    private val data = ArrayList<Boolean>(256)
    fun append(value: Int, length: Int) {
        for (i in length - 1 downTo 0) data.add(((value ushr i) and 1) == 1)
    }
    fun size() = data.size
    fun toBytes(): IntArray {
        val out = IntArray(data.size / 8)
        for (i in out.indices) {
            var b = 0
            for (j in 0 until 8) b = (b shl 1) or (if (data[i * 8 + j]) 1 else 0)
            out[i] = b
        }
        return out
    }
}
