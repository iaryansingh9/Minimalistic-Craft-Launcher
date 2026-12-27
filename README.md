# Minimalistic Craft Launcher — Free Minimalist Android Launcher (100% Offline)

<p align="center">
  <strong>A free, open-source Minimalist Android Launcher &amp; Digital Wellbeing home screen built with Kotlin, Jetpack Compose, and Material 3 — 100% offline with zero internet permissions, zero ads, and zero tracking.</strong>
</p>

<p align="center">
  <a href="https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/latest">
    <img alt="Latest Release v2.4.0" src="https://img.shields.io/badge/Release-v2.4.0-000000?style=flat-square&logo=github" />
  </a>
  <img alt="Free & Open Source" src="https://img.shields.io/badge/License-MIT%20Free%20Open%20Source-1C1C1C?style=flat-square" />
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1C1C1C?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-1C1C1C?style=flat-square" />
  <img alt="100% Offline" src="https://img.shields.io/badge/Network-0%25%20Internet%20Permission-059669?style=flat-square" />
</p>

---

## About the App

Looking for a lightweight, **free Android launcher**, **minimalist phone launcher**, or **distraction-free home screen** without subscriptions, accounts, telemetry, or battery drain?

**Minimalistic Craft Launcher** combines the clean calm of a **Minimalist Phone launcher** with the power-user polish of **OpenLauncher**, **Nothing-style dot-matrix typography (`NothingDot`)**, an interactive **Punch-Hole Mini-Popup Hub** (Music, Timer, Next Alarm & Stopwatch), an **Open A–Z Directory Drawer**, **Force Outline monochrome icons**, **Clean Empty Home Canvas** mode, **Mindful Launch Delay**, and **YouTube Shorts / Instagram Reels blocking** — all strictly on your device with **zero `INTERNET` permissions**.

### Who Is It For?
- **Minimalists & Focus Seekers**: Eliminate clutter with **Clean Empty Home Canvas** mode, text-first or Forced Outline icons, movable clock styles, invisible circular corner triggers, and Swipe-Up Widgets Drawer.
- **Privacy-First Android Users**: 100% offline free Android launcher with zero Firebase, zero ads, zero telemetry, and zero network access (`aapt2` verified).
- **Digital Wellbeing Builders**: Built-in **7-second Mindful Launch Delay**, persistent anti-cheat floating session bars, **1h–30d App Blocking**, **Shorts & Reels blocker**, local screen-time trends, and PIN/Biometric **App Lock**.

---

## What's New & Key Features (`v2.4.0`)

### 1. Clean Empty Home Canvas & Punch-Hole Auto-Hide Mini-Popup Box
- **Blank Empty Home Mode**: One-tap **Clean Empty Home Canvas** toggle in Settings hides Search Bar, Fixed Music Card, Notification Banner, Clock, Quick Chips, Favorites, and Corner Icons cleanly so you keep a 100% distraction-free Home screen (and position only the items you want freely via **Clock X/Y**, **Favorites X/Y**, and **Corner-Drag Widget Resizing**).
- **Auto-Hiding Punch-Hole Hub (Music · Timer · Alarm · Stopwatch)**: Fixed music clutter stays off Home by default. Tap the calibrated camera punch-hole circle (aligned with **X / Y / Size** sliders) to pop open a compact box right beneath the punch-hole showing:
  - **Music** track details + `⏮ / ▶❚❚ / ⏭` playback controls
  - **Countdown Timer** (`+5m`, Play/Pause, Reset + active app limit countdown)
  - **Next Alarm** (reads Android `AlarmManager.nextAlarmClock` locally)
  - **Stopwatch** (`Start / Stop / Reset`)
  - Automatically collapses back into the punch-hole circle after **~5 seconds** (or immediately on re-tap).
- **Invisible Circular Corner Triggers**: Swipe past the invisible circular trigger radius around bottom-left **Phone** and bottom-right **Camera** icons in any direction for deliberate zero-accidental launches.

### 2. Unified Local Search Bar, Voice Search & Ask Gemini
- **All-in-One Search Bar**: Search **installed apps**, **app shortcuts**, **device contacts**, **local device files**, and **web engines** (**DuckDuckGo**, **Google**, **Startpage**, **Brave Search**, **Kagi**) from one bar — plus **`RECORD_AUDIO` Voice Search** mic button.
- **Search Modes & Dynamic Placement**: Choose **Off**, **Unified Search**, or **Ask Gemini**; place the bar **Below Clock** or at **Home Bottom** (and **Top** or **Bottom** in the App Drawer) with the **Settings gear icon** dynamically moving alongside it.

### 3. Built-in Outline Icon Pack (`Force Outline`) & App Options Menu
- **Force Outline Icon Processor**: Included white monochrome **Outline Icon Pack** plus an algorithmic **Force Outline** mode that automatically converts 1st-party and 3rd-party icons into matching white line-art icons.
- **Long-Press / Context Bottom Sheet & App Lock**: Pin/Unpin favorites, launch **App Shortcuts**, organize into **Folders** (*Sorted with apps* or *Own section*; *Bottom Sheet* or *Expanded Inline*), **Rename** apps locally, pick per-app **Icon Overrides**, **Hide from Drawer**, protect sensitive apps with **App Lock (PIN + Biometric)**, or view App Info / Uninstall.

