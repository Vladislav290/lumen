@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.lumen.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lumen.R
import io.github.lumen.data.ColorMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import io.github.lumen.data.LumenSettings
import io.github.lumen.data.NowPlayingRepo
import io.github.lumen.data.Prefs
import io.github.lumen.data.Style
import io.github.lumen.data.TrackPalette
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

private enum class Screen { Gallery, Editor, About }

const val RESTORE_PICKER_CMD = "adb shell pm install-existing com.android.wallpaper.livepicker"

private fun previewKey(style: Style) = "preview-${style.name}"

private val Style.titleRes
    get() = when (this) {
        Style.LIQUID -> R.string.style_liquid
        Style.AURORA -> R.string.style_aurora
        Style.RIBBONS -> R.string.style_ribbons
        Style.LAVA -> R.string.style_lava
        Style.HALFTONE -> R.string.style_halftone
        Style.RIPPLE -> R.string.style_ripple
        Style.SILK -> R.string.style_silk
        Style.NEBULA -> R.string.style_nebula
        Style.DUNES -> R.string.style_dunes
        Style.TIDES -> R.string.style_tides
        Style.CAUSTICS -> R.string.style_caustics
        Style.BOKEH -> R.string.style_bokeh
        Style.MARBLE -> R.string.style_marble
        Style.MESH -> R.string.style_mesh
        Style.CONTOUR -> R.string.style_contour
        Style.SMOKE -> R.string.style_smoke
        Style.FIREFLIES -> R.string.style_fireflies
        Style.PEARL -> R.string.style_pearl
        Style.FLOW -> R.string.style_flow
        Style.HORIZON -> R.string.style_horizon
        Style.GALAXY -> R.string.style_galaxy
        Style.PETALS -> R.string.style_petals
        Style.HAZE -> R.string.style_haze
        Style.INK -> R.string.style_ink
        Style.ASCII -> R.string.style_ascii
        Style.CODE -> R.string.style_code
        Style.DOTS -> R.string.style_dots
        Style.LINES -> R.string.style_lines
        Style.RING -> R.string.style_ring
        Style.GRID -> R.string.style_grid
        Style.DITHER -> R.string.style_dither
        Style.WAVE -> R.string.style_wave
        Style.ASCII_STAR -> R.string.style_ascii_star
        Style.ASCII_ART -> R.string.style_ascii_art
        Style.WARP -> R.string.style_warp
        Style.PYRAMID -> R.string.style_pyramid
        Style.VORTEX -> R.string.style_vortex
        Style.BLACK_HOLE -> R.string.style_black_hole
        Style.HELIX -> R.string.style_helix
        Style.SATURN -> R.string.style_saturn
        Style.STARS -> R.string.style_stars
        Style.FLARE -> R.string.style_flare
        Style.TERRAIN -> R.string.style_terrain
        Style.CLOTH -> R.string.style_cloth
        Style.BARS -> R.string.style_bars
        Style.ORBIT -> R.string.style_orbit
        Style.ASCII_DONUT -> R.string.style_ascii_donut
        Style.ASCII_GLOBE -> R.string.style_ascii_globe
        Style.ASCII_BARS -> R.string.style_ascii_bars
        Style.ASCII_EYE -> R.string.style_ascii_eye
        Style.ASCII_EDIT -> R.string.style_ascii_edit
        Style.ASCII_TUNNEL -> R.string.style_ascii_tunnel
        Style.ASCII_KALEIDO -> R.string.style_ascii_kaleido
        Style.ASCII_FLOW -> R.string.style_ascii_flow
        Style.ASCII_WEAVE -> R.string.style_ascii_weave
        Style.ASCII_BLOOM -> R.string.style_ascii_bloom
        Style.ASCII_GEM -> R.string.style_ascii_gem
        Style.DISCO -> R.string.style_disco
    }

