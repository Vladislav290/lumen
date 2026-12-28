package io.github.lumen.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lumen.data.NowPlayingRepo
import io.github.lumen.data.Style
import io.github.lumen.data.TrackPalette
import io.github.lumen.render.ColorTransition
import io.github.lumen.render.Frame
import io.github.lumen.render.StyleRenderer
import kotlinx.coroutines.delay

/**
 * Live preview of a style, drawn by the very renderer the wallpaper uses.
 * Only the draw phase is invalidated per frame (no recomposition), and the loop idles when still.
 */
@Composable
fun StyleCanvas(
    style: Style,
    palette: TrackPalette,
    motion: Float,
    animate: Boolean,
    modifier: Modifier = Modifier,
    saturation: Float = 1f,
    amoled: Boolean = false,
    /** Taps go to the style (Ripple) instead of being ignored. */
    interactive: Boolean = false,
) {
    val frameKey = remember { Any() }
    val renderer = remember(style) { StyleRenderer.create(style) }
    DisposableEffect(renderer) { onDispose { renderer.release() } }
    val transition = remember { ColorTransition(palette) }
    LaunchedEffect(palette) { transition.target(palette) }
    val track = NowPlayingRepo.track.collectAsStateWithLifecycle()
    val prefs = io.github.lumen.data.LumenSettings.prefs.collectAsStateWithLifecycle().value
    val react = prefs.react
    val lean = prefs.tilt && animate
    val context = androidx.compose.ui.platform.LocalContext.current
    val hear = react && animate && track.value?.isPlaying == true
    androidx.lifecycle.compose.LifecycleStartEffect(hear, frameKey) { io.github.lumen.render.Pulse.want(context, frameKey, hear); onStopOrDispose { io.github.lumen.render.Pulse.want(context, frameKey, false) } }

    androidx.lifecycle.compose.LifecycleStartEffect(lean, frameKey) { io.github.lumen.render.Tilt.want(context, frameKey, lean); onStopOrDispose { io.github.lumen.render.Tilt.want(context, frameKey, false) } }

    val leanNow by rememberUpdatedState(lean)
    val animateNow by rememberUpdatedState(animate && motion > 0.01f)
    var time by remember { mutableFloatStateOf((System.nanoTime() % 50_000_000_000L) / 1e9f) }
    var tick by remember { mutableLongStateOf(0L) }
    val frame = remember { Frame() }
    // Plain holders, not state: writing them in the draw phase must not trigger another draw.
    val pendingDt = remember { FloatArray(1) }
    val touchUntil = remember { LongArray(1) }

    LaunchedEffect(renderer) {
        var last = 0L
        while (true) {
            val touching = System.nanoTime() < touchUntil[0]
            if (!animateNow && !leanNow && !touching && !transition.isAnimating && !renderer.settling()) {
                last = 0L
                delay(120)
                continue
            }
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 0.1f)
                last = now
                if (animateNow || touching) time += dt
                transition.step(dt)
                pendingDt[0] += dt
                tick++
            }
        }
    }

    val tapModifier = if (interactive && style.touch) {
        Modifier.pointerInput(Unit) {
            detectTapGestures { o ->
                frame.touchX = o.x
                frame.touchY = o.y
                frame.touchTime = time
                touchUntil[0] = System.nanoTime() + 2_600_000_000L
            }
        }
    } else Modifier

    Box(
        modifier.then(tapModifier).drawBehind {
            @Suppress("UNUSED_EXPRESSION") tick
            frame.width = size.width
            frame.height = size.height
            frame.time = time
            frame.dt = pendingDt[0]
            pendingDt[0] = 0f
            frame.motion = motion
            frame.saturation = saturation
            frame.amoled = amoled
            frame.track = track.value
            frame.playing = track.value?.isPlaying == true
            transition.current().copyInto(frame.colors)
            io.github.lumen.render.Pulse.fill(frame, react && frame.playing, prefs.reactPower)
            io.github.lumen.render.Tilt.fill(frame, prefs.tilt, prefs.tiltPower)
            if (prefs.disco) io.github.lumen.render.Disco.paint(frame.colors, frame.hue, frame.time)
            drawIntoCanvas { renderer.draw(it.nativeCanvas, frame) }
        }
    )
}

@Composable
fun LiquidCanvas(palette: TrackPalette, motion: Float, animate: Boolean, modifier: Modifier = Modifier) =
    StyleCanvas(Style.LIQUID, palette, motion, animate, modifier)
