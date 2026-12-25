# LiveStats

## ⬇️ [Download LiveStats APK](https://github.com/kyusaier-source/AndroidLiveStats/releases/latest)

Tap **Download** above → on the release page tap **`app-debug.apk`** → install. Done.

---
Live stats home-screen widget for Android in general — any phone, not
just one model. Stats only. Transparent background in every design,
so your wallpaper shows through. Designs scale evenly to your
widget size and never stretch — resize freely, extra space stays
transparent (v2.1.1).

**Live, updating every 1 second:**
- CPU temperature (thermal zones; `~` estimate if your phone blocks them)
- Battery temperature (real sensor)
- Download speed
- Upload speed
- Ping (bottom strip on every design; green <50 ms, yellow 50–120 ms,
  red >120 ms)

## 23 switchable designs

Open the app and swipe left/right — the widget changes instantly,
with a live preview on a gradient card.

1. Minimal Text
2. Stacked List
3. Terminal
4. Hero CPU
5. Potion Bottles (liquid level = value)
6. VHS Overlay (PLAY + clock + scanlines)
7. Weather Forecast
8. Pixel Hearts (hearts fill by value)
9. Corner Anchored
10. Split Hero
11. Brackets
12. Slash Inline
13. Tick Ruler
14. Staggered Sizes
15. Dot Grid
16. Split Line
17. Lowercase Casual
18. Timeline
19. Big Units
20. Wave Underline
21. Diamond List
22. Cross Grid
23. Thin List

## Install

1. Download `app-debug.apk` from the latest Release (or the
   `LiveStats_APK` artifact from Actions).
2. Install it (allow "install from browser" if asked). It installs
   over the old Poco Widget builds — the package id
   (`com.thao.pocowidget`) is kept on purpose so your widget and
   chosen design carry over; only the name/icon changed. Remove and
   re-add the widget once if it looks stale.
3. Long-press home screen → Widgets → **LiveStats**. Resize to taste
   (designed around 4×3).
4. Open the app, swipe to a design. Tap the widget anytime to reopen
   the picker.

## Honest notes

- **CPU temp:** reads `/sys/class/thermal` (cpu/soc zones first) and
  hwmon as a fallback. Some phones (SELinux/OEM restrictions) block
  both; then it estimates from battery temp and marks the value `~`.
  Battery temp and speeds work on every Android phone.
- **Speeds** are device-wide TrafficStats deltas, updated each second.
- **Ping** times a TCP connection to 8.8.8.8:53 (fallback 1.1.1.1:53)
  about every 2 seconds on a background thread — close to real ICMP
  ping, no root needed. Shows `-- ms` until the first result or if the
  network is unreachable. This is why the app declares the **INTERNET**
  permission (a normal, auto-granted permission): that connection is
  the only network traffic the app makes. Nothing is collected, stored
  or sent anywhere — Play data safety: collects no data.
- **Battery:** the 1-second refresh uses an alarm while the widget is
  placed; small cost, cancelled when the widget is removed.
- Bars/levels: temps scale to 80°C, speeds log-scale to 50 Mbps.
- Debug APK, sideload only (not Play Store). Only permission: INTERNET
  (for ping, see above).
- Launcher icons live in the repo as `icons/*.png.b64` text files
  (the push tool is text-only); the build workflow decodes them into
  `res/mipmap-*/` before compiling.
