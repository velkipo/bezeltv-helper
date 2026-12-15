package dev.velkipo.bezeltv.helper.data.qr

/**
 * Zero-dependency offline QR Code (Byte mode, ECC-M) matrix encoder for displaying
 * scannable project links (e.g. https://bezeltv.app/) on TV without INTERNET permission.
 */
object QrMatrixGenerator {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalDataCodewords: Int,
        val eccCodewordsPerBlock: Int,
        val alignmentCenters: IntArray
    )

    private val VERSIONS = listOf(
        VersionSpec(version = 1, size = 21, totalDataCodewords = 16, eccCodewordsPerBlock = 10, alignmentCenters = intArrayOf()),
        VersionSpec(version = 2, size = 25, totalDataCodewords = 28, eccCodewordsPerBlock = 16, alignmentCenters = intArrayOf(6, 18)),
        VersionSpec(version = 3, size = 29, totalDataCodewords = 44, eccCodewordsPerBlock = 26, alignmentCenters = intArrayOf(6, 22)),
        VersionSpec(version = 4, size = 33, totalDataCodewords = 64, eccCodewordsPerBlock = 36, alignmentCenters = intArrayOf(6, 26))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(text: String): Array<BooleanArray> {
        val dataBytes = text.toByteArray(Charsets.UTF_8)
        val spec = VERSIONS.firstOrNull { dataBytes.size + 2 <= it.totalDataCodewords }
            ?: throw IllegalArgumentException("Payload too long for offline QR V1-V4 (${dataBytes.size} bytes)")

        val dataCodewords = buildDataCodewords(dataBytes, spec.totalDataCodewords)
        val eccCodewords = computeReedSolomon(dataCodewords, spec.eccCodewordsPerBlock)
        val allCodewords = IntArray(dataCodewords.size + eccCodewords.size)
        dataCodewords.copyInto(allCodewords, 0)
        eccCodewords.copyInto(allCodewords, dataCodewords.size)

        val size = spec.size
        val baseModules = Array(size) { BooleanArray(size) }
        val functionMask = Array(size) { BooleanArray(size) }

        drawFunctionPatterns(baseModules, functionMask, spec)
        placeDataBits(baseModules, functionMask, allCodewords)

        var bestPenalty = Int.MAX_VALUE
        var bestMatrix = baseModules
        for (mask in 0 until 8) {
            val candidate = Array(size) { r -> baseModules[r].copyOf() }
            applyMask(candidate, functionMask, mask)
            drawFormatBits(candidate, eccLevelBits = 0b00, maskPattern = mask)
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMatrix = candidate
            }
        }
        return bestMatrix
    }

    private fun buildDataCodewords(bytes: ByteArray, capacity: Int): IntArray {
        val bits = ArrayList<Int>(capacity * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        appendBits(0b0100, 4)
        appendBits(bytes.size, 8)
        for (b in bytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val maxBits = capacity * 8
        val terminator = minOf(4, maxBits - bits.size)
        appendBits(0, terminator)
        while (bits.size % 8 != 0) bits.add(0)

        val out = IntArray(capacity)
        var idx = 0
        var bitPos = 0
        while (bitPos < bits.size && idx < capacity) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[bitPos + k]
            }
            out[idx++] = v
            bitPos += 8
        }
        var padToggle = true
        while (idx < capacity) {
            out[idx++] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }
        return out
    }

    private fun computeReedSolomon(data: IntArray, eccCount: Int): IntArray {
        var gen = intArrayOf(1)
        for (i in 0 until eccCount) {
            gen = polyMultiply(gen, intArrayOf(1, GF_EXP[i]))
        }
        val rem = IntArray(eccCount)
        for (d in data) {
            val factor = d xor rem[0]
            System.arraycopy(rem, 1, rem, 0, eccCount - 1)
            rem[eccCount - 1] = 0
            if (factor != 0) {
                for (j in 0 until eccCount) {
                    rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
                }
            }
        }
        return rem
    }

    private fun polyMultiply(a: IntArray, b: IntArray): IntArray {
        val res = IntArray(a.size + b.size - 1)
        for (i in a.indices) {
            for (j in b.indices) {
                res[i + j] = res[i + j] xor gfMul(a[i], b[j])
            }
        }
        return res
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun drawFunctionPatterns(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        spec: VersionSpec
    ) {
        val size = spec.size
        drawFinder(modules, isFunction, 0, 0)
        drawFinder(modules, isFunction, size - 7, 0)
        drawFinder(modules, isFunction, 0, size - 7)

        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            modules[6][i] = dark
            isFunction[6][i] = true
            modules[i][6] = dark
            isFunction[i][6] = true
        }

        for (cy in spec.alignmentCenters) {
            for (cx in spec.alignmentCenters) {
                if ((cx == 6 && cy == 6) ||
                    (cx == 6 && cy == size - 7) ||
                    (cx == size - 7 && cy == 6)
                ) {
                    continue
                }
                drawAlignment(modules, isFunction, cx, cy)
            }
        }

        for (i in 0..8) {
            if (i < size) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in size - 8 until size) {
            isFunction[8][i] = true
            isFunction[i][8] = true
        }
        modules[size - 8][8] = true
        isFunction[size - 8][8] = true
    }

    private fun drawFinder(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        row0: Int,
        col0: Int
    ) {
        val size = modules.size
        for (dy in -1..7) {
            for (dx in -1..7) {
                val r = row0 + dy
                val c = col0 + dx
                if (r !in 0 until size || c !in 0 until size) continue
                val dark = dy in 0..6 && dx in 0..6 && (
                    dy == 0 || dy == 6 || dx == 0 || dx == 6 || (dy in 2..4 && dx in 2..4)
                    )
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }
    }

    private fun drawAlignment(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        cx: Int,
        cy: Int
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dark = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1
                modules[cy + dy][cx + dx] = dark
                isFunction[cy + dy][cx + dx] = true
            }
        }
    }

    private fun placeDataBits(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        codewords: IntArray
    ) {
        val size = modules.size
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var upward = true
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (step in 0 until size) {
                val row = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val col = right - dx
                    if (!isFunction[row][col]) {
                        val bit = if (bitIndex < totalBits) {
                            (codewords[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1 != 0
                        } else {
                            false
                        }
                        modules[row][col] = bit
                        bitIndex++
                    }
                }
            }
            upward = !upward
            right -= 2
        }
    }

    private fun applyMask(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        mask: Int
    ) {
        val size = modules.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunction[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> (r * c) % 2 + (r * c) % 3 == 0
                    6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                    else -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                }
                if (invert) modules[r][c] = !modules[r][c]
            }
        }
    }

    private fun drawFormatBits(
        modules: Array<BooleanArray>,
        eccLevelBits: Int,
        maskPattern: Int
    ) {
        val data = (eccLevelBits shl 3) or maskPattern
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412
        val size = modules.size

        for (i in 0..5) modules[8][i] = ((bits ushr i) and 1) != 0
        modules[8][7] = ((bits ushr 6) and 1) != 0
        modules[8][8] = ((bits ushr 7) and 1) != 0
        modules[7][8] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) modules[14 - i][8] = ((bits ushr i) and 1) != 0

        for (i in 0..7) modules[size - 1 - i][8] = ((bits ushr i) and 1) != 0
        for (i in 8..14) modules[8][size - 15 + i] = ((bits ushr i) and 1) != 0
        modules[size - 8][8] = true
    }

    private fun computePenalty(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0

        for (r in 0 until size) {
            var runColor = modules[r][0]
            var runLen = 1
            for (c in 1 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += runLen - 2
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += runLen - 2
        }
        for (c in 0 until size) {
            var runColor = modules[0][c]
            var runLen = 1
            for (r in 1 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += runLen - 2
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += runLen - 2
        }

        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r][c]
                if (modules[r][c + 1] == color &&
                    modules[r + 1][c] == color &&
                    modules[r + 1][c + 1] == color
                ) {
                    penalty += 3
                }
            }
        }

        return penalty
    }
}
