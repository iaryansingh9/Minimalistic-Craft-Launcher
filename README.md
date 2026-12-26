# Minimalistic Craft Launcher

<p align="center">
  <strong>A calm, pure-black OLED, 100% offline Android Launcher & Digital Wellbeing suite built with Kotlin, Jetpack Compose, and Material 3.</strong>
</p>

<p align="center">
  <img alt="Version 2.2.0" src="https://img.shields.io/badge/Release-v2.2.0-000000?style=flat-square&logoColor=white" />
  <img alt="Android API 26+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1C1C1C?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-1C1C1C?style=flat-square" />
  <img alt="Offline First" src="https://img.shields.io/badge/Network-100%25%20Offline-1C1C1C?style=flat-square" />
  <img alt="Local Storage" src="https://img.shields.io/badge/Storage-DataStore%20%2B%20SQLite-1C1C1C?style=flat-square" />
</p>

---

## About the App

**Minimalistic Craft Launcher** is a Minimalist Phone-inspired Android home screen and digital-wellbeing companion engineered to reduce compulsive phone habits while keeping your data strictly on your device.

Start with a **pure pitch-black (`#000000`) OLED palette**, crisp `#FFFFFF` typography, or switch seamlessly to **Minimal Gray**, **Soft Forest Green**, **Warm Paper**, full **Custom RGB Color Palettes**, or a **local 4K Wallpaper with toggleable frosted Glass Effect blur**. In v2.2.0, Minimalistic Craft Launcher refines center-screen swipe responsiveness, upgrades its **Floating In-App HUD** into a frameless top edge countdown line with **persistent anti-cheat session timers**, introduces a **1–3650d Goal Tracker dot matrix**, unlocks **simultaneous concentric rings** and **Snake-eating-dots charging**, adds **optional line-by-line drawer app icons**, and makes **Home widgets resizable**—all without ever requesting the `INTERNET` permission.

### Who Is It For?
- **Minimalists seeking intentional screen time** who want text-only or icon-assisted app lists, mindful launch delays, non-bypassable focus timers, goal dot matrices, and short-form video protection.
- **Privacy-conscious users** who refuse cloud sync, accounts, or analytics—even for Accessibility, Widgets, Wallpapers, and Notification features.
- **AMOLED & custom-aesthetic users** who want true `#000000` pixel-off efficiency, genuine Monochrome grayscale mode, or frosted glass aesthetics over local 4K photos.

---

## Key Features

### 1. Minimalist Home Screen, Simultaneous Multi-Rings & Snake Charging
- **6 Selectable Clock Styles**: Switch between **Classic Ring**, **Stacked Bold**, **Split Editorial**, **Framed Pill**, **Live Seconds**, and **Pure Typography** (supporting 12h / 24h & System time formats and ordinal/slash date styles).
- **Simultaneous Multi-Metric Concentric Rings**: Turn on **1, 2, or all 3 rings at once** around your clock:
  - **Battery Level Ring**: Full circle at `100%`, shrinking smoothly as battery drains.
  - **Day Countdown Ring**: Tracks remaining hours and minutes in the current day.
  - **Goal Countdown Ring**: Tracks remaining days toward your active Goal Tracker target.
- **Customizable Charging Animations**: Choose **Snake & dots** (an undulating OLED snake slithering clockwise eating dots), **Orbital arc**, **Pulse wave**, **Spark stream**, or **Static**.
- **Text-Only Favorites & Corner Shortcuts**: Middle-left list of pinned apps in clean typography plus customizable bottom-left **Phone dialer**, **Camera**, and **Alarm** shortcuts.