### 4. Dual App Drawer (`Open A–Z Directory` + Classic / Grid) & Alphabet Rail
- **Two Complete Drawer Experiences**: Switch between **Classic Text List** / **List + Icons** / **3–5 Grid Columns** and the **OpenLauncher-style A–Z App Directory** with a smooth floating **circular letter bubble** when scrubbing.
- **Alphabet Rail Controls**: Enable **Alphabet Rail on Home**, enable **Both Sides**, and adjust vertical **Alphabet Position** (`0%–100%`). *(Clean build — zero left-hand mode, zero backup/export bloat.)*

### 5. Clock Designs, Real-Time Settings Live Preview & Universal Charging
- **Outline Bold + Modern Clocks**: Preserves **Outline Bold** clock (date + battery %) alongside **Minimal Ring**, **Orbital Chrono**, **Dual Split**, **Capsule**, and **Stacked Bold**, with **Font Weight**, **Custom Font**, **Hide Clock**, and **X/Y Position** controls.
- **Universal Charging Indicators**: Works seamlessly on every clock style — ring styles animate on the perimeter (**Breathing Glow**, **Clean Orbit**, **Aurora Wave**, **Kinetic Ribbon**, **Static**), while non-ring clocks show an integrated minimal charging bar underneath.
- **Real-Time A-to-Z Settings Live Preview**: Preview every Home and Drawer change (clock, fonts, separate Home/Drawer text sizes, Forced Outline icons, Liquid Glass blur, wallpaper dim, punch-hole alignment, and Empty Home state) live inside Settings before leaving.

### 6. Fixed Mindful Delay Timer (`7s -> 0s`), Anti-Cheat Bars & Shorts Blocker
- **Reliable `CountDownTimer` & Zero-Flicker Grace Period**: Mindful Launch Delay ticks `7s -> 6s -> ... -> 0s` on Android's Main thread, ignores repeated Accessibility window/content events while visible or within a 3-minute session grace period, and resets cleanly only when returning to Home (or tapping `CLOSE`).
- **4 Scoped Floating Progress Bar Styles**: **Slim Edge Line**, **Corner Pill**, **Segmented Blocks**, and **Minimal Horizon Fade** strictly inside monitored apps, plus unified bar-off punch-hole routing.
- **Precision Short Videos / Reels Blocker (`ShortVideoDetector`)**: Blocks **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight** while letting normal long YouTube videos play uninterrupted.
- **1h–30d Block Now, Blocking Schedules, Notification Filter & Goal Dot Matrix**: Full-screen `"Ouch!"` detox intercept, recurring `M–S` blocking schedules, local SQLite notification filter inbox, and 7-day Screen Time analytics.

---

## Screenshots / Preview

| Minimalist Home & Punch-Hole Popup | Open A–Z Drawer & Outline Icons | Unified Local Search & Widgets |
| :---: | :---: | :---: |
| ![Home Screen](assets/screenshots/home_screen.png) | ![App Drawer](assets/screenshots/app_drawer.png) | ![Unified Search & Widgets](assets/screenshots/search.png) |

| Mindful Delay (`7s->0s`), Block & Trends | Real-Time Settings Live Preview |
| :---: | :---: |
| ![Wellbeing & Analytics](assets/screenshots/wellbeing_analytics.png) | ![Settings & Customization](assets/screenshots/settings.png) |

---

## Local Permissions Overview (100% On-Device)

Every advanced permission is optional and processed **100% locally**. Zero `INTERNET` or `ACCESS_NETWORK_STATE` permissions are declared anywhere in the app.

| Permission / Service | Purpose (Strictly On-Device) | Data Storage |
| :--- | :--- | :--- |
| **`PACKAGE_USAGE_STATS`** | Powers local **Screen Time Trends** & **Screen Usage Today** widget. | On-device `UsageStatsManager` queries |
| **`SYSTEM_ALERT_WINDOW`** | Displays **Mindful Delay** modal, **Punch-Hole Hub**, **Floating Progress Bar**, and `"Ouch!"` block screens. | Local `WindowManager` overlay |
| **`BIND_ACCESSIBILITY_SERVICE`** | Monitors selected-app limits across Recents, blocks Shorts/Reels views, and supports Double-Tap Lock. | In-memory + local `SharedPreferences` |
| **`BIND_NOTIFICATION_LISTENER_SERVICE`** | Holds noisy alerts in **Notification Filter** and powers active media controls in Punch-Hole Hub. | Local SQLite DB (`craft_filtered_notifications.db`) |
| **`READ_CONTACTS` / `READ_MEDIA_*` / `RECORD_AUDIO`** | Optional local Search Bar lookups (contacts, local files) and offline voice search intent. | Local queries only |
| **`USE_BIOMETRIC` / `READ_CALENDAR` / `SET_WALLPAPER`** | Biometric **App Lock**, optional Home **NOW Calendar** agenda strip, and Lock Screen wallpaper sync. | Android System APIs |
| **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** | Keeps blocking schedules and session timers active without background kills. | Android Power Manager |

