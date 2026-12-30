# Minimalistic Craft Launcher — Free Minimalist Android Launcher (100% Offline)

<p align="center">
  <strong>A free, open-source Minimalist Android Launcher &amp; Digital Wellbeing home screen built with Kotlin, Jetpack Compose, and Material 3 by <a href="https://github.com/iaryansingh9">AryanCraft (@iaryansingh9)</a> — 100% offline with zero internet permissions, zero ads, and zero tracking.</strong>
</p>

<p align="center">
  <a href="https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/latest">
    <img alt="Latest Release v2.6.1" src="https://img.shields.io/badge/Release-v2.6.1-000000?style=flat-square&logo=github" />
  </a>
  <a href="https://iaryansingh9.github.io/Minimalistic-Craft-Launcher/">
    <img alt="Official Website" src="https://img.shields.io/badge/Website-iaryansingh9.github.io-059669?style=flat-square&logo=googlechrome" />
  </a>
  <img alt="Free & Open Source" src="https://img.shields.io/badge/License-MIT%20Free%20Open%20Source-1C1C1C?style=flat-square" />
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1C1C1C?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-1C1C1C?style=flat-square" />
  <img alt="100% Offline" src="https://img.shields.io/badge/Network-0%25%20Internet%20Permission-059669?style=flat-square" />
</p>

> [!IMPORTANT]
> ### Important Before Installing (Google Play Protect & Android 13+ Restricted Settings)
> **1. Google Play Protect Warning During APK Install:**  
> Because **Minimalistic Craft Launcher** is a **100% offline open-source GitHub release (not distributed on Google Play)** and requests **Usage Access / Accessibility ("Precision Mode")** locally with **0 `INTERNET` permissions**, Google Play Protect may warn *"Unsafe app blocked"* or block the APK until allowed.
> - **Option A (Quick):** On the Play Protect dialog, tap **More details → Install anyway**.
> - **Option B (If blocked without "Install anyway"):** Open **Google Play Store → Profile icon (top-right) → Play Protect → Settings ⚙️ → Turn OFF "Scan apps with Play Protect"** temporarily → Install the APK → You may turn Play Protect back ON afterward.
>
> **2. Android 13 / 14 / 15+ "Restricted Settings" (Usage Access & Precision Mode Greyed Out):**  
> After installing, Android locks Usage Access, Accessibility, and Notification Listener for sideloaded APKs until you unlock Restricted Settings once (our in-app **Onboarding** & **Settings → Restricted settings guide** also walk you through this with a 1-tap **Open App Info** button):
> 1. Tap **Grant Usage Access** once (or **Enable Precision Mode**) so Android registers the request.
> 2. Open **App Info** (via the **Open App Info** button inside our guide or long-press app icon → App info).
> 3. Tap **`⋮` (three dots in top-right)** → **Allow restricted settings** → verify PIN/Fingerprint.
> 4. Return to Usage Access / Accessibility and toggle it ON normally.

---

## About the App

Looking for a lightweight, **free Android launcher**, **minimalist phone launcher**, or **distraction-free home screen** without subscriptions, accounts, telemetry, or battery drain?

**Minimalistic Craft Launcher** combines the calm minimalism of a **Minimalist Phone launcher** with balanced **Medium Circle** & outline clocks (`Minimal Sans` typography), safe cutout-aware clock spacing with a **Clock vertical position** slider, an **Open A–Z Directory Drawer**, **Force Outline monochrome icons**, **Full File, Folder, PDF, Photo & Video Search**, **Mindful Launch Delay (`7s -> 0s`)**, and **YouTube Shorts / Instagram Reels blocking** — all strictly on your device with **zero `INTERNET` permissions**.

### Who Is It For?
- **Minimalists & Focus Seekers**: Ultra-clean Home screen with safe notch/status-bar clearance, medium-proportioned clock rings, customizable clock vertical positioning, text-first or Forced Outline icons, invisible circular corner triggers, and a Swipe-Up Widgets Drawer.
- **Privacy-First Android Users**: 100% offline free Android launcher with zero Firebase, zero ads, zero telemetry, and zero network access (`aapt2` verified).
- **Digital Wellbeing Builders**: Built-in **7-second Mindful Launch Delay**, persistent anti-cheat floating session bars, **1h–30d App Blocking**, **Shorts & Reels blocker**, local screen-time trends, and PIN/Biometric **App Lock**.

---

## What's New & Key Features (`v2.6.1`)

### 1. Instant Local File, Folder, PDF, Document, Photo & Video Search (`v2.6.1` Fix)
- **Complete File Manager Indexing**: Fixed Scoped Storage gaps where PDFs, documents, and File Manager folders did not appear on Android 11–16 — added **All Files Access (`MANAGE_EXTERNAL_STORAGE`)**, multi-collection `MediaStore` (`Files`, `Downloads`, `Images`, `Video`, `Audio`), and direct storage traversal (`Download`, `Documents`, `Pictures`, `DCIM`, `Movies`, `WhatsApp Documents/Media`).
- **Smart Fuzzy Ranking & Instant Open**: Handles multi-word queries (`"tax 2026"` matching `Tax_Return_2026.pdf`), ranks exact filenames and folders at the top, opens files via `FileProvider` `content://` URIs without crashes, and lets you tap any matched **Folder** to browse nested subfolders/PDFs in an in-app **Folder Explorer** (or open directly in your system **Files** app).

### 2. Balanced Medium Clock, Safe Top Spacing & Distraction-Free Home
- **No Top Frame Clipping + Clock Vertical Position**: Added `displayCutoutPadding()`, safe top clearance even when the status bar is hidden on Home, stroke padding on `Outline Bold`, and a **Clock vertical position** slider in **Settings → Appearance** so the clock never touches or clips past the top bezel.
- **Refined Medium Ring Radius**: Balanced **Medium Circle (`196dp`)** (`Smooth Oval`, `Slim Horizontal Capsule`, and `Wide Stadium`) with cleanly scaled inner typography.
- **Full-Screen Directional Gestures (`←`, `→`, `↑`, `↓`)**: Swipe anywhere across Home — including dead center over Clock, Favorites, or Widgets — with matching edge-matched slide transitions for both in-launcher drawers AND launched external apps, plus opposite-direction back-swipe closing and crisp **`Swipe from Right (←)`** / **`Swipe from Left (→)`** labels.
- **Invisible Circular Corner Triggers**: Swipe past the invisible circular trigger radius around bottom-left **Phone** and bottom-right **Camera** icons in any direction for deliberate zero-accidental launches.
- **Universal Charging Indicators**: Works seamlessly on every clock style — ring styles animate on the perimeter (**Breathing Glow**, **Clean Orbit**, **Aurora Wave**, **Kinetic Ribbon**, **Static**), while non-ring clocks show an integrated minimal charging line underneath.

### 3. In-App Restricted Settings Guide & Guided Setup
- **Onboarding & Settings Helper**: Built-in **Restricted Settings Guide (Android 13–15+)** inside **Onboarding** (Usage Access, Precision Mode Accessibility, Notification Filter) AND right inside **Settings** with a step-by-step example and one-tap **Open App Info (`⋮`)** launcher.

### 4. Unified Local Search Bar, Voice Search & Ask Gemini
- **All-in-One Search Bar**: Search **installed apps**, **app shortcuts**, **device contacts**, **files, PDFs, folders, photos, videos & audio**, and **web engines** (**DuckDuckGo**, **Google**, **Startpage**, **Brave Search**, **Kagi**) from one bar — plus **`RECORD_AUDIO` Voice Search** mic button.
- **Search Modes & Flexible Placement**: Choose **Off**, **Unified Search**, or **Ask Gemini**; place the bar **Below Clock** or at **Home Bottom** (and **Top** or **Bottom** in the App Drawer, where the Settings button sits cleanly beside Search).

### 5. Built-in Outline Icon Pack (`Force Outline`) & App Options Menu
- **Force Outline Icon Processor**: Included white monochrome **Outline Icon Pack** plus an algorithmic **Force Outline** mode that automatically converts 1st-party and 3rd-party icons into matching white line-art icons.
- **Long-Press / Context Bottom Sheet & App Lock**: Pin/Unpin favorites, launch **App Shortcuts**, **Rename** apps locally, pick per-app **Icon Overrides**, **Hide from Drawer**, protect sensitive apps with **App Lock (PIN + Biometric)**, or view App Info / Uninstall.

### 6. Dual App Drawer (`Open A–Z Directory` + Classic / Grid) & Swipe-Up Widgets Drawer
- **Two Complete Drawer Experiences**: Switch between **Classic Text List** / **List + Icons** / **3–5 Grid Columns** and the **OpenLauncher-style A–Z App Directory** with a smooth floating **circular letter bubble** and right-edge A–Z fast-scroll index rail.
- **Clean Header & Bottom Widgets Sheet**: Top header without `WIDGETS`/`HOME` clutter buttons; swipe up for your **Search & Custom Corner-Drag Widgets Drawer** (To-Do / Goal dot matrix, Battery ring, Screen Usage Today & Android AppWidgets).

### 7. Fixed Mindful Delay Timer (`7s -> 0s`), Anti-Cheat Bars & Shorts Blocker
- **Reliable `CountDownTimer` & Zero-Flicker Grace Period**: Mindful Launch Delay ticks `7s -> 6s -> ... -> 0s` on Android's Main thread, ignores repeated Accessibility window/content events while visible or within a 3-minute session grace period, and resets cleanly only when returning to Home (or tapping `CLOSE`).
- **4 Scoped Floating Progress Bar Styles**: **Slim Edge Line**, **Corner Pill**, **Segmented Blocks**, and **Minimal Horizon Fade** strictly inside monitored apps.
- **Precision Short Videos / Reels Blocker (`ShortVideoDetector`)**: Blocks **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight** while letting normal long YouTube videos play uninterrupted.
- **1h–30d Block Now, Blocking Schedules, Notification Filter & Goal Dot Matrix**: Full-screen `"Ouch!"` detox intercept, recurring `M–S` blocking schedules, local SQLite notification filter inbox, and 7-day Screen Time analytics.

### 8. Developer Credit & Official Website Links Inside "About"
- Open **Settings → System → About Minimalistic Craft** inside the app to view version details, offline privacy guarantees, and one-tap links to **AryanCraft (`@iaryansingh9`)**, the **GitHub Repository**, and the **Official Website**.

---

## Screenshots / Preview

| Clean Home & Medium Clock Ring | Clean A–Z Drawer & Outline Icons | Unified Local Search & Widgets |
| :---: | :---: | :---: |
| ![Home Screen](assets/screenshots/home_screen.png) | ![App Drawer](assets/screenshots/app_drawer.png) | ![Unified Search & Widgets](assets/screenshots/search.png) |

| Mindful Delay (`7s->0s`), Block & Trends | Streamlined Settings & About Attribution |
| :---: | :---: |
| ![Wellbeing & Analytics](assets/screenshots/wellbeing_analytics.png) | ![Settings & Customization](assets/screenshots/settings.png) |

---

## Local Permissions Overview (100% On-Device)

Every advanced permission is optional and processed **100% locally**. Zero `INTERNET` or `ACCESS_NETWORK_STATE` permissions are declared anywhere in the app.

| Permission / Service | Purpose (Strictly On-Device) | Data Storage |
| :--- | :--- | :--- |
| **`PACKAGE_USAGE_STATS`** | Powers local **Screen Time Trends** & **Screen Usage Today** widget. | On-device `UsageStatsManager` queries |
| **`SYSTEM_ALERT_WINDOW`** | Displays **Mindful Delay** modal, **Floating Progress Bar**, and `"Ouch!"` block screens. | Local `WindowManager` overlay |
| **`BIND_ACCESSIBILITY_SERVICE`** | Monitors selected-app limits across Recents, blocks Shorts/Reels views, and supports Double-Tap Lock. | In-memory + local `SharedPreferences` |
| **`BIND_NOTIFICATION_LISTENER_SERVICE`** | Holds noisy alerts in **Notification Filter** and Notification Badges. | Local SQLite DB (`craft_filtered_notifications.db`) |
| **`MANAGE_EXTERNAL_STORAGE` / `READ_MEDIA_*`** | Optional **All Files Access** so Unified Search finds **PDFs, documents, folders, photos, videos & audio** across File Manager & Downloads offline. | On-device storage + `MediaStore` |
| **`READ_CONTACTS` / `RECORD_AUDIO`** | Optional local Search Bar contact lookups and offline voice search intent. | Local queries only |
| **`USE_BIOMETRIC` / `SET_WALLPAPER`** | Biometric **App Lock** and optional Lock Screen wallpaper sync. | Android System APIs |
| **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** | Keeps blocking schedules and session timers active without background kills. | Android Power Manager |

---

## Download & Installation Guide (Free APK)

> [!WARNING]
> **Play Protect Notice:** Because this open-source APK is hosted on GitHub (not Play Store) and uses offline **Usage Access / Accessibility** features, **Google Play Protect** may prompt or block install unless you tap **More details → Install anyway**, or temporarily turn **OFF** *"Scan apps with Play Protect"* in **Play Store → Profile → Play Protect → Settings ⚙️** during installation.

