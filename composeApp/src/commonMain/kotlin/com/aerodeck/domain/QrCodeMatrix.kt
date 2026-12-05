package com.aerodeck.domain

/**
 * Square QR matrix where `true` represents a dark module and `false` represents a light module.
 */
data class QrMatrix(
    val size: Int,
    val modules: List<Boolean>,
) {
    operator fun get(
        x: Int,
        y: Int,
    ): Boolean = modules[y * size + x]
}

/**
 * Pure Kotlin QR Code generator (Versions 1–6, Byte mode, Error Correction Level L)
 * with zero external dependencies so pairing QR codes render identically on Desktop and Android.
 */
object QrCodeMatrix {
    private data class VersionSpec(
        val version: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenters: List<Int>,
    )

    // Capacity table for QR Versions 1..6, Error Correction Level L (single block).
    private val versionSpecs =
        listOf(
            VersionSpec(version = 1, dataCodewords = 19, ecCodewords = 7, alignmentCenters = emptyList()),
            VersionSpec(version = 2, dataCodewords = 34, ecCodewords = 10, alignmentCenters = listOf(6, 18)),
            VersionSpec(version = 3, dataCodewords = 55, ecCodewords = 15, alignmentCenters = listOf(6, 22)),
            VersionSpec(version = 4, dataCodewords = 80, ecCodewords = 20, alignmentCenters = listOf(6, 26)),
            VersionSpec(version = 5, dataCodewords = 108, ecCodewords = 26, alignmentCenters = listOf(6, 30)),
            VersionSpec(version = 6, dataCodewords = 136, ecCodewords = 36, alignmentCenters = listOf(6, 34)),
        )

    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    /**
     * Encodes [content] into a [QrMatrix] using UTF-8 Byte mode and Error Correction Level L.
     */
    fun encode(content: String): QrMatrix {
        val payload = content.encodeToByteArray()
        // Byte mode header: 4 bits mode (0100) + 8 bits char count -> 12 bits overhead (~2 bytes).
        val spec =
            versionSpecs.firstOrNull { (payload.size + 2) <= it.dataCodewords }
                ?: throw IllegalArgumentException(
                    "Payload length ${payload.size} exceeds supported QR capacity (${versionSpecs.last().dataCodewords - 2} bytes).",
                )

        val dataCodewords = buildDataCodewords(payload, spec.dataCodewords)
        val ecCodewords = computeReedSolomon(dataCodewords, spec.ecCodewords)
        val allCodewords = dataCodewords + ecCodewords
        val bitStream = toBitStream(allCodewords)

        val size = spec.version * 4 + 17
        val baseModules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)

        placeFunctionPatterns(size, spec.alignmentCenters, baseModules, isFunction)
        placeDataBits(size, bitStream, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules
        for (mask in 0..7) {
            val candidate = baseModules.copyOf()
            applyMask(size, mask, candidate, isFunction)
            placeFormatInfo(size, mask, candidate)
            val penalty = calculatePenalty(size, candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        // Keep bestMask referenced cleanly (already baked into bestModules).
        if (bestMask < 0) error("Unreachable")

        return QrMatrix(
            size = size,
            modules = bestModules.toList(),
        )
    }

    private fun buildDataCodewords(
        payload: ByteArray,
        capacity: Int,
    ): IntArray {
        val bits = ArrayList<Int>(capacity * 8)
        appendBits(bits, 0b0100, 4) // Byte mode indicator
        appendBits(bits, payload.size, 8) // Character count for Versions 1..9
        for (b in payload) {
            appendBits(bits, b.toInt() and 0xFF, 8)
        }
        val maxBits = capacity * 8
        val terminator = minOf(4, maxBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val result = IntArray(capacity)
        var idx = 0
        var i = 0
        while (i < bits.size && idx < capacity) {
            var byteVal = 0
            for (bit in 0 until 8) {
                byteVal = (byteVal shl 1) or bits[i + bit]
            }
            result[idx++] = byteVal
            i += 8
        }
        var padIndex = 0
        while (idx < capacity) {
            result[idx++] = if (padIndex % 2 == 0) 0xEC else 0x11
            padIndex++
        }
        return result
    }

    private fun appendBits(
        out: MutableList<Int>,
        value: Int,
        length: Int,
    ) {
        for (shift in (length - 1) downTo 0) {
            out.add((value ushr shift) and 1)
        }
    }

    private fun computeReedSolomon(
        data: IntArray,
        ecCount: Int,
    ): IntArray {
        var generator = intArrayOf(1)
        for (i in 0 until ecCount) {
            generator = polyMultiply(generator, intArrayOf(1, gfExp[i]))
        }
        val remainder = IntArray(ecCount)
        for (byteVal in data) {
            val factor = byteVal xor remainder[0]
            for (j in 0 until ecCount - 1) {
                remainder[j] = remainder[j + 1]
            }
            remainder[ecCount - 1] = 0
            if (factor != 0) {
                for (j in 0 until ecCount) {
                    remainder[j] = remainder[j] xor gfMul(generator[j + 1], factor)
                }
            }
        }
        return remainder
    }

    private fun polyMultiply(
        p: IntArray,
        q: IntArray,
    ): IntArray {
        val result = IntArray(p.size + q.size - 1)
        for (i in p.indices) {
            for (j in q.indices) {
                result[i + j] = result[i + j] xor gfMul(p[i], q[j])
            }
        }
        return result
    }

    private fun gfMul(
        a: Int,
        b: Int,
    ): Int = if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

    private fun toBitStream(codewords: IntArray): BooleanArray {
        val bits = BooleanArray(codewords.size * 8)
        for (i in codewords.indices) {
            val cw = codewords[i]
            for (b in 0 until 8) {
                bits[i * 8 + b] = ((cw ushr (7 - b)) and 1) != 0
            }
        }
        return bits
    }

    private fun placeFunctionPatterns(
        size: Int,
        alignmentCenters: List<Int>,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        placeFinderPattern(size, 0, 0, modules, isFunction)
        placeFinderPattern(size, size - 7, 0, modules, isFunction)
        placeFinderPattern(size, 0, size - 7, modules, isFunction)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setFunctionModule(size, i, 6, dark, modules, isFunction)
            setFunctionModule(size, 6, i, dark, modules, isFunction)
        }

        // Alignment patterns (skipping corners overlapping finder patterns)
        for (cy in alignmentCenters) {
            for (cx in alignmentCenters) {
                val overlapsFinder =
                    (cx <= 8 && cy <= 8) ||
                        (cx >= size - 9 && cy <= 8) ||
                        (cx <= 8 && cy >= size - 9)
                if (!overlapsFinder) {
                    placeAlignmentPattern(size, cx, cy, modules, isFunction)
                }
            }
        }

        // Dark module
        setFunctionModule(size, 8, size - 8, true, modules, isFunction)

        // Reserve format info coordinates (filled later per mask)
        for (i in 0..8) {
            if (i != 6) {
                setFunctionModule(size, 8, i, false, modules, isFunction)
                setFunctionModule(size, i, 8, false, modules, isFunction)
            }
        }
        for (i in size - 8 until size) {
            setFunctionModule(size, 8, i, false, modules, isFunction)
            setFunctionModule(size, i, 8, false, modules, isFunction)
        }
    }

    private fun placeFinderPattern(
        size: Int,
        startX: Int,
        startY: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val x = startX + dx
                val y = startY + dy
                if (x !in 0 until size || y !in 0 until size) continue
                val dark =
                    dx in 0..6 &&
                        dy in 0..6 &&
                        (
                            dx == 0 ||
                                dx == 6 ||
                                dy == 0 ||
                                dy == 6 ||
                                (dx in 2..4 && dy in 2..4)
                        )
                setFunctionModule(size, x, y, dark, modules, isFunction)
            }
        }
    }

