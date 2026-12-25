# Minimalistic Craft Launcher

<p align="center">
  <strong>A lightweight, distraction-free, 100% offline Android Launcher built with Kotlin, Jetpack Compose, and Material 3.</strong>
</p>

<p align="center">
  <img alt="Android API 26+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-2F5D4B?style=flat-square" />
  <img alt="Kotlin & Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-2F5D4B?style=flat-square" />
  <img alt="Offline First" src="https://img.shields.io/badge/Network-100%25%20Offline-2F5D4B?style=flat-square" />
  <img alt="No Cloud" src="https://img.shields.io/badge/Storage-Local%20DataStore-2F5D4B?style=flat-square" />
</p>

---

## About the App

**Minimalistic Craft Launcher** is a calm, fast, privacy-first Android home screen replacement designed for people who want their phone to feel intentional instead of noisy.

Built from the ground up with **Kotlin**, **Jetpack Compose**, and **Material 3**, it strips away ads, feeds, news cards, telemetry, and background clutter. Whether you are practicing digital minimalism, reviving an older Android phone, or simply want an ultra-clean launcher that never phones home, Minimalistic Craft Launcher puts only your essential tools and favorite apps front and center.

### Who Is It For?
- **Digital minimalists** looking for a distraction-free home screen without algorithmic feeds or clutter.
- **Privacy-conscious users** who want a launcher with **zero internet permissions**, zero analytics, and zero cloud accounts.
- **Speed & battery seekers** who prefer a tiny, responsive APK backed by local `PackageManager` queries and `Jetpack DataStore`.

---

## Key Features

- **100% Offline & Zero Network Permissions**: Does not request `INTERNET` or any network permissions in `AndroidManifest.xml`. Everything runs strictly on your device.
- **Clean, Distraction-Free Home Screen**:
  - Displays crisp real-time **time & date** (respecting system 12-hour / 24-hour settings, or customizable in Settings, with tap shortcuts to your Clock and Calendar apps).
  - **Quick-Access Dock** at the bottom for your favorite pinned apps, with optional app labels.
- **Smooth Swipe-Up App Drawer**:
  - Drag upward anywhere on the home screen (or tap the **Swipe up for apps** pill) with spring-animated transitions.
  - Drag down from the top or press Back/Home to return smoothly to the home screen.
  - **Alphabetical Grid & A–Z Index Rail** for rapid one-thumb scrubbing across all installed apps.
- **Instant Local Search**:
  - Real-time local filtering at the top of the App Drawer as you type (prefix matches prioritized ahead of substring matches).
  - Press the keyboard **Search / Go** key to launch the top matching app immediately.
