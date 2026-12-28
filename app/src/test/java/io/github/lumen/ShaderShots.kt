package io.github.lumen

import android.graphics.Bitmap
import io.github.lumen.data.Presets
import io.github.lumen.data.Style
import io.github.lumen.data.TrackPalette
import io.github.lumen.render.ColorTransition
import io.github.lumen.render.Disco
import io.github.lumen.render.Frame
import io.github.lumen.render.StyleRenderer
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Paints a style the way the phone would. The shots are split into classes, so Gradle can run them side by side. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
abstract class Painter {
    protected fun paint(style: Style, palette: TrackPalette, w: Int = 270, h: Int = 585, art: Bitmap? = null, at: Float = 17.3f, music: Boolean = false, shape: (Frame) -> Unit = {}): Bitmap {
        val f = Frame().apply { width = w.toFloat(); height = h.toFloat(); time = at; motion = 0.6f }
        io.github.lumen.render.Pulse.calm(f)
        if (music) { f.beat = 0.7f; f.bass = 0.8f; f.level = 0.5f; for (i in f.bands.indices) f.bands[i] = (0.95f - i * 0.028f) * (0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(i * 1.9f))) }
        if (art != null) f.track = io.github.lumen.data.Track("t", "a", null, "p", art, true)
        ColorTransition(palette).current().copyInto(f.colors)
        shape(f)
        val r = StyleRenderer.create(style)
        // AGSL needs a GPU canvas: record into a RenderNode and render it into an ImageReader, as the phone would.
        val reader = android.media.ImageReader.newInstance(w, h, android.graphics.PixelFormat.RGBA_8888, 1,
            android.hardware.HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or android.hardware.HardwareBuffer.USAGE_GPU_COLOR_OUTPUT)
        val node = android.graphics.RenderNode("style").apply { setPosition(0, 0, w, h) }
        val c = node.beginRecording()
        r.draw(c, f)
        node.endRecording()
        val hr = android.graphics.HardwareRenderer().apply { setSurface(reader.surface); setContentRoot(node) }
        hr.createRenderRequest().setWaitForPresent(true).syncAndDraw()
        val img = reader.acquireNextImage()
        val plane = img.planes[0]
        val row = plane.rowStride / 4
        val full = Bitmap.createBitmap(row, h, Bitmap.Config.ARGB_8888)
        plane.buffer.rewind()
        full.copyPixelsFromBuffer(plane.buffer)
        val bmp = Bitmap.createBitmap(full, 0, 0, w, h)
        img.close(); hr.destroy(); reader.close(); r.release()
        return bmp
    }

    protected fun save(bmp: Bitmap, name: String) {
        val dir = File(System.getProperty("shots")!!).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Compiles every AGSL style and paints one frame of it, so a broken shader fails here and not on the phone. */
    protected fun everyStyle(part: Int) {
        val broken = ArrayList<String>()
        for (style in Style.entries.filter { it.ordinal % 2 == part }) {
            val bmp = runCatching { paint(style, Presets.ALL[0]) }.getOrElse { broken += "$style: $it ${it.stackTrace.take(3).joinToString()}"; continue }
            // Something other than one flat colour must have been drawn
            val seen = HashSet<Int>()
            for (y in 3 until bmp.height step 7) for (x in 3 until bmp.width step 7) seen += bmp.getPixel(x, y)
            if (seen.size < 2) broken += "$style: flat"
            // The fallback gradient hides a shader that did not compile
            if (runCatching { android.graphics.RuntimeShader(io.github.lumen.render.Shaders.source(style)) }.isFailure) broken += "$style: does not compile"
            save(bmp, "style-${style.name.lowercase()}")
        }
        assertTrue(broken.joinToString("\n"), broken.isEmpty())
    }

    /** The newer styles with and without music, big enough to be looked at. */
    protected fun newStyles(part: Int) {
        for (style in Style.entries.filter { it >= Style.WARP && it.ordinal % 2 == part }) for (loud in listOf(false, true))
            save(paint(style, Presets.ALL[0], 405, 878, at = if (loud) 23.7f else 11.2f, music = loud), "new-${style.name.lowercase()}-${if (loud) "loud" else "calm"}")
    }
}

class EveryStyleAShots : Painter() { @Test fun compilesAndPaints() = everyStyle(0) }
class EveryStyleBShots : Painter() { @Test fun compilesAndPaints() = everyStyle(1) }
class NewStylesAShots : Painter() { @Test fun withAndWithoutMusic() = newStyles(0) }
class NewStylesBShots : Painter() { @Test fun withAndWithoutMusic() = newStyles(1) }

/** The edit as a strip: scenes, colours, a cut half way and a leaning phone. */
class EditShots : Painter() {
    @Test
    fun strip() {
        for (i in 0 until 8) save(paint(Style.ASCII_EDIT, Presets.ALL[i % Presets.ALL.size], 405, 878, at = 5f + i * 3.1f, music = i % 4 != 3) { f ->
            f.fly = i * 0.7f - 2f; f.spin = i * 0.9f; f.hue = i * 0.5f; f.tint = (i - 3.5f) * 0.5f
            f.drift[0] = i * 0.6f; f.drift[1] = -i * 0.4f; f.way[0] = 0.7f; f.way[1] = 0.7f
            f.cut[0] = (i % 6).toFloat(); f.cut[1] = ((i + 1) % 6).toFloat(); f.cut[2] = if (i >= 6) 0.45f else 0f
            f.hits[0] = 0.1f; f.hits[1] = -0.2f; f.hits[2] = 0.35f
            if (i % 2 == 1) Disco.paint(f.colors, f.hue, f.time)
            if (i == 7) { f.leans = true; f.tiltX = 1f; f.tiltY = -1f }
        }, "edit-$i")
    }
}

class DiscoShots : Painter() {
    @Test
    fun strip() {
        for (i in 0 until 4) save(paint(Style.DISCO, Presets.ALL[0], 540, 1170, at = 5f + i * 3.1f, music = i != 1) { f ->
            f.fly = i * 0.8f; f.spin = i * 0.7f; f.hue = i * 1.1f; f.drift[0] = i * 1.3f
            f.cut[0] = i.toFloat(); f.cut[1] = i + 1f; f.cut[2] = 0f
            f.hits[0] = 0.1f; f.hits[1] = -0.2f; f.hits[2] = 0.35f
        }, "disco-$i")
    }
}

class PictureShots : Painter() {
    @Test
    fun asciiCoverWithARealPicture() {
        val src = File("C:/Users/user/.gemini/antigravity/brain/c73ca2c3-4da4-429d-801a-e90be7f1d20f/scratch/m-concept/studio/out/x5_hero_red.png")
        if (!src.exists()) return
        save(paint(Style.ASCII_ART, Presets.ALL[1], 540, 1170, android.graphics.BitmapFactory.decodeFile(src.path)), "style-ascii_art-photo")
    }

    @Test
    fun asciiStarFacing() = save(paint(Style.ASCII_STAR, Presets.ALL[0], 540, 1170, at = 1.0f), "style-ascii_star-face")
}
