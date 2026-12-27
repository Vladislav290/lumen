package io.github.lumen

import io.github.lumen.data.ColorMath
import io.github.lumen.data.ColorMode
import io.github.lumen.data.TrackPalette
import io.github.lumen.render.ColorTransition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {

    @Test
    fun hslRoundTrip() {
        for (c in listOf(0xFFEF9F27.toInt(), 0xFF185FA5.toInt(), 0xFF3B6D11.toInt(), 0xFF808080.toInt())) {
            val hsl = ColorMath.toHsl(c)
            val back = ColorMath.fromHsl(hsl[0], hsl[1], hsl[2])
            listOf(ColorMath::red, ColorMath::green, ColorMath::blue).forEach { ch ->
                assertTrue(kotlin.math.abs(ch(c) - ch(back)) <= 1)
            }
        }
    }

    @Test
    fun onColorPicksReadableText() {
        assertEquals(0xFF141210.toInt(), ColorMath.onColor(0xFFFAC775.toInt()))
        assertEquals(0xFFF1EFE8.toInt(), ColorMath.onColor(0xFF26215C.toInt()))
    }

    @Test
    fun monochromeCoverStillGivesFourDistinctBlobs() {
        val p = TrackPalette.fromSwatches(listOf(0xFF1E3A8A.toInt()), 0xFF1E3A8A.toInt())
        assertEquals(TrackPalette.BLOBS, p.blobs.size)
        assertEquals(TrackPalette.BLOBS, p.blobs.toSet().size)
    }

    @Test
    fun backgroundIsDarkAndAccentIsLight() {
        val p = TrackPalette.fromSwatches(
            listOf(0xFFE24B4A.toInt(), 0xFF378ADD.toInt(), 0xFF639922.toInt(), 0xFFEF9F27.toInt()),
            0xFFE24B4A.toInt(),
        )
        assertTrue(ColorMath.toHsl(p.background)[2] < 0.12f)
        assertTrue(ColorMath.toHsl(p.accent)[2] > 0.6f)
        p.blobs.forEach { val l = ColorMath.toHsl(it)[2]; assertTrue(l in 0.21f..0.79f) }
    }

    @Test
    fun monoModeIsGrey() {
        val mono = TrackPalette.DEFAULT.forMode(ColorMode.MONO)
        mono.blobs.forEach { assertTrue(ColorMath.toHsl(it)[1] < 0.02f) }
    }

    @Test
    fun transitionEasesToTarget() {
        val t = ColorTransition(TrackPalette.DEFAULT, durationS = 1f)
        assertFalse(t.isAnimating)
        val target = TrackPalette.DEFAULT.forMode(ColorMode.MONO)
        t.target(target)
        assertTrue(t.isAnimating)
        t.step(0.5f)
        val mid = t.current()[0]
        assertTrue(mid != TrackPalette.DEFAULT.blobs[0] && mid != target.blobs[0])
        t.step(0.6f)
        assertFalse(t.isAnimating)
        assertEquals(target.blobs[0], t.current()[0])
        assertEquals(target.background, t.current()[4])
    }
}
