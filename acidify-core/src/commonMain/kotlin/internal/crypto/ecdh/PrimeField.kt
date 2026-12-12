package org.ntqqrev.acidify.internal.crypto.ecdh

/**
 * Fixed-width prime field arithmetic over 32-bit little-endian unsigned limbs stored in [IntArray].
 * All hot-path operations write into caller-supplied buffers to avoid heap allocations.
 */
internal abstract class PrimeField(
    val limbs: Int,
    val p: IntArray,
    val pMinus2: IntArray,
    val pPlus1Div4: IntArray,
) {
    val byteSize: Int = limbs * 4

    fun alloc(): IntArray = IntArray(limbs)

    fun allocWide(): IntArray = IntArray(limbs * 2)

    fun isZero(a: IntArray): Boolean {
        for (i in 0 until limbs) {
            if (a[i] != 0) return false
        }
        return true
    }

    fun isEven(a: IntArray): Boolean = (a[0] and 1) == 0

    fun setZero(out: IntArray) {
        out.fill(0)
    }

    fun setOne(out: IntArray) {
        out.fill(0)
        out[0] = 1
    }

    fun copy(src: IntArray, dst: IntArray) {
        src.copyInto(dst, 0, 0, limbs)
    }

    fun compare(a: IntArray, b: IntArray): Int {
        for (i in limbs - 1 downTo 0) {
            val ai = a[i].toLong() and MASK
            val bi = b[i].toLong() and MASK
            if (ai != bi) return if (ai < bi) -1 else 1
        }
        return 0
    }

    fun addRaw(a: IntArray, b: IntArray, out: IntArray): Int {
        var carry = 0L
        for (i in 0 until limbs) {
            val sum = (a[i].toLong() and MASK) + (b[i].toLong() and MASK) + carry
            out[i] = sum.toInt()
            carry = sum ushr 32
        }
        return carry.toInt()
    }

    fun subRaw(a: IntArray, b: IntArray, out: IntArray): Int {
        var borrow = 0L
        for (i in 0 until limbs) {
            val diff = (a[i].toLong() and MASK) - (b[i].toLong() and MASK) - borrow
            out[i] = diff.toInt()
            borrow = diff ushr 63
        }
        return borrow.toInt()
    }

    fun add(a: IntArray, b: IntArray, out: IntArray) {
        val carry = addRaw(a, b, out)
        if (carry != 0 || compare(out, p) >= 0) {
            subRaw(out, p, out)
        }
    }

    fun sub(a: IntArray, b: IntArray, out: IntArray) {
        val borrow = subRaw(a, b, out)
        if (borrow != 0) {
            addRaw(out, p, out)
        }
    }

    fun neg(a: IntArray, out: IntArray) {
        if (isZero(a)) {
            setZero(out)
        } else {
            subRaw(p, a, out)
        }
    }

    fun mul2(a: IntArray, out: IntArray) {
        var carry = 0
        for (i in 0 until limbs) {
            val v = a[i]
            out[i] = (v shl 1) or carry
            carry = v ushr 31
        }
        if (carry != 0 || compare(out, p) >= 0) {
            subRaw(out, p, out)
        }
    }

    fun mul(a: IntArray, b: IntArray, out: IntArray, wide: IntArray) {
        wide.fill(0)
        for (i in 0 until limbs) {
            val ai = a[i].toLong() and MASK
            if (ai == 0L) continue
            var carry = 0L
            for (j in 0 until limbs) {
                val prod = ai * (b[j].toLong() and MASK) + (wide[i + j].toLong() and MASK) + carry
                wide[i + j] = prod.toInt()
                carry = prod ushr 32
            }
            wide[i + limbs] = carry.toInt()
        }
        reduce(wide, out)
    }

    fun sqr(a: IntArray, out: IntArray, wide: IntArray) {
        wide.fill(0)
        // Cross products (i < j)
        for (i in 0 until limbs - 1) {
            val ai = a[i].toLong() and MASK
            if (ai == 0L) continue
            var carry = 0L
            for (j in i + 1 until limbs) {
                val prod = ai * (a[j].toLong() and MASK) + (wide[i + j].toLong() and MASK) + carry
                wide[i + j] = prod.toInt()
                carry = prod ushr 32
            }
            wide[i + limbs] = carry.toInt()
        }
        // Double cross products
        var shiftCarry = 0
        for (k in 0 until limbs * 2) {
            val v = wide[k]
            wide[k] = (v shl 1) or shiftCarry
            shiftCarry = v ushr 31
        }
        // Add diagonal squares a[i]^2
        var carry = 0L
        for (i in 0 until limbs) {
            val ai = a[i].toLong() and MASK
            val sq = ai * ai
            val lo = (wide[2 * i].toLong() and MASK) + (sq and MASK) + carry
            wide[2 * i] = lo.toInt()
            val hi = (wide[2 * i + 1].toLong() and MASK) + (sq ushr 32) + (lo ushr 32)
            wide[2 * i + 1] = hi.toInt()
            carry = hi ushr 32
        }
        reduce(wide, out)
    }

    protected abstract fun reduce(wide: IntArray, out: IntArray)

    fun pow(base: IntArray, exp: IntArray, out: IntArray, wide: IntArray) {
        val acc = alloc()
        val cur = alloc()
        setOne(acc)
        copy(base, cur)
        val totalBits = limbs * 32
        for (bit in 0 until totalBits) {
            if (((exp[bit ushr 5] ushr (bit and 31)) and 1) != 0) {
                mul(acc, cur, acc, wide)
            }
            if (bit < totalBits - 1) {
                sqr(cur, cur, wide)
            }
        }
        copy(acc, out)
    }

    fun inv(a: IntArray, out: IntArray, wide: IntArray) {
        pow(a, pMinus2, out, wide)
    }

    fun sqrt(a: IntArray, out: IntArray, wide: IntArray) {
        pow(a, pPlus1Div4, out, wide)
    }

    fun fromBigEndianBytes(bytes: ByteArray, offset: Int, length: Int, out: IntArray) {
        out.fill(0)
        for (i in 0 until length) {
            val b = bytes[offset + length - 1 - i].toInt() and 0xFF
            val limbIdx = i ushr 2
            if (limbIdx < limbs) {
                out[limbIdx] = out[limbIdx] or (b shl ((i and 3) shl 3))
            }
        }
    }

    fun toBigEndianBytes(a: IntArray, out: ByteArray, offset: Int) {
        for (i in 0 until byteSize) {
            val limbIdx = i ushr 2
            val shift = (i and 3) shl 3
            out[offset + byteSize - 1 - i] = (a[limbIdx] ushr shift).toByte()
        }
    }

    companion object {
        const val MASK: Long = 0xFFFF_FFFFL
    }
}

