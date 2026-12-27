package io.github.lumen.data

/** Display names of the players Lumen knows. Any other player still works, just without a name. */
object Players {
    private val KNOWN = mapOf(
        "com.spotify.music" to "Spotify",
        "com.aspiro.tidal" to "TIDAL",
        "com.apple.android.music" to "Apple Music",
        "com.google.android.apps.youtube.music" to "YouTube Music",
        "app.revanced.android.apps.youtube.music" to "YouTube Music",
        "app.morphe.android.apps.youtube.music" to "YouTube Music",
        "com.metrolist.music" to "Metrolist",
        "com.soundcloud.android" to "SoundCloud",
        "deezer.android.app" to "Deezer",
        "com.amazon.mp3" to "Amazon Music",
        "ru.yandex.music" to "Яндекс Музыка",
    )

    fun name(pkg: String): String = KNOWN[pkg] ?: ""
}
