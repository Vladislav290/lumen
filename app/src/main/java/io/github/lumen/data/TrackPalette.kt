package io.github.lumen.data

import io.github.lumen.data.ColorMath.fromHsl
import io.github.lumen.data.ColorMath.shiftHue
import io.github.lumen.data.ColorMath.toHsl
import io.github.lumen.data.ColorMath.withLightness

/**
 * Colours derived from an album cover: four blob colours, a deep background and an accent for UI.
 * Built from plain ARGB swatches so it can be unit-tested without Android's Palette.
 */
data class TrackPalette(
    val blobs: List<Int>,
    val background: Int,
    val accent: Int,
) {
    init {
        require(blobs.size == BLOBS) { "need $BLOBS blob colours" }
    }

    /** Variant for the user's colour mode. */
    fun forMode(mode: ColorMode): TrackPalette = when (mode) {
        ColorMode.ALBUM, ColorMode.CUSTOM -> this
        ColorMode.VIVID -> TrackPalette(
            blobs = blobs.map { c ->
                val (h, s, l) = toHsl(c).let { Triple(it[0], it[1], it[2]) }
                fromHsl(h, (s * 1.35f + 0.1f).coerceAtMost(1f), l.coerceIn(0.42f, 0.66f))
            },
            background = background,
            accent = accent,
        )
        ColorMode.MONO -> {
            val lum = blobs.map { (ColorMath.luminance(it) * 255).toInt() }
            TrackPalette(
                blobs = lum.mapIndexed { i, v -> val g = (v * 0.8 + 30 + i * 8).toInt(); ColorMath.argb(g, g, g) },
                background = ColorMath.argb(10, 10, 10),
                accent = ColorMath.argb(235, 235, 235),
            )
        }
    }

    companion object {
        const val BLOBS = 4

        /** Warm default shown before any song has played. */
        val DEFAULT = TrackPalette(
            blobs = listOf(0xFFEF9F27.toInt(), 0xFFD85A30.toInt(), 0xFFFAC775.toInt(), 0xFF993C1D.toInt()),
            background = 0xFF1C120A.toInt(),
            accent = 0xFFFAC775.toInt(),
        )

        /**
         * Builds a palette from swatches ordered by preference (vibrant first) plus the dominant colour.
         * Guarantees four distinct-enough blob colours, a dark background and a readable accent.
         */
        fun fromSwatches(preferred: List<Int>, dominant: Int?): TrackPalette {
            val base = dominant ?: preferred.firstOrNull() ?: return DEFAULT
            val picked = ArrayList<Int>()
            for (c in preferred + listOfNotNull(dominant)) {
                if (picked.none { tooClose(it, c) }) picked += c
                if (picked.size == BLOBS) break
            }
            // Not enough distinct colours (e.g. a monochrome cover): derive analogous ones.
            val seed = picked.firstOrNull() ?: base
            var step = 1
            while (picked.size < BLOBS) {
                val sign = if (step % 2 == 0) -1 else 1
                val candidate = withLightness(shiftHue(seed, sign * 22f * step), (0.35f + 0.1f * step).coerceAtMost(0.7f))
                if (picked.none { tooClose(it, candidate) } || step > 6) picked += candidate
                step++
            }
            // Keep blobs out of pure black / pure white so the liquid always glows.
            val blobs = picked.map { c ->
                val hsl = toHsl(c)
                fromHsl(hsl[0], hsl[1], hsl[2].coerceIn(0.22f, 0.78f))
            }
            val bgHsl = toHsl(base)
            val background = fromHsl(bgHsl[0], (bgHsl[1] * 0.6f).coerceAtMost(0.45f), 0.07f)
            val accentSrc = blobs.maxBy { toHsl(it)[1] }
            val accHsl = toHsl(accentSrc)
            val accent = fromHsl(accHsl[0], accHsl[1].coerceAtLeast(0.45f), 0.72f)
            return TrackPalette(blobs, background, accent)
        }

        private fun tooClose(a: Int, b: Int): Boolean {
            val ha = toHsl(a)
            val hb = toHsl(b)
            val greyish = ha[1] < 0.12f || hb[1] < 0.12f
            val dl = kotlin.math.abs(ha[2] - hb[2])
            return if (greyish) dl < 0.12f else ColorMath.hueDistance(a, b) < 14f && dl < 0.15f
        }
    }
}

enum class ColorMode {
    ALBUM, VIVID, MONO,

    /** The user's own colours, the same whatever plays (or when nothing does). */
    CUSTOM;

    /** How saturated the cover is drawn in this mode. */
    val saturation: Float get() = when (this) {
        ALBUM, CUSTOM -> 1f
        VIVID -> 1.4f
        MONO -> 0f
    }
}
