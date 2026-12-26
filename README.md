# Minimalistic Craft Launcher

<p align="center">
  <strong>A calm, pure-black OLED, 100% offline Android Launcher & Digital Wellbeing suite built with Kotlin, Jetpack Compose, and Material 3.</strong>
</p>

<p align="center">
  <img alt="Version 2.1.0" src="https://img.shields.io/badge/Release-v2.1.0-000000?style=flat-square&logoColor=white" />
  <img alt="Android API 26+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1C1C1C?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-1C1C1C?style=flat-square" />
  <img alt="Offline First" src="https://img.shields.io/badge/Network-100%25%20Offline-1C1C1C?style=flat-square" />
  <img alt="Local Storage" src="https://img.shields.io/badge/Storage-DataStore%20%2B%20SQLite-1C1C1C?style=flat-square" />
</p>

---

## About the App

**Minimalistic Craft Launcher** is a Minimalist Phone-inspired Android home screen and digital-wellbeing companion engineered to reduce compulsive phone habits while keeping your data strictly on your device.

Rendered in a crisp **pure pitch-black (`#000000`) OLED palette** with high-contrast white (`#FFFFFF`) typography and outlined pill controls, it removes colorful icon grids, news feeds, ads, and telemetry. Beyond replacing your Home screen, v2.1.0 adds customizable **Battery / Day-Countdown / Habit-Goal circular clock rings**, **6 clock styles**, **4-way customizable swipe gestures**, an **offline Habit Tracker**, **Craft & Android App Widgets**, a redesigned **Floating In-App Progress HUD**, upgraded **YouTube Shorts / Instagram Reels blocking**, and full **Monochrome grayscale support**—without ever requesting the `INTERNET` permission.

### Who Is It For?
- **Minimalists seeking intentional screen time** who want text-only favorites, mindful launch friction, habit countdown rings, and short-form video protection.
- **Privacy-conscious users** who refuse cloud sync, accounts, or analytics—even for Accessibility, Widgets, and Notification features.
- **AMOLED / battery-conscious users** who appreciate true `#000000` pixel-off styling, genuine Monochrome grayscale mode, and zero background network activity.

---

## Key Features

### 1. Minimalist OLED Home Screen, Clock Styles & Ring Indicators
- **6 Selectable Clock Styles**: Switch between **Classic Ring**, **Stacked Bold**, **Split Editorial**, **Framed Pill**, **Live Seconds**, and **Pure Typography** (respecting 12h / 24h & System time formats and custom ordinal/slash date formats).
- **Configurable Circular Ring Indicator**:
  - **Battery Level**: Full circle at `100%`, shrinking smoothly as battery drains, plus an optional live charging orbit animation when plugged in.
  - **Day Countdown**: Visualizes how much of the 24-hour day remains (e.g., `12h 13m left in day`).
  - **Habit Goal Countdown**: Tracks remaining days in your active habit challenge (e.g., `30-Day Digital Detox · 22d left`), winding down with each daily check-in.
- **Text-Only Pinned Favorites**: Middle-left list of favorite apps in clean plain white typography (zero icons, zero clutter).
- **Corner Quick Shortcuts**: Bottom-left **Phone dialer** shortcut and bottom-right **Camera** shortcut (plus customizable Dialer, Camera, and Alarm apps in Settings).

### 2. Vertical Bottom-Up App Drawer & Independent 4-Way Gestures
- **Smooth Bottom-to-Top App Drawer**: Swiping **up** opens the App Drawer vertically from the bottom (`slideInVertically`), and pulling down at the top (or pressing Back/Home) glides it back down smoothly.
- **No Unwanted Side-Swipe Drawer**: Left and right horizontal swipes are disabled by default and independently customizable in Settings.
- **Full 4-Way Gesture Customization (Swipe Up, Down, Left, Right + Double-Tap)**:
  Assign any of the following actions independently to **Swipe Up**, **Swipe Down**, **Swipe Left**, or **Swipe Right**:
  - **App drawer** / **App search** (opens drawer with keyboard focused)
  - **Widgets & habits panel**
  - **Expand notifications**
  - **Open AI assistant / voice** (`ACTION_VOICE_COMMAND` / `ACTION_ASSIST`)
  - **Complete today's habit** (1-swipe daily check-in)
  - **Launch any specific installed app**
  - **Disabled**
