**Minimalistic Craft Launcher v2.3.0** introduces genuine circular-dot matrix typography (`NothingDot`), default **Aurora Dark / Aurora Light** live/static prism themes alongside **Pure Black OLED**, zero Home bleed-through behind frosted Drawer/Settings surfaces, a circular **Camera Punch-Hole Hub**, a single clean progressive clock ring across 4 closed capsule/circle shapes, selected-apps-only floating bars in 4 styles, precision **YouTube Shorts / Reels** separation (`ShortVideoDetector`), directional finger-tracking drawer slides, free-drag resizable widgets, lock screen wallpaper sync, and offline system grayscale guidance—all **100% offline** with zero `INTERNET` permissions.

### What's Fixed & New in v2.3.0
- **Genuine `NothingDot` Font & Switchable Typography**: Bundled circular dot-matrix `nothing_dot.ttf` (`NothingDotFontFamily`) as default alongside Sans Serif, Monospace, Condensed, and Light typography with font-size scaling (`Small` to `Extra Large`).
- **Aurora Dark / Light, Pure Black OLED & Liquid Glass Blur**:
  - Added **Aurora Dark** (default) and **Aurora Light** wallpapers with an optional live motion toggle, keeping **Pure Black OLED** and **Custom 4K Photo + Accent Tint** presets intact.
  - Added an adjustable **Liquid Glass Blur (`0%–100%`)** slider and cleanly faded out the Home foreground layer whenever the Drawer or Settings are open (`zero Home bleed-through`).
- **Circular Punch-Hole Camera Hub**: Added an interactive circular punch-hole status ring (`Always`, `Auto-Hide 5s`, or `Hidden`) that expands on tap into a crisp pill card showing battery level, active mindful timer, and filtered notifications—zero rectangular notch cutouts.
- **Single Progressive Clock Ring & Separate Spacious Dot Matrix**:
  - Unified the clock indicator into a single clean clockwise progressive ring (**Battery %**, **24h Day Remaining**, **Day/Night Cycle**, or **Goal %**) with **4 closed ring shapes**: **Circle**, **Slim Horizontal Capsule**, **Smooth Oval**, and **Wide Stadium**.
  - Added clean **Breathing Glow**, **Clean Orbit**, and **Static** charging effects.
  - Separated **Goal (`1–3650d`)**, **Year (`365d`)**, and **24h Day** progress into spacious independent dot-matrix cards with accountability nudges.
- **Directional Finger-Tracking Swipes & Dual Drawer Styles**:
  - Center-screen swipes smoothly pull the App Drawer live from **Bottom**, **Left**, or **Right** matching your gesture setting.
  - Moved the Settings gear cleanly beside the top Search bar, preserved **Old Classic Pure Text**, and added **List + Icons** and **3 / 4 / 5-Column Grid** layouts with an icon-size slider (`22dp–52dp`) inside **Home screen & drawer** settings.
- **Selected-Apps-Only Floating Bar (4 Styles) & Fixed Shorts/Reels Blocker**:
  - Scoped the Floating Progress Bar strictly to apps monitored in **Mindful Delay** with **4 styles** (`Slim Edge Line`, `Corner Pill`, `Segmented Blocks`, `Minimal Horizon Fade`) and persistent timers across Recents.
  - Rebuilt Shorts/Reels detection (`ShortVideoDetector`) so regular long YouTube videos (even with the `Remix` button visible) and Home carousels remain unobstructed while active Shorts/Reels tabs are blocked (`"Short videos blocked by Minimalistic Craft Launcher"`).
- **Free-Drag Resizable Widgets, Lock Screen Sync & Grayscale Assist**: Resize Home widgets freely via corner drag handles (`55%–100%` W × `72–340dp` H), sync launcher wallpapers to the Lock Screen (`SET_WALLPAPER` / `FLAG_LOCK`), and toggle Monochrome mode with optional ADB `WRITE_SECURE_SETTINGS` / Color Correction setup.

### Install on Android (API 26+)
1. Download **`Minimalistic-Craft-Launcher-v2.3.0-debug.apk`** below.
2. Allow **Install from unknown sources** when prompted by Android.
3. Install, set **Minimalistic Craft Launcher** as your default Home app, and verify zero network permissions anytime via `aapt2 dump permissions`.

**Developed by Aryan Singh ([@iaryansingh9](https://github.com/iaryansingh9))**
