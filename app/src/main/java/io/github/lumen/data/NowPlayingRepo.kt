package io.github.lumen.data

import android.content.Context
import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.Executors

data class Track(
    val title: String,
    val artist: String,
    val album: String?,
    val packageName: String,
    /** Software copy of the cover (<= 720 px), or null. */
    val art: Bitmap?,
    val isPlaying: Boolean,
) {
    /** Identity of the cover: the palette is recomputed only when this changes. */
    val artKey: String get() = "$title|$artist|$album|${art?.generationId}"
}

/** Single source of truth for "what's playing" and its colours, shared by the UI and the wallpaper. */
object NowPlayingRepo {
    private val _track = MutableStateFlow<Track?>(null)
    val track: StateFlow<Track?> = _track

    private val _palette = MutableStateFlow(TrackPalette.DEFAULT)
    val palette: StateFlow<TrackPalette> = _palette

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected

    private val worker = Executors.newSingleThreadExecutor { Thread(it, "lumen-palette").apply { priority = Thread.MIN_PRIORITY } }
    @Volatile private var paletteKey: String? = null
    private var restored = false

    /** Restores the last palette once, so the first frame after boot is not the default. */
    fun restore(context: Context) {
        if (restored) return
        restored = true
        LumenSettings.init(context)
        LumenSettings.loadPalette()?.let { _palette.value = it }
    }

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    fun publish(track: Track?) {
        _track.value = track
        if (track == null) return
        val key = track.artKey
        if (key == paletteKey) return
        paletteKey = key
        val art = track.art ?: return
        worker.execute {
            val palette = extract(art)
            if (paletteKey == key) {
                _palette.value = palette
                LumenSettings.savePalette(palette)
            }
        }
    }

    private fun extract(bitmap: Bitmap): TrackPalette {
        val p = Palette.from(bitmap).maximumColorCount(24).generate()
        val preferred = listOfNotNull(
            p.vibrantSwatch?.rgb,
            p.lightVibrantSwatch?.rgb,
            p.darkVibrantSwatch?.rgb,
            p.mutedSwatch?.rgb,
            p.lightMutedSwatch?.rgb,
            p.darkMutedSwatch?.rgb,
        ) + p.swatches.sortedByDescending { it.population }.map { it.rgb }
        return TrackPalette.fromSwatches(preferred, p.dominantSwatch?.rgb)
    }
}
