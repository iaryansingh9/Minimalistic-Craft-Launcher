**Minimalistic Craft Launcher v2.4.0** delivers a free, 100% offline **Minimalist Android Launcher** upgrade combining an auto-hiding **Punch-Hole Mini-Popup Box** (Music controls, Countdown Timer, Next Alarm & Stopwatch), **Clean Empty Home Canvas** mode with free Clock & Favorites positioning, **Unified Local + Web + Voice + Ask Gemini Search**, built-in **Force Outline Monochrome Icons**, **Open A–Z Directory Drawer**, **App Lock (PIN & Biometric)**, real-time **Settings Live Preview**, **Auto-Hide Widget Borders**, and a rock-solid **Mindful Launch Delay** timer & grace period.

### What's Fixed & New in v2.4.0
- **Fixed Mindful Launch Delay Timer & Eliminated Flicker Loop**:
  - Replaced overlay tick handling with a Main-thread `CountDownTimer` (`7s -> 6s -> ... -> 0s`) canceled cleanly before every start and on `CLOSE`.
  - Fixed Accessibility self-focus resets and added active-overlay guards plus a 3-minute session grace period (`MindfulDelayCooldownTracker`) that ignores repeated `TYPE_WINDOW_STATE_CHANGED` / `TYPE_WINDOW_CONTENT_CHANGED` events until returning Home.
- **Auto-Hiding Punch-Hole Hub (Music · Timer · Alarm · Stopwatch)**:
  - Fixed the Punch-Hole popup staying pinned open—tapping the Punch-Hole camera circle pops up a compact hub with **Music playback (`⏮ / ▶❚❚ / ⏭`)**, **Timer (`+5m / ▶❚❚ / ↺`)**, **Next Alarm** (`AlarmManager`), and **Stopwatch (`Start / Stop / Reset`)**, auto-hiding back into the punch-hole after ~5 seconds.
- **Clean Empty Home Canvas & Free Element Positioning**:
  - Keep Home 100% empty with one-tap **Clean Empty Home Canvas** (or individual toggles for Clock, Search Bar, Fixed Music Card, Notification Banner, Favorites, Quick Chips, Bottom Pill, and Phone/Camera corners) plus X/Y sliders for Clock & Favorites placement.
- **Unified Search Bar (Local + Web + Voice + Ask Gemini)**:
  - Search installed apps, app shortcuts, device contacts, local files, and DuckDuckGo / Google / Startpage / Brave / Kagi from one place—plus Voice search (`RECORD_AUDIO`) and direct Ask Gemini mode with dynamic Settings gear alignment.
- **Force Outline Icons, Folders, App Lock & Open A–Z Drawer**:
  - Built-in white monochrome Outline Pack + algorithmic **Force Outline** transform across all 1st & 3rd-party icons; app long-press menu with Shortcuts, Favorites, Folders (*Sorted* / *Own section*, *Bottom Sheet* / *Inline*), Rename, Custom Icon override, Hide, and **PIN / Biometric App Lock**; Open A–Z Directory Drawer with animated circular letter bubble & dual-side Alphabet Rail controls.
- **Real-Time Settings Live Preview, Universal Charging & Invisible Corner Triggers**:
  - Live Home/Drawer preview right at the top of Settings, universal charging indicators across every clock style, Swipe-Up Widgets Drawer, auto-hiding widget resize borders, calibrated Punch-Hole **X / Y / Size** sliders, and invisible circular corner swipe zones for Phone & Camera.

### Install on Android (API 26+)
1. Download **`Minimalistic-Craft-Launcher-v2.4.0-debug.apk`** below.
2. Enable **Allow from this source** if prompted for APK installation.
3. Open **Minimalistic Craft Launcher**, set as default **Home app**, and verify zero network permissions anytime via `aapt2 dump permissions`.

**Developed by Aryan Singh ([@iaryansingh9](https://github.com/iaryansingh9))** · Free & Open Source (MIT License)
