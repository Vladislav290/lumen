package io.github.lumen

import io.github.lumen.render.Director
import io.github.lumen.render.Lean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class DirectorTest {
    /** Two minutes at 120 beats a minute, or without any. */
    private fun run(seed: Int, music: Boolean, look: (Director) -> Unit) {
        val d = Director(Random(seed)); var beats = 0
        for (i in 0 until 120 * 60) { if (music && i % 30 == 0) beats++; d.step(1 / 60f, 0.6f, if (music) 0.6f else 0f, if (music) 0.4f else 0f, beats); look(d) }
    }

    @Test
    fun movementGoesEveryWay() {
        for (seed in 1..20) for (music in listOf(true, false)) {
            var l = false; var r = false; var u = false; var dn = false; var fwd = false; var back = false; var last = 0f
            run(seed, music) {
                if (it.wayX < -0.5f) l = true; if (it.wayX > 0.5f) r = true; if (it.wayY < -0.5f) u = true; if (it.wayY > 0.5f) dn = true
                if (it.fly > last) fwd = true; if (it.fly < last) back = true; last = it.fly
            }
            assertTrue("seed $seed music $music: $l $r $u $dn $fwd $back", l && r && u && dn && fwd && back)
        }
    }

    @Test
    fun scenesChangeButNeverTooSoon() {
        for (seed in 1..20) {
            val shown = HashSet<Int>(); var was = -1; var held = 0; var shortest = Int.MAX_VALUE
            run(seed, true) {
                shown += it.to
                if (it.to != was) { if (was != -1) shortest = minOf(shortest, held); was = it.to; held = 0 }
                held++
                assertTrue(it.cut in 0f..1f)
            }
            assertTrue("seed $seed saw $shown", shown.size >= 4)
            assertTrue("a scene lasted $shortest frames", shortest >= 5 * 60 - 2)
        }
    }

    @Test
    fun nothingJumpsFromFrameToFrame() {
        for (seed in 1..10) {
            var spin = 0f; var tint = 0f; var fly = 0f; var hue = 0f
            run(seed, true) {
                assertTrue(abs(it.spin - spin) < 0.05f && abs(it.tint - tint) < 0.15f && abs(it.fly - fly) < 0.05f)
                val h = abs(it.hue - hue); assertTrue("hue by $h", minOf(h, abs(h - 4f)) < 0.1f)
                spin = it.spin; tint = it.tint; fly = it.fly; hue = it.hue
            }
        }
    }

    @Test
    fun discoIsARainbow() {
        fun pure(h: Float) = Integer.toHexString(io.github.lumen.render.Disco.hsv(h, 1f, 1f))
        assertEquals("ffff0000", pure(0f)); assertEquals("ff00ff00", pure(1 / 3f)); assertEquals("ff0000ff", pure(-1 / 3f))
        val c = IntArray(6); io.github.lumen.render.Disco.paint(c, 1.3f, 500f)
        assertEquals("four different colours", 4, c.take(4).toSet().size)
    }

    @Test
    fun stillMeansStill() {
        val d = Director(Random(1)); val a = d.fly
        repeat(600) { d.step(1 / 60f, 0f, 1f, 1f, it / 30) }
        assertEquals(a, d.fly, 0f)
    }

    @Test
    fun leanFollowsThePhoneAndForgetsHowItIsHeld() {
        val l = Lean()
        fun hold(x: Float, y: Float, s: Float) = repeat((s * 50).toInt()) { l.feed(x, y, 0.02f); l.step(0.02f) }
        hold(0f, 7f, 1f)
        assertTrue(abs(l.x) < 0.02f && abs(l.y) < 0.02f)
        hold(3f, 7f, 0.5f)
        assertTrue("${l.x}", l.x > 0.3f)
        hold(3f, 7f, 20f)
        assertTrue("${l.x}", abs(l.x) < 0.05f)
        l.feed(Float.NaN, 0f, 0.02f); hold(90f, -90f, 0.5f)
        assertTrue(l.x in -1f..1f && l.y in -1f..1f)
    }
}