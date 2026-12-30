**Minimalistic Craft Launcher v2.6.1** fixes local device search so Unified Search finds **PDFs, documents, File Manager folders, photos, videos, and audio** reliably and instantaneously across Android 8–16, backed by **All Files Access (`MANAGE_EXTERNAL_STORAGE`)**, cached storage indexing (`LocalFileSearchEngine`), multi-collection `MediaStore` fallback, `FileProvider` launching, and a built-in **Folder Explorer** dialog.

> [!IMPORTANT]
> **Google Play Protect & Permissions Setup:**
> - **Google Play Protect**: Tap **More details → Install anyway**, or temporarily pause *"Scan apps with Play Protect"* in **Play Store → Profile → Play Protect → Settings ⚙️** while installing the GitHub-hosted APK (verified 0 `INTERNET` permissions).
> - **File, PDF & Folder Search (`All Files Access`)**: On Android 11–16, allow **All files access** when prompted inside Search (or under **Settings → Navigation & Search → Search Files, Folders & Media**) so PDFs, Docs, Downloads, WhatsApp Documents, and Folders index directly alongside Photos & Videos.
> - **Android 13–15+ Restricted Settings**: For greyed-out **Usage Access** / **Precision Mode**, use **App Info → top-right `⋮` → Allow restricted settings** (guided 1-tap inside the app).

### What's Fixed in v2.6.1
- **Complete File, Folder, PDF, Photo & Video Search (`LocalFileSearchEngine`)**:
  - Scans shared storage volumes (`Download`, `Documents`, `Pictures`, `DCIM`, `Movies`, `Music`, user folders, and `Android/media/` WhatsApp Documents) while skipping `.thumbnails` and sandboxed `Android/data` / `Android/obb`, plus queries `Downloads`, `Files`, `Images`, `Video`, and `Audio` in `MediaStore` simultaneously.
  - Normalized multi-token search (e.g., `"tax 2026"` finds `Tax_Return_2026.pdf`), prioritizes exact matches & folders at the top, raises result limit from `6` to `18`, runs Contact / File / Shortcut searches concurrently, and invalidates/re-runs active search automatically on `ON_RESUME`.
- **Safe FileProvider Launch + In-App Folder Explorer (`FolderBrowserDialog`)**:
  - Added `androidx.core.content.FileProvider` (`file_paths.xml`) so matched PDFs, documents, photos, and videos open safely without `FileUriExposedException`, and tapping any matched **Folder** opens an in-app **Folder Explorer** listing nested subfolders & files plus an **OPEN IN FILES APP** action.

**Developed by AryanCraft ([@iaryansingh9](https://github.com/iaryansingh9))** · [Official Website](https://iaryansingh9.github.io/Minimalistic-Craft-Launcher/) · Free & Open Source (MIT License)