private val Style.descRes
    get() = when (this) {
        Style.LIQUID -> R.string.style_liquid_desc
        Style.AURORA -> R.string.style_aurora_desc
        Style.RIBBONS -> R.string.style_ribbons_desc
        Style.LAVA -> R.string.style_lava_desc
        Style.HALFTONE -> R.string.style_halftone_desc
        Style.RIPPLE -> R.string.style_ripple_desc
        Style.SILK -> R.string.style_silk_desc
        Style.NEBULA -> R.string.style_nebula_desc
        Style.DUNES -> R.string.style_dunes_desc
        Style.TIDES -> R.string.style_tides_desc
        Style.CAUSTICS -> R.string.style_caustics_desc
        Style.BOKEH -> R.string.style_bokeh_desc
        Style.MARBLE -> R.string.style_marble_desc
        Style.MESH -> R.string.style_mesh_desc
        Style.CONTOUR -> R.string.style_contour_desc
        Style.SMOKE -> R.string.style_smoke_desc
        Style.FIREFLIES -> R.string.style_fireflies_desc
        Style.PEARL -> R.string.style_pearl_desc
        Style.FLOW -> R.string.style_flow_desc
        Style.HORIZON -> R.string.style_horizon_desc
        Style.GALAXY -> R.string.style_galaxy_desc
        Style.PETALS -> R.string.style_petals_desc
        Style.HAZE -> R.string.style_haze_desc
        Style.INK -> R.string.style_ink_desc
        Style.ASCII -> R.string.style_ascii_desc
        Style.CODE -> R.string.style_code_desc
        Style.DOTS -> R.string.style_dots_desc
        Style.LINES -> R.string.style_lines_desc
        Style.RING -> R.string.style_ring_desc
        Style.GRID -> R.string.style_grid_desc
        Style.DITHER -> R.string.style_dither_desc
        Style.WAVE -> R.string.style_wave_desc
        Style.ASCII_STAR -> R.string.style_ascii_star_desc
        Style.ASCII_ART -> R.string.style_ascii_art_desc
        Style.WARP -> R.string.style_warp_desc
        Style.PYRAMID -> R.string.style_pyramid_desc
        Style.VORTEX -> R.string.style_vortex_desc
        Style.BLACK_HOLE -> R.string.style_black_hole_desc
        Style.HELIX -> R.string.style_helix_desc
        Style.SATURN -> R.string.style_saturn_desc
        Style.STARS -> R.string.style_stars_desc
        Style.FLARE -> R.string.style_flare_desc
        Style.TERRAIN -> R.string.style_terrain_desc
        Style.CLOTH -> R.string.style_cloth_desc
        Style.BARS -> R.string.style_bars_desc
        Style.ORBIT -> R.string.style_orbit_desc
        Style.ASCII_DONUT -> R.string.style_ascii_donut_desc
        Style.ASCII_GLOBE -> R.string.style_ascii_globe_desc
        Style.ASCII_BARS -> R.string.style_ascii_bars_desc
        Style.ASCII_EYE -> R.string.style_ascii_eye_desc
        Style.ASCII_EDIT -> R.string.style_ascii_edit_desc
        Style.ASCII_TUNNEL -> R.string.style_ascii_tunnel_desc
        Style.ASCII_KALEIDO -> R.string.style_ascii_kaleido_desc
        Style.ASCII_FLOW -> R.string.style_ascii_flow_desc
        Style.ASCII_WEAVE -> R.string.style_ascii_weave_desc
        Style.ASCII_BLOOM -> R.string.style_ascii_bloom_desc
        Style.ASCII_GEM -> R.string.style_ascii_gem_desc
        Style.DISCO -> R.string.style_disco_desc
    }

