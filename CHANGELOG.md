# LiveStats Changelog

Live stats Android widget by thao: CPU temp, battery temp, download/upload speed, ping — live every second, transparent background.

Download: https://github.com/kyusaier-source/AndroidLiveStats/releases/latest
(repo being renamed to AndroidLiveStats; old links redirect)

## v2.2.0 — 2026-12-25
- **Ping stat added** (thao's option B): every design keeps its layout in the top area, ping gets its own strip row at the bottom — divider, "PING" label, big value.
- Real ping via TCP connect timing to 8.8.8.8:53 (fallback 1.1.1.1:53), refreshed ~every 2s on a background thread; `-- ms` before first result / when unreachable.
- Ping color: green <50 ms, yellow 50–120 ms, red >120 ms. Divider segment shows quality (fuller = lower ping).
- New INTERNET permission (normal/auto-granted) — only for the ping connection; no data collected or sent anywhere else.

## v2.1.1 — 2026-12-25
- Fixed widget stretching: designs now scale uniformly to your widget size with transparent padding, never pulled sideways. Resize re-renders instantly.

## v2.1 — 2026-12-25
- Renamed Poco Widget → **LiveStats**, for Android in general (not just Poco).
- Locked app icon: thin white "57.1" on indigo-violet gradient, mint underline.
- Locked app UI: white, light title, big rounded gradient preview card, swipe left/right to change design, dot indicator, no arrows/buttons.
- README download button added for easy APK download from Releases.

## v2.0 — 2026-12-25
- Stats-only rebuild: game icon/FPS features removed at thao's request.
- **23 switchable designs**, all transparent, picked/locked by thao one by one:
  Minimal Text, Stacked List, Terminal, Hero CPU, Potion Bottles, VHS Overlay,
  Weather Forecast, Pixel Hearts, Corner Anchored, Split Hero, Brackets,
  Slash Inline, Tick Ruler, Staggered Sizes, Dot Grid, Split Line,
  Lowercase Casual, Timeline, Big Units, Wave Underline, Diamond List,
  Cross Grid, Thin List.
- No special permissions.

## v1.1 — 2026-12-25
- Transparent background, 3D game bubble, slide up/down game list, smaller plain FPS.
- thao verdict: still looked bad → game design removed in v2.0.

## v1.0 — 2026-12-25
- First APK: compact widget, CPU/battery temp + upload/download live,
  scrollable installed-game bubbles with FPS predictions, 5 switchable themes
  (Default, Liquid Glass, Retro Arcade, Fantasy RPG, Cyberpunk HUD).
- CPU temp from thermal zones, `~` estimate fallback when HyperOS blocks sensors.
- Built via GitHub Actions (preinstalled SDK; android-actions/setup-android removed after it broke).
