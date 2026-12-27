package io.github.lumen

import io.github.lumen.data.Style
import io.github.lumen.render.HdrPainter
import io.github.lumen.render.Shaders
import io.github.lumen.render.Spectrum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class PulseTest {
    private val rate = 44_100

    /** One spectrum with energy around [hz] only. */
    private fun tone(hz: Float, loud: Int): ByteArray {
        val f = ByteArray(1024); val k = (hz / (rate / 2f / 512)).toInt().coerceIn(1, 510)
        f[2 * k] = loud.toByte()
        return f
    }

    @Test
    fun lowAndHighNotesLandAtTheirEnds() {
        for ((hz, where) in listOf(60f to 0..3, 1000f to 10..16, 9000f to 20..23)) {
            val s = Spectrum()
            repeat(20) { s.feed(tone(hz, 100), rate); s.step(0.05f) }
            val top = s.bands.indices.maxByOrNull { s.bands[it] }!!
            assertTrue("$hz Hz is at $top", top in where)
        }
    }

    @Test
    fun quietSongsMoveAsMuchAsLoudOnes() {
        fun after(loud: Int): Float { val s = Spectrum(); repeat(900) { s.feed(tone(80f, loud), rate); s.step(0.05f) }; return s.bands.max() }
        assertTrue("${after(20)} ${after(120)}", abs(after(20) - after(120)) < 0.12f)
    }

    @Test
    fun beatsAreCountedNotEveryFrame() {
        // Bass over the four lowest bands, as a drum has it
        fun drum(loud: Int) = ByteArray(1024).also { f -> for (k in 1..3) f[2 * k] = loud.toByte() }
        val s = Spectrum(); var beats = 0
        // Four beats a second apart, twenty spectra a second
        for (i in 0 until 80) { s.feed(drum(if (i % 20 == 0) 120 else 12), rate); if (s.beat == 1f) beats++; repeat(3) { s.step(1 / 60f) } }
        assertEquals(4, beats)
        val even = Spectrum(); beats = 0
        for (i in 0 until 200) { even.feed(drum(90), rate); if (i > 20 && even.beat == 1f) beats++; even.step(0.05f) }
        assertEquals("a held bass note is no beat", 0, beats)
    }

    @Test
    fun silenceIsStill() {
        val s = Spectrum()
        repeat(10) { s.feed(tone(60f, 120), rate); s.step(0.05f) }
        assertFalse(s.quiet)
        s.silence(); repeat(60) { s.step(0.05f) }
        assertTrue(s.quiet)
        repeat(5) { s.feed(ByteArray(1024), rate); s.step(0.05f) }
        assertTrue(s.quiet)
        // Broken input must not break anything
        s.feed(ByteArray(4), rate); s.feed(ByteArray(1024), 0)
        assertTrue(s.bands.all { it in 0f..1f })
    }

    /** Writes every style as GLSL, to be compiled by a real driver in a browser: Robolectric has no OpenGL. */
    @Test
    fun everyStyleHasAnHdrTwin() {
        val out = StringBuilder()
        for (st in Style.entries) {
            val g = HdrPainter.glsl(Shaders.source(st))
            assertFalse("$st", ".eval(" in g || "layout(color)" in g || "uniform shader" in g)
            assertEquals("$st", 1, Regex("void main\\(\\)").findAll(g).count())
            out.append("=====").append(st.name).append('\n').append(g).append('\n')
        }
        File(System.getProperty("shots")!!).apply { mkdirs() }.resolve("glsl.txt").writeText(out.toString())
    }
}
