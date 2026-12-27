package io.github.lumen

import android.graphics.Bitmap
import android.graphics.Canvas
import io.github.lumen.data.Presets
import io.github.lumen.data.Style
import io.github.lumen.data.TrackPalette
import io.github.lumen.render.ColorTransition
import io.github.lumen.render.Frame
import io.github.lumen.render.StyleRenderer
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Compiles every AGSL style and paints one frame of it, so a broken shader fails here and not on the phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ShaderShots {
    private fun paint(style: Style, palette: TrackPalette, w: Int = 270, h: Int = 585, art: Bitmap? = null, at: Float = 17.3f, music: Boolean = false): Bitmap {
        val f = Frame().apply { width = w.toFloat(); height = h.toFloat(); time = at; motion = 0.6f }
        io.github.lumen.render.Pulse.calm(f)
        if (music) { f.beat = 0.7f; f.bass = 0.8f; f.level = 0.5f; for (i in f.bands.indices) f.bands[i] = (0.95f - i * 0.028f) * (0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(i * 1.9f))) }
        if (art != null) f.track = io.github.lumen.data.Track("t", "a", null, "p", art, true)
        ColorTransition(palette).current().copyInto(f.colors)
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

    @Test
    fun everyStyleCompilesAndPaints() {
        val dir = File(System.getProperty("shots")!!).apply { mkdirs() }
        val broken = ArrayList<String>()
        for (style in Style.entries) {
            val bmp = runCatching { paint(style, Presets.ALL[0]) }.getOrElse { broken += "$style: $it ${it.stackTrace.take(3).joinToString()}"; continue }
            // Something other than one flat colour must have been drawn
            val a = bmp.getPixel(bmp.width / 4, bmp.height / 3); val b = bmp.getPixel(bmp.width * 3 / 4, bmp.height * 2 / 3); val c = bmp.getPixel(bmp.width / 2, bmp.height / 2)
            if (a == b && b == c) broken += "$style: flat"
            File(dir, "style-${style.name.lowercase()}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertTrue(broken.joinToString("\n"), broken.isEmpty())
    }

    /** The new styles with and without music, big enough to be looked at. */
    @Test
    fun newStylesWithMusic() {
        val dir = File(System.getProperty("shots")!!).apply { mkdirs() }
        for (style in Style.entries.filter { it >= Style.WARP }) for (loud in listOf(false, true)) {
            val bmp = paint(style, Presets.ALL[0], 405, 878, at = if (loud) 23.7f else 11.2f, music = loud)
            File(dir, "new-${style.name.lowercase()}-${if (loud) "loud" else "calm"}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun asciiCoverWithARealPicture() {
        val src = File("C:/Users/user/.gemini/antigravity/brain/c73ca2c3-4da4-429d-801a-e90be7f1d20f/scratch/m-concept/studio/out/x5_hero_red.png")
        if (!src.exists()) return
        val art = android.graphics.BitmapFactory.decodeFile(src.path)
        val bmp = paint(Style.ASCII_ART, Presets.ALL[1], 540, 1170, art)
        File(System.getProperty("shots")!!, "style-ascii_art-photo.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun asciiStarFacing() {
        val bmp = paint(Style.ASCII_STAR, Presets.ALL[0], 540, 1170, at = 1.0f)
        File(System.getProperty("shots")!!, "style-ascii_star-face.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}