@Composable
fun LumenApp(
    hasAccess: Boolean,
    wallpaperActive: Boolean,
    pickerMissing: Boolean,
    onGrantAccess: () -> Unit,
    onSetWallpaper: () -> Unit,
    onDismissPicker: () -> Unit,
) {
    val track by NowPlayingRepo.track.collectAsStateWithLifecycle()
    val rawPalette by NowPlayingRepo.palette.collectAsStateWithLifecycle()
    val prefs by LumenSettings.prefs.collectAsStateWithLifecycle()
    val palette = io.github.lumen.data.paletteFor(rawPalette, prefs)
    val playing = track?.isPlaying == true

    LumenTheme(palette) {
        CompositionLocalProvider(LocalGlass provides prefs.glassUi) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!hasAccess) {
                Onboarding(palette, onGrantAccess)
                return@Surface
            }
            var screen by rememberSaveable { mutableStateOf(Screen.Gallery) }
            var editing by rememberSaveable { mutableStateOf(Style.LIQUID) }
            // Kept outside the gallery so coming back from the editor lands where you left off.
            val galleryScroll = rememberScrollState()
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut() },
                    label = "screen",
                ) { s ->
                    when (s) {
                        Screen.Gallery -> Gallery(
                            galleryScroll,
                            palette, prefs, playing, wallpaperActive, this@SharedTransitionLayout, this,
                            onOpen = { editing = it; screen = Screen.Editor },
                            onOpenAbout = { screen = Screen.About },
                        )
                        Screen.Editor -> Editor(
                            editing, palette, prefs, playing, wallpaperActive, this@SharedTransitionLayout, this,
                            onBack = { screen = Screen.Gallery },
                            onApply = { style ->
                                LumenSettings.update { it.copy(style = style) }
                                if (!wallpaperActive) onSetWallpaper()
                            },
                        )
                        Screen.About -> About(palette, onBack = { screen = Screen.Gallery })
                    }
                }
            }
            if (pickerMissing) PickerMissingDialog(onDismissPicker)
        } }
    }
}

@Composable
private fun Onboarding(palette: TrackPalette, onGrantAccess: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        LiquidCanvas(palette, motion = 0.7f, animate = true, modifier = Modifier.fillMaxSize())
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(14.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(34.dp))
                .padding(24.dp),
        ) {
            Text(stringResource(R.string.onboarding_title), fontSize = 36.sp, lineHeight = 38.sp, fontWeight = FontWeight.Medium)
            VSpace(12)
            Text(stringResource(R.string.onboarding_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace(8)
            Text(stringResource(R.string.onboarding_access), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace(22)
            PrimaryButton(stringResource(R.string.get_started), onGrantAccess)
        }
    }
}

@Composable
private fun Gallery(
    scroll: ScrollState,
    palette: TrackPalette,
    prefs: Prefs,
    playing: Boolean,
    wallpaperActive: Boolean,
    shared: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    onOpen: (Style) -> Unit,
    onOpenAbout: () -> Unit,
) {
    val track by NowPlayingRepo.track.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        if (LocalGlass.current) {
            // Static backdrop: rendered once per palette change, then free. Glass sits on top of it.
            LiquidCanvas(palette, motion = 0.3f, animate = false, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(scrim(MaterialTheme.colorScheme.background)))
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            VSpace(8)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("lumen", fontSize = 22.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp, modifier = Modifier.weight(1f))
                GlassIconButton(onClick = onOpenAbout) { Icon(Icons.Outlined.Info, stringResource(R.string.about)) }
            }
            VSpace(16)
            NowPlayingCard(track, Modifier.fillMaxWidth())
            VSpace(28)
            Text(stringResource(R.string.styles), fontSize = 34.sp, fontWeight = FontWeight.Medium)
            VSpace(16)
            Style.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { style ->
                        val src = remember { MutableInteractionSource() }
                        // 24 live tiles: only the ones on screen animate.
                        var seen by remember { mutableStateOf(true) }
                        val screenH = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
                        with(shared) {
                            StyleTile(
                                style = style,
                                selected = prefs.style == style,
                                active = wallpaperActive && prefs.style == style,
                                modifier = Modifier
                                    .weight(1f)
                                    .pressScale(src)
                                    .onGloballyPositioned { c -> val r = c.boundsInWindow(); seen = r.bottom > 0f && r.top < screenH }
                                    .sharedBounds(rememberSharedContentState(previewKey(style)), visibility)
                                    .clickable(interactionSource = src, indication = null) { onOpen(style) },
                            ) {
                                StyleCanvas(
                                    style, palette, prefs.motion, seen && (playing || !prefs.sleepWhenPaused), Modifier.fillMaxSize(),
                                    saturation = prefs.colorMode.saturation,
                                    amoled = prefs.amoled,
                                )
                            }
                        }
                    }
                    // An odd last tile keeps its size instead of stretching across the row.
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                VSpace(12)
            }
            VSpace(20)
        }
    }
}

@Composable
private fun StyleTile(
    style: Style,
    selected: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .aspectRatio(0.62f)
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, cs.primary, shape) else Modifier.border(1.dp, cs.outlineVariant, shape)),
    ) {
        content()
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(style.titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = Ink,
                modifier = Modifier.weight(1f),
            )
            if (active) Icon(Icons.Filled.Check, stringResource(R.string.active), Modifier.size(18.dp), tint = cs.primary)
        }
    }
}