---

## Download & Installation Guide (Free APK)

Works on any **Android 8.0 (Oreo / API 26)** or newer phone or tablet:

1. **Download the APK**: Visit **[Latest Release (v2.4.0)](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/latest)** (or **[v2.4.0 Tag](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/tag/v2.4.0)**) and download **`Minimalistic-Craft-Launcher-v2.4.0-debug.apk`**.
2. **Allow Unknown Apps**: Open the downloaded `.apk` from your browser or **Files** app → tap **Settings** → enable **Allow from this source**.
3. **Install & Set Default Launcher**: Tap **Install**, launch **Minimalistic Craft Launcher**, complete any optional permissions you want enabled, then set **Settings → Apps → Default apps → Home app → Minimalistic Craft Launcher**.

---

## Build from Source

### Prerequisites
- **JDK 17** (`temurin` / OpenJDK 17)
- **Android SDK** Platform **API 36** & Build-Tools **36.0.0**
- **Android Studio** (Meerkat / Narwhal or newer) or `./gradlew`

### Commands
```bash
git clone https://github.com/iaryansingh9/Minimalistic-Craft-Launcher.git
cd Minimalistic-Craft-Launcher

# Run all 34 unit tests & Android Lint checks
./gradlew testDebugUnitTest lintDebug

# Compile Debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# Verify zero INTERNET permission inside the compiled APK
aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
```

*Optional ADB grant for system-wide Monochrome Grayscale mode:*
```bash
adb shell pm grant com.minimalistic.craftlauncher android.permission.WRITE_SECURE_SETTINGS
```

---

## Project Architecture (Kotlin + Jetpack Compose MVVM)

```text
app/src/main/kotlin/com/minimalistic/craftlauncher/
├── MainActivity.kt                               # Edge-to-edge host Activity, Home intents & permission launchers
├── data/
│   ├── local/NotificationDbHelper.kt             # Local SQLite database for Notification Filter inbox
│   ├── model/                                    # AppInfo, LauncherPreferences & WellbeingModels (enums/config)
│   └── repository/                               # AppsRepository, DataStorePreferencesRepository & UsageStatsRepository
├── service/
│   ├── CraftAccessibilityService.kt              # Precision Mode, Mindful Delay grace guard & Shorts blocker
│   ├── CraftNotificationListenerService.kt       # Notification Filter & active MediaSession listener
│   ├── MindfulOverlayManager.kt                  # CountDownTimer Mindful Delay, 4 Floating Bars & Punch-Hole Hub
│   ├── ShortVideoDetector.kt                     # Precision Shorts/Reels vs long YouTube node detector
│   └── WellbeingRuntimeState.kt                  # Timer, Stopwatch, Next Alarm helper & MindfulDelayCooldownTracker
├── ui/
│   ├── LauncherApp.kt                            # Directional drawer gestures, Search, App Lock & navigation
│   ├── blocking/                                 # BlockNowScreen, BlockedInterceptScreen ("Ouch!"), BlockingSchedulesScreen
│   ├── components/                               # AppLockDialog, AppOptionsBottomSheet, UnifiedSearchComponents
│   ├── drawer/AppDrawerSheet.kt                  # Classic & Open A-Z Directory drawers + Folder support + A-Z rail
│   ├── habits/HabitTrackerScreen.kt              # Goal Tracker dot matrix, Year countdown & streaks
│   ├── home/HomeScreen.kt                        # Clean Empty Canvas, clocks, Punch-Hole auto-hide popup & corner triggers
│   ├── launcher/                                 # LauncherUiState & LauncherViewModel
│   ├── mindful/                                  # MindfulDelayScreen & Compose MindfulLaunchDelayOverlay
│   ├── notifications/NotificationFilterScreen.kt # Filtered notification inbox & per-app filter toggles
│   ├── onboarding/OnboardingScreen.kt            # 5-step permission setup flow
│   ├── reels/ShortVideosBlockerScreen.kt         # Master & YouTube/Instagram/Facebook/Snapchat toggles
│   ├── screentime/ScreenTimeScreen.kt            # Daily trends charts, usage breakdown & productivity gauge
│   ├── settings/                                 # SettingsScreen & real-time SettingsLivePreviewCard
│   ├── theme/                                    # AuroraWallpaper, Color, Theme (Liquid Glass) & NothingDot Type
│   └── widgets/                                  # HomeWidgetsScreen & Swipe-Up WidgetsBottomDrawerSheet
└── util/                                         # AppIconLoader (Force Outline), AppWidgetHostManager, LauncherUtils & LocalRecordsCodec
```

---

## Author, Topics & License

- **Developer**: **Aryan Singh** ([@iaryansingh9](https://github.com/iaryansingh9))
- **License**: 100% Free & Open Source under the [MIT License](LICENSE).
- **Keywords**: `minimalist-launcher` · `minimalistic-launcher` · `android-launcher` · `free-launcher` · `open-source-android-app` · `jetpack-compose` · `kotlin` · `digital-wellbeing` · `distraction-free` · `offline-app` · `shorts-blocker` · `focus-app`
