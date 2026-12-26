# Minimalistic Craft Launcher

<p align="center">
  <strong>A calm, distraction-free, 100% offline Android Launcher &amp; Digital Wellbeing suite built with Kotlin, Jetpack Compose, and Material 3.</strong>
</p>

<p align="center">
  <img alt="Version 2.3.0" src="https://img.shields.io/badge/Release-v2.3.0-000000?style=flat-square&logoColor=white" />
  <img alt="Android API 26+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1C1C1C?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-1C1C1C?style=flat-square" />
  <img alt="Offline First" src="https://img.shields.io/badge/Network-100%25%20Offline-1C1C1C?style=flat-square" />
  <img alt="Local Storage" src="https://img.shields.io/badge/Storage-DataStore%20%2B%20SQLite-1C1C1C?style=flat-square" />
</p>

---

## About the App

**Minimalistic Craft Launcher** is a Minimalist Phone-inspired Android home screen and digital-wellbeing companion designed to curb compulsive scrolling while keeping every bit of data strictly on your phone.

Choose between the signature **Aurora Dark** & **Aurora Light** prism wallpapers (live animated or static), a true **Pure Black (`#000000`) OLED** monochrome palette, or your own local **4K photo + custom color tint** with an adjustable **Liquid Glass** blur slider (`0%–100%`) and one-tap **Lock Screen sync**. All paired with the bundled circular-dot **`NothingDot`** typography, zero Home screen bleed-through behind drawers/menus, directional finger-tracking gestures, selected-app floating session bars, precision YouTube Shorts/Reels protection, and **zero network permissions**.

### Who Is It For?
- **Minimalists seeking intentional focus** who want crisp text-first or icon-assisted app drawers, a circular punch-hole Hub, mindful launch delays, non-bypassable session timers, and goal dot matrices.
- **Privacy-focused Android users** who reject cloud accounts, telemetry, Firebase, or third-party SDKs—even for Accessibility, Notification filtering, Widgets, and Wallpapers.
- **Customization enthusiasts** who appreciate true OLED black themes, real dot-matrix fonts, smooth closed capsule/circle clock rings, and fluid corner-drag widget resizing.

---

## Key Features (v2.3.0)

### 1. Aurora Themes, Pure Black OLED, Genuine `NothingDot` Font & Liquid Glass
- **Wallpaper & Theme Presets**: Switch effortlessly between **Aurora Dark** (default), **Aurora Light**, **Pure Black OLED**, or **Custom Palette / Local 4K Photo**, with a toggle for **live subtle gradient motion** or calm static gradients.
- **Bundled Circular-Dot Matrix Typography**: Powered by a genuine circular dot-matrix font (`nothing_dot.ttf` across weights), alongside **Sans Serif**, **Monospace**, **Condensed**, and **Light** choices with adjustable text sizes (`Small` to `Extra Large`).
- **Liquid Glass Blur & Zero Home Bleed-Through**: Adjustable blur intensity slider (`0%–100%`) across Drawer & Settings surfaces while cleanly fading the Home foreground layer out so underlying apps/widgets never bleed through.
- **Lock Screen Sync & Monochrome Grayscale**: Sync the active Aurora/Custom theme straight to Android's lock screen (`SET_WALLPAPER` / `FLAG_LOCK`), plus **Monochrome mode** with optional system-wide grayscale support (`WRITE_SECURE_SETTINGS` via ADB or Android Accessibility Color Correction).

### 2. Circular Punch-Hole Hub, Single Progressive Clock Ring & Separate Dot Matrix
- **Circular Punch-Hole Camera Hub**: Lightweight floating status ring centered around your device camera cutout (`Always`, `Auto-Hide 5s`, or `Hidden`) that expands on tap into a floating pill showing battery level, active mindful timer, and filtered notifications.
- **Single Clean Progressive Clock Ring**: Displays **one unified metric** at a time—**Battery %**, **24h Day Remaining**, **Day/Night Cycle (`6AM–6PM` / `6PM–6AM`)**, or **Goal %**—drawn smoothly around **4 closed ring shapes**: **Circle**, **Slim Horizontal Capsule**, **Smooth Oval**, and **Wide Stadium** (zero harsh cutouts).
- **Clean Charging Effects**: Toggle between **Breathing Glow**, **Clean Orbit**, or **Static** when charging.
- **Spacious Dot Matrix Card**: Independent Home dot-matrix indicator switchable between **Goal Tracker (`1–3650d`)**, **Year (`365d`)**, and **24h Day** progress with `"Oh, you missed up!"` accountability nudges.

