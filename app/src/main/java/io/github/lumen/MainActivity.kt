package io.github.lumen

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import io.github.lumen.data.LumenSettings
import io.github.lumen.data.NowPlayingRepo
import io.github.lumen.data.NowPlayingService
import io.github.lumen.render.LumenWallpaperService
import io.github.lumen.ui.LumenApp

class MainActivity : ComponentActivity() {

    private val hasAccess = mutableStateOf(false)
    private val wallpaperActive = mutableStateOf(false)
    private val pickerMissing = mutableStateOf(false)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        Updates.start(this, intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) Updates.start(this)
        LumenSettings.init(this)
        NowPlayingRepo.restore(this)
        setContent {
            LumenApp(
                hasAccess = hasAccess.value,
                wallpaperActive = wallpaperActive.value,
                pickerMissing = pickerMissing.value,
                onGrantAccess = ::openListenerSettings,
                onSetWallpaper = ::openWallpaperPicker,
                onDismissPicker = { pickerMissing.value = false },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        hasAccess.value = listenerEnabled()
        wallpaperActive.value = WallpaperManager.getInstance(this).wallpaperInfo?.packageName == packageName
        if (hasAccess.value && !NowPlayingRepo.listenerConnected.value) {
            NotificationListenerService.requestRebind(ComponentName(this, NowPlayingService::class.java))
        }
    }

    private fun listenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(this, NowPlayingService::class.java)
        return flat.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun openListenerSettings() {
        val me = ComponentName(this, NowPlayingService::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, me.flattenToString())
        runCatching { startActivity(detail) }
            .onFailure { runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }
    }

    /**
     * Apps cannot apply a live wallpaper themselves (SET_WALLPAPER_COMPONENT is a system-only
     * permission), so we hand off to the system picker. Some ROMs and debloat scripts remove it;
     * then we explain how to restore it instead of failing silently.
     */
    private fun openWallpaperPicker() {
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, LumenWallpaperService::class.java))
        val opened = runCatching { startActivity(direct) }.isSuccess ||
            runCatching { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }.isSuccess
        if (!opened) {
            Log.w("Lumen", "No live wallpaper picker on this device")
            pickerMissing.value = true
        }
    }
}
