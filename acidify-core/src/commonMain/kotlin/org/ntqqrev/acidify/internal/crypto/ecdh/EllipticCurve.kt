package org.ntqqrev.acidify.internal.crypto.ecdh

/**
 * Affine point on a prime-field elliptic curve.
 */
internal class AffinePoint(
    val x: IntArray,
    val y: IntArray,
    val isInfinity: Boolean = false,
)

/**
 * Mutable Jacobian point (X, Y, Z) representing affine (X/Z^2, Y/Z^3), with Z == 0 as infinity.
 */
internal class JacobianPoint(limbs: Int) {
    val x = IntArray(limbs)
    val y = IntArray(limbs)
    val z = IntArray(limbs)
}

/**
 * Short Weierstrass elliptic curve y^2 = x^3 + ax + b (mod p) with Jacobian coordinate arithmetic.
 */
internal class EllipticCurve(
    val field: PrimeField,
    val a: IntArray,
    val b: IntArray,
    val gx: IntArray,
    val gy: IntArray,
    val n: IntArray,
    val packSize: Int,
    private val aIsZero: Boolean,
    private val aIsMinus3: Boolean,
) {
    val limbs: Int = field.limbs
    val byteSize: Int = field.byteSize
    val generator = AffinePoint(gx, gy)

    fun isOnCurve(point: AffinePoint): Boolean {
        if (point.isInfinity) return true
        if (field.compare(point.x, field.p) >= 0 || field.compare(point.y, field.p) >= 0) {
            return false
        }
        val wide = field.allocWide()
        val lhs = field.alloc()
        val rhs = field.alloc()
        val tmp = field.alloc()

        field.sqr(point.y, lhs, wide) // y^2
        computeRhs(point.x, rhs, tmp, wide) // x^3 + ax + b
        return field.compare(lhs, rhs) == 0
    }

    fun decompressY(x: IntArray, oddY: Boolean): IntArray {
        val wide = field.allocWide()
        val rhs = field.alloc()
        val tmp = field.alloc()
        val y = field.alloc()

        computeRhs(x, rhs, tmp, wide)
        field.sqrt(rhs, y, wide)

        // Verify y^2 == rhs (ensures x corresponds to a valid point on the curve)
        field.sqr(y, tmp, wide)
        require(field.compare(tmp, rhs) == 0) { "Invalid compressed public key: point not on curve" }

        if (field.isEven(y) == oddY) {
            field.neg(y, y)
        }
        return y
    }

    private fun computeRhs(x: IntArray, rhs: IntArray, tmp: IntArray, wide: IntArray) {
        field.sqr(x, tmp, wide) // x^2
        field.mul(tmp, x, rhs, wide) // x^3
        if (!aIsZero) {
            field.mul(a, x, tmp, wide) // a*x
            field.add(rhs, tmp, rhs)
        }
        field.add(rhs, b, rhs) // x^3 + ax + b
    }

    /**
     * Scalar multiplication k * P using Jacobian coordinates with mixed addition.
     * Performs only a single field inversion at the very end to convert back to affine.
     */
    fun scalarMul(scalar: IntArray, point: AffinePoint): AffinePoint {
        if (point.isInfinity || field.isZero(scalar)) {
            return AffinePoint(field.alloc(), field.alloc(), isInfinity = true)
        }

        val acc = JacobianPoint(limbs)
        val wide = field.allocWide()
        val t1 = field.alloc()
        val t2 = field.alloc()
        val t3 = field.alloc()
        val t4 = field.alloc()
        val t5 = field.alloc()
        val t6 = field.alloc()

        val highestBit = highestSetBit(scalar)
        if (highestBit < 0) {
            return AffinePoint(field.alloc(), field.alloc(), isInfinity = true)
        }

        // Start from MSB so we use mixed addition against the affine input point
        field.copy(point.x, acc.x)
        field.copy(point.y, acc.y)
        field.setOne(acc.z)

        for (bit in highestBit - 1 downTo 0) {
            pointDouble(acc, t1, t2, t3, t4, t5, t6, wide)
            if (((scalar[bit ushr 5] ushr (bit and 31)) and 1) != 0) {
                pointAddMixed(acc, point, t1, t2, t3, t4, t5, t6, wide)
            }
        }

        return toAffine(acc, t1, t2, wide)
    }

    private fun pointDouble(
        p: JacobianPoint,
        t1: IntArray,
        t2: IntArray,
        t3: IntArray,
        t4: IntArray,
        t5: IntArray,
        t6: IntArray,
        wide: IntArray,
    ) {
        if (field.isZero(p.z) || field.isZero(p.y)) {
            field.setZero(p.z)
            return
        }

        if (aIsZero) {
            // dbl-2009-l (a = 0): 2M + 5S
            // A = X^2, B = Y^2, C = B^2
            field.sqr(p.x, t1, wide) // t1 = A
            field.sqr(p.y, t2, wide) // t2 = B
            field.sqr(t2, t3, wide) // t3 = C
            // D = 2 * ((X + B)^2 - A - C) = 4*X*Y^2
            field.add(p.x, t2, t4)
            field.sqr(t4, t4, wide)
            field.sub(t4, t1, t4)
            field.sub(t4, t3, t4)
            field.mul2(t4, t4) // t4 = D
            // E = 3 * A
            field.mul2(t1, t5)
            field.add(t5, t1, t5) // t5 = E
            // Z3 = 2 * Y * Z
            field.mul(p.y, p.z, p.z, wide)
            field.mul2(p.z, p.z)
            // X3 = E^2 - 2*D
            field.sqr(t5, p.x, wide)
            field.sub(p.x, t4, p.x)
            field.sub(p.x, t4, p.x)
            // Y3 = E * (D - X3) - 8*C
            field.sub(t4, p.x, t6)
            field.mul(t5, t6, p.y, wide)
            field.mul2(t3, t3) // 2C
            field.mul2(t3, t3) // 4C
            field.mul2(t3, t3) // 8C
            field.sub(p.y, t3, p.y)
        } else if (aIsMinus3) {
            // dbl-2001-b (a = -3): 3M + 5S
            // delta = Z^2, gamma = Y^2, beta = X * gamma
            field.sqr(p.z, t1, wide) // t1 = delta
            field.sqr(p.y, t2, wide) // t2 = gamma
            field.mul(p.x, t2, t3, wide) // t3 = beta
            // alpha = 3 * (X - delta) * (X + delta)
            field.sub(p.x, t1, t4)
            field.add(p.x, t1, t5)
            field.mul(t4, t5, t4, wide)
            field.mul2(t4, t5)
            field.add(t5, t4, t4) // t4 = alpha
            // Z3 = (Y + Z)^2 - gamma - delta
            field.add(p.y, p.z, t5)
            field.sqr(t5, p.z, wide)
            field.sub(p.z, t2, p.z)
            field.sub(p.z, t1, p.z)
            // X3 = alpha^2 - 8*beta
            field.mul2(t3, t3) // 2*beta
            field.mul2(t3, t3) // 4*beta
            field.sqr(t4, p.x, wide)
            field.sub(p.x, t3, p.x)
            field.sub(p.x, t3, p.x)
            // Y3 = alpha * (4*beta - X3) - 8*gamma^2
            field.sub(t3, p.x, t5)
            field.mul(t4, t5, p.y, wide)
            field.sqr(t2, t6, wide)
            field.mul2(t6, t6) // 2*gamma^2
            field.mul2(t6, t6) // 4*gamma^2
            field.mul2(t6, t6) // 8*gamma^2
            field.sub(p.y, t6, p.y)
        } else {
            // General Jacobian doubling
            field.sqr(p.z, t1, wide) // Z^2
            field.sqr(t1, t1, wide) // Z^4
            field.mul(a, t1, t1, wide) // a*Z^4
            field.sqr(p.x, t2, wide) // X^2
            field.mul2(t2, t3)
            field.add(t3, t2, t2) // 3*X^2
            field.add(t2, t1, t4) // M = 3*X^2 + a*Z^4

            field.sqr(p.y, t2, wide) // Y^2
            field.mul(p.x, t2, t3, wide)
            field.mul2(t3, t3)
            field.mul2(t3, t3) // S = 4*X*Y^2

            field.mul(p.y, p.z, p.z, wide)
            field.mul2(p.z, p.z) // Z3 = 2*Y*Z

            field.sqr(t4, p.x, wide)
            field.sub(p.x, t3, p.x)
            field.sub(p.x, t3, p.x) // X3 = M^2 - 2*S

            field.sub(t3, p.x, t5)
            field.mul(t4, t5, p.y, wide)
            field.sqr(t2, t6, wide)
            field.mul2(t6, t6)
            field.mul2(t6, t6)
            field.mul2(t6, t6)
            field.sub(p.y, t6, p.y) // Y3 = M*(S - X3) - 8*Y^4
        }
    }

    private fun pointAddMixed(
        p: JacobianPoint,
        q: AffinePoint,
        t1: IntArray,
        t2: IntArray,
        t3: IntArray,
        t4: IntArray,
        t5: IntArray,
        t6: IntArray,
        wide: IntArray,
    ) {
        if (field.isZero(p.z)) {
            field.copy(q.x, p.x)
            field.copy(q.y, p.y)
            field.setOne(p.z)
            return
        }

        // Z1Z1 = Z1^2
        field.sqr(p.z, t1, wide) // t1 = Z1^2
        // U2 = x2 * Z1^2
        field.mul(q.x, t1, t2, wide) // t2 = U2
        // S2 = y2 * Z1 * Z1^2
        field.mul(p.z, t1, t3, wide) // t3 = Z1^3
        field.mul(q.y, t3, t3, wide) // t3 = S2
        // H = U2 - X1, r = S2 - Y1
        field.sub(t2, p.x, t2) // t2 = H
        field.sub(t3, p.y, t3) // t3 = r

        if (field.isZero(t2)) {
            if (field.isZero(t3)) {
                pointDouble(p, t1, t2, t3, t4, t5, t6, wide)
            } else {
                field.setZero(p.z)
            }
            return
        }

        // H2 = H^2, H3 = H * H2, U1H2 = X1 * H2
        field.sqr(t2, t4, wide) // t4 = H2
        field.mul(t2, t4, t5, wide) // t5 = H3
        field.mul(p.x, t4, t6, wide) // t6 = U1H2

        // Z3 = Z1 * H
        field.mul(p.z, t2, p.z, wide)
        // X3 = r^2 - H3 - 2*U1H2
        field.sqr(t3, p.x, wide)
        field.sub(p.x, t5, p.x)
        field.sub(p.x, t6, p.x)
        field.sub(p.x, t6, p.x)
        // Y3 = r * (U1H2 - X3) - Y1 * H3
        field.sub(t6, p.x, t1)
        field.mul(t3, t1, t1, wide)
        field.mul(p.y, t5, t4, wide)
        field.sub(t1, t4, p.y)
    }

    private fun toAffine(
        p: JacobianPoint,
        zInv: IntArray,
        zInv2: IntArray,
        wide: IntArray,
    ): AffinePoint {
        if (field.isZero(p.z)) {
            return AffinePoint(field.alloc(), field.alloc(), isInfinity = true)
        }
        val x = field.alloc()
        val y = field.alloc()
        field.inv(p.z, zInv, wide) // Z^-1
        field.sqr(zInv, zInv2, wide) // Z^-2
        field.mul(p.x, zInv2, x, wide) // X * Z^-2
        field.mul(zInv2, zInv, zInv2, wide) // Z^-3
        field.mul(p.y, zInv2, y, wide) // Y * Z^-3
        return AffinePoint(x, y)
    }

    private fun highestSetBit(a: IntArray): Int {
        for (i in limbs - 1 downTo 0) {
            val v = a[i]
            if (v != 0) {
                return (i shl 5) + (31 - v.countLeadingZeroBits())
            }
        }
        return -1
    }

    companion object {
        val secp192k1: EllipticCurve by lazy {
            EllipticCurve(
                field = Secp192k1Field,
                a = IntArray(6),
                b = intArrayOf(3, 0, 0, 0, 0, 0),
                gx = intArrayOf(
                    0xeae06c7d.toInt(), 0x1da5d1b1, 0x80b7f434.toInt(),
                    0x26b07d02, 0xc057e9ae.toInt(), 0xdb4ff10e.toInt(),
                ),
                gy = intArrayOf(
                    0xd95e2f9d.toInt(), 0x4082aa88, 0x15be8634,
                    0x844163d0.toInt(), 0x9c5628a7.toInt(), 0x9b2f2f6d.toInt(),
                ),
                n = intArrayOf(
                    0x74defd8d, 0x0f69466a, 0x26f2fc17,
                    0xfffffffe.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(),
                ),
                packSize = 24,
                aIsZero = true,
                aIsMinus3 = false,
            )
        }

        val prime256v1: EllipticCurve by lazy {
            EllipticCurve(
                field = Prime256v1Field,
                a = intArrayOf(
                    0xfffffffc.toInt(), 0xffffffff.toInt(), 0xffffffff.toInt(), 0x00000000,
                    0x00000000, 0x00000000, 0x00000001, 0xffffffff.toInt(),
                ),
                b = intArrayOf(
                    0x27d2604b, 0x3bce3c3e, 0xcc53b0f6.toInt(), 0x651d06b0,
                    0x769886bc, 0xb3ebbd55.toInt(), 0xaa3a93e7.toInt(), 0x5ac635d8,
                ),
                gx = intArrayOf(
                    0xd898c296.toInt(), 0xf4a13945.toInt(), 0x2deb33a0, 0x77037d81,
                    0x63a440f2, 0xf8bce6e5.toInt(), 0xe12c4247.toInt(), 0x6b17d1f2,
                ),
                gy = intArrayOf(
                    0x37bf51f5, 0xcbb64068.toInt(), 0x6b315ece, 0x2bce3357,
                    0x7c0f9e16, 0x8ee7eb4a.toInt(), 0xfe1a7f9b.toInt(), 0x4fe342e2,
                ),
                n = intArrayOf(
                    0xfc632551.toInt(), 0xf3b9cac2.toInt(), 0xa7179e84.toInt(), 0xbce6faad.toInt(),
                    0xffffffff.toInt(), 0xffffffff.toInt(), 0x00000000, 0xffffffff.toInt(),
                ),
                packSize = 16,
                aIsZero = false,
                aIsMinus3 = true,
            )
        }
    }
}
