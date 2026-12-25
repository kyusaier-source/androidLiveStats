# Poco Widget — Live Stats + Game FPS Bubbles

Compact home-screen widget for **Poco X7 Pro** (Dimensity 8400 Ultra),
designed from thao's sketch:

- **Left 2×2 grid:** CPU temp, upload speed, battery temp, download speed — live, 1s updates
- **Right:** big circular game icon bubble, **FPS badge** bottom-left
- Slide games **up/down** with ▲ ▼, dots show position
- **Only installed games** are shown (real app icons), tap bubble to launch
- **5 switchable themes** (below), changeable anytime in the app

## Themes

Open the **Poco Widget** app → **Widget Theme** → pick one; the home-screen
widget changes instantly (live preview in the app too):

- **Default — Navy Gold:** original dark navy card, gold border
- **A — Liquid Glass:** frosted translucent glass, soft blue/pink gradient
- **B — Retro Arcade:** dark purple, neon pink/cyan grid, chunky square borders
- **C — Fantasy RPG:** deep emerald, gold trim, serif, sparkles
- **D — Cyberpunk HUD:** near-black teal, cyan tech frame, cut corners

Your choice is saved on the phone and survives reboots/app updates.

## Install

1. Download `app-debug.apk` from **Releases** (or Actions → latest run → Artifacts).
2. Open it on the phone, allow "install unknown apps" if asked, install.
3. Long-press home screen → **Widgets** → **Poco Widget** → drag **Poco Live Stats** out.
4. Open the app once to see live stats + your installed-game FPS list.

## Honest notes

- **Battery temperature** is a real sensor reading.
- **CPU temperature** reads thermal zones when HyperOS allows it; if blocked,
  it shows an estimate from battery temperature, marked with `~`.
- **Internet speed** is total device traffic (Wi-Fi + mobile) per second.
- **FPS numbers are predictions** for Poco X7 Pro at typical high settings,
  not measured live FPS.
- The widget refreshes every second while it's on your home screen, which
  uses a small amount of battery. Remove the widget to stop it completely.
- `QUERY_ALL_PACKAGES` permission is used only to check which catalog games
  are installed. Nothing leaves the phone.

## Build

GitHub Actions builds the APK (JDK 17 + Android SDK 34 + Gradle 8.7,
AGP 8.5.2, plain Java, no AndroidX). Manual workflow run also publishes
a Release with the APK attached.
