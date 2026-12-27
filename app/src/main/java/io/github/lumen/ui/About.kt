package io.github.lumen.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import io.github.lumen.data.LumenSettings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lumen.Member
import io.github.lumen.R
import io.github.lumen.Team
import io.github.lumen.data.TrackPalette

@Composable
fun About(palette: TrackPalette, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val open: (String) -> Unit = { runCatching { uri.openUri(it) } }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    Box(Modifier.fillMaxSize()) {
        if (LocalGlass.current) {
            LiquidCanvas(palette, motion = 0.3f, animate = false, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(scrim(cs.background)))
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            VSpace(8)
            GlassIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            VSpace(28)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painterResource(R.drawable.ic_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(88.dp).clip(RoundedCornerShape(26.dp)),
                )
                VSpace(14)
                Text("Lumen", fontSize = 34.sp, fontWeight = FontWeight.Medium)
                Text(
                    "v$version",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Monospace,
                    color = cs.onSurfaceVariant,
                )
                VSpace(10)
                Text(
                    stringResource(R.string.about_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }

            VSpace(32)
            SectionLabel(stringResource(R.string.appearance))
            val prefs by LumenSettings.prefs.collectAsStateWithLifecycle()
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp))) {
                ToggleRow(
                    title = stringResource(R.string.liquid_glass),
                    hint = stringResource(if (prefs.glassUi) R.string.liquid_glass_on else R.string.liquid_glass_off),
                    checked = prefs.glassUi,
                ) { v -> LumenSettings.update { it.copy(glassUi = v) } }
                Divider()
                ToggleRow(
                    title = stringResource(R.string.material_you),
                    hint = stringResource(if (prefs.materialYou) R.string.material_you_on else R.string.material_you_off),
                    checked = prefs.materialYou,
                ) { v -> LumenSettings.update { it.copy(materialYou = v) } }
            }

            VSpace(28)
            SectionLabel(stringResource(R.string.about_team))
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp))) {
                Team.members.forEachIndexed { i, m ->
                    if (i > 0) Divider()
                    MemberRow(m) { open(m.url) }
                }
            }
            VSpace(10)
            Text(
                stringResource(R.string.about_join),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            VSpace(28)
            SectionLabel(stringResource(R.string.about_project))
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp))) {
                LinkRow(stringResource(R.string.about_source), Team.REPO.removePrefix("https://")) { open(Team.REPO) }
                Divider()
                LinkRow(stringResource(R.string.about_issue), stringResource(R.string.about_issue_hint)) { open("${Team.REPO}/issues/new") }
                Divider()
                LinkRow(stringResource(R.string.about_license), Team.LICENSE) { open("${Team.REPO}/blob/main/LICENSE") }
            }

            VSpace(28)
            SectionLabel(stringResource(R.string.about_built_with))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Kotlin 2.4", "Jetpack Compose", "Material 3", "AGSL", "WallpaperService", "MediaSession").forEach {
                    Text(
                        it,
                        Modifier.glass(RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            VSpace(36)
            Text(
                stringResource(R.string.about_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            VSpace(24)
        }
    }
}

@Composable
private fun ToggleRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
    )
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(Color.White.copy(alpha = 0.08f)))
}

@Composable
private fun MemberRow(m: Member, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(cs.primary, cs.primary.copy(alpha = 0.35f)))),
            contentAlignment = Alignment.Center,
        ) { Text(m.initials, color = cs.onPrimary, fontWeight = FontWeight.Medium) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text("@${m.github} · ${m.role}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
    }
}

@Composable
fun GlassIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, depth: Float = 0.22f, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(48.dp)
            .pressScale(src)
            .glass(CircleShape, depth = depth)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