    private fun placeAlignmentPattern(
        size: Int,
        cx: Int,
        cy: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setFunctionModule(size, cx + dx, cy + dy, dist != 1, modules, isFunction)
            }
        }
    }

    private fun setFunctionModule(
        size: Int,
        x: Int,
        y: Int,
        dark: Boolean,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        val idx = y * size + x
        modules[idx] = dark
        isFunction[idx] = true
    }

    private fun placeDataBits(
        size: Int,
        bitStream: BooleanArray,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        var bitIdx = 0
        var upward = true
        var rightCol = size - 1
        while (rightCol >= 1) {
            if (rightCol == 6) rightCol-- // Skip vertical timing column
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (offset in 0..1) {
                    val x = rightCol - offset
                    val idx = y * size + x
                    if (!isFunction[idx] && bitIdx < bitStream.size) {
                        modules[idx] = bitStream[bitIdx++]
                    }
                }
            }
            upward = !upward
            rightCol -= 2
        }
    }

    private fun applyMask(
        size: Int,
        mask: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (isFunction[idx]) continue
                val invert =
                    when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (y / 2 + x / 3) % 2 == 0
                        5 -> (x * y) % 2 + (x * y) % 3 == 0
                        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                        else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                    }
                if (invert) modules[idx] = !modules[idx]
            }
        }
    }

    private fun placeFormatInfo(
        size: Int,
        mask: Int,
        modules: BooleanArray,
    ) {
        // EC Level L = 0b01
        val data = (0b01 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy around top-left finder
        for (i in 0..5) {
            modules[i * size + 8] = ((bits ushr i) and 1) != 0
        }
        modules[7 * size + 8] = ((bits ushr 6) and 1) != 0
        modules[8 * size + 8] = ((bits ushr 7) and 1) != 0
        modules[8 * size + 7] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) {
            modules[8 * size + (14 - i)] = ((bits ushr i) and 1) != 0
        }

        // Second copy split between bottom-left and top-right
        for (i in 0..7) {
            modules[8 * size + (size - 1 - i)] = ((bits ushr i) and 1) != 0
        }
        for (i in 8..14) {
            modules[(size - 15 + i) * size + 8] = ((bits ushr i) and 1) != 0
        }
    }

    private fun calculatePenalty(
        size: Int,
        modules: BooleanArray,
    ): Int {
        var penalty = 0
        // Rule 1: runs of 5+ same-color modules in rows and columns
        for (y in 0 until size) {
            var runColor = modules[y * size]
            var runLen = 1
            for (x in 1 until size) {
                val color = modules[y * size + x]
                if (color == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = color
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runColor = modules[x]
            var runLen = 1
            for (y in 1 until size) {
                val color = modules[y * size + x]
                if (color == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = color
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks of same color
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