/**
 * Prime field for secp192k1: p = 2^192 - 2^32 - 4553
 */
internal object Secp192k1Field : PrimeField(
    limbs = 6,
    p = intArrayOf(
        0xffffee37.toInt(), 0xfffffffe.toInt(), 0xffffffff.toInt(),
        0xffffffff.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(),
    ),
    pMinus2 = intArrayOf(
        0xffffee35.toInt(), 0xfffffffe.toInt(), 0xffffffff.toInt(),
        0xffffffff.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(),
    ),
    pPlus1Div4 = intArrayOf(
        0xbffffb8e.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(),
        0xffffffff.toInt(), 0xffffffff.toInt(), 0x3fffffff.toInt(),
    ),
) {
    private const val C_LO: Long = 0x11C9L // 4553; 2^192 ≡ 2^32 + 0x11C9 (mod p)

    override fun reduce(wide: IntArray, out: IntArray) {
        // Step 1: R1 = T_lo + T_hi * 0x11C9 + (T_hi << 32)
        var acc = (wide[0].toLong() and MASK) + (wide[6].toLong() and MASK) * C_LO
        out[0] = acc.toInt()
        acc = acc ushr 32

        for (i in 1 until 6) {
            acc += (wide[i].toLong() and MASK) +
                    (wide[i + 6].toLong() and MASK) * C_LO +
                    (wide[i + 5].toLong() and MASK)
            out[i] = acc.toInt()
            acc = acc ushr 32
        }

        // Remaining overflow above bit 192: ov = acc + wide[11]
        val ov = acc + (wide[11].toLong() and MASK)

        // Step 2: fold ov * 2^192 ≡ ov * 0x11C9 + (ov << 32)
        val lowPart = ov * C_LO
        var c = (out[0].toLong() and MASK) + (lowPart and MASK)
        out[0] = c.toInt()
        c = (c ushr 32) + (lowPart ushr 32)

        c += (out[1].toLong() and MASK) + (ov and MASK)
        out[1] = c.toInt()
        c = (c ushr 32) + (ov ushr 32)

        for (i in 2 until 6) {
            c += (out[i].toLong() and MASK)
            out[i] = c.toInt()
            c = c ushr 32
        }

        // Step 3: fold any final carry out of bit 192 (at most 1)
        if (c != 0L) {
            var c2 = (out[0].toLong() and MASK) + c * C_LO
            out[0] = c2.toInt()
            c2 = (c2 ushr 32) + (out[1].toLong() and MASK) + c
            out[1] = c2.toInt()
            c2 = c2 ushr 32
            for (i in 2 until 6) {
                if (c2 == 0L) break
                c2 += (out[i].toLong() and MASK)
                out[i] = c2.toInt()
                c2 = c2 ushr 32
            }
        }

        if (compare(out, p) >= 0) {
            subRaw(out, p, out)
        }
    }
}

