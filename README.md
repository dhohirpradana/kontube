<div align="center">

# KonTube

<img src="docs/icon.png" width="200" alt="KonTube Icon" />

<br/>

**A lightweight YouTube and YouTube Music client with a modern Liquid Glass UI, ad-free playback, synced lyrics, and high-quality downloads for Android phones, tablets, and TV.**

[![Version](https://img.shields.io/github/v/release/dhohirpradana/kontube?style=flat-square&logo=android&logoColor=white&label=Version&color=E50914)](https://github.com/dhohirpradana/kontube/releases/latest)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/dhohirpradana/kontube/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPLv3-blue.svg?style=flat-square)](LICENSE)

<br/>

[**Download Latest APK**](https://github.com/dhohirpradana/kontube/releases/latest)

</div>

---

> **KonTube is a modified version of [LePlay](https://github.com/cnyel9/leplay) by Levi Setiadi ([@cnyel9](https://github.com/cnyel9)).**
> Modified by [@dhohirpradana](https://github.com/dhohirpradana) since 28 December 2026, starting from LePlay 0.1.8-test8. KonTube is not affiliated with or endorsed by the LePlay author.

## What's different from LePlay

- Join a channel's membership from its page or a video, with a tab for members-only videos
- Members-only videos play with your own signed-in membership
- Correct subscriber counts in English
- New name, logo, application id and signing key; donation pages removed

---

## Features

- **Liquid Glass UI** - Frosted glass aesthetic across the player, Shorts, fullscreen controls, settings, and music mini player
- **Multilingual Support** - Multiple languages support across the entire app
- **2 Mini Player Styles** - Modern YouTube-style floating draggable miniplayer and classic Liquid Glass dock
- **Ad-Free Playback** - Ad-free YouTube and YouTube Music playback
- **Personalised Shorts** - Endless Shorts feed with a one-tap fresh batch and loading animation
- **Synced Lyrics** - Synced lyrics with an Apple Music-style animated lyric view
- **High-Quality Downloads** - High-speed video and audio downloads up to 4K / HDR
- **4K HDR Playback** - 4K HDR playback and customizable fixed resolution quality lock
- **Search & Explore** - Search, channels, playlists, and community posts
- **Channel Memberships** - Join a channel from its page or a video, with checkout on YouTube's own page, and a tab for its members-only videos
- **Background & PiP** - Background playback and Picture-in-Picture
- **Android TV Support** - Dedicated TV mode with full D-pad remote navigation

---

## Download

[**Download Latest APK**](https://github.com/dhohirpradana/kontube/releases/latest)

> Android 7.0+ · 64-bit ARM (arm64-v8a) phones, tablets, and Android TV.

---

## Disclaimer

KonTube is an independent, open-source project and is **not affiliated with or endorsed by Google LLC or YouTube**. All content is streamed directly from YouTube's servers for personal, educational use. Provided "as is" under the GPL-3.0 license without warranty; users are responsible for complying with YouTube's Terms of Service and applicable copyright laws.

---

## Build

```bash
./gradlew :app:assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

---

To sign with your own key, create `keystore.properties` in the project root (it is git-ignored) with `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. Without it the APK is signed with the debug key. JDK 21 is required.

---

## Credits

- [LePlay](https://github.com/cnyel9/leplay) by Levi Setiadi, the app KonTube is based on
- [OpenTune](https://github.com/justshivv/Opentune), the base of the music section
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor), [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass), [SponsorBlock](https://sponsor.ajay.app) and the projects in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)

---

## License

Copyright (C) 2026 Levi Setiadi ([@cnyel9](https://github.com/cnyel9)), original LePlay code.
Copyright (C) 2026 [@dhohirpradana](https://github.com/dhohirpradana), KonTube modifications.

Licensed under GPLv3. See [LICENSE](LICENSE) and [COPYRIGHT](COPYRIGHT).