- **Double-Tap to Lock**: Optional Home Screen double-tap lock (`GLOBAL_ACTION_LOCK_SCREEN`).

### 3. Text-Only App Drawer & Instant Local Search
- **Top Search Bar**: Clean underline search field with magnifying-glass icon, prefix-first local ranking, and keyboard Go/Search quick launch.
- **Recently Installed Section**: Dedicated top group separated by a crisp hairline divider so new installs stay easy to find.
- **Alphabetical List & A–Z Index Rail**: Fast one-thumb vertical `A–Z` scrubber on the right edge plus a bottom-right **Settings** gear button.
- **Long-Press Quick Menu**: Long-press any app to **Pin / Unpin to Home Screen**, trigger **Block now**, open system **App Info**, or **Uninstall** cleanly.

### 4. Offline Habit Tracker & Home Widgets (`AppWidgetHost`)
- **Habit Tracker**: Create multi-day challenges (`7d`, `14d`, `21d`, `30d`, `60d`, `90d`, or custom up to `365d`), check off daily progress (`MARK TODAY` / `DONE ✓`), and bind any habit to your Home Screen countdown ring.
- **Craft Built-In OLED Widgets**: Toggle **Habit Countdown**, **Battery & Day Left**, and **Screen Time Today** cards directly onto the Home Screen or access them via a swipe gesture.
- **Android App Widgets**: Embed widgets from any installed app (Calendar, Notes, Keep, Music, Weather) via local Android **`AppWidgetHost`**, with automatic grayscale rendering when Monochrome Mode is enabled.

### 5. Mindful Launch Delay & Floating In-App Progress HUD
- **Floating Progress Bar HUD**: Crisp pure-black capsule positioned cleanly below the system status bar inside active apps (`elapsed / target` timer + `ClipDrawable` white fill bar), resilient against keyboard/system popups, with a toggle to show across **all downloaded apps** or selected monitored apps only.
- **Live Launch Delay Dialog**: Opening monitored distracting apps displays a rounded pure-black modal (`"Are you sure you want to open <App Name>?"`) with a white border, animated countdown ring, and white-outlined **CLOSE** pill button that returns Home.
- **Configurable "When time is over" Actions**: **Mindful extension delay**, **Exit and block for [X] min**, or **Only remind**.

### 6. Block Now (`1h` to `30d`) & Blocking Schedules
- **Flexible Detox Slider**: Lock selected apps for `1h`, `2h`, `4h`, `8h`, `12h`, `24h`, `2d`, `3d`, `5d`, `7d`, `10d`, `14d`, `21d`, or `30d` while viewing your 7-day screen time per app.
- **SLIDE TO BLOCK**: Deliberate horizontal pill-slider control with removable selected-app chips and *"Other apps you may want to block"* suggestions.
- **"Ouch!" Full-Screen Intercept**: Trying to open a blocked app immediately displays a pitch-black screen with `"Ouch!"`, your detox message, a **CLOSE** pill button, and `"Blocked until <time/date>."`.
- **Recurring Blocking Schedules**: Toggleable schedule cards with start/end times, `M T W T F S S` day selectors, custom creation (`+`), and built-in presets (*Mindful morning* & *No screen evening*).

### 7. Short Videos / Reels Blocker
- **Master & Per-Platform Toggles**: Toggle short-video protection globally or individually for **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight**.
- **Full-Tree On-Device Detection**: Precision Mode scans view IDs, selected tabs, window classes, and async tab transitions locally—immediately pressing Back and showing a dark floating banner: *"Short videos blocked by Minimalistic Craft Launcher"*.

### 8. Screen Time, Notification Filter & Monochrome Mode
- **Screen Time & Usage Trends**: Daily trends line chart (`Total` / `Productivity` / `Other apps` + `% change vs past 24h`), `Today / 7d / 30d` top apps breakdown, and **Productivity vs. other apps** semi-circle gauge.
- **Calm Notification Filter**: Two-tab local SQLite inbox (**FILTERED NOTIFICATIONS** & **SETTINGS**) with ongoing summary toggle and per-app filtering.
- **Monochrome Mode**: Full Material `ColorScheme` zero-saturation conversion across themes, dialogs, sheets, charts, and embedded Android `AppWidget`s, plus a 1-tap shortcut to system Color Correction settings.

