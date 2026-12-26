**Minimalistic Craft Launcher v2.2.0** delivers responsive center-screen gestures, smoother animations, persistent anti-cheat in-app timers with a frameless top-line HUD, a 1–3650d Goal Tracker dot matrix, simultaneous concentric Home rings, Snake charging animations, custom themes + 4K wallpaper with iOS-style frosted glass blur, resizable Home widgets, and optional drawer app icons—all **100% offline** with zero `INTERNET` permissions.

### What's Fixed & New in v2.2.0
- **Center-Wide Responsive Swipes & Smooth Motion**: Fixed vertical swipe-up/swipe-down detection so gestures work seamlessly anywhere on the Home screen (including exact center over favorite apps), paired with smooth spring animations and depth parallax across Drawer and Settings transitions.
- **Anti-Cheat Persistent Timers & Frameless Line HUD**:
  - Replaced the bulky floating capsule with an ultra-thin **`3dp` crisp white edge line** below the status bar with a smooth black advancing fill bar and a right-corner reverse countdown timer.
  - Session timers now persist locally in `SharedPreferences` across Recents switching or closing/reopening before limit expiry, automatically exiting and locking apps when reached before resetting.
  - Added configurable **Daily Heavy-Use Warnings** (`Off` to `120m`).
- **Goal Tracker (1–3650d), Dot Matrix & Simultaneous Multi-Rings**:
  - Renamed Habit Tracker to **Goal Tracker**, supporting fixed custom durations up to **3,650 days** (with a 1-tap `365d` 1-year preset) and an automatic calendar **Dot Matrix** where elapsed days dim cleanly as time progresses.
  - Shows an inline **"Oh, you messed up!"** alert when today's goal remains uncompleted.
  - Independently enable **Battery level**, **Day remaining**, and **Goal countdown** concentric rings **at the same time** alongside optional Home Goal dots.
- **Custom Charging Animations (Snake & Dots)**: Choose **Snake & dots** (an undulating snake eating glowing dots clockwise around the outer ring), **Orbital arc**, **Pulse wave**, **Spark stream**, or **Static**.
- **Optional App Icons in App Drawer**: Added a top-level **Show app icons in drawer** toggle in Settings & Home Settings to display line-by-line app icons beside labels or pure text labels cleanly.
- **Custom Colors, 4K Wallpaper & Frosted Glass Effect**: Added **Minimal Gray**, **Soft Forest Green**, and full **Custom Color (BG & Accent RGB sliders)** themes, plus an offline **4K Wallpaper Picker** with toggleable **Glass effect** (`Modifier.blur` frosted cards, drawer, sheets & settings).
- **Resizable Home Widgets & Screen Usage Today**: Long-press any Craft or native Android widget on Home (or use **Widgets & resizing**) to switch between **Small**, **Medium**, and **Large**, including full-day **Screen Usage Today** bars.
- **AI-Free 4-Way Gestures**: Removed AI assistant shortcut clutter from Gestures while keeping Up, Down, Left, Right, and Double-Tap completely customizable.

### Install on Android (API 26+)
1. Download **`Minimalistic-Craft-Launcher-v2.2.0-debug.apk`** below.
2. Allow **Install from unknown sources** when prompted by Android.
3. Install, set **Minimalistic Craft Launcher** as your default Home app, and customize your rings, Goal Tracker, wallpaper glass effect, drawer icons, and mindful timers in **Settings**.
