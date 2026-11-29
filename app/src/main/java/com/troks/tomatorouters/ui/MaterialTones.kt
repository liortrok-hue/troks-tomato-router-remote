package com.troks.tomatorouters.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A Material 3 tonal palette: one hue in every tone from 0 (black) to 100 (white), in HCT, the color
 * space of Google's Material color system (CAM16 hue and chroma, with CIE L* as the tone). Equal
 * tones are equally light whatever the hue, which is what keeps text readable on any color.
 */
internal class MaterialTones private constructor(private val hue: Double, val chroma: Double) {

    constructor(seed: Color) : this(hueChroma(seed))
    private constructor(hc: Pair<Double, Double>) : this(hc.first, hc.second)

    /** The same hue, with a chroma between [min] and [max]. */
    fun chroma(min: Double, max: Double = 200.0) = MaterialTones(hue, chroma.coerceIn(min, max))

    /** The color at [tone]; as colorful as asked, or as the screen can show at that tone. */
    fun tone(tone: Int): Color {
        if (tone <= 0) return Color.Black
        if (tone >= 100) return Color.White
        val y = if (tone > 8) 100 * ((tone + 16) / 116.0).pow(3) else tone / 903.2962962962963 * 100
        solve(chroma, y)?.let { return it }
        var lo = 0.0
        var hi = chroma
        var best = solve(0.0, y) ?: Color.Gray
        repeat(14) {
            val mid = (lo + hi) / 2
            val c = solve(mid, y)
            if (c != null) { best = c; lo = mid } else hi = mid
        }
        return best
    }

    /** The color of this hue with chroma [c] and luminance [y]; null when the screen can't show it. */
    private fun solve(c: Double, y: Double): Color? {
        var lo = 0.0
        var hi = 100.0
        var xyz = DoubleArray(3)
        repeat(22) {
            val j = (lo + hi) / 2
            xyz = toXyz(j, c, hue)
            if (xyz[1] < y) lo = j else hi = j
        }
        val (x, yy, z) = xyz
        val r = 3.2413774792388685 * x - 1.5376652402851851 * yy - 0.49885366846268053 * z
        val g = -0.9691452513005321 * x + 1.8758853451067872 * yy + 0.04156585616912061 * z
        val b = 0.05562093689691305 * x - 0.20395524564742123 * yy + 1.0571799111220335 * z
        val ok = -0.02..100.02
        if (r !in ok || g !in ok || b !in ok) return null
        fun f(v: Double) = (v / 100).coerceIn(0.0, 1.0).toFloat()
        return Color(f(r), f(g), f(b), 1f, ColorSpaces.LinearSrgb).convert(ColorSpaces.Srgb)
    }

    private companion object {
        // CAM16 in Material's standard viewing conditions
        const val N = 0.18418651851244416
        const val AW = 29.980997194447333
        const val NBB = 1.0169191804458757
        const val CZ = 0.69 * 1.909169568483652
        const val FL = 0.3884814537800353
        val RGB_D = doubleArrayOf(1.02117770275752, 0.9863077294280124, 0.9339605082802299)
        val CHROMA_N = (1.64 - 0.29.pow(N)).pow(0.73)

        fun eccentricity(hueRad: Double) = 0.25 * (cos(hueRad + 2) + 3.8) * (50000.0 / 13) * NBB

        fun hueChroma(color: Color): Pair<Double, Double> {
            val l = color.convert(ColorSpaces.LinearSrgb)
            val r = l.red * 100.0
            val g = l.green * 100.0
            val b = l.blue * 100.0
            val x = 0.41233895 * r + 0.35762064 * g + 0.18051042 * b
            val y = 0.2126 * r + 0.7152 * g + 0.0722 * b
            val z = 0.01932141 * r + 0.11916382 * g + 0.95034478 * b
            fun adapt(cone: Double, d: Double): Double {
                val f = (FL * abs(d * cone) / 100).pow(0.42)
                return sign(d * cone) * 400 * f / (f + 27.13)
            }
            val ra = adapt(0.401288 * x + 0.650173 * y - 0.051461 * z, RGB_D[0])
            val ga = adapt(-0.250268 * x + 1.204414 * y + 0.045854 * z, RGB_D[1])
            val ba = adapt(-0.002079 * x + 0.048952 * y + 0.953127 * z, RGB_D[2])
            val a = (11 * ra - 12 * ga + ba) / 11
            val bb = (ra + ga - 2 * ba) / 9
            val u = (20 * ra + 20 * ga + 21 * ba) / 20
            val p2 = (40 * ra + 20 * ga + ba) / 20
            val hue = (atan2(bb, a) * 180 / PI + 360) % 360
            val j = 100 * (p2 * NBB / AW).pow(CZ)
            val t = eccentricity(hue * PI / 180) * hypot(a, bb) / (u + 0.305)
            return hue to CHROMA_N * t.pow(0.9) * sqrt(j / 100)
        }

        fun toXyz(j: Double, chroma: Double, hue: Double): DoubleArray {
            if (j <= 0.0) return DoubleArray(3)
            val t = (chroma / sqrt(j / 100) / CHROMA_N).pow(1 / 0.9)
            val h = hue * PI / 180
            val p1 = eccentricity(h)
            val p2 = AW * (j / 100).pow(1 / CZ) / NBB
            val gamma = 23 * (p2 + 0.305) * t / (23 * p1 + 11 * t * cos(h) + 108 * t * sin(h))
            val a = gamma * cos(h)
            val b = gamma * sin(h)
            fun cone(v: Double, d: Double): Double {
                val base = maxOf(0.0, 27.13 * abs(v) / (400 - abs(v)))
                return sign(v) * (100 / FL) * base.pow(1 / 0.42) / d
            }
            val rf = cone((460 * p2 + 451 * a + 288 * b) / 1403, RGB_D[0])
            val gf = cone((460 * p2 - 891 * a - 261 * b) / 1403, RGB_D[1])
            val bf = cone((460 * p2 - 220 * a - 6300 * b) / 1403, RGB_D[2])
            return doubleArrayOf(
                1.86206786 * rf - 1.01125463 * gf + 0.14918677 * bf,
                0.38752654 * rf + 0.62144744 * gf - 0.00897398 * bf,
                -0.0158415 * rf - 0.03412294 * gf + 1.04996444 * bf,
            )
        }
    }
}
