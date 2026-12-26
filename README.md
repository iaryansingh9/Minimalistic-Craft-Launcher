# Minimalistic Craft Launcher

<p align="center">
  <strong>A calm, pure-black OLED, 100% offline Android Launcher & Digital Wellbeing suite built with Kotlin, Jetpack Compose, and Material 3.</strong>
</p>

<p align="center">
  <img alt="Version 2.0.0" src="https://img.shields.io/badge/Release-v2.0.0-000000?style=flat-square&logoColor=white" />
  <img alt="Android API 26+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1C1C1C?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-1C1C1C?style=flat-square" />
  <img alt="Offline First" src="https://img.shields.io/badge/Network-100%25%20Offline-1C1C1C?style=flat-square" />
  <img alt="Local Storage" src="https://img.shields.io/badge/Storage-DataStore%20%2B%20SQLite-1C1C1C?style=flat-square" />
</p>

---

## About the App

**Minimalistic Craft Launcher** is a Minimalist Phone-inspired Android home screen and digital-wellbeing companion engineered to reduce compulsive phone habits while keeping your data strictly on your device.

Rendered in a crisp **pure pitch-black (`#000000`) OLED palette** with high-contrast white (`#FFFFFF`) typography and outlined pill controls, it removes colorful icon grids, news feeds, ads, and telemetry. Beyond replacing your Home screen, v2.0.0 adds a complete **offline digital-wellbeing toolkit**—including a **Mindful Launch Delay** pause overlay, **1h–30d App Blocking** with recurring schedules, **YouTube Shorts & Instagram Reels blocking**, local **Screen Time analytics**, and a **Notification Filter** inbox—without ever requesting the `INTERNET` permission.

### Who Is It For?
- **Minimalists seeking intentional screen time** who want text-only favorites, mindful launch friction, and short-form video protection.
- **Privacy-conscious users** who refuse cloud sync, accounts, or analytics—even for Accessibility and Notification features.
- **AMOLED / battery-conscious users** who appreciate true `#000000` pixel-off styling, optional **Monochrome mode**, and zero background network activity.

---

## Key Features

### 1. Minimalist OLED Home Screen & Gestures
- **Circular Ring Arc Clock & Date**: Top-center minimalist digital time and formatted date (e.g., `11:47` · `Saturday, 26th December`) framed inside a thin circular arc, with optional live **Charging animation**.
- **Text-Only Pinned Favorites**: Middle-left list of favorite apps in clean plain white typography (zero icons, zero visual noise).
- **Corner Quick Shortcuts**: Bottom-left **Phone dialer** shortcut and bottom-right **Camera** shortcut (plus customizable Dialer, Camera, and Alarm apps in Settings).
- **Fast Gesture Navigation**:
  - **Swipe left or right** anywhere on the Home Screen to open the App Drawer.
  - **Swipe up** to open instant App Search or jump straight to your chosen app.
  - **Swipe down** to expand the Android notification shade.
  - **Double-tap** empty space on the Home Screen to lock the phone (when Precision Mode is enabled).

### 2. Text-Only App Drawer & Instant Local Search
- **Top Search Bar**: Clean underline search field with magnifying-glass icon, prefix-first local ranking, and keyboard Go/Search quick launch.
- **Recently Installed Section**: Dedicated top group separated by a crisp hairline divider so new installs stay easy to find.
- **Alphabetical List & A–Z Index Rail**: Fast one-thumb vertical `A–Z` scrubber on the right edge plus a bottom-right **Settings** gear button.
- **Long-Press Quick Menu**: Long-press any app to **Pin / Unpin to Home Screen**, trigger **Block now**, open system **App Info**, or **Uninstall** cleanly.

