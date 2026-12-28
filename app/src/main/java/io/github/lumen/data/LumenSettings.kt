package io.github.lumen.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Prefs(
    /** 0 = still, 1 = lively. */
    val motion: Float = 0.6f,
    val colorMode: ColorMode = ColorMode.ALBUM,
    /** Off by default: the wallpaper keeps flowing without music. */
    val sleepWhenPaused: Boolean = false,
    val style: Style = Style.LIQUID,
    /** App look: liquid glass over a live backdrop, or the original flat surfaces. */
    val glassUi: Boolean = true,
    /** Report the song's colours to the system, so Material You (keyboard, apps) follows the wallpaper. */
    val materialYou: Boolean = true,
    /** Pure-black background for OLED screens (behind the animation). */
    val amoled: Boolean = false,
    /** Live wallpaper off: a plain black screen, no animation, the lightest on the battery. */
    val off: Boolean = false,
    /** Beats and bass move the picture (needs the microphone access, which Android asks for). */
    val react: Boolean = false,
    /** How strongly music moves the picture, 0..1. */
    val reactPower: Float = 0.5f,
    /** Running rainbow colours instead of the colours of the song, in every style. */
    val disco: Boolean = false,
    /** The picture leans with the phone, and how much, 0..1. */
    val tilt: Boolean = false,
    val tiltPower: Float = 0.5f,
    /** 10-bit HDR surface with highlights above white. */
    val hdr: Boolean = false,
    /** Wallpaper frame rate cap: 30 saves battery, 120 is the smoothest. */
    val fps: Int = 60,
    /** Colours for the Custom mode. */
    val custom: TrackPalette = Presets.ALL[0],
) {
    companion object {
        val FPS_OPTIONS = listOf(30, 60, 120)
    }
}

/** App settings shared by the UI and the wallpaper engine (same process). */
object LumenSettings {
    private const val FILE = "lumen"
    private var sp: SharedPreferences? = null
    private val _prefs = MutableStateFlow(Prefs())
    val prefs: StateFlow<Prefs> = _prefs

    fun init(context: Context) {
        if (sp != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        sp = p
        _prefs.value = Prefs(
            motion = p.getFloat("motion", 0.6f),
            colorMode = runCatching { ColorMode.valueOf(p.getString("color_mode", null) ?: "ALBUM") }
                .getOrDefault(ColorMode.ALBUM),
            // A new key, so the wallpaper keeps flowing without music after this update.
            sleepWhenPaused = p.getBoolean("sleep_paused_v2", false),
            style = runCatching { Style.valueOf(p.getString("style", null) ?: "LIQUID") }
                .getOrDefault(Style.LIQUID),
            glassUi = p.getBoolean("glass_ui", true),
            materialYou = p.getBoolean("material_you", true),
            amoled = p.getBoolean("amoled", false),
            off = p.getBoolean("off", false),
            react = p.getBoolean("react", false),
            reactPower = p.getFloat("react_power", 0.5f).coerceIn(0f, 1f),
            disco = p.getBoolean("disco", false),
            tilt = p.getBoolean("tilt", false),
            tiltPower = p.getFloat("tilt_power", 0.5f).coerceIn(0f, 1f),
            hdr = p.getBoolean("hdr", false),
            fps = p.getInt("fps", 60).takeIf { it in Prefs.FPS_OPTIONS } ?: 60,
            custom = if (p.contains("cus_bg")) TrackPalette(
                List(TrackPalette.BLOBS) { p.getInt("cus_$it", Presets.ALL[0].blobs[it]) },
                p.getInt("cus_bg", Presets.ALL[0].background), p.getInt("cus_acc", Presets.ALL[0].accent),
            ) else Presets.ALL[0],
        )
    }

    fun update(transform: (Prefs) -> Prefs) {
        val next = transform(_prefs.value)
        _prefs.value = next
        sp?.edit()
            ?.putFloat("motion", next.motion)
            ?.putString("color_mode", next.colorMode.name)
            ?.putBoolean("sleep_paused_v2", next.sleepWhenPaused)
            ?.putInt("cus_0", next.custom.blobs[0])?.putInt("cus_1", next.custom.blobs[1])?.putInt("cus_2", next.custom.blobs[2])?.putInt("cus_3", next.custom.blobs[3])
            ?.putInt("cus_bg", next.custom.background)?.putInt("cus_acc", next.custom.accent)
            ?.putString("style", next.style.name)
            ?.putBoolean("glass_ui", next.glassUi)
            ?.putBoolean("material_you", next.materialYou)
            ?.putBoolean("amoled", next.amoled)
            ?.putBoolean("off", next.off)
            ?.putBoolean("react", next.react)
            ?.putFloat("react_power", next.reactPower)
            ?.putBoolean("disco", next.disco)
            ?.putBoolean("tilt", next.tilt)
            ?.putFloat("tilt_power", next.tiltPower)
            ?.putBoolean("hdr", next.hdr)
            ?.putInt("fps", next.fps)
            ?.apply()
    }

    /** The last palette is kept so the wallpaper keeps its colours after a reboot. */
    fun savePalette(p: TrackPalette) {
        val e = sp?.edit() ?: return
        p.blobs.forEachIndexed { i, c -> e.putInt("pal_$i", c) }
        e.putInt("pal_bg", p.background).putInt("pal_accent", p.accent).apply()
    }

    fun loadPalette(): TrackPalette? {
        val s = sp ?: return null
        if (!s.contains("pal_bg")) return null
        return TrackPalette(
            blobs = List(TrackPalette.BLOBS) { s.getInt("pal_$it", TrackPalette.DEFAULT.blobs[it]) },
            background = s.getInt("pal_bg", TrackPalette.DEFAULT.background),
            accent = s.getInt("pal_accent", TrackPalette.DEFAULT.accent),
        )
    }
}