/**
 * Prime field for prime256v1 (NIST P-256): p = 2^256 - 2^224 + 2^192 + 2^96 - 1
 */
internal object Prime256v1Field : PrimeField(
    limbs = 8,
    p = intArrayOf(
        0xffffffff.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(), 0x00000000,
        0x00000000, 0x00000000, 0x00000001, 0xffffffff.toInt(),
    ),
    pMinus2 = intArrayOf(
        0xfffffffd.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(), 0x00000000,
        0x00000000, 0x00000000, 0x00000001, 0xffffffff.toInt(),
    ),
    pPlus1Div4 = intArrayOf(
        0x00000000, 0x00000000, 0x40000000, 0x00000000,
        0x00000000, 0x40000000, 0xc0000000.toInt(), 0x3fffffff,
    ),
) {
    override fun reduce(wide: IntArray, out: IntArray) {
        val c0 = wide[0].toLong() and MASK
        val c1 = wide[1].toLong() and MASK
        val c2 = wide[2].toLong() and MASK
        val c3 = wide[3].toLong() and MASK
        val c4 = wide[4].toLong() and MASK
        val c5 = wide[5].toLong() and MASK
        val c6 = wide[6].toLong() and MASK
        val c7 = wide[7].toLong() and MASK
        val c8 = wide[8].toLong() and MASK
        val c9 = wide[9].toLong() and MASK
        val c10 = wide[10].toLong() and MASK
        val c11 = wide[11].toLong() and MASK
        val c12 = wide[12].toLong() and MASK
        val c13 = wide[13].toLong() and MASK
        val c14 = wide[14].toLong() and MASK
        val c15 = wide[15].toLong() and MASK

        // NIST FIPS 186-4 P-256 Solinas reduction
        var d = c0 + c8 + c9 - c11 - c12 - c13 - c14
        out[0] = d.toInt()
        d = (d shr 32) + c1 + c9 + c10 - c12 - c13 - c14 - c15
        out[1] = d.toInt()
        d = (d shr 32) + c2 + c10 + c11 - c13 - c14 - c15
        out[2] = d.toInt()
        d = (d shr 32) + c3 + (c11 shl 1) + (c12 shl 1) + c13 - c15 - c8 - c9
        out[3] = d.toInt()
        d = (d shr 32) + c4 + (c12 shl 1) + (c13 shl 1) + c14 - c9 - c10
        out[4] = d.toInt()
        d = (d shr 32) + c5 + (c13 shl 1) + (c14 shl 1) + c15 - c10 - c11
        out[5] = d.toInt()
        d = (d shr 32) + c6 + c13 + c14 * 3L + (c15 shl 1) - c8 - c9
        out[6] = d.toInt()
        d = (d shr 32) + c7 + c8 + c15 * 3L - c10 - c11 - c12 - c13
        out[7] = d.toInt()

        var carry = (d shr 32).toInt()
        while (carry > 0) {
            carry -= subRaw(out, p, out)
        }
        while (carry < 0) {
            carry += addRaw(out, p, out)
        }
        if (compare(out, p) >= 0) {
            subRaw(out, p, out)
        }
    }
}