### 3. Guided Onboarding & Local Permissions Setup
- Interactive 5-step checklist with connected circular indicators and checkmarks guiding optional local permissions:
  1. **Usage Access** (`PACKAGE_USAGE_STATS`)
  2. **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`)
  3. **Precision Mode** (on-device `AccessibilityService`)
  4. **Notification Filter** (`NotificationListenerService`)
  5. **Ignore Battery Optimization** (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)

### 4. Mindful Launch Delay & In-App Time Reminder
- **Live Launch Delay Dialog**: Opening monitored apps displays a rounded pure-black modal (`"Are you sure you want to open <App Name>?"`) with a thin white border, an animated circular countdown ring, and a white-outlined **CLOSE** pill button that returns Home.
- **In-App Timer & Floating Progress Bar**: Tracks active session duration and monitors reminder intervals.
- **Configurable "When time is over" Actions**:
  - **Mindful extension delay**
  - **Exit and block for [X] min**
  - **Only remind**
- **Per-App Search & Toggles**: Easily choose which distracting apps trigger launch friction and reminders.

### 5. Block Now (`1h` to `30d`) & Blocking Schedules
- **Flexible Detox Slider**: Lock selected apps for `1h`, `2h`, `4h`, `8h`, `12h`, `24h`, `2d`, `3d`, `5d`, `7d`, `10d`, `14d`, `21d`, or `30d` while viewing your 7-day time spent on each app.
- **SLIDE TO BLOCK**: Deliberate horizontal pill-slider control to activate focus locks, with removable selected-app chips and *"Other apps you may want to block"* suggestions.
- **"Ouch!" Full-Screen Intercept**: Trying to open a blocked app immediately displays a pitch-black screen with `"Ouch!"`, a reminder of your digital detox commitment, a **CLOSE** pill button, and the exact `"Blocked until <time/date>."` timestamp.
- **Recurring Blocking Schedules**: Toggleable schedule cards with start/end times, `M T W T F S S` day selectors, custom creation (`+` button), and built-in presets (*Mindful morning* & *No screen evening*).

### 6. Short Videos / Reels Blocker
- **Master & Per-Platform Toggles**: Enable or disable short-video protection globally or individually for **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight**.
- **Automatic Interception**: When Precision Mode detects Reels or Shorts player views/tabs, it triggers an immediate back navigation and displays a dark floating banner: *"Short videos blocked by Minimalistic Craft Launcher"*.

### 7. Screen Time & Usage Trends
- **Usage Trends Line Chart**: Daily usage curve with **Total**, **Productivity**, and **Other apps** filter tabs plus `% change vs past 24h`.
- **Most Used Apps Breakdown**: Switch between **Today**, **7d**, and **30d** intervals.
- **Productivity vs. Other Apps Gauge**: Semi-circle arc gauge visualizing focused vs. other usage, alongside quick-action cards linking to **Blocking Schedules** and **Notification Filter**.

### 8. Notification Filter & Structured Settings
- **Calm Local Notification Inbox**: Two-tab layout (**FILTERED NOTIFICATIONS** & **SETTINGS**) with an optional ongoing active summary notification, per-app filter checkboxes, and local SQLite persistence (`craft_filtered_notifications.db`).
- **Complete Settings Organization**:
  - Quick links to **In-app time reminder**, **Block now**, **Blocking schedules**, **Notification filter**, **Monochrome mode** (global grayscale filter), **Block opening short videos**, **Screen time & usage trends**, and **Setup & permissions**.
  - Expandable **Home screen** *(Phone dialer shortcut, Camera shortcut, Alarm clock shortcut, Time format, Date format dialog, Charging animation, Hidden apps, Automatically open keyboard)*.
  - Expandable **Display** *(Color theme: Pure OLED Black / Dark Slate / Warm Paper / System Default, Font size: Small / Medium / Large / Extra large, Font: Sans Serif / Monospace / Serif, Matching lock screen background)*.
  - Expandable **Gestures** *(Swipe up app chooser, Swipe down for notifications, Double-tap to lock)*.
  - Expandable **More** *(About, Exit launcher, Device settings, Reset all preferences)*.

---

## Screenshots / Preview

| Home Screen (OLED Black) | App Drawer & A–Z Rail | Instant Search & Long-Press |
| :---: | :---: | :---: |
| ![Home Screen](assets/screenshots/home_screen.png) | ![App Drawer](assets/screenshots/app_drawer.png) | ![Search & Options](assets/screenshots/search.png) |

| Digital Wellbeing & Screen Time | Minimalist Settings Menu |
| :---: | :---: |
| ![Wellbeing & Analytics](assets/screenshots/wellbeing_analytics.png) | ![Settings Menu](assets/screenshots/settings.png) |

---

## Local Permissions Required (100% Offline)

Every permission is optional during launcher basics and used **strictly on-device**. Minimalistic Craft Launcher declares **no network permissions**.

| Permission / Service | Why It Is Used | Stored / Processed Where |
| :--- | :--- | :--- |
| **`PACKAGE_USAGE_STATS`** *(Usage Access)* | Powers **Screen Time & Usage Trends** (Today / 7d / 30d breakdown & trends chart). | On-device `UsageStatsManager` queries only |
| **`SYSTEM_ALERT_WINDOW`** *(Display Over Other Apps)* | Renders the **Mindful Launch Delay** dialog, **Floating Progress Bar**, and **"Ouch!"** intercept overlays above other apps. | Local UI overlay (`WindowManager`) |
| **`BIND_ACCESSIBILITY_SERVICE`** *(Precision Mode)* | Detects foreground app opens for launch delays & blocks, spots Shorts/Reels views to navigate back, and supports Double-Tap to Lock. | Strictly in-memory on-device event inspection |
| **`BIND_NOTIFICATION_LISTENER_SERVICE`** | Intercepts and holds notifications from selected apps inside the calm **Notification Filter** tab. | Local SQLite DB (`craft_filtered_notifications.db`) |
| **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** | Keeps schedules, timers, and Precision Mode reliable without background killing. | Android Power Manager policy |
| **`POST_NOTIFICATIONS`**, **`EXPAND_STATUS_BAR`**, **`REQUEST_DELETE_PACKAGES`** | Shows the optional active filter summary notification, supports swipe-down notification shade expansion, and allows uninstalling apps from the long-press menu. | Local Android system APIs |

---

## Download & Installation Guide

You can install Minimalistic Craft Launcher directly on any phone or tablet running **Android 8.0 (Oreo / API 26)** or newer.

### Step 1: Download the v2.0.0 APK
1. Open the **[v2.0.0 Release page](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases/tag/v2.0.0)** on your Android device (or browse **[All Releases](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases)**).
2. Download **`Minimalistic-Craft-Launcher-v2.0.0-debug.apk`** from the Assets section.

### Step 2: Allow "Install from Unknown Sources"
1. Tap the downloaded `.apk` file in your browser downloads or **Files** app.
2. When Android prompts *"For your security, your phone currently isn't allowed to install unknown apps from this source"*, tap **Settings** and toggle on **Allow from this source**, then press Back.

### Step 3: Install & Complete Onboarding
1. Tap **Install**, then open **Minimalistic Craft Launcher**.
2. Walk through the **Setup & Permissions** flow (or skip and configure them later from **Settings → Setup & permissions**).

### Step 4: Set as Your Default Launcher
1. Open your device **Settings → Apps → Default apps → Home app** (or use **Minimalistic Craft Launcher Settings → More → Exit launcher** to open the system Home chooser) and select **Minimalistic Craft Launcher**.
2. *(Optional)* Long-press apps in the App Drawer and select **Pin to Home Screen** to curate your Home Screen list.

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

Built with clean **MVVM**, **Kotlin Coroutines**, **Jetpack Compose Material 3**, **Jetpack DataStore**, and **local SQLite**:

```text
app/src/main/kotlin/com/minimalistic/craftlauncher/
├── MainActivity.kt                               # Edge-to-edge host Activity & Intent/Home dispatcher
├── data/
│   ├── local/
│   │   └── NotificationDbHelper.kt               # Local SQLite database for Notification Filter inbox
│   ├── model/
│   │   ├── AppInfo.kt                            # Installed app metadata, install timestamps & categories
│   │   ├── LauncherPreferences.kt                # Theme, typography, shortcuts, gestures & wellbeing prefs
│   │   └── WellbeingModels.kt                    # Schedules, blocks, notifications, permissions & usage stats
│   └── repository/
│       ├── AppsRepository.kt                     # App query/launch/shortcut contract
│       ├── PackageManagerAppsRepository.kt       # Offline PackageManager + install/uninstall receiver
│       ├── PreferencesRepository.kt              # Offline preferences persistence contract
│       ├── DataStorePreferencesRepository.kt     # Jetpack DataStore + LocalRecordsCodec implementation
│       ├── UsageStatsRepository.kt               # On-device UsageStats & permission status contract
│       └── AndroidUsageStatsRepository.kt        # Local UsageStatsManager analytics & intent helpers
├── service/
│   ├── WellbeingRuntimeState.kt                  # Shared in-memory runtime bridge for services & UI
│   ├── MindfulOverlayManager.kt                  # WindowManager overlays (delay prompt, floating bar, "Ouch!")
│   ├── CraftAccessibilityService.kt              # Precision Mode: app detect, Shorts/Reels blocker, screen lock
│   └── CraftNotificationListenerService.kt       # Local notification interception & ongoing summary notice
├── ui/
│   ├── LauncherApp.kt                            # Root coordinator, Monochrome ColorMatrix & navigation
│   ├── blocking/
│   │   ├── BlockNowScreen.kt                     # 1h–30d detox slider & SLIDE TO BLOCK control
│   │   ├── BlockedInterceptScreen.kt             # Pure-black "Ouch!" blocked intercept screen
│   │   └── BlockingSchedulesScreen.kt            # Toggleable & custom M–S recurring blocking schedules
│   ├── components/
│   │   ├── MinimalComponents.kt                  # Pure-black cards, switches, pills & minimal top bars
│   │   └── AppOptionsBottomSheet.kt              # Long-press Pin/Unpin, Block now, App Info & Uninstall
│   ├── drawer/
│   │   └── AppDrawerSheet.kt                     # Search bar, Recently Installed, text list & A–Z scrubber
│   ├── home/
│   │   └── HomeScreen.kt                         # Circular clock arc, text favorites, shortcuts & gestures
│   ├── launcher/
│   │   ├── LauncherUiState.kt                    # Immutable UI & sub-screen navigation state
│   │   └── LauncherViewModel.kt                  # Coroutines ViewModel coordinating local repositories
│   ├── mindful/
│   │   ├── MindfulDelayScreen.kt                 # Reminder settings, "When time is over" & app toggles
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
│   │   └── SettingsScreen.kt                     # Monochrome toggle + expandable Home/Display/Gestures/More
│   └── theme/
│       ├── Color.kt                              # Pure OLED Black, Dark Slate & Warm Paper color schemes
│       ├── Theme.kt                              # Material 3 theming & transparent system bar polarity
│       └── Type.kt                               # Scalable typography across Sans Serif / Monospace / Serif
└── util/
    ├── LauncherUtils.kt                          # Search ranking, recently installed, clock, block schedules
    └── LocalRecordsCodec.kt                      # Deterministic local serialization for DataStore persistence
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
