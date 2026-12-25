# Poco Widget — Live Stats + Game FPS Bubbles

Compact home-screen widget for **Poco X7 Pro** (Dimensity 8400 Ultra),
designed from thao's sketch. **v1.1** per his approved preview:

- **Transparent background** — your wallpaper shows through; only faint
  glass cells, thin border and text float on top (all themes)
- **Left 2×2 grid:** CPU temp, upload speed, battery temp, download speed — live, 1s updates
- **Right:** scrollable list of installed games — **slide up/down** to
  browse (no arrows), neighbours peek while scrolling
- Each game: **3D glossy bubble** with the real app icon fitted whole
  inside (never stretched/cropped), name centered under it, small plain
  FPS text under the name (no badge box)
- **Only installed games** are shown, tap a bubble to launch it
- **5 switchable themes** (below), changeable anytime in the app

## Themes

Open the **Poco Widget** app → **Widget Theme** → pick one; the home-screen
widget changes instantly (live preview in the app too). Background stays
transparent in every theme — themes tint the glass, text and bubble:

- **Default — Navy Gold:** transparent glass, navy tint, gold border
- **A — Liquid Glass:** frosted translucent glass, white tint
- **B — Retro Arcade:** transparent purple glass, neon pink/cyan, square borders
- **C — Fantasy RPG:** transparent emerald glass, gold trim, serif, sparkles
- **D — Cyberpunk HUD:** transparent teal glass, cyan tech frame, cut corners

Your choice is saved on the phone and survives reboots/app updates.

## Install

1. Download `app-debug.apk` from **Releases** (or Actions → latest run → Artifacts).
2. Open it on the phone, allow "install unknown apps" if asked, install.
3. Long-press home screen → **Widgets** → **Poco Widget** → drag **Poco Live Stats** out.
4. Open the app once to see live stats + your installed-game FPS list.

Updating from v1.0: install the new APK over the old one; if the widget
looks stale, remove and re-add it once.

## Honest notes

- **Battery temperature** is a real sensor reading.
- **CPU temperature** reads thermal zones (cpu/cluster/soc/MediaTek
  sensors preferred, any sane zone accepted) when HyperOS allows it;
  if blocked, it shows an estimate from battery temperature, marked `~`.
- **Internet speed** is total device traffic (Wi-Fi + mobile) per second.
- **FPS numbers are predictions** for Poco X7 Pro at typical high settings,
  not measured live FPS.
- The game list scrolls like a normal list — it doesn't snap to center
  like a wheel (Android widgets can't do that), but row height is tuned
  so about one game fills the section with peeks top/bottom.
- The widget refreshes stats every second while it's on your home
  screen, which uses a small amount of battery. The 1s update does not
  reset your game-list scroll position. Remove the widget to stop it.
- `QUERY_ALL_PACKAGES` permission is used only to check which catalog games
  are installed. Nothing leaves the phone.

## Build

GitHub Actions builds the APK (JDK 17 + preinstalled Android SDK 34 +
Gradle 8.7, AGP 8.5.2, plain Java, no AndroidX). Manual workflow run
also publishes a Release with the APK attached.
