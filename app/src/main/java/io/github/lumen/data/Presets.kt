package io.github.lumen.data

import io.github.lumen.data.ColorMath.fromHsl
import io.github.lumen.data.ColorMath.toHsl

/** Hand-picked palettes for the "Custom" colour mode; each one can then be edited colour by colour. */
object Presets {
    private fun p(vararg c: Long, bg: Long) = withAccent(c.map { it.toInt() }, bg.toInt())

    /** A palette from four colours and a background; the accent is a light take on the most vivid colour. */
    fun withAccent(blobs: List<Int>, background: Int): TrackPalette {
        val src = blobs.maxBy { toHsl(it)[1] }
        val h = toHsl(src)
        return TrackPalette(blobs, background, fromHsl(h[0], h[1].coerceAtLeast(0.45f), 0.74f))
    }

    val ALL: List<TrackPalette> = listOf(
        p(0xFF7B5CFF, 0xFF3DD9EB, 0xFFFF6FB5, 0xFF2B2E83, bg = 0xFF0B0A1E),   // Twilight
        p(0xFFFF7A45, 0xFFFFC15E, 0xFFE24A6B, 0xFF7A2E5C, bg = 0xFF1A0B10),   // Sunset
        p(0xFF1FA2FF, 0xFF12D8C2, 0xFF2F5BEA, 0xFF0B3C5D, bg = 0xFF04111C),   // Ocean
        p(0xFF2FBF71, 0xFFA7E163, 0xFF167D5A, 0xFF5E8C31, bg = 0xFF06140D),   // Forest
        p(0xFFB79CFF, 0xFFF3B0D6, 0xFF8EC5FF, 0xFFDCC9FF, bg = 0xFF151022),   // Lavender
        p(0xFFFF9AA2, 0xFFFFDAC1, 0xFFE2F0CB, 0xFFB5EAD7, bg = 0xFF1B1415),   // Sakura
        p(0xFFD9A066, 0xFFB5651D, 0xFFF2D3A0, 0xFF7C4A21, bg = 0xFF170F08),   // Desert
        p(0xFF3CF2A8, 0xFF48A9FF, 0xFFA45CFF, 0xFF1D6B72, bg = 0xFF050C12),   // Aurora
        p(0xFFB0B7C3, 0xFF6E7787, 0xFFE3E7EE, 0xFF3A4150, bg = 0xFF0B0C0F),   // Graphite
        p(0xFF6FFFD2, 0xFFB6FFF0, 0xFF3DBE9E, 0xFF1F6F63, bg = 0xFF04120F),   // Mint
        p(0xFFC08552, 0xFF8B5A3C, 0xFFE8C9A6, 0xFF4E342E, bg = 0xFF120B08),   // Coffee
        p(0xFFFF3B3B, 0xFFFF8C1A, 0xFFFFD23F, 0xFF9B1C1C, bg = 0xFF140505),   // Ember
    )
}

/** The colours the wallpaper uses now: the user's own in Custom mode, otherwise the song's in the chosen mode. */
fun paletteFor(song: TrackPalette, prefs: Prefs): TrackPalette =
    if (prefs.colorMode == ColorMode.CUSTOM) prefs.custom else song.forMode(prefs.colorMode)
