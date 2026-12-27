package io.github.lumen

import io.github.lumen.data.ColorMath
import io.github.lumen.data.ColorMode
import io.github.lumen.data.Style
import io.github.lumen.data.TrackPalette
import io.github.lumen.render.ColorTransition
import io.github.lumen.render.Shaders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StyleTest {

    @Test
    fun everyStyleHasOneEntryPointAndTheSharedUniforms() {
        for (style in Style.entries) {
            val src = Shaders.source(style)
            assertEquals("$style main()", 1, Regex("""half4 main\(""").findAll(src).count())
            assertTrue("$style iResolution", "uniform float2 iResolution" in src)
            assertTrue("$style iTime", "uniform float iTime" in src)
        }
    }

    @Test
    fun onlyCoverStylesSampleTheCover() {
        for (style in Style.entries) {
            assertEquals("$style", style.usesCover, "uniform shader cover" in Shaders.source(style))
        }
        assertTrue("uniform float3 iTouch" in Shaders.source(Style.RIPPLE))
    }

    @Test
    fun everyStyleSupportsAmoled() {
        for (style in Style.entries) assertTrue("$style", "uniform float iAmoled" in Shaders.source(style))
    }

    @Test
    fun fpsOptionsIncludeHighRefresh() {
        assertEquals(listOf(30, 60, 120), io.github.lumen.data.Prefs.FPS_OPTIONS)
    }

    @Test
    fun shadersHaveBalancedBraces() {
        for (style in Style.entries) {
            val src = Shaders.source(style)
            assertEquals("$style {}", src.count { it == '{' }, src.count { it == '}' })
            assertEquals("$style ()", src.count { it == '(' }, src.count { it == ')' })
        }
    }

    @Test
    fun onlyRippleTakesTouches() {
        assertEquals(listOf(Style.RIPPLE), Style.entries.filter { it.touch })
    }

    @Test
    fun colourModesSetCoverSaturation() {
        assertEquals(0f, ColorMode.MONO.saturation)
        assertTrue(ColorMode.VIVID.saturation > ColorMode.ALBUM.saturation)
    }

    @Test
    fun transitionCarriesAccent() {
        val t = ColorTransition(TrackPalette.DEFAULT)
        assertEquals(ColorTransition.SIZE, t.current().size)
        assertEquals(TrackPalette.DEFAULT.accent, t.current()[5])
        assertFalse(t.isAnimating)
    }

    @Test
    fun withAlphaKeepsRgb() {
        val c = ColorMath.withAlpha(0xFF336699.toInt(), 0.5f)
        assertEquals(0x80, (c ushr 24))
        assertEquals(0x336699, c and 0xFFFFFF)
    }
}
