package io.github.lumen.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.lumen.R
import io.github.lumen.data.ColorMath
import io.github.lumen.data.LumenSettings
import io.github.lumen.data.Prefs
import io.github.lumen.data.Presets
import io.github.lumen.data.TrackPalette

/**
 * The Custom colour mode: ready palettes to start from, then any of the four colours or the
 * background tuned by hue, saturation and lightness. Changes reach the wallpaper at once.
 */
@Composable
fun CustomColors(prefs: Prefs) {
    val pal = prefs.custom
    var selected by remember { mutableIntStateOf(0) }
    val swatches = pal.blobs + pal.background
    fun write(i: Int, color: Int) {
        val blobs = pal.blobs.toMutableList()
        var bg = pal.background
        if (i < TrackPalette.BLOBS) blobs[i] = color else bg = color
        LumenSettings.update { it.copy(custom = Presets.withAccent(blobs, bg)) }
    }

    Column {
        VSpace(12)
        Text(stringResource(R.string.presets), style = MaterialTheme.typography.labelLarge, color = Ink.copy(alpha = 0.7f))
        VSpace(8)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Presets.ALL.forEachIndexed { i, p ->
                val on = p == pal
                Canvas(
                    Modifier.size(38.dp).clip(CircleShape)
                        .semantics { contentDescription = "preset $i" }
                        .clickable { LumenSettings.update { it.copy(custom = p) } },
                ) {
                    // Four quarters of the palette's colours on its background
                    drawCircle(Color(p.background))
                    for (k in 0 until 4) drawArc(Color(p.blobs[k]), -90f + k * 90f, 90f, true, Offset(size.width * 0.12f, size.height * 0.12f), Size(size.width * 0.76f, size.height * 0.76f))
                    if (on) drawCircle(Color.White, size.width / 2 - 1.5f, style = Stroke(3f))
                }
            }
        }
        VSpace(12)
        Text(stringResource(R.string.colors), style = MaterialTheme.typography.labelLarge, color = Ink.copy(alpha = 0.7f))
        VSpace(8)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            swatches.forEachIndexed { i, c ->
                val ring by animateFloatAsState(if (i == selected) 1f else 0f, label = "ring")
                Box(
                    Modifier.size(40.dp)
                        .semantics { contentDescription = if (i == TrackPalette.BLOBS) "background" else "colour ${i + 1}" }
                        .clickable { selected = i },
                ) {
                    Canvas(Modifier.size(40.dp)) {
                        drawCircle(Color(c), size.width * 0.38f)
                        drawCircle(Color.White.copy(alpha = 0.25f), size.width * 0.38f, style = Stroke(1.5f))
                        if (ring > 0f) drawCircle(Color.White, size.width / 2 - 2f, style = Stroke(3f * ring))
                    }
                }
            }
            if (selected == TrackPalette.BLOBS) Text(stringResource(R.string.swatch_background), style = MaterialTheme.typography.labelMedium, color = Ink.copy(alpha = 0.7f))
        }
        val hsl = ColorMath.toHsl(swatches[selected])
        Channel(stringResource(R.string.hue), hsl[0] / 360f, Brush.horizontalGradient(List(7) { Color(ColorMath.fromHsl(it * 60f, 0.8f, 0.55f)) })) { v ->
            write(selected, ColorMath.fromHsl(v * 360f, hsl[1], hsl[2]))
        }
        Channel(stringResource(R.string.saturation), hsl[1], Brush.horizontalGradient(listOf(Color(ColorMath.fromHsl(hsl[0], 0f, hsl[2])), Color(ColorMath.fromHsl(hsl[0], 1f, hsl[2]))))) { v ->
            write(selected, ColorMath.fromHsl(hsl[0], v, hsl[2]))
        }
        Channel(stringResource(R.string.lightness), hsl[2], Brush.horizontalGradient(listOf(Color.Black, Color(ColorMath.fromHsl(hsl[0], hsl[1], 0.5f)), Color.White))) { v ->
            write(selected, ColorMath.fromHsl(hsl[0], hsl[1], v))
        }
    }
}

@Composable
private fun Channel(label: String, value: Float, track: Brush, onChange: (Float) -> Unit) {
    VSpace(6)
    Text(label, style = MaterialTheme.typography.labelMedium, color = Ink.copy(alpha = 0.65f))
    Box {
        Canvas(Modifier.fillMaxWidth().height(6.dp).align(androidx.compose.ui.Alignment.Center).clip(CircleShape)) { drawRect(track) }
        Slider(
            value = value.coerceIn(0f, 1f), onValueChange = onChange,
            modifier = Modifier.semantics { contentDescription = label },
            colors = SliderDefaults.colors(activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent, thumbColor = Color.White),
        )
    }
}
