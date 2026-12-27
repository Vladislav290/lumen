package io.github.lumen.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.lumen.data.ColorMath
import io.github.lumen.data.TrackPalette

val Ink = Color(0xFFF1EFE8)

/** The whole UI is tinted by the current song. Colour changes glide instead of snapping. */
@Composable
fun LumenTheme(palette: TrackPalette, content: @Composable () -> Unit) {
    val spec = spring<Color>(stiffness = Spring.StiffnessVeryLow)
    val bg = palette.background
    val accent by animateColorAsState(Color(palette.accent), spec, label = "accent")
    val onAccent by animateColorAsState(Color(ColorMath.onColor(palette.accent)), spec, label = "onAccent")
    val background by animateColorAsState(Color(ColorMath.withLightness(bg, 0.055f)), spec, label = "bg")
    val container by animateColorAsState(Color(ColorMath.withLightness(bg, 0.10f)), spec, label = "c1")
    val containerHigh by animateColorAsState(Color(ColorMath.withLightness(bg, 0.14f)), spec, label = "c2")
    val containerHighest by animateColorAsState(Color(ColorMath.withLightness(bg, 0.19f)), spec, label = "c3")

    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.22f),
        onPrimaryContainer = accent,
        secondaryContainer = accent.copy(alpha = 0.22f),
        onSecondaryContainer = accent,
        background = background,
        onBackground = Ink,
        surface = background,
        onSurface = Ink,
        onSurfaceVariant = Ink.copy(alpha = 0.62f),
        surfaceContainerLowest = background,
        surfaceContainerLow = container,
        surfaceContainer = container,
        surfaceContainerHigh = containerHigh,
        surfaceContainerHighest = containerHighest,
        outline = Ink.copy(alpha = 0.22f),
        outlineVariant = Ink.copy(alpha = 0.12f),
    )
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(10.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(36.dp),
        ),
        content = content,
    )
}