---

## Screenshots / Preview

| Home Screen (Battery & Habit Rings) | App Drawer & A–Z Rail | Floating HUD & Detox Intercept |
| :---: | :---: | :---: |
| ![Home Screen](assets/screenshots/home_screen.png) | ![App Drawer](assets/screenshots/app_drawer.png) | ![Floating HUD & Mindful Delay](assets/screenshots/search.png) |

| Block Now & Usage Trends | Onboarding & Minimalist Settings |
| :---: | :---: |
| ![Wellbeing & Analytics](assets/screenshots/wellbeing_analytics.png) | ![Settings Menu](assets/screenshots/settings.png) |

---

## Local Permissions Required (100% Offline)

Every permission is optional during launcher basics and used **strictly on-device**. Minimalistic Craft Launcher declares **no network permissions**.

| Permission / Service | Why It Is Used | Stored / Processed Where |
| :--- | :--- | :--- |
| **`PACKAGE_USAGE_STATS`** *(Usage Access)* | Powers **Screen Time & Usage Trends** (Today / 7d / 30d breakdown & trends chart). | On-device `UsageStatsManager` queries only |
| **`SYSTEM_ALERT_WINDOW`** *(Display Over Other Apps)* | Renders the **Floating Progress HUD**, **Mindful Launch Delay** dialog, and **"Ouch!"** intercept overlays above other apps. | Local UI overlay (`WindowManager`) |
| **`BIND_ACCESSIBILITY_SERVICE`** *(Precision Mode)* | Detects foreground apps for timers/blocks, detects Shorts/Reels views across windows, and enables Double-Tap to Lock. | Strictly in-memory on-device event inspection |
| **`BIND_NOTIFICATION_LISTENER_SERVICE`** | Intercepts and holds notifications from selected apps inside the calm **Notification Filter** tab. | Local SQLite DB (`craft_filtered_notifications.db`) |
| **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** | Keeps schedules, timers, floating HUD, and Precision Mode reliable without background killing. | Android Power Manager policy |
| **`POST_NOTIFICATIONS`**, **`EXPAND_STATUS_BAR`**, **`REQUEST_DELETE_PACKAGES`** | Displays optional active filter summary notification, pulls down the notification shade on swipe, and uninstalls user apps. | Local Android system APIs |

---

## Download & Installation Guide

You can install Minimalistic Craft Launcher directly on any phone or tablet running **Android 8.0 (Oreo / API 26)** or newer.

### Step 1: Download the v2.1.0 APK
1. Open the **[v2.1.0 Release page](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/tag/v2.1.0)** on your Android device (or browse **[All Releases](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases)**).
2. Download **`Minimalistic-Craft-Launcher-v2.1.0-debug.apk`** from the Assets section.

### Step 2: Allow "Install from Unknown Sources"
1. Tap the downloaded `.apk` file in your browser downloads or **Files** app.
2. When Android prompts *"For your security, your phone currently isn't allowed to install unknown apps from this source"*, tap **Settings** and toggle on **Allow from this source**, then press Back.

### Step 3: Install & Complete Onboarding
1. Tap **Install**, then open **Minimalistic Craft Launcher**.
2. Walk through the **Setup & Permissions** flow (especially **Precision Mode** and **Display Over Other Apps** for the Floating Progress HUD, Mindful Delay, and Shorts/Reels blocker).

### Step 4: Set as Your Default Launcher
1. Open your device **Settings → Apps → Default apps → Home app** (or tap **SET DEFAULT LAUNCHER** on the Home Screen) and select **Minimalistic Craft Launcher**.
2. Explore **Settings → Home screen**, **Gestures**, **Habit tracker & ring**, and **Home widgets & live cards** to customize clock styles, rings, gestures, and widgets.

---

## Build from Source

### Prerequisites
- **JDK 17** (with Gradle Java toolchain configured to 17)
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
The compiled installable APK is generated at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 4. Install on a Connected Device (via `adb`)
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Project Architecture

