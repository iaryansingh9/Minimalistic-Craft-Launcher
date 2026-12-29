**Minimalistic Craft Launcher v2.6.0** refines real-device usability with safe cutout-aware **Medium Circle** clock sizing (`196dp`), adjustable **Clock vertical position** (zero top frame clipping!), crystal-clear **Left/Right directional slide transitions** for both launcher drawers and launched apps, and an in-app **Android 13+ Restricted Settings walkthrough guide**.

> [!IMPORTANT]
> **Google Play Protect & Restricted Settings (Read Before Installing):**
> - **Google Play Protect**: Because this open-source APK is hosted on GitHub (not Play Store) and requests local **Usage Access / Accessibility ("Precision Mode")** with **zero `INTERNET` permissions**, Play Protect may show *"Unsafe app blocked"*. Tap **More details → Install anyway**, or temporarily turn **OFF** *"Scan apps with Play Protect"* in **Play Store → Profile → Play Protect → Settings ⚙️** during install.
> - **Android 13–15+ Restricted Settings**: If **Usage Access** or **Precision Mode** toggles appear greyed out, tap **Open App Info** inside our Setup / Settings guide → tap top-right **`⋮`** → **Allow restricted settings** → unlock with PIN/Fingerprint, then switch them ON.

### What's New in v2.6.0
- **Zero Top Clipping + Medium Clock Circle + Clock Vertical Position**:
  - Added `.displayCutoutPadding()`, generous safe top padding even when the status bar is hidden on Home, stroke padding on `Outline Bold`, and a **Clock vertical position (`0%–38%`)** slider in **Settings → Appearance** (default `8%`) so the clock stays comfortably inside the phone frame.
  - Resized `RingClockVisual` from oversized `276dp` down to a crisp **Medium Circle (`196dp`)** (`Medium Circle`, `Smooth Oval Halo`, `Slim Horizontal Capsule`, and `Wide Stadium`).
- **Clear Directional Swipe Animations (`←`, `→`, `↑`, `↓`)**:
  - Replaced confusing double arrows with crisp **`Swipe from Right (←)`**, **`Swipe from Left (→)`**, **`Swipe Up (↑)`**, and **`Swipe Down (↓)`** labels, boosted edge slide visibility (`initialAlpha = 0.88f`), and added matching Android `ActivityOptions` slide transitions (`slide_in_from_left` / `slide_in_from_right`) when launching external apps via gestures.
- **Built-in Android 13+ Restricted Settings Guide**:
  - Added inline help + interactive step-by-step **Allow Restricted Settings** walkthrough dialog with 1-tap **Open App Info (`⋮`)** right inside **Onboarding** and **Settings**.

### Install on Android (API 26+)
1. Download **`Minimalistic-Craft-Launcher-v2.6.0-debug.apk`** below.
2. Enable **Allow from this source** and allow via **Play Protect (More details → Install anyway)** or pause Play Protect scanning temporarily during installation.
3. Open **Minimalistic Craft Launcher**, unlock **Restricted settings** via **App Info → ⋮ → Allow restricted settings** if prompted, and set as default **Home app**. Verify zero `INTERNET` permissions anytime via `aapt2 dump permissions`.

**Developed by AryanCraft ([@iaryansingh9](https://github.com/iaryansingh9))** · [Official Website](https://iaryansingh9.github.io/Minimalistic-Craft-Launcher/) · Free & Open Source (MIT License)
