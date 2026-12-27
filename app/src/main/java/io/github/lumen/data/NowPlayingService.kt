package io.github.lumen.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.core.graphics.scale

/**
 * A notification listener is the only way an ordinary app may read other apps' media sessions.
 * Lumen never reads notifications themselves; it only follows the active media session.
 */
class NowPlayingService : NotificationListenerService() {

    private val main = Handler(Looper.getMainLooper())
    private var msm: MediaSessionManager? = null
    private val controllers = mutableMapOf<MediaSession.Token, MediaController>()
    private var lastArtSource: Any? = null
    private var lastArt: Bitmap? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list -> rebind(list.orEmpty()) }

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = schedule()
        override fun onPlaybackStateChanged(state: PlaybackState?) = schedule()
        override fun onSessionDestroyed() = schedule()
    }

    private val publishRunnable = Runnable { publish() }

    override fun onListenerConnected() {
        NowPlayingRepo.restore(this)
        NowPlayingRepo.setListenerConnected(true)
        val m = getSystemService(MediaSessionManager::class.java)
        msm = m
        val cn = ComponentName(this, NowPlayingService::class.java)
        try {
            m.addOnActiveSessionsChangedListener(sessionsListener, cn, main)
            rebind(m.getActiveSessions(cn))
        } catch (e: SecurityException) {
            Log.w(TAG, "media sessions not accessible", e)
        }
    }

    override fun onListenerDisconnected() {
        NowPlayingRepo.setListenerConnected(false)
        msm?.removeOnActiveSessionsChangedListener(sessionsListener)
        controllers.values.forEach { it.unregisterCallback(callback) }
        controllers.clear()
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        onListenerDisconnected()
        super.onDestroy()
    }

    private fun rebind(list: List<MediaController>) {
        val tokens = list.map { it.sessionToken }.toSet()
        controllers.keys.filter { it !in tokens }.forEach { controllers.remove(it)?.unregisterCallback(callback) }
        for (c in list) {
            if (c.sessionToken !in controllers) {
                c.registerCallback(callback, main)
                controllers[c.sessionToken] = c
            }
        }
        schedule()
    }

    /** Players send metadata in bursts; publish once they settle. */
    private fun schedule() {
        main.removeCallbacks(publishRunnable)
        main.postDelayed(publishRunnable, 250)
    }

    private fun publish() {
        val c = pickController()
        if (c == null) {
            NowPlayingRepo.publish(null)
            return
        }
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        if (title.isEmpty()) return
        val artist = (md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))?.trim().orEmpty()
        val album = md?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim()
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        NowPlayingRepo.publish(Track(title, artist, album, c.packageName, art(md), playing))
    }

    /** Prefers a session that is playing; otherwise the most recently active one. */
    private fun pickController(): MediaController? {
        val all = controllers.values.toList()
        return all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: all.maxByOrNull { it.playbackState?.lastPositionUpdateTime ?: 0L }
    }

    private fun art(md: MediaMetadata?): Bitmap? {
        if (md == null) return null
        val bmp = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val uri = md.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: md.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        val source: Any? = bmp ?: uri
        if (source != null && source == lastArtSource) return lastArt
        val loaded = bmp ?: uri?.let { loadUri(this, it) }
        val small = loaded?.let { shrink(it) }
        lastArtSource = source
        lastArt = small
        return small
    }

    private fun loadUri(context: Context, uri: String): Bitmap? = runCatching {
        val u = Uri.parse(uri)
        if (u.scheme != "content" && u.scheme != "android.resource" && u.scheme != "file") return null
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, u)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            d.setTargetSampleSize((minOf(info.size.width, info.size.height) / ART_MAX).coerceAtLeast(1))
        }
    }.getOrNull()

    private fun shrink(src: Bitmap): Bitmap {
        val max = ART_MAX
        val soft = if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src
        if (soft.width <= max && soft.height <= max) return soft
        val scale = max.toFloat() / maxOf(soft.width, soft.height)
        return soft.scale((soft.width * scale).toInt().coerceAtLeast(1), (soft.height * scale).toInt().coerceAtLeast(1))
    }

    companion object {
        private const val TAG = "Lumen"
        /** Big enough for the Poster cover at full width, small enough to stay ~2 MB. */
        private const val ART_MAX = 720
    }
}