### 2. Center-Wide Smooth Swipes, Vertical App Drawer & Optional Icons
- **Center-Wide Swipe Gestures**: Responsive swipe detection across the entire Home screen—including the exact center over pinned apps and edge overscroll—backed by silky spring transitions and subtle depth parallax.
- **Bottom-to-Top App Drawer**: Swiping **up** rises smoothly from the bottom (`slideInVertically`), pulling down glides back to Home, and side swipes remain disabled unless customized.
- **Optional App Icons Toggle**: Enable **Show app icons in drawer** near the top of **Settings** (or under **Home screen**) to show rounded line-by-line app icons beside every app name, or keep pure text labels only.
- **Top Search Bar, Recently Installed & A–Z Fast Rail**: Instant prefix-first local search, dedicated top **Recently installed** section, right-edge `A–Z` fast-scroll scrubber, and long-press quick sheet (**Pin/Unpin**, **Block now**, **App Info**, **Uninstall**).
- **Independent 4-Way Gestures**: Customize **Swipe Up**, **Swipe Down**, **Swipe Left**, and **Swipe Right** independently to **App drawer**, **App search**, **Widgets & goals panel**, **Expand notifications**, **Complete today's goal**, **Launch specific app**, or **Disabled**, plus optional **Double-Tap to Lock**.

### 3. Custom Themes, 4K Wallpapers & Frosted Glass Effect
- **Built-In & Custom Color Themes**: Switch between **Pure OLED Black**, **Minimal Gray**, **Soft Forest Green**, **Obsidian Slate**, **Warm Paper**, **System Default**, or dial in any custom background + accent color via interactive **RGB sliders & presets**.
- **Local 4K Wallpaper & Glass Effect**: Pick any high-resolution local image (stored privately inside app files), keeping Home crisp while applying frosted blur (`Modifier.blur` on Android 12+) and translucent glass cards across the Drawer, Settings, and bottom sheets—or toggle **Glass effect** off for clean non-blurred simplicity.
- **Monochrome Mode**: Zero-saturation `ColorScheme` filtering across themes, wallpaper, drawer icons, charts, and embedded Android `AppWidget`s.

### 4. Goal Tracker (`1–3650d`), Dot Matrix & Accountability Alerts
- **Calendar Goal Tracker**: Create custom-duration goals up to **3,650 days** (including a quick **`365d` / 1-Year** preset), type fixed day counts, track automatic elapsed days, and view progress as a crisp **Dot Matrix** where spent days turn dim/off cleanly.
- **"Oh, you messed up!" Reminder**: Surfaces a subtle reminder banner on Goal Tracker, Widgets, and optional Home Dot Matrix when today's goal check-in is still incomplete.

### 5. Resizable Home Widgets (`AppWidgetHost`) & Screen Usage Today
- **Craft Built-In OLED Cards**: Enable **Goal Tracker**, **Battery & Day Left**, and **Screen Usage Today** (full-day phone screen time + per-app progress bars).
- **Resizable Layouts (`Small` / `Medium` / `Large`)**: Long-press any Craft card or embedded **Android App Widget** directly on the Home screen—or resize inline in **Widgets & resizing**—all stored completely offline.

### 6. Anti-Cheat Floating Line HUD, Heavy-Use Alerts & Mindful Launch Delay
- **Frameless Thin Top Line HUD**: Renders an ultra-thin `3dp` white progress line directly below the status bar with a smooth black consumption bar advancing left-to-right and a crisp reverse countdown timer (`MM:SS`) in the right corner.
- **Anti-Cheat Persistent Timers**: Session elapsed time is persisted per app locally—leaving to Recents or closing/reopening before the limit resumes right where you left off rather than resetting to zero, locking cleanly upon expiry before resetting for the next cycle.
- **Daily Heavy-Use Warnings**: Triggers a local alert banner when cumulative daily usage on an app crosses your configured threshold (`Off` to `120m`).
- **Mindful Launch Delay**: Displays a black modal with white ring countdown (`"Are you sure you want to open <App Name>?"`) and a **CLOSE** pill button before opening monitored apps.

### 7. Block Now (`1h` to `30d`), Blocking Schedules, Short Videos & Notification Filter
- **Block Now Slider & "Ouch!" Intercept**: Lock selected apps from `1h` to `30d` using **SLIDE TO BLOCK** while inspecting 7-day usage; blocked launches trigger the full-screen `"Ouch!"` screen with unblock timestamp.
- **Blocking Schedules**: Recurring schedules with start/end times, `M T W T F S S` selectors, `+` custom editor, and presets (*Mindful morning*, *No screen evening*).
- **Short Videos / Reels Blocker**: Blocks **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight** via on-device Accessibility scanning (`"Short videos blocked by Minimalistic Craft Launcher"`).
- **Screen Time & Notification Filter**: Local trends charts, `Today / 7d / 30d` app breakdowns, Productivity semi-circle gauge, and offline SQLite filtered-notifications inbox.

