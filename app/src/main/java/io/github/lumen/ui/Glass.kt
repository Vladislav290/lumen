package io.github.lumen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Whether the app uses liquid glass (true) or the original flat surfaces (false). */
val LocalGlass = staticCompositionLocalOf { true }

/**
 * A pane in the app's current look.
 *
 * Glass: a tinted, slightly darkened pane with a specular rim and a soft top glow. There is no
 * backdrop blur on purpose. Everything under glass in Lumen is the Liquid shader, which is already
 * soft, so a translucent pane reads as frosted glass for free: no extra render pass, and it looks
 * the same on every GPU.
 *
 * Flat: the original solid Material 3 container.
 */
@Composable
fun Modifier.glass(shape: Shape, tint: Color = Color.White, depth: Float = 0.22f): Modifier =
    if (LocalGlass.current) glassPane(shape, tint, depth)
    else clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)

private fun Modifier.glassPane(shape: Shape, tint: Color, depth: Float): Modifier = this
    .clip(shape)
    .background(Color.Black.copy(alpha = depth))
    .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.15f), tint.copy(alpha = 0.05f))))
    .drawBehind {
        // Specular glow where light would hit the top-left of a curved pane.
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
                center = Offset(size.width * 0.18f, 0f),
                radius = size.maxDimension * 0.75f,
            )
        )
    }
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.24f)),
            start = Offset.Zero,
            end = Offset.Infinite,
        ),
        shape,
    )

/** Dims a liquid backdrop so content on top of it stays readable. */
fun scrim(bg: Color): Brush = Brush.verticalGradient(
    0f to bg.copy(alpha = 0.30f),
    0.45f to bg.copy(alpha = 0.62f),
    1f to bg.copy(alpha = 0.92f),
)
