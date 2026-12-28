package io.github.lumen.render

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.graphics.Color
import android.os.Bundle
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import io.github.lumen.data.ColorMath
import io.github.lumen.data.LumenSettings
import io.github.lumen.data.NowPlayingRepo
import io.github.lumen.data.Prefs
import io.github.lumen.data.Style
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Live wallpaper. Energy rules:
 *  - renders only while visible (screen off / app on top = zero work),
 *  - animates at the chosen rate (30/60/120 fps) while music plays, and stops completely when
 *    paused (if "sleep when paused" is on),
 *  - one GPU draw call per frame.
 */
class LumenWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = LumenEngine()

    inner class LumenEngine : Engine(), Choreographer.FrameCallback {
        private val scope = MainScope()
        private val choreographer = Choreographer.getInstance()
        private val frame = Frame()

        private lateinit var colors: ColorTransition
        private var prefs = Prefs()
        private var style = Style.LIQUID
        private var renderer: StyleRenderer = StyleRenderer.create(style)
        private var visible = false
        private var running = false
        private var lastFrameNs = 0L
        private var lastDrawNs = 0L
        private var sinceDrawS = 0f
        /** A tap keeps the clock running for a moment even while the wallpaper sleeps. */
        private var touchUntilNs = 0L
        /** Colours last reported to the system; frozen while Material You sync is off. */
        private var reported: WallpaperColors? = null
        private var notifiedColors: IntArray? = null
        /** The HDR way of painting. Null when switched off or refused by this surface. */
        private var hdr: HdrPainter? = null
        /** One surface takes only one kind of painter; after a refusal the ordinary one stays until a new surface comes. */
        private var hdrTried = false

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setOffsetNotificationsEnabled(false)
            LumenSettings.init(applicationContext)
            NowPlayingRepo.restore(applicationContext)
            prefs = LumenSettings.prefs.value
            colors = ColorTransition(io.github.lumen.data.paletteFor(NowPlayingRepo.palette.value, prefs))
            switchStyle(prefs.style, force = true)
            // Seeds a different phase per install so two phones don't look identical.
            frame.time = (System.currentTimeMillis() % 100_000L) / 1000f

            scope.launch {
                combine(NowPlayingRepo.palette, LumenSettings.prefs) { p, s -> p to s }.collect { (palette, s) ->
                    val syncTurnedOn = s.materialYou && !prefs.materialYou
                    val fpsChanged = s.fps != prefs.fps
                    prefs = s
                    if (!s.hdr) closeHdr()
                    listen()
                    if (fpsChanged) applyFrameRate()
                    switchStyle(s.style)
                    colors.target(io.github.lumen.data.paletteFor(palette, s))
                    // Only a real palette change is worth a system theme update (not a slider drag).
                    val changed = !colors.targetColors.contentEquals(notifiedColors)
                    if ((s.materialYou && changed) || syncTurnedOn) {
                        notifiedColors = colors.targetColors.copyOf()
                        notifyColorsChanged()
                    }
                    kick(redraw = true)
                }
            }
            scope.launch {
                NowPlayingRepo.track.collect { t ->
                    frame.track = t
                    frame.playing = t?.isPlaying == true
                    listen()
                    kick(redraw = true)
                }
            }
        }

        private fun switchStyle(next: Style, force: Boolean = false) {
            if (next == style && !force) return
            renderer.release()
            style = next
            renderer = StyleRenderer.create(next)
            setTouchEventsEnabled(next.touch)
            frame.touchTime = -1f
        }

        /** The ear is open only while somebody can see the result. */
        private fun listen() {
            Pulse.want(applicationContext, this, visible && prefs.react && !prefs.off && frame.playing)
            Tilt.want(applicationContext, this, visible && leaning())
        }

        private fun leaning() = prefs.tilt && !prefs.off && (frame.playing || !prefs.sleepWhenPaused)

        private fun closeHdr() { hdr?.release(); hdr = null }

        /** The painter for this surface, if HDR is wanted and possible. */
        private fun hdr(surface: Surface): HdrPainter? {
            if (!prefs.hdr) return null
            if (hdr == null && !hdrTried) { hdrTried = true; if (HdrPainter.screen(displayContext?.display)) hdr = HdrPainter.open(surface) }
            return hdr
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) { super.onSurfaceCreated(holder); closeHdr(); hdrTried = false }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            frame.width = w.toFloat()
            frame.height = h.toFloat()
            applyFrameRate()
            drawFrame()
        }

        /**
         * Tells the display what rate the wallpaper wants, so a 120 Hz panel can actually run at
         * 120 while it animates (and drop back when it idles). The system may still cap it.
         */
        private fun applyFrameRate() {
            val surface = surfaceHolder?.surface ?: return
            if (!surface.isValid) return
            runCatching { surface.setFrameRate(prefs.fps.toFloat(), Surface.FRAME_RATE_COMPATIBILITY_DEFAULT) }
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            listen()
            if (isVisible) kick(redraw = true) else stop()
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) tap(event.x, event.y)
        }

        /** Launchers report taps on empty home-screen space as a wallpaper command. */
        override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: Bundle?, resultRequested: Boolean): Bundle? {
            if (action == WallpaperManager.COMMAND_TAP) tap(x.toFloat(), y.toFloat())
            return null
        }

        private fun tap(x: Float, y: Float) {
            if (!style.touch) return
            frame.touchX = x
            frame.touchY = y
            frame.touchTime = frame.time
            touchUntilNs = System.nanoTime() + TOUCH_NS
            kick()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            stop()
            closeHdr()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            stop()
            visible = false
            listen()
            closeHdr()
            scope.cancel()
            renderer.release()
            super.onDestroy()
        }

        /**
         * Tells the system what the wallpaper looks like. With Material You sync on, this is the
         * song's palette, so the keyboard and other dynamic-colour apps follow the music. Android
         * applies a live wallpaper's colour change at the next screen-off, never mid-use.
         */
        override fun onComputeColors(): WallpaperColors {
            if (prefs.off) return WallpaperColors(Color.valueOf(Color.BLACK), null, null, WallpaperColors.HINT_SUPPORTS_DARK_THEME)
            reported?.let { if (!prefs.materialYou) return it }
            val c = if (::colors.isInitialized) colors.targetColors
            else with(ColorTransition) { NowPlayingRepo.palette.value.toArray() }
            val bright = (style.usesCover && ColorMath.luminance(c[0]) > 0.5) || style.light
            val hints = if (bright) 0 else WallpaperColors.HINT_SUPPORTS_DARK_THEME
            return WallpaperColors(Color.valueOf(c[5]), Color.valueOf(c[0]), Color.valueOf(c[1]), hints)
                .also { reported = it }
        }

        private fun touchActive() = System.nanoTime() < touchUntilNs

        private fun shouldAnimate(): Boolean =
            prefs.motion > 0.01f && (frame.playing || !prefs.sleepWhenPaused)

        // Off means a plain black wallpaper: nothing to animate, so the frame loop never starts.
        private fun busy(): Boolean = !prefs.off && (shouldAnimate() || leaning() || touchActive() || colors.isAnimating || renderer.settling())

        private fun kick(redraw: Boolean = false) {
            if (!visible || running) return
            if (!busy()) {
                if (redraw) drawFrame()
                // Drawing may start a style's own animation (Mosaic's flip on a new cover).
                if (!busy()) return
            }
            running = true
            lastFrameNs = 0L
            choreographer.postFrameCallback(this)
        }

        private fun stop() {
            running = false
            choreographer.removeFrameCallback(this)
        }

        override fun doFrame(frameTimeNanos: Long) {
            if (!visible) {
                running = false
                return
            }
            val dt = if (lastFrameNs == 0L) 0f else ((frameTimeNanos - lastFrameNs) / 1e9f).coerceIn(0f, 0.1f)
            lastFrameNs = frameTimeNanos
            // Bass pushes the clock forward a little, so the movement itself follows the song
            if (shouldAnimate() || touchActive()) frame.time += dt * (1f + 0.9f * frame.bass + 0.8f * frame.beat)
            colors.step(dt)
            sinceDrawS += dt
            // A whisker under the frame period, so vsync jitter never skips a frame.
            if (sinceDrawS >= 1f / prefs.fps - 0.002f || dt == 0f) {
                sinceDrawS = 0f
                drawFrame()
            }
            if (busy()) {
                choreographer.postFrameCallback(this)
            } else {
                running = false
                drawFrame()
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (!::colors.isInitialized) return
            val glow = hdr(holder.surface)
            if (prefs.off) {
                if (glow != null && glow.black()) return
                val c = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: return
                try { c.drawColor(Color.BLACK) } finally { runCatching { holder.unlockCanvasAndPost(c) } }
                return
            }
            val now = System.nanoTime()
            frame.dt = if (lastDrawNs == 0L) 0f else ((now - lastDrawNs) / 1e9f).coerceIn(0f, 0.1f)
            lastDrawNs = now
            frame.motion = prefs.motion
            frame.saturation = prefs.colorMode.saturation
            frame.amoled = prefs.amoled
            colors.current().copyInto(frame.colors)
            Pulse.fill(frame, prefs.react && frame.playing, prefs.reactPower)
            Tilt.fill(frame, prefs.tilt, prefs.tiltPower)
            if (prefs.disco) Disco.paint(frame.colors, frame.hue, frame.time)
            if (glow != null) { if (glow.draw(style, frame, HDR_PEAK)) return else closeHdr() }
            val canvas = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: return
            try {
                renderer.draw(canvas, frame)
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }

    private companion object {
        const val TOUCH_NS = 2_600_000_000L
        /** Highlights reach this many times the brightness of white. */
        const val HDR_PEAK = 4.5f
    }
}