---

## Screenshots / Preview

| Multi-Rings, Snake Charging & Glass Home | Text-Only & Icon Drawer + Frosted Glass | Frameless Line HUD & "Ouch!" Intercept |
| :---: | :---: | :---: |
| ![Home Screen](assets/screenshots/home_screen.png) | ![App Drawer](assets/screenshots/app_drawer.png) | ![Frameless HUD & Mindful Delay](assets/screenshots/search.png) |

| Block Now (`1h–30d`) & Usage Trends | Goal Tracker (`1–3650d`) & Settings Menu |
| :---: | :---: |
| ![Wellbeing & Analytics](assets/screenshots/wellbeing_analytics.png) | ![Goal Tracker & Settings](assets/screenshots/settings.png) |

---

## Local Permissions Required (100% Offline)

Every permission is optional during launcher basics and used **strictly on-device**. Minimalistic Craft Launcher declares **no network permissions**.

| Permission / Service | Why It Is Used | Stored / Processed Where |
| :--- | :--- | :--- |
| **`PACKAGE_USAGE_STATS`** *(Usage Access)* | Powers **Screen Time & Usage Trends** and **Screen Usage Today** Home widget. | On-device `UsageStatsManager` queries only |
| **`SYSTEM_ALERT_WINDOW`** *(Display Over Other Apps)* | Renders the frameless **Top Line HUD**, **Mindful Delay** modal, heavy-use alert banner, and **"Ouch!"** overlays. | Local UI overlay (`WindowManager`) |
| **`BIND_ACCESSIBILITY_SERVICE`** *(Precision Mode)* | Tracks active foreground sessions across Recents, blocks Shorts/Reels views locally, and enables Double-Tap to Lock. | In-memory + local `SharedPreferences` timers |
| **`BIND_NOTIFICATION_LISTENER_SERVICE`** | Holds distracting notifications inside the calm **Notification Filter** tab. | Local SQLite DB (`craft_filtered_notifications.db`) |
| **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** | Keeps schedules, persistent timers, floating line HUD, and Precision Mode reliable. | Android Power Manager policy |
| **`POST_NOTIFICATIONS`**, **`EXPAND_STATUS_BAR`**, **`REQUEST_DELETE_PACKAGES`** | Optional filter summary badge, notification shade gesture, and standard app uninstall flow. | Local Android system APIs |

---

## Download & Installation Guide

Install directly on any phone or tablet running **Android 8.0 (Oreo / API 26)** or newer.

### Step 1: Download the v2.2.0 APK
1. Open the **[v2.2.0 Release page](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/tag/v2.2.0)** on your Android device (or browse **[All Releases](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases)**).
2. Download **`Minimalistic-Craft-Launcher-v2.2.0-debug.apk`** from the Assets section.

### Step 2: Allow "Install from Unknown Sources"
1. Tap the downloaded `.apk` file in your browser downloads or **Files** app.
2. When Android prompts *"For your security, your phone currently isn't allowed to install unknown apps from this source"*, tap **Settings** and toggle on **Allow from this source**, then navigate back.

### Step 3: Install & Grant Local Permissions
1. Tap **Install**, then open **Minimalistic Craft Launcher**.
2. Walk through **Onboarding** (enable **Display Over Other Apps**, **Precision Mode**, and **Usage Access** for the full wellbeing & floating timer experience).

