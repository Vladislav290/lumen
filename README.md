# Lumen

<p align="center">
<img src="docs/disco-2.png" width="31%" alt="">
<img src="docs/edit-1.png" width="31%" alt="">
<img src="docs/style-saturn.png" width="31%" alt="">
</p>

**Your music, on your wall.** Lumen is an Android live wallpaper that paints itself from the song you're playing.
It works with Spotify, TIDAL, Apple Music, YouTube Music, and any other player that publishes a media session.

> Status: early (v0.11). 58 styles.

## Styles

Every style is one AGSL shader: a single draw call per frame, painted in the colours of the current cover.

| Style | What it does |
|---|---|
| **Liquid** | Four soft colour fields from the cover drift and melt into each other. |
| **Aurora** | Northern-light curtains sway over a twinkling sky. |
| **Ribbons** | Folded 3D ribbons roll like fabric. |
| **Lava** | A lava lamp: blobs rise, merge and split. |
| **Halftone** | A dot-matrix vortex with rings rolling into a glowing core. |
| **Ripple** | The cover under water. Rings spread on their own and wherever you tap the home screen. |

The gallery has many more: light on black, visualizers, minimal and ASCII styles. **ASCII Edit** cuts six scenes to the song: beats turn the movement around, change the colours and bring in the next scene. **Disco** is rainbow neon folded in mirrors.

Every style follows the same rules. It renders only while visible, sleeps on pause (optional), and glides between palettes when the song changes.

**Material You from the song (optional).** Lumen reports the song's colours to the system (`WallpaperColors`), so the keyboard and other dynamic-colour apps follow the music. Android applies a live wallpaper's colour change the next time the screen turns off, so nothing flickers mid-use.

## Highlights

- **Reacts to music (optional).** Beats, bass and the spectrum move every style, with a strength slider.
- **Reacts to the phone (optional).** The picture leans with the phone, with a sensitivity slider. The sensor is on only while the wallpaper is visible.
- **Disco mode (optional).** Running rainbow colours in any style.
- **GPU-only rendering.** Each style is a single AGSL `RuntimeShader`, one draw call per frame.
- **30, 60 or 120 fps.** The wallpaper asks the display for the chosen rate while it animates (`Surface.setFrameRate`) and lets it drop when idle. The system refresh-rate setting is still the ceiling.
- **AMOLED black.** Dark areas become true #000000, so those pixels switch off.
- **Battery-aware.** It renders only while visible, sleeps completely when music is paused (optional), and does no work with the screen off.
- **The UI follows the song.** Material 3 colours come from the cover and glide between tracks.
- **Light liquid glass, or the classic flat look.** Switch it in About. Glass panes float on the live wallpaper with a specular rim, and there is no extra blur pass, so the glass costs almost nothing.
- **Expressive motion.** Shared-element transition from the gallery to the full-screen editor, spring press feedback.
- **Private by design.** The internet is used only to ask GitHub about new versions. No analytics. Lumen reads only the active media session (title, artist, cover).
- **Tiny and universal.** One APK under 2 MB with no native code, so it runs on arm64-v8a, armeabi-v7a, x86_64 and riscv64 alike.

## Requirements

- Android 13+ (AGSL).
- Notification access, which is the only way Android lets an app see which song is playing. On Android 13+, a sideloaded app may first need *App info → ⋮ → Allow restricted settings*.
- The system live wallpaper picker. Apps can't apply a live wallpaper by themselves.

## Troubleshooting

**"Set wallpaper" does nothing / "No live wallpaper picker".** Your ROM or a debloat tool removed `com.android.wallpaper.livepicker`. It is still on the system partition, so you can bring it back without root:

```powershell
adb shell pm install-existing com.android.wallpaper.livepicker
```

Seen on debloated Xiaomi HyperOS builds.

## Build

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
```

Toolchain: JDK 21, Android SDK platform 37.2, AGP 9.4, Kotlin 2.4.21, Compose BOM 2026.12.00, Material 3 1.5.0.
The project opens as-is in Android Studio.
The release build is signed with the local debug key for sideloading. Configure a real signing key before publishing.

## Architecture

```
data/   NowPlayingService (MediaSession listener) → NowPlayingRepo (StateFlow: track + palette)
        TrackPalette (cover → 4 blob colours, background, accent) · ColorMath (pure, unit-tested)
render/ StyleRenderer + Frame (one interface for every style)
        LiquidRenderer (AGSL) · TypeRenderer · PosterRenderer · OrbitRenderer · ColorTransition
        LumenWallpaperService (Choreographer loop, WallpaperColors)
ui/     Compose: Onboarding · Gallery · Editor · About, StyleCanvas (the same renderers as live previews),
        Glass, LumenTheme (dynamic colours from the song)
Team.kt the people behind Lumen (shown in the app)
```

The wallpaper and the app share one process, so the wallpaper reacts to track changes immediately.
The last palette is saved, so after a reboot the wallpaper keeps the colours of the last song.

## Contributing

Pull requests are welcome. Add yourself to `Team.kt` in your first one, and you'll show up on the About screen.

## Install and update

Get the APK from [Releases](https://github.com/Vladislav290/lumen/releases/latest). The app finds new versions by itself and offers to update. To check by hand, long-press the icon and pick Updates. The hash and the signature of the file are checked before it is installed.

## Who made it

[Vladislav](https://github.com/Vladislav290): idea, design decisions, testing. The code and the texts were written together with Claude.

## License

Apache-2.0
