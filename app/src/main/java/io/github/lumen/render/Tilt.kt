package io.github.lumen.render

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.exp

/** Turns gravity into a soft lean, -1..1 on both axes. However the phone is held becomes "straight" after a few seconds. */
class Lean {
    var x = 0f; private set
    var y = 0f; private set
    private var restX = 0f
    private var restY = 0f
    private var aimX = 0f
    private var aimY = 0f
    private var first = true

    /** Gravity across and along the screen, in m/s², [dt] seconds after the last one. */
    fun feed(gx: Float, gy: Float, dt: Float) {
        if (!gx.isFinite() || !gy.isFinite()) return
        val nx = (gx / G).coerceIn(-1f, 1f); val ny = (gy / G).coerceIn(-1f, 1f)
        if (first) { restX = nx; restY = ny; first = false }
        val k = 1 - exp(-dt.coerceIn(0f, 0.2f) * 0.35f)
        restX += (nx - restX) * k; restY += (ny - restY) * k
        aimX = ((nx - restX) * GAIN).coerceIn(-1f, 1f); aimY = ((ny - restY) * GAIN).coerceIn(-1f, 1f)
    }

    fun step(dt: Float) {
        val k = 1 - exp(-dt * 9f)
        x += (aimX - x) * k; y += (aimY - y) * k
    }

    /** The next reading starts a new "straight"; the picture glides back instead of jumping. */
    fun rest() { first = true; aimX = 0f; aimY = 0f }

    private companion object { const val G = 9.81f; const val GAIN = 2.2f }
}

/** The motion sensor. It is on only while a style is on the screen and the switch is on. Needs no permission. */
object Tilt : SensorEventListener {
    private val lean = Lean()
    private val users = HashSet<Any>()
    private var manager: SensorManager? = null
    private var lastNs = 0L
    private var eventNs = 0L

    private fun sensor(m: SensorManager?) = m?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: m?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    fun exists(c: Context) = sensor(c.getSystemService(SensorManager::class.java)) != null

    @Synchronized
    fun want(c: Context, who: Any, yes: Boolean) {
        if (yes) users += who else users -= who
        if (users.isEmpty()) {
            manager?.unregisterListener(this); manager = null
            synchronized(lean) { lean.rest(); eventNs = 0L }
        } else if (manager == null) {
            val m = c.applicationContext.getSystemService(SensorManager::class.java)
            val s = sensor(m) ?: return
            if (m.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)) manager = m
        }
    }

    override fun onSensorChanged(e: SensorEvent) = synchronized(lean) {
        val dt = if (eventNs == 0L) 0f else (e.timestamp - eventNs) / 1e9f
        eventNs = e.timestamp
        lean.feed(e.values[0], e.values[1], dt)
    }

    override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit

    /** [power] 0..1 is the sensitivity from the settings. */
    fun fill(f: Frame, on: Boolean, power: Float) = synchronized(lean) {
        val now = System.nanoTime()
        lean.step(if (lastNs == 0L) 0f else ((now - lastNs) / 1e9f).coerceIn(0f, 0.1f))
        lastNs = now
        f.leans = on
        val k = if (on) 0.25f + 1.25f * power else 0f
        f.tiltX = (lean.x * k).coerceIn(-1f, 1f); f.tiltY = (lean.y * k).coerceIn(-1f, 1f)
    }

    /** The picture is painted this much larger, so leaning never shows its edge. */
    const val ROOM = 0.035f
}