- **Long-Press Quick Actions**:
  - Long-press any app in the App Drawer or Home Dock to open quick options:
    - **Pin / Unpin to Home Screen**
    - **App Info** (system details page)
    - **Uninstall** (directly triggers Android's package uninstaller for user apps)
- **Local Customization & Themes**:
  - **Theme Mode**: Choose between **System Default**, **Light (Warm Paper)**, and **Dark (Obsidian Slate)**.
  - **Grid Columns**: Configure **3**, **4**, or **5** columns in the App Drawer.
  - **Clock & Dock Preferences**: Customize 12h/24h clock format, dock labels, and search auto-focus.
  - **100% Local Storage**: All settings and pinned app order are persisted offline using **Jetpack DataStore Preferences**.

---

## Screenshots / Preview

### Home Screen (Warm Paper Light & Obsidian Dark)
![Home Screen Preview](assets/screenshots/home_screen.png)

### App Drawer (Alphabetical Grid & A–Z Index)
![App Drawer Preview](assets/screenshots/app_drawer.png)

### Instant Local Search & Long-Press Quick Options
![Search and Quick Actions Preview](assets/screenshots/search.png)

### Offline Settings & Local Preferences
![Settings Preview](assets/screenshots/settings.png)

---

## Download & Installation Guide

You can install Minimalistic Craft Launcher directly on any Android device running **Android 8.0 (Oreo / API 26)** or newer using the pre-built APK from GitHub Releases.

### Step 1: Download the APK
1. Open the **[Releases page](https://github.com/iaryansingh9/Minimalistic-Craft-Launcher/releases)** on your Android phone (or transfer the file from your computer).
2. Under the latest release (**`v1.0.0`**), tap **`Minimalistic-Craft-Launcher-v1.0.0-debug.apk`** to download it.

### Step 2: Allow "Install from Unknown Sources"
Because this app is installed outside the Google Play Store, Android will ask for permission to sideload it:
1. Tap the downloaded `.apk` file from your notification shade or **Files** app.
2. When prompted *"For your security, your phone currently isn't allowed to install unknown apps from this source"*, tap **Settings**.
3. Toggle on **Allow from this source**, then navigate back.

### Step 3: Install the App
1. Tap **Install** when Android displays the installation prompt.
2. Once finished, tap **Open** (or find **Minimalistic Craft Launcher** in your existing launcher).

### Step 4: Set as Your Default Launcher
1. Inside **Minimalistic Craft Launcher**, tap the **"Set as default"** pill at the top-left of the Home Screen (or open **Settings → System → Default Home App → Set Default**).
2. Select **Minimalistic Craft Launcher** when Android prompts you to choose your Home app.
3. *(Alternative method)* Open your device **Settings → Apps → Default apps → Home app** and choose **Minimalistic Craft Launcher**.

> **Tip:** Long-press any app in the App Drawer and tap **Pin to Home Screen** to add your favorite apps to the Home Dock!

---

## Build from Source

Developers can clone the repository and build the APK locally in a few commands.

### Prerequisites
- **JDK 17** (or newer, with Gradle toolchain set to 17)
- **Android SDK** with Platform API 36 & Build-Tools 36.0.0 (automatically provisioned by Gradle or Android Studio)
- **Android Studio** (Meerkat / Narwhal or newer) *or* command-line Gradle

### 1. Clone the Repository
```bash
git clone https://github.com/iaryansingh9/Minimalistic-Craft-Launcher.git
cd Minimalistic-Craft-Launcher
```

### 2. Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### 3. Build the Debug APK
```bash
./gradlew assembleDebug
```
The compiled installable APK will be output at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 4. Install Directly to a Connected Device (via `adb`)
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Project Architecture

The project follows a clean, lightweight **MVVM** architecture without third-party network or analytics dependencies:

```text
app/src/main/kotlin/com/minimalistic/craftlauncher/
├── MainActivity.kt                        # Edge-to-edge host Activity & Home button intent handler
├── data/
│   ├── model/
│   │   ├── AppInfo.kt                     # Immutable installed app model
│   │   └── LauncherPreferences.kt         # ThemeMode, ClockFormat & local preference model
│   └── repository/
│       ├── AppsRepository.kt              # Contract for querying & launching installed apps
│       ├── PackageManagerAppsRepository.kt# Offline PackageManager + BroadcastReceiver updates
│       ├── PreferencesRepository.kt       # Contract for local settings persistence
│       └── DataStorePreferencesRepository.kt # Jetpack DataStore Preferences implementation
├── ui/
│   ├── LauncherApp.kt                     # Root coordinator (gestures, spring drawer, back handling)
│   ├── components/
│   │   ├── AppIconImage.kt                # Cached async app icon composable
│   │   └── AppOptionsBottomSheet.kt       # Long-press Pin/Unpin, App Info & Uninstall sheet
│   ├── drawer/
│   │   └── AppDrawerSheet.kt              # Swipe-up App Drawer, Search Bar, Grid & A–Z rail
│   ├── home/
│   │   └── HomeScreen.kt                  # Clock/Date centerpiece & Quick-Access Dock
│   ├── launcher/
│   │   ├── LauncherUiState.kt             # Immutable screen state
│   │   └── LauncherViewModel.kt           # State management & repository coordination
│   ├── settings/
│   │   └── SettingsScreen.kt              # Theme, Grid, Clock, Default Home & Privacy UI
│   └── theme/
│       ├── Color.kt                       # Warm Paper Light & Obsidian Slate Dark palettes
│       ├── Theme.kt                       # Material 3 theme & system bar polarity
│       └── Type.kt                        # Tabular clock & clean sans-serif typography
└── util/
    ├── AppIconLoader.kt                   # LruCache-backed background icon decoder
    └── LauncherUtils.kt                   # Local search ranking, indexing & clock formatting
```

---

## Privacy Verification

To verify that **Minimalistic Craft Launcher** makes zero network requests:
1. Check `app/src/main/AndroidManifest.xml` — there is no `<uses-permission android:name="android.permission.INTERNET" />`.
2. Inspect the dependencies in `gradle/libs.versions.toml` — only official AndroidX (`Core`, `Lifecycle`, `Activity`, `Compose Material 3`, `DataStore Preferences`) libraries are used.

---

## License

This project is open source and available under the [MIT License](LICENSE).
