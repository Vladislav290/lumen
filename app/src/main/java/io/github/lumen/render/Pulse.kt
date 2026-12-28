package io.github.lumen.render

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.util.Log
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Turns raw spectra into a calm picture: [BANDS] bars, the bass, and beats. Pure arithmetic, no Android. */
class Spectrum {
    val bands = FloatArray(BANDS)
    var bass = 0f; private set
    var level = 0f; private set
    /** 1 at a beat, fading within half a second. */
    var beat = 0f; private set
    /** Beats heard so far. */
    var beats = 0; private set

    private val aim = FloatArray(BANDS)
    private var aimBass = 0f
    private var mean = 0f
    /** The loudest of the last seconds: quiet songs get the same movement as loud ones. */
    private var peak = 0.05f
    private var sinceBeat = 1f

    /** [fft] as Visualizer gives it: real and imaginary bytes in turn, for [rate] samples a second. */
    fun feed(fft: ByteArray, rate: Int) {
        val n = fft.size / 2
        if (n < 8 || rate <= 0) return
        val step = rate / 2f / n
        var top = 0f
        for (b in 0 until BANDS) {
            val lo = LOW * (HIGH / LOW).pow(b / BANDS.toFloat())
            val hi = LOW * (HIGH / LOW).pow((b + 1) / BANDS.toFloat())
            val from = (lo / step).toInt().coerceIn(1, n - 1)
            val to = (hi / step).toInt().coerceIn(from, n - 1)
            var m = 0f
            for (k in from..to) {
                val re = fft[2 * k].toFloat(); val im = fft[2 * k + 1].toFloat()
                m = max(m, sqrt(re * re + im * im))
            }
            // High notes carry less energy than low ones, though they sound as loud
            val v = m / 128f * (1f + 1.9f * b / BANDS)
            aim[b] = v
            top = max(top, v)
        }
        peak = max(max(top, peak * 0.992f), 0.05f)
        if (top < 0.02f) aim.fill(0f) else for (b in 0 until BANDS) aim[b] = (aim[b] / peak).coerceIn(0f, 1f).pow(1.35f)
        aimBass = (aim[0] + aim[1] + aim[2] + aim[3]) / 4
        if (aimBass > 0.42f && aimBass > mean * 1.32f && sinceBeat > 0.24f) { beat = 1f; beats++; sinceBeat = 0f }
        mean += (aimBass - mean) * 0.12f
    }

    fun silence() { aim.fill(0f); aimBass = 0f }

    /** Quick up, slow down, the way a needle falls. */
    fun step(dt: Float) {
        val up = 1 - exp(-dt * 26f); val down = 1 - exp(-dt * 6.5f)
        var sum = 0f
        for (b in 0 until BANDS) { val d = aim[b] - bands[b]; bands[b] += d * (if (d > 0) up else down); sum += bands[b] }
        bass += (aimBass - bass) * (if (aimBass > bass) up else down)
        level = sum / BANDS
        beat *= exp(-dt * 5.5f)
        if (beat < 0.004f) beat = 0f
        sinceBeat += dt
    }

    val quiet get() = level < 0.004f && beat == 0f && bass < 0.004f

    companion object {
        const val BANDS = 24
        private const val LOW = 45f
        private const val HIGH = 11_000f
    }
}

/**
 * Hears what the phone is playing, through Android's own Visualizer on the common output. Nothing is recorded or
 * stored: only loudness by pitch is read, about twenty times a second, and only while a style is on the screen and
 * music is playing.
 */
object Pulse {
    private val spectrum = Spectrum()
    private val director = Director()
    private var ear: Visualizer? = null
    private val users = HashSet<Any>()
    private var lastNs = 0L
    @Volatile private var heardNs = 0L
    private var triedNs = 0L

    fun allowed(c: Context) = c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** True when real music was heard within the last two seconds. */
    val hearing get() = ear != null && heardNs != 0L && System.nanoTime() - heardNs < 2_000_000_000L

    @Synchronized
    fun want(c: Context, who: Any, yes: Boolean) {
        if (yes) users += who else users -= who
        if (users.isEmpty()) { close(); return }
        val now = System.nanoTime()
        if (ear != null || !allowed(c) || (triedNs != 0L && now - triedNs < 3_000_000_000L)) return
        triedNs = now
        // Some phones refuse it while a call or another effect holds the output: then the styles move on their own
        var made: Visualizer? = null
        runCatching {
            made = Visualizer(0)
            made!!.apply {
                enabled = false
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
                scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, w: ByteArray?, rate: Int) = Unit
                    override fun onFftDataCapture(v: Visualizer?, f: ByteArray?, rate: Int) { if (f != null) hear(f, rate / 1000) }
                }, Visualizer.getMaxCaptureRate(), false, true)
                enabled = true
            }
            ear = made
        }.onFailure { runCatching { made?.release() }; Log.w("Lumen", "No spectrum on this phone", it) }
    }

    private fun hear(f: ByteArray, rate: Int) {
        synchronized(spectrum) { spectrum.feed(f, rate) }
        if (f.any { it > 2 || it < -2 }) heardNs = System.nanoTime()
    }

    private fun close() {
        runCatching { ear?.enabled = false }
        runCatching { ear?.release() }
        ear = null
        synchronized(spectrum) { spectrum.silence() }
    }

    /** Copies the picture of this moment into [f]. Several canvases may ask within one frame. */
    fun fill(f: Frame, on: Boolean, power: Float = 0.5f) = synchronized(spectrum) {
        val now = System.nanoTime()
        val dt = if (lastNs == 0L) 0f else ((now - lastNs) / 1e9f).coerceIn(0f, 0.1f)
        lastNs = now
        if (!hearing) spectrum.silence()
        spectrum.step(dt)
        // 0.5 is the plain signal, 0 a hint of it, 1 almost twice as much
        val k = 0.2f + 1.6f * power
        director.step(dt, f.motion, (spectrum.bass * k).coerceAtMost(1f), (spectrum.level * k).coerceAtMost(1f), spectrum.beats)
        direct(f)
        if (on && !spectrum.quiet) {
            for (i in f.bands.indices) f.bands[i] = (spectrum.bands[i] * k).coerceAtMost(1f)
            f.bass = (spectrum.bass * k).coerceAtMost(1f); f.beat = (spectrum.beat * k).coerceAtMost(1f); f.level = (spectrum.level * k).coerceAtMost(1f)
        } else calm(f)
    }

    private fun direct(f: Frame) {
        f.fly = director.fly; f.spin = director.spin; f.hue = director.hue; f.tint = director.tint
        f.drift[0] = director.driftX; f.drift[1] = director.driftY
        f.way[0] = director.wayX; f.way[1] = director.wayY
        f.cut[0] = director.from.toFloat(); f.cut[1] = director.to.toFloat(); f.cut[2] = director.cut
        director.hits.copyInto(f.hits)
    }

    /** Without music the bars breathe a little, so a visualizer is never a dead line. */
    fun calm(f: Frame) {
        f.bass = 0f; f.beat = 0f; f.level = 0f
        for (i in f.bands.indices) f.bands[i] = 0.10f + 0.06f * sin(f.time * 0.9f + i * 0.55f) + 0.04f * sin(f.time * 1.7f - i * 0.9f)
    }
}
