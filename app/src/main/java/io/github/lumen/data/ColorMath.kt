package io.github.lumen.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Pure ARGB colour helpers (no Android dependencies, unit-testable). */
object ColorMath {

    fun argb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    fun red(c: Int) = (c shr 16) and 0xFF
    fun green(c: Int) = (c shr 8) and 0xFF
    fun blue(c: Int) = c and 0xFF

    /** Returns [h 0..360, s 0..1, l 0..1]. */
    fun toHsl(c: Int): FloatArray {
        val r = red(c) / 255f
        val g = green(c) / 255f
        val b = blue(c) / 255f
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) / 2f
        if (mx == mn) return floatArrayOf(0f, 0f, l)
        val d = mx - mn
        val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f))
            g -> ((b - r) / d + 2f)
            else -> ((r - g) / d + 4f)
        } * 60f
        return floatArrayOf(h, s, l)
    }

    fun fromHsl(h: Float, s: Float, l: Float): Int {
        val hh = ((h % 360f) + 360f) % 360f
        val ss = s.coerceIn(0f, 1f)
        val ll = l.coerceIn(0f, 1f)
        val c = (1f - abs(2f * ll - 1f)) * ss
        val x = c * (1f - abs((hh / 60f) % 2f - 1f))
        val m = ll - c / 2f
        val (r, g, b) = when {
            hh < 60f -> Triple(c, x, 0f)
            hh < 120f -> Triple(x, c, 0f)
            hh < 180f -> Triple(0f, c, x)
            hh < 240f -> Triple(0f, x, c)
            hh < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return argb(((r + m) * 255f + 0.5f).toInt(), ((g + m) * 255f + 0.5f).toInt(), ((b + m) * 255f + 0.5f).toInt())
    }

    fun withLightness(c: Int, l: Float): Int {
        val hsl = toHsl(c)
        return fromHsl(hsl[0], hsl[1], l)
    }

    fun withSaturation(c: Int, s: Float): Int {
        val hsl = toHsl(c)
        return fromHsl(hsl[0], s, hsl[2])
    }

    fun shiftHue(c: Int, degrees: Float): Int {
        val hsl = toHsl(c)
        return fromHsl(hsl[0] + degrees, hsl[1], hsl[2])
    }

    /** WCAG relative luminance 0..1. */
    fun luminance(c: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(red(c)) + 0.7152 * ch(green(c)) + 0.0722 * ch(blue(c))
    }

    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /** Dark or light text colour for something drawn on [background]. */
    fun onColor(background: Int, dark: Int = 0xFF141210.toInt(), light: Int = 0xFFF1EFE8.toInt()): Int =
        if (contrast(background, dark) >= contrast(background, light)) dark else light

    fun lerp(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        fun mix(x: Int, y: Int) = (x + (y - x) * f + 0.5f).toInt()
        return argb(mix(red(a), red(b)), mix(green(a), green(b)), mix(blue(a), blue(b)))
    }

    /** Same colour with alpha in 0..1. */
    fun withAlpha(c: Int, a: Float): Int = ((a.coerceIn(0f, 1f) * 255f + 0.5f).toInt() shl 24) or (c and 0xFFFFFF)

    /** Hue distance in degrees, 0..180. */
    fun hueDistance(a: Int, b: Int): Float {
        val d = abs(toHsl(a)[0] - toHsl(b)[0]) % 360f
        return if (d > 180f) 360f - d else d
    }
}