### Step 4: Set as Default Launcher & Customize
1. Open **Settings → Apps → Default apps → Home app** and choose **Minimalistic Craft Launcher**.
2. Explore **Settings → Show app icons in drawer**, **Goal tracker & dot matrix**, **Widgets & resizing**, **Display, wallpaper & glass**, **Home screen & charging animations**, and **Gestures**.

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
The compiled APK is output at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 4. Install on a Connected Device (`adb`)
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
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
│   │   ├── LauncherPreferences.kt                # Custom colors, wallpaper/glass, drawer icons, rings & goals
│   │   └── WellbeingModels.kt                    # Gestures, charging animations, WidgetSize & analytics models
│   └── repository/
│       ├── AppsRepository.kt                     # App query/launch/shortcut/system settings contract
│       ├── PackageManagerAppsRepository.kt       # Offline PackageManager + install/uninstall receiver
│       ├── PreferencesRepository.kt              # Offline preferences persistence contract
│       ├── DataStorePreferencesRepository.kt     # Jetpack DataStore + LocalRecordsCodec implementation
│       ├── UsageStatsRepository.kt               # On-device UsageStats & permission status contract
│       └── AndroidUsageStatsRepository.kt        # Local UsageStatsManager analytics & intent helpers
├── service/
│   ├── WellbeingRuntimeState.kt                  # SharedPreferences-backed anti-cheat timers & daily counters
│   ├── MindfulOverlayManager.kt                  # Frameless top-line HUD, heavy-use alerts & delay modals
│   ├── CraftAccessibilityService.kt              # Precision Mode: persistent timers, Shorts/Reels, screen lock
│   └── CraftNotificationListenerService.kt       # Local notification interception & ongoing summary notice
├── ui/
│   ├── LauncherApp.kt                            # 4K wallpaper loader, Android 12+ blur & spring transitions
│   ├── blocking/
│   │   ├── BlockNowScreen.kt                     # 1h–30d detox slider & SLIDE TO BLOCK control
│   │   ├── BlockedInterceptScreen.kt             # Pure-black "Ouch!" blocked intercept screen
│   │   └── BlockingSchedulesScreen.kt            # Toggleable & custom M–S recurring blocking schedules
│   ├── components/
│   │   ├── MinimalComponents.kt                  # Frosted/OLED cards, switches, pills & minimal top bars
│   │   └── AppOptionsBottomSheet.kt              # Long-press Pin/Unpin, Block now, App Info & Uninstall
│   ├── drawer/
│   │   └── AppDrawerSheet.kt                     # Optional app icons, search pill, recently installed & A–Z rail
│   ├── habits/
│   │   └── HabitTrackerScreen.kt                 # 1–3650d Goal Tracker, dot matrix, alerts & multi-ring switches
│   ├── home/
│   │   └── HomeScreen.kt                         # Center-wide gestures, concentric rings, Snake charging & widgets
│   ├── launcher/
│   │   ├── LauncherUiState.kt                    # Immutable UI & sub-screen navigation state
│   │   └── LauncherViewModel.kt                  # 4-way gestures, backstack, widgets, themes & wellbeing
│   ├── mindful/
│   │   ├── MindfulDelayScreen.kt                 # Reminder intervals, heavy-use threshold & app filters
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
│   │   └── SettingsScreen.kt                     # App icon switch, custom RGB colors, 4K glass & AI-free gestures
│   ├── theme/
│   │   ├── Color.kt                              # OLED Black, Gray, Forest Green, Obsidian, Warm Paper & Custom palettes
│   │   ├── Theme.kt                              # Material 3 theming + glass CompositionLocal & monochrome mode
│   │   └── Type.kt                               # Scalable typography across Sans Serif / Monospace / Serif
│   └── widgets/
│       └── HomeWidgetsScreen.kt                  # Resizable Craft Goal/Usage cards & Android AppWidgetHost picker
└── util/
    ├── AppIconLoader.kt                          # Offline LRU-cached PackageManager icon loader for drawer icons
    ├── AppWidgetHostManager.kt                   # Local Android AppWidgetHost & AppWidgetManager helper
    ├── LauncherUtils.kt                          # Search ranking, clocks, day-remaining & block schedules
    └── LocalRecordsCodec.kt                      # Deterministic local codec for gestures, goals & widget sizes
```

---

## Privacy Verification

To verify independently that **Minimalistic Craft Launcher** makes **zero** network connections:
1. Inspect [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) — there is **no** `android.permission.INTERNET` or `ACCESS_NETWORK_STATE`.
2. Inspect APK permissions directly using Android Build Tools:
   ```bash
   aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
   ```
3. Inspect [`gradle/libs.versions.toml`](gradle/libs.versions.toml) — zero Firebase, analytics, crash-reporting, or HTTP client libraries are included.

---

## License

This project is open source and available under the [MIT License](LICENSE).
