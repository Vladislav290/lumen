package io.github.lumen.render

import android.graphics.Canvas
import io.github.lumen.data.Style
import io.github.lumen.data.Track

/** Everything a style needs to paint one frame. One instance is reused for every frame. */
class Frame {
    var width = 1f
    var height = 1f
    /** Animation clock in seconds. It stops while the wallpaper sleeps. */
    var time = 0f
    /** Real seconds since the previous draw, for a style's own easing. */
    var dt = 0f
    var motion = 0.6f
    /** Cover saturation for the colour mode: 1 album, >1 vivid, 0 mono. */
    var saturation = 1f
    /** Pure-black background and crushed near-blacks, for OLED screens. */
    var amoled = false
    /** [ColorTransition] output: 4 blob colours, background, accent. */
    var colors = IntArray(ColorTransition.SIZE)
    var track: Track? = null
    var playing = false
    /** Music of this moment, all 0..1: see [Spectrum]. */
    var beat = 0f
    var bass = 0f
    var level = 0f
    val bands = FloatArray(Spectrum.BANDS)
    /** What the song made of the movement, colours and scenes: see [Director]. */
    var fly = 0f
    var spin = 0f
    var hue = 0f
    var tint = 0f
    val drift = FloatArray(2)
    val way = floatArrayOf(0f, 1f)
    val cut = floatArrayOf(0f, 0f, 1f)
    val hits = FloatArray(Director.HITS * 3) { 2f }
    /** Lean of the phone, -1..1, sensitivity included: see [Tilt]. */
    var leans = false
    var tiltX = 0f
    var tiltY = 0f
    /** Last tap in pixels and the animation time it happened; [touchTime] < 0 means none. */
    var touchX = 0f
    var touchY = 0f
    var touchTime = -1f

    val bg get() = colors[4]
    val accent get() = colors[5]
}

/**
 * One wallpaper style. The same renderer draws the real wallpaper (on the wallpaper surface)
 * and the live previews in the app (on a Compose canvas), so they always match.
 */
interface StyleRenderer {
    /** True while the style still has an animation of its own to finish. */
    fun settling(): Boolean = false

    fun draw(canvas: Canvas, f: Frame)

    /** Frees cached resources. */
    fun release() {}

    companion object {
        fun create(style: Style): StyleRenderer = ShaderRenderer(style)
    }
}
