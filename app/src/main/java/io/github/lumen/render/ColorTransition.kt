package io.github.lumen.render

import io.github.lumen.data.ColorMath
import io.github.lumen.data.TrackPalette

/** Smoothly blends from one palette to the next (ease-out cubic). Pure logic, unit-tested. */
class ColorTransition(initial: TrackPalette, private val durationS: Float = 1.6f) {
    private var from = initial.toArray()
    private var to = from.copyOf()
    private var progress = 1f
    private val out = from.copyOf()

    val isAnimating: Boolean get() = progress < 1f

    /** The palette being blended towards, as [SIZE] colours. */
    val targetColors: IntArray get() = to

    fun target(p: TrackPalette) {
        val next = p.toArray()
        if (next.contentEquals(to)) return
        from = current().copyOf()
        to = next
        progress = 0f
    }

    fun step(dtS: Float) {
        if (progress >= 1f) return
        progress = (progress + dtS / durationS).coerceAtMost(1f)
    }

    fun current(): IntArray {
        val t = 1f - (1f - progress).let { it * it * it }
        for (i in out.indices) out[i] = ColorMath.lerp(from[i], to[i], t)
        return out
    }

    companion object {
        /** 4 blobs, background, accent. */
        const val SIZE = TrackPalette.BLOBS + 2

        fun TrackPalette.toArray(): IntArray = (blobs + background + accent).toIntArray()
    }
}