@Composable
private fun Editor(
    style: Style,
    palette: TrackPalette,
    prefs: Prefs,
    playing: Boolean,
    wallpaperActive: Boolean,
    shared: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onApply: (Style) -> Unit,
) {
    BackHandler(onBack = onBack)
    val glassDepth = 0.38f
    val preview: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            with(shared) {
                Box(Modifier.fillMaxSize().sharedBounds(rememberSharedContentState(previewKey(style)), visibility)) {
                    StyleCanvas(
                        style, palette, prefs.motion, playing || !prefs.sleepWhenPaused, Modifier.fillMaxSize(),
                        saturation = prefs.colorMode.saturation,
                                    amoled = prefs.amoled,
                        interactive = true,
                    )
                }
            }
            Clock(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp))
            GlassIconButton(onClick = onBack, depth = glassDepth, modifier = Modifier.statusBarsPadding().padding(16.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Ink)
            }
        }
    }

    if (LocalGlass.current) {
        // Glass: full-screen wallpaper, controls float on it as one glass sheet.
        Box(Modifier.fillMaxSize()) {
            preview(Modifier.fillMaxSize())
            EditorControls(
                style, prefs, wallpaperActive, onApply,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(12.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(34.dp), depth = glassDepth)
                    .padding(20.dp),
            )
        }
    } else {
        // Flat (the original look): preview on top, controls on the plain surface below.
        Column(Modifier.fillMaxSize()) {
            preview(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)))
            EditorControls(
                style, prefs, wallpaperActive, onApply,
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun EditorControls(
    style: Style,
    prefs: Prefs,
    wallpaperActive: Boolean,
    onApply: (Style) -> Unit,
    modifier: Modifier,
) {
    run {
        Column(modifier) {
            Text(stringResource(style.titleRes), fontSize = 26.sp, fontWeight = FontWeight.Medium, color = Ink)
            Text(stringResource(style.descRes), style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.7f))
            VSpace(10)
            // The settings scroll, the button below always stays in reach
            Column(Modifier.heightIn(max = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.38f).dp).verticalScroll(rememberScrollState())) {
            val context = LocalContext.current
            val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { yes -> LumenSettings.update { it.copy(react = yes) } }
            val hears = prefs.react && io.github.lumen.render.Pulse.allowed(context)
            SettingSwitch(
                title = stringResource(R.string.react),
                hint = stringResource(R.string.react_hint),
                checked = hears,
            ) { v -> if (v && !io.github.lumen.render.Pulse.allowed(context)) ask.launch(android.Manifest.permission.RECORD_AUDIO) else LumenSettings.update { it.copy(react = v) } }
            if (hears) Power(stringResource(R.string.react_power), prefs.reactPower) { v -> LumenSettings.update { it.copy(reactPower = v) } }
            SettingSwitch(
                title = stringResource(R.string.disco),
                hint = stringResource(R.string.disco_hint),
                checked = prefs.disco,
            ) { v -> LumenSettings.update { it.copy(disco = v) } }
            val sensor = remember { io.github.lumen.render.Tilt.exists(context) }
            SettingSwitch(
                title = stringResource(R.string.tilt),
                hint = stringResource(if (sensor) R.string.tilt_hint else R.string.tilt_none),
                checked = prefs.tilt && sensor,
            ) { v -> if (sensor) LumenSettings.update { it.copy(tilt = v) } }
            if (prefs.tilt && sensor) Power(stringResource(R.string.tilt_power), prefs.tiltPower) { v -> LumenSettings.update { it.copy(tiltPower = v) } }
            VSpace(10)
            Text(stringResource(R.string.colors), style = MaterialTheme.typography.labelLarge, color = Ink.copy(alpha = 0.7f))
            VSpace(8)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorMode.entries.forEach { mode ->
                    val label = when (mode) {
                        ColorMode.ALBUM -> R.string.color_album
                        ColorMode.VIVID -> R.string.color_vivid
                        ColorMode.MONO -> R.string.color_mono
                        ColorMode.CUSTOM -> R.string.color_custom
                    }
                    Pill(stringResource(label), selected = prefs.colorMode == mode) {
                        LumenSettings.update { it.copy(colorMode = mode) }
                    }
                }
            }
            if (prefs.colorMode == ColorMode.CUSTOM) CustomColors(prefs)
            run {
                VSpace(14)
                Text(stringResource(R.string.motion), style = MaterialTheme.typography.labelLarge, color = Ink.copy(alpha = 0.7f))
                Slider(
                    value = prefs.motion,
                    onValueChange = { v -> LumenSettings.update { it.copy(motion = v) } },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.smoothness),
                        style = MaterialTheme.typography.labelLarge,
                        color = Ink.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Prefs.FPS_OPTIONS.forEach { fps ->
                            Pill("$fps", selected = prefs.fps == fps) { LumenSettings.update { it.copy(fps = fps) } }
                        }
                    }
                }
                VSpace(6)
                val glows = remember { io.github.lumen.render.HdrPainter.screen(context.display) }
                SettingSwitch(
                    title = stringResource(R.string.hdr),
                    hint = stringResource(if (glows) R.string.hdr_hint else R.string.hdr_none),
                    checked = prefs.hdr && glows,
                ) { v -> if (glows) LumenSettings.update { it.copy(hdr = v) } }
                SettingSwitch(
                    title = stringResource(R.string.wallpaper_off),
                    hint = stringResource(R.string.wallpaper_off_hint),
                    checked = prefs.off,
                ) { v -> LumenSettings.update { it.copy(off = v) } }
                SettingSwitch(
                    title = stringResource(R.string.amoled),
                    hint = stringResource(R.string.amoled_hint),
                    checked = prefs.amoled,
                ) { v -> LumenSettings.update { it.copy(amoled = v) } }
                SettingSwitch(
                    title = stringResource(R.string.sleep_when_paused),
                    hint = stringResource(R.string.sleep_when_paused_hint),
                    checked = prefs.sleepWhenPaused,
                ) { v -> LumenSettings.update { it.copy(sleepWhenPaused = v) } }
            }
            }
            VSpace(16)
            val current = wallpaperActive && prefs.style == style
            PrimaryButton(
                text = stringResource(
                    when {
                        current -> R.string.wallpaper_active
                        wallpaperActive -> R.string.apply_style
                        else -> R.string.set_wallpaper
                    }
                ),
                onClick = { if (!current) onApply(style) },
                done = current,
            )
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit, done: Boolean = false) {
    val src = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        interactionSource = src,
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().height(56.dp).pressScale(src),
    ) {
        if (done) {
            Icon(Icons.Filled.Check, null)
            Spacer(Modifier.size(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Power(title: String, value: Float, onChange: (Float) -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = Ink.copy(alpha = 0.7f))
    Slider(value = value, onValueChange = onChange)
}

@Composable
private fun SettingSwitch(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Ink)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.7f))
        }
        Spacer(Modifier.size(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    Text(
        text,
        Modifier
            .pressScale(src)
            .then(if (selected) Modifier.clip(shape).background(cs.primary) else Modifier.glass(shape))
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        color = if (selected) cs.onPrimary else Ink,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun Clock(modifier: Modifier = Modifier, color: Color = Ink) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1_000)
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            DateFormat.getTimeInstance(DateFormat.SHORT).format(now),
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
            color = color,
        )
        Text(
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(now),
            style = MaterialTheme.typography.bodyMedium,
            color = color.copy(alpha = 0.75f),
        )
    }
}

/** Shown when the ROM (or a debloat script) has removed the system live wallpaper picker. */
@Composable
private fun PickerMissingDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var copied by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(cs.surfaceContainer.copy(alpha = 0.9f))
                .glass(RoundedCornerShape(32.dp), depth = 0f)
                .padding(24.dp),
        ) {
            Text(stringResource(R.string.picker_missing_title), style = MaterialTheme.typography.titleLarge)
            VSpace(10)
            Text(stringResource(R.string.picker_missing_body), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            VSpace(16)
            Text(
                RESTORE_PICKER_CMD,
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(14.dp),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = Ink,
            )
            VSpace(12)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("adb", RESTORE_PICKER_CMD))
                    copied = true
                }) { Text(stringResource(if (copied) R.string.copied else R.string.copy)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
            }
        }
    }
}
