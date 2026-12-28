package io.github.lumen.render

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cuts the picture to the song, the way an editor would: beats turn the movement around, bars change the colours, and
 * every few bars another scene comes in. Without beats it does the same slowly, by the clock. No Android here.
 */
class Director(private val rnd: Random = Random.Default) {
    /** Distance flown. It grows and shrinks, because the flight turns back. */
    var fly = 0f; private set
    var spin = 0f; private set
    var driftX = 0f; private set
    var driftY = 0f; private set
    /** Where the drift is heading now, eased: a vector no longer than 1. */
    var wayX = 0f; private set
    var wayY = 1f; private set
    /** Place in the palette (0..4 round) and how far all colours are turned, in radians. */
    var hue = 0f; private set
    var tint = 0f; private set
    var from = 0; private set
    var to = rnd.nextInt(SCENES); private set
    /** 0 = only [from], 1 = only [to]. */
    var cut = 1f; private set
    /** Waves on the picture: x, y (in screen widths from the middle) and age 0..1; 1 and more is gone. */
    val hits = FloatArray(HITS * 3) { if (it % 3 == 2) 2f else 0f }

    private var heading = rnd.nextFloat() * 2 * PI.toFloat()
    private var flyWay = 1f
    private var spinWay = 1f
    private var flyV = 0f
    private var spinV = 0f
    private var hueAim = 0f
    private var tintAim = 0f
    private var seen = 0
    private var bar = 0
    private var bars = 0
    private var sinceTurn = 0f
    private var sinceCut = 0f
    private var nextHit = 0

    /** [beats] is the running count of beats heard so far; [bass] and [level] are 0..1. */
    fun step(dt: Float, motion: Float, bass: Float, level: Float, beats: Int) {
        val news = beats != seen
        seen = beats
        if (motion <= 0.01f || dt <= 0f) return
        sinceTurn += dt; sinceCut += dt
        if (news) {
            hit()
            hueAim += 0.35f
            if (++bar >= BAR) { bar = 0; bars++; turn() }
        }
        if (sinceTurn > QUIET_TURN) turn()
        if ((bars >= CUT_BARS && sinceCut > MIN_CUT) || sinceCut > QUIET_CUT) change()

        val slow = 1 - exp(-dt * 2.6f)
        val push = 0.12f + 0.5f * motion
        flyV += (flyWay * push * (0.5f + 1.5f * bass + 0.7f * level) - flyV) * slow
        spinV += (spinWay * push * (0.35f + 1.1f * level + 0.5f * bass) - spinV) * slow
        wayX += (cos(heading) - wayX) * slow
        wayY += (sin(heading) - wayY) * slow
        fly += flyV * dt
        spin += spinV * dt
        val v = push * (0.35f + 1.2f * bass + 0.5f * level) * dt
        driftX += wayX * v; driftY += wayY * v
        hueAim += dt * 0.05f
        hue += (hueAim - hue) * (1 - exp(-dt * 4f))
        if (hue > 4f && hueAim > 4f) { hue -= 4f; hueAim -= 4f }
        tint += (tintAim - tint) * (1 - exp(-dt * 1.8f))
        cut = (cut + dt / CUT_TIME).coerceAtMost(1f)
        for (i in 0 until HITS) if (hits[i * 3 + 2] < 1f) hits[i * 3 + 2] += dt * 0.85f
    }

    private fun hit() {
        hits[nextHit * 3] = (rnd.nextFloat() - 0.5f) * 0.7f
        hits[nextHit * 3 + 1] = (rnd.nextFloat() - 0.5f) * 1.2f
        hits[nextHit * 3 + 2] = 0f
        nextHit = (nextHit + 1) % HITS
    }

    /** Always a clear turn, never a small correction. */
    private fun turn() {
        sinceTurn = 0f
        heading = (heading + (if (rnd.nextBoolean()) 1 else -1) * (1.1f + 1.6f * rnd.nextFloat())) % (2 * PI.toFloat())
        if (rnd.nextBoolean()) { flyWay = -flyWay; if (rnd.nextBoolean()) spinWay = -spinWay } else spinWay = -spinWay
    }

    private fun change() {
        bars = 0; sinceCut = 0f
        from = to
        to = (to + 1 + rnd.nextInt(SCENES - 1)) % SCENES
        cut = 0f
        // The new colours are far enough from the old ones to be noticed
        val was = tintAim
        do tintAim = (rnd.nextFloat() - 0.5f) * 3.6f while (abs(tintAim - was) < 0.7f)
    }

    companion object {
        const val SCENES = 6
        const val HITS = 3
        const val BAR = 4
        const val CUT_BARS = 4
        const val MIN_CUT = 5f
        const val QUIET_TURN = 7f
        const val QUIET_CUT = 16f
        const val CUT_TIME = 0.7f
    }
}