### 3. Center-Wide Directional Gestures & Dual-Mode App Drawer
- **Full-Screen Finger-Tracking Gestures**: Swipe from anywhere on Home—even the dead center over the clock or pinned apps—to smoothly pull open the Drawer from **Bottom**, **Left**, or **Right** matching your configured direction.
- **4-Way + Double-Tap Customizer**: Map **Swipe Up**, **Swipe Down**, **Swipe Left**, **Swipe Right**, and **Double-Tap** cleanly across App Drawer, Notifications Shade, Widgets & Goals, Screen Time, Search, or any specific app (zero forced AI shortcuts).
- **Classic Text + Icons / Grid Modes**: Keep the **Old Classic Pure Text** list, or switch under **Home screen & drawer settings** to **List with Icons** or **Grid (`3` / `4` / `5` columns)** with an icon-size slider (`22dp–52dp`).
- **Top Search + Inline Gear & A–Z Rail**: Quick search bar with the Settings gear placed cleanly beside it, toggleable **Favorites** & **Recently installed** sections, right-edge `A–Z` fast scrubber, and long-press actions (**Pin/Unpin**, **Block now**, **App Info**, **Uninstall**).

### 4. Selected-Apps Floating Bar (4 Styles), Anti-Cheat Timers & Shorts/Reels Blocker
- **Strictly Scoped Floating Progress Bar**: Renders **only** inside apps you explicitly monitor in **Mindful Delay & In-App Time Reminder**—utility apps stay uncluttered.
- **4 Selectable HUD Styles**: Pick **Slim Edge Line**, **Corner Pill**, **Segmented Blocks**, or **Minimal Horizon Fade**.
- **Persistent Anti-Cheat Timers**: Elapsed session time persists locally across leaving via Recents or closing/reopening an app, resuming right where you left off.
- **Precision Short Videos / Reels Blocker (`ShortVideoDetector`)**: Detects active **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight** tabs/players while protecting regular long YouTube videos (even when **Remix** is shown on the player) and Home feed carousels (`"Short videos blocked by Minimalistic Craft Launcher"`).

### 5. Free-Drag Resizable Widgets, Block Now (`1h–30d`), Screen Time & Notifications
- **Corner-Drag Resizable Widgets**: Resize built-in **Screen Usage Today**, **Goal Momentum**, **Battery & Day Left**, or local **Android `AppWidgetHost`** cards smoothly from `55%–100%` width and `72–340dp` height.
- **Block Now (`1h–30d`) & Blocking Schedules**: Inspect 7-day screen time, slide **SLIDE TO BLOCK** (`"Ouch!"` full-screen intercept with unblock timestamp), and schedule recurring `M–S` detox rules.
- **Local Screen Time Trends & Notification Filter**: 7-day usage trend charts, Today/7d/30d breakdown, Productivity gauge, and SQLite-backed filtered notification inbox.

---

## Screenshots / Preview

| Aurora Dark, NothingDot & Capsule/Ring | Classic & Icon App Drawer (Zero Bleed) | Mindful Delay, Floating Bars & Shorts Guard |
| :---: | :---: | :---: |
| ![Home Screen](assets/screenshots/home_screen.png) | ![App Drawer](assets/screenshots/app_drawer.png) | ![Mindful Delay & Floating HUD](assets/screenshots/search.png) |

| Block Now (`1h–30d`) & Screen Time Trends | Settings, Liquid Glass & Goal Tracker |
| :---: | :---: |
| ![Wellbeing & Analytics](assets/screenshots/wellbeing_analytics.png) | ![Settings & Customization](assets/screenshots/settings.png) |

---

## Local Permissions Required (100% Offline)

Every permission is optional during basic launcher usage and stays **100% on-device**. Minimalistic Craft Launcher declares **zero internet or network permissions**.

| Permission / Service | Why It Is Used | Stored / Processed Where |
| :--- | :--- | :--- |
| **`PACKAGE_USAGE_STATS`** *(Usage Access)* | Powers **Screen Time & Usage Trends** and the **Screen Usage Today** widget. | On-device `UsageStatsManager` queries only |
| **`SYSTEM_ALERT_WINDOW`** *(Display Over Other Apps)* | Renders the **Floating Progress Bar**, **Camera Punch-Hole Hub**, **Mindful Delay** modal, heavy-use alerts, and **"Ouch!"** overlays. | Local UI overlay (`WindowManager`) |
| **`BIND_ACCESSIBILITY_SERVICE`** *(Precision Mode)* | Tracks foreground app sessions across Recents, blocks Shorts/Reels views precisely, and enables Double-Tap to Lock. | In-memory + local `SharedPreferences` |
| **`BIND_NOTIFICATION_LISTENER_SERVICE`** | Holds distracting notifications inside the calm **Notification Filter** tab. | Local SQLite DB (`craft_filtered_notifications.db`) |
| **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** | Keeps schedules, persistent timers, and Precision Mode reliable in the background. | Android Power Manager policy |
| **`SET_WALLPAPER`**, **`EXPAND_STATUS_BAR`**, **`POST_NOTIFICATIONS`**, **`REQUEST_DELETE_PACKAGES`** | Syncs theme wallpaper to Lock Screen (`FLAG_LOCK`), opens notification shade, shows optional filter summary badge, and handles app uninstall dialogs. | Local Android system APIs |

---

## Download & Installation Guide

Install directly on any phone or tablet running **Android 8.0 (Oreo / API 26)** or newer.

### Step 1: Download the v2.3.0 APK
1. Open the **[v2.3.0 Release page](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/tag/v2.3.0)** on your Android device (or browse **[All Releases](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases)**).
2. Download **`Minimalistic-Craft-Launcher-v2.3.0-debug.apk`** from the Assets section.

### Step 2: Allow "Install from Unknown Sources"
1. Tap the downloaded `.apk` file in your browser downloads or **Files** app.
2. When prompted *"Your phone currently isn't allowed to install unknown apps from this source"*, tap **Settings**, toggle on **Allow from this source**, and go back.

### Step 3: Install & Set as Default Launcher
1. Tap **Install**, open **Minimalistic Craft Launcher**, and follow **Onboarding** for any wellbeing permissions you want active.
2. Go to **Settings → Apps → Default apps → Home app** and pick **Minimalistic Craft Launcher**.

---

## Build from Source

### Prerequisites
- **JDK 17** (with Gradle Java toolchain set to 17)
- **Android SDK** Platform **API 36** & Build-Tools **36.0.0**
- **Android Studio** (Meerkat / Narwhal or newer) *or* command-line Gradle wrapper

### 1. Clone the Repository
```bash
git clone https://github.com/iaryansingh9/Minimalistic-Craft-Launcher.git
cd Minimalistic-Craft-Launcher
```

### 2. Run Unit Tests & Android Lint
```bash
./gradlew testDebugUnitTest lintDebug
```

### 3. Build the Debug APK
```bash
./gradlew assembleDebug
```
Output APK:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 4. Optional ADB Grant for System-Wide Grayscale (`Monochrome Mode`)
```bash
adb shell pm grant com.minimalistic.craftlauncher android.permission.WRITE_SECURE_SETTINGS
```

---

## Project Architecture

Built cleanly with **MVVM**, **Kotlin Coroutines**, **Jetpack Compose Material 3**, **Jetpack DataStore**, **`AppWidgetHost`**, and **local SQLite**:

```text
app/src/main/kotlin/com/minimalistic/craftlauncher/
├── MainActivity.kt                               # Edge-to-edge host Activity & Intent/Home dispatcher
├── data/
│   ├── local/
│   │   └── NotificationDbHelper.kt               # Local SQLite database for Notification Filter inbox
│   ├── model/
│   │   ├── AppInfo.kt                            # Installed app metadata, install timestamps & categories
│   │   ├── LauncherPreferences.kt                # Aurora/OLED/Custom themes, fonts, Liquid Glass & goals
│   │   └── WellbeingModels.kt                    # ClockRingShape, FloatingBarStyle, CameraRingVisibility, Gestures
│   └── repository/
│       ├── AppsRepository.kt                     # App query/launch/shortcut/system settings contract
│       ├── PackageManagerAppsRepository.kt       # Offline PackageManager + install/uninstall receiver
│       ├── PreferencesRepository.kt              # Offline preferences persistence contract
│       ├── DataStorePreferencesRepository.kt     # Jetpack DataStore + LocalRecordsCodec implementation
│       ├── UsageStatsRepository.kt               # On-device UsageStats & permission status contract
│       └── AndroidUsageStatsRepository.kt        # Local UsageStatsManager analytics & intent helpers
├── service/
│   ├── ShortVideoDetector.kt                     # Unit-tested Shorts/Reels vs Long-Video node detector
│   ├── WellbeingRuntimeState.kt                  # SharedPreferences-backed anti-cheat timers & daily counters
│   ├── MindfulOverlayManager.kt                  # 4 FloatingBar styles, Camera Punch-Hole Hub & delay overlays
│   ├── CraftAccessibilityService.kt              # Precision Mode: selected-app HUD, Shorts guard, screen lock
│   └── CraftNotificationListenerService.kt       # Local notification interception & ongoing summary notice
├── ui/
│   ├── LauncherApp.kt                            # Finger-tracking directional drawer, zero bleed-through fade
│   ├── blocking/
│   │   ├── BlockNowScreen.kt                     # 1h–30d detox slider & SLIDE TO BLOCK control
│   │   ├── BlockedInterceptScreen.kt             # Pure-black "Ouch!" blocked intercept screen
│   │   └── BlockingSchedulesScreen.kt            # Toggleable & custom M–S recurring blocking schedules
│   ├── components/
│   │   ├── MinimalComponents.kt                  # Glass-alpha cards, switches, pills & minimal top bars
│   │   └── AppOptionsBottomSheet.kt              # Long-press Pin/Unpin, Block now, App Info & Uninstall
│   ├── drawer/
│   │   └── AppDrawerSheet.kt                     # Search+gear top bar, Classic text/List+Icons/3–5 Grid & A–Z rail
│   ├── habits/
│   │   └── HabitTrackerScreen.kt                 # 1–3650d Goal Tracker, 365d/24h dot matrices & accountability nudges
│   ├── home/
│   │   └── HomeScreen.kt                         # Center swipes, single progressive ring, Camera Hub & drag widgets
│   ├── launcher/
│   │   ├── LauncherUiState.kt                    # Immutable UI & sub-screen navigation state
│   │   └── LauncherViewModel.kt                  # Theme sync, lock wallpaper, monochrome helper & navigation
│   ├── mindful/
│   │   ├── MindfulDelayScreen.kt                 # Selected-apps HUD styles, delay timer & per-app toggles
│   │   └── MindfulLaunchDelayOverlay.kt          # Reusable Compose Mindful Launch Delay dialog component
│   ├── notifications/
│   │   └── NotificationFilterScreen.kt           # Filtered notifications inbox & per-app settings tabs
│   ├── onboarding/
│   │   └── OnboardingScreen.kt                   # Connected circular step indicator for 5 local permissions
│   ├── reels/
│   │   └── ShortVideosBlockerScreen.kt           # Master & YouTube/Instagram/Facebook/Snapchat toggles
│   ├── screentime/
│   │   └── ScreenTimeScreen.kt                   # Daily trends line chart, top apps & productivity gauge
│   ├── settings/
│   │   └── SettingsScreen.kt                     # Unified Appearance, Home/Drawer, Gestures & Developer About
│   ├── theme/
│   │   ├── AuroraWallpaper.kt                    # Live/static Aurora Dark & Light prism + 4K blur renderer
│   │   ├── Color.kt                              # Aurora Dark/Light, OLED Black & Custom accent palettes
│   │   ├── Theme.kt                              # Material 3 theming + glass CompositionLocal & monochrome mode
│   │   └── Type.kt                               # Genuine bundled NothingDot + Sans/Mono/Condensed/Light fonts
│   └── widgets/
│       └── HomeWidgetsScreen.kt                  # Corner-drag free-resizable Craft cards & AppWidgetHost picker
└── util/
    ├── AppIconLoader.kt                          # Offline LRU-cached PackageManager icon loader
    ├── AppWidgetHostManager.kt                   # Local Android AppWidgetHost & AppWidgetManager helper
    ├── LauncherUtils.kt                          # Search ranking, clocks, day-remaining & block schedules
    └── LocalRecordsCodec.kt                      # Deterministic codec for gestures, goals & widget dimensions
```

---

## Privacy Verification

Verify independently that **Minimalistic Craft Launcher** makes **zero** network connections:
1. Check [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) — no `android.permission.INTERNET` or `ACCESS_NETWORK_STATE`.
2. Inspect the compiled APK directly:
   ```bash
   aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
   ```
3. Check [`gradle/libs.versions.toml`](gradle/libs.versions.toml) — zero Firebase, analytics, ads, crash reporting, or HTTP libraries.

---

## Author & License

- **Developed by**: **Aryan Singh** ([@iaryansingh9](https://github.com/iaryansingh9))
- **License**: Open source under the [MIT License](LICENSE).
