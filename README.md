<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" alt="Auvora app icon" width="160" height="160" />

# Auvora

### Musikmu, dengan kaca. — *Your music, in glass.*

**A YouTube Music client for Android, iOS and desktop, wrapped in Liquid Glass.**

[![Build Android](https://github.com/zeen112/Auvora/actions/workflows/build-android.yml/badge.svg)](https://github.com/zeen112/Auvora/actions/workflows/build-android.yml)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-9e8a5f?style=flat-square)](https://github.com/zeen112/Auvora/blob/main/LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-Multiplatform-7f52ff?style=flat-square)
![Compose](https://img.shields.io/badge/UI-Compose_Multiplatform-4285f4?style=flat-square)

*Listen free. No ads. Your library, your lyrics, your stories.*

</div>

---

## What is Auvora

Auvora is a free music player for YouTube Music. It plays your songs, shows
lyrics word by word, and turns your listening into stories worth sharing —
all dressed in a Liquid Glass interface with a warm cream accent, or in
Material You if you prefer the system look.

> [!WARNING]
> Using Auvora to access YouTube Music may violate YouTube's Terms of Service.
> You use it at your own risk. Auvora is not affiliated with YouTube or Google.
> YouTube Music is region-restricted; if it is unavailable in your region,
> you need a VPN or proxy in a supported region.

---

## Highlights

| | |
|---|---|
| **Liquid Glass design** | Frosted cards, a floating mini player and a glass bottom bar. Switch to Material You any time. |
| **Lyrics, word by word** | Synced lyrics with translation and romanization. Share your favourite lines as an image or a short video — in Fokus, Lirik or Kartu pemutar style, 1:1 to 9:16, on glass, blur or gradient backgrounds. |
| **Auvora Mix** | A fresh mix every day from your most-played songs of the last 30 days. |
| **Recap & streaks** | Your listening year in a 15-second story video, and a daily streak that keeps burning after 3 minutes of music a day. |
| **Auvora Mix & Automix** | The next song stays in the same genre as the one before it, with a crossfade between them and the next 10 songs already loaded. |
| **Recognise songs** | Hold the mic button and Auvora names the song playing around you. |
| **Song poster** | Up to 5 songs on floating glass cards over your photo, saved as an image. |
| **Jurnal Lagu** | Write a note on any song and revisit your timeline of memories. |
| **Time Capsule** | Lock songs away until a date you choose, and open them when the day comes. |
| **Mode Latihan Musisi** | Slow a song down to 0.5x without changing its pitch, loop any A–B section, practise with a metronome. |
| **Pomodoro Musik** | Focus sessions with music, quiet breaks, and your focus minutes counted separately. |
| **Easy equalizer** | Presets, or just slide Bass, Vokal and Treble. Per-frequency control is there when you want it. |
| **Listen Together** | Share a code or a link and listen in sync with friends. |
| **Discord Rich Presence** | What you play shows up on Discord in real time, like Spotify does. |
| **Spotify & playlists** | Sync with Spotify and copy playlists from YouTube Music or Spotify, matched song by song (up to 100 songs per copy). |
| **Backup & restore** | All settings, streaks, journals and capsules in one backup file. |
| **20 app icons** | Pick your favourite Auvora icon, straight from the main icon you know. |

Plus the essentials: playback with or without signing in, Android 7+, iOS 15+,
Windows 10+, macOS 15+ and Linux, no ads, music recognition, video playback,
content filters, casting, and playlist imports from 30+ clients and services.

---

## Get Auvora

There is no stable release yet — the app is under active development.

- **Try the latest debug build:** open
  [Actions → Build Android](https://github.com/zeen112/Auvora/actions/workflows/build-android.yml),
  run the workflow, and download the `android-build` artifact when it turns green.
- **Build it yourself:**

```sh
git clone https://github.com/zeen112/Auvora.git
cd Auvora
./gradlew :androidApp:assembleDebug
```

The APK lands in `androidApp/build/outputs/apk/debug/`. See
[docs/development.md](docs/development.md) for the full setup, including
desktop and iOS.

---

## Built on

Auvora stands on open work by others: the YouTube streaming engine
[InnerTubeX](https://github.com/MetrolistGroup/innertubex), music recognition
through the Shazam API ([MusicRecognizer](https://github.com/aleksey-saenko/MusicRecognizer)),
lyrics from Lyprio, and the Listen Together sync backend
[metroserver](https://github.com/MetrolistGroup/metroserver).

---

## Legal

This project is not affiliated with, funded, authorized or endorsed by
YouTube, Google LLC, or their affiliates and subsidiaries. All trademarks and
intellectual property referenced here belong to their respective owners.

Auvora is free software under the
[GNU General Public License v3.0](https://github.com/zeen112/Auvora/blob/main/LICENSE).

---

<div align="center">

**Developed by [zeen112](https://github.com/zeen112)**

**This project stands with Palestine 🇵🇸**

</div>