Works on any **Android 8.0 (Oreo / API 26)** or newer phone or tablet:

1. **Download the APK**: Visit **[Latest Release (v2.6.1)](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/latest)** (or **[v2.6.1 Tag](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/tag/v2.6.1)**) and download **`Minimalistic-Craft-Launcher-v2.6.1-debug.apk`**.
2. **Allow Unknown Apps & Play Protect**: Open the downloaded `.apk` from your browser or **Files** app → enable **Allow from this source** → if Play Protect appears, tap **More details → Install anyway** (or pause Play Protect scanning temporarily in Play Store Settings while installing).
3. **Allow Restricted Permissions (Android 13+)**: During Setup (or **Settings → Restricted settings guide**), tap **Open App Info** → **`⋮`** (top-right) → **Allow restricted settings**, then switch on **Usage Access**, **Display Over Other Apps**, and **Precision Mode**.
4. **Enable All Files Search**: When searching or under **Settings → Navigation & Search → Search Files, Folders & Media**, allow **All files access** so PDFs, documents, folders, photos, and videos all appear instantly.
5. **Set Default Launcher**: Go to **Settings → Apps → Default apps → Home app → Minimalistic Craft Launcher**.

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

# Run all unit tests & Android Lint checks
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
│   ├── CraftNotificationListenerService.kt       # Notification Filter & notification badge listener
│   ├── MindfulOverlayManager.kt                  # CountDownTimer Mindful Delay & 4 Floating Bar overlays
│   ├── ShortVideoDetector.kt                     # Precision Shorts/Reels vs long YouTube node detector
│   └── WellbeingRuntimeState.kt                  # Local wellbeing timer & MindfulDelayCooldownTracker
├── ui/
│   ├── LauncherApp.kt                            # Directional drawer gestures, Search, App Lock & navigation
│   ├── blocking/                                 # BlockNowScreen, BlockedInterceptScreen ("Ouch!"), BlockingSchedulesScreen
│   ├── components/                               # AppLockDialog, AppOptionsBottomSheet, UnifiedSearchComponents
│   ├── drawer/AppDrawerSheet.kt                  # Classic & Open A-Z Directory drawers + A-Z fast-scroll rail
│   ├── habits/HabitTrackerScreen.kt              # Goal Tracker dot matrix, Year countdown & streaks
│   ├── home/HomeScreen.kt                        # Enlarged balanced clocks, Clean Empty Canvas & corner triggers
│   ├── launcher/                                 # LauncherUiState & LauncherViewModel
│   ├── mindful/                                  # MindfulDelayScreen & Compose MindfulLaunchDelayOverlay
│   ├── notifications/NotificationFilterScreen.kt # Filtered notification inbox & per-app filter toggles
│   ├── onboarding/OnboardingScreen.kt            # 5-step permission setup flow
│   ├── reels/ShortVideosBlockerScreen.kt         # Master & YouTube/Instagram/Facebook/Snapchat toggles
│   ├── screentime/ScreenTimeScreen.kt            # Daily trends charts, usage breakdown & productivity gauge
│   ├── settings/SettingsScreen.kt                # Clean expandable Settings & Developer Attribution About modal
│   ├── theme/                                    # AuroraWallpaper, Color, Theme (Liquid Glass) & Type
│   └── widgets/                                  # HomeWidgetsScreen & Swipe-Up WidgetsBottomDrawerSheet
└── util/                                         # AppIconLoader (Force Outline), AppWidgetHostManager, LauncherUtils & LocalRecordsCodec
```

---

## Author, Website & License

- **Developer**: **AryanCraft** ([@iaryansingh9](https://github.com/iaryansingh9))
- **Official Website**: **[https://iaryansingh9.github.io/Minimalistic-Craft-Launcher/](https://iaryansingh9.github.io/Minimalistic-Craft-Launcher/)**
- **Source & Releases**: **[https://github.com/iaryansingh9/Minimalistic-Craft-Launcher](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher)**
- **License**: 100% Free & Open Source under the [MIT License](LICENSE).
- **Keywords**: `minimalist-launcher` · `minimalistic-launcher` · `android-launcher` · `free-launcher` · `open-source-android-app` · `jetpack-compose` · `kotlin` · `digital-wellbeing` · `distraction-free` · `offline-app` · `shorts-blocker` · `focus-app`