Built with clean **MVVM**, **Kotlin Coroutines**, **Jetpack Compose Material 3**, **Jetpack DataStore**, **`AppWidgetHost`**, and **local SQLite**:

```text
app/src/main/kotlin/com/minimalistic/craftlauncher/
├── MainActivity.kt                               # Edge-to-edge host Activity & Intent/Home dispatcher
├── data/
│   ├── local/
│   │   └── NotificationDbHelper.kt               # Local SQLite database for Notification Filter inbox
│   ├── model/
│   │   ├── AppInfo.kt                            # Installed app metadata, install timestamps & categories
│   │   ├── LauncherPreferences.kt                # Themes, clock styles, rings, gestures, habits & widgets
│   │   └── WellbeingModels.kt                    # Gestures, habits, widgets, schedules, usage analytics
│   └── repository/
│       ├── AppsRepository.kt                     # App query/launch/shortcut/AI-assistant contract
│       ├── PackageManagerAppsRepository.kt       # Offline PackageManager + install/uninstall receiver
│       ├── PreferencesRepository.kt              # Offline preferences persistence contract
│       ├── DataStorePreferencesRepository.kt     # Jetpack DataStore + LocalRecordsCodec implementation
│       ├── UsageStatsRepository.kt               # On-device UsageStats & permission status contract
│       └── AndroidUsageStatsRepository.kt        # Local UsageStatsManager analytics & intent helpers
├── service/
│   ├── WellbeingRuntimeState.kt                  # Shared in-memory runtime bridge for services & UI
│   ├── MindfulOverlayManager.kt                  # WindowManager HUD capsule, delay modal & "Ouch!" screen
│   ├── CraftAccessibilityService.kt              # Precision Mode: foreground HUD, Shorts/Reels, screen lock
│   └── CraftNotificationListenerService.kt       # Local notification interception & ongoing summary notice
├── ui/
│   ├── LauncherApp.kt                            # Vertical drawer, monochrome theme/layer, widget lifecycle
│   ├── blocking/
│   │   ├── BlockNowScreen.kt                     # 1h–30d detox slider & SLIDE TO BLOCK control
│   │   ├── BlockedInterceptScreen.kt             # Pure-black "Ouch!" blocked intercept screen
│   │   └── BlockingSchedulesScreen.kt            # Toggleable & custom M–S recurring blocking schedules
│   ├── components/
│   │   ├── MinimalComponents.kt                  # Pure-black cards, switches, pills & minimal top bars
│   │   └── AppOptionsBottomSheet.kt              # Long-press Pin/Unpin, Block now, App Info & Uninstall
│   ├── drawer/
│   │   └── AppDrawerSheet.kt                     # Bottom-up Search bar, Recently Installed, A–Z fast rail
│   ├── habits/
│   │   └── HabitTrackerScreen.kt                 # Multi-day habit goals, check-in & Home ring selector
│   ├── home/
│   │   └── HomeScreen.kt                         # 6 clocks, Battery/Day/Habit ring, favorites & widgets
│   ├── launcher/
│   │   ├── LauncherUiState.kt                    # Immutable UI & sub-screen navigation state
│   │   └── LauncherViewModel.kt                  # 4-way gestures, backstack, habits, widgets & wellbeing
│   ├── mindful/
│   │   ├── MindfulDelayScreen.kt                 # Reminder toggles, floating HUD scope & app filters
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
│   │   └── SettingsScreen.kt                     # Monochrome, clock/ring settings, 4-way gestures & More
│   ├── theme/
│   │   ├── Color.kt                              # Pure OLED Black, Dark Slate & Warm Paper color schemes
│   │   ├── Theme.kt                              # Material 3 theming + ColorScheme monochrome desaturation
│   │   └── Type.kt                               # Scalable typography across Sans Serif / Monospace / Serif
│   └── widgets/
│       └── HomeWidgetsScreen.kt                  # Craft built-in live cards & Android AppWidgetHost picker
└── util/
    ├── AppWidgetHostManager.kt                   # Local Android AppWidgetHost & AppWidgetManager helper
    ├── LauncherUtils.kt                          # Search ranking, clocks, day-remaining & block schedules
    └── LocalRecordsCodec.kt                      # Deterministic local codec for gestures, habits & widgets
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
