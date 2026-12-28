package io.github.lumen.render

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.util.Log
import io.github.lumen.data.ColorMath
import io.github.lumen.data.Style

/**
 * Draws any [Style] with its AGSL shader. Falls back to a static gradient if the shader
 * does not compile on a device, so the wallpaper never shows an error.
 */
class ShaderRenderer(private val style: Style) : StyleRenderer {
    private val shader: RuntimeShader? = runCatching { RuntimeShader(Shaders.source(style)) }
        .onFailure { Log.e("Lumen", "AGSL compile failed for $style, using fallback", it) }
        .getOrNull()
    private val paint = Paint()

    /** Uniforms the compiled shader actually has, found once so a frame never throws. */
    private val has: Set<String> = shader?.let(::probe).orEmpty()

    private class Cover(val art: Bitmap?, val shader: Shader, val w: Float, val h: Float)

    private var cover: Cover? = null

    override fun draw(canvas: Canvas, f: Frame) {
        val s = shader
        if (s == null) {
            drawFallback(canvas, f)
            return
        }
        f2("iResolution", f.width, f.height)
        f1("iTime", f.time)
        f1("iMotion", f.motion)
        f1("iAmoled", if (f.amoled) 1f else 0f)
        f1("iBeat", f.beat)
        f1("iBass", f.bass)
        f1("iLevel", f.level)
        if ("iBand" in has) s.setFloatUniform("iBand", f.bands)
        f1("iFly", f.fly)
        f1("iSpin", f.spin)
        f1("iHue", f.hue)
        f1("iTint", f.tint)
        f2("iDrift", f.drift[0], f.drift[1])
        f2("iWay", f.way[0], f.way[1])
        f2("iTilt", f.tiltX, f.tiltY)
        if ("iCut" in has) s.setFloatUniform("iCut", f.cut)
        if ("iHits" in has) s.setFloatUniform("iHits", f.hits)
        for ((i, name) in COLOR_NAMES.withIndex()) {
            if (name !in has) continue
            // AMOLED: the background is true black, so every dark area switches the pixels off.
            val c = if (i == BG && f.amoled) BLACK else f.colors[i]
            s.setColorUniform(name, c)
        }
        if (style.usesCover) bindCover(s, f)
        if ("iTouch" in has) s.setFloatUniform("iTouch", f.touchX, f.touchY, f.touchTime)
        paint.shader = s
        if (!f.leans) { canvas.drawPaint(paint); return }
        // Leaning the phone slides the whole picture, whatever the style
        val k = canvas.save()
        canvas.translate(f.tiltX * Tilt.ROOM * f.width, f.tiltY * Tilt.ROOM * f.width)
        canvas.scale(1f + 2 * Tilt.ROOM, 1f + 2 * Tilt.ROOM, f.width / 2, f.height / 2)
        canvas.drawPaint(paint)
        canvas.restoreToCount(k)
    }

    private fun bindCover(s: RuntimeShader, f: Frame) {
        val art = f.track?.art?.takeIf { !it.isRecycled }
        val current = cover
        val c = if (current == null || current.art !== art) makeCover(art, f).also { cover = it } else current
        s.setInputShader("cover", c.shader)
        f2("iCover", c.w, c.h)
        f1("iSat", f.saturation)
    }

    private fun makeCover(art: Bitmap?, f: Frame): Cover {
        if (art != null) {
            val bs = BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            bs.filterMode = BitmapShader.FILTER_MODE_LINEAR
            return Cover(art, bs, art.width.toFloat(), art.height.toFloat())
        }
        // No cover: a soft diagonal of the palette stands in for it.
        val g = LinearGradient(0f, 0f, NO_ART, NO_ART, intArrayOf(f.colors[0], f.colors[1], f.colors[2], f.colors[3]), null, Shader.TileMode.CLAMP)
        return Cover(null, g, NO_ART, NO_ART)
    }

    private fun drawFallback(canvas: Canvas, f: Frame) {
        val bg = if (f.amoled) BLACK else f.bg
        paint.shader = LinearGradient(
            0f, 0f, f.width * 0.4f, f.height,
            intArrayOf(f.colors[0], f.colors[1], ColorMath.lerp(f.colors[2], bg, 0.5f), bg),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawPaint(paint)
    }

    private fun f1(name: String, v: Float) {
        if (name in has) shader!!.setFloatUniform(name, v)
    }

    private fun f2(name: String, x: Float, y: Float) {
        if (name in has) shader!!.setFloatUniform(name, x, y)
    }

    override fun release() {
        cover = null
    }

    private companion object {
        val COLOR_NAMES = listOf("c0", "c1", "c2", "c3", "bg", "accent")
        const val BG = 4
        const val BLACK = 0xFF000000.toInt()
        const val NO_ART = 512f

        fun probe(s: RuntimeShader): Set<String> {
            val found = HashSet<String>()
            fun tryIt(name: String, block: () -> Unit) {
                if (runCatching(block).isSuccess) found += name
            }
            tryIt("iResolution") { s.setFloatUniform("iResolution", 1f, 1f) }
            tryIt("iCover") { s.setFloatUniform("iCover", 1f, 1f) }
            tryIt("iBand") { s.setFloatUniform("iBand", FloatArray(Spectrum.BANDS)) }
            tryIt("iTouch") { s.setFloatUniform("iTouch", 0f, 0f, -1f) }
            for (n in listOf("iDrift", "iWay", "iTilt")) tryIt(n) { s.setFloatUniform(n, 0f, 0f) }
            tryIt("iCut") { s.setFloatUniform("iCut", FloatArray(3)) }
            tryIt("iHits") { s.setFloatUniform("iHits", FloatArray(Director.HITS * 3)) }
            for (n in listOf("iFly", "iSpin", "iHue", "iTint", "iTime", "iMotion", "iSat", "iAmoled", "iBeat", "iBass", "iLevel")) tryIt(n) { s.setFloatUniform(n, 0f) }
            for (n in COLOR_NAMES) tryIt(n) { s.setColorUniform(n, 0) }
            return found
        }
    }
}
