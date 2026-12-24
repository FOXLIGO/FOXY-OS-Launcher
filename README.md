# FOXY OS Launcher (`com.foxy.launcher`)

Ultra-lightweight native Android 5.1.1 (API 22) Home Launcher tailored for the **Allwinner A33** tablet (`AL-AX3-751S_V1.5`, 1024×600 @ 120 dpi landscape-primary, 512 MB RAM, FoxyKernel V5.1, SELinux Permissive).

## Features
- **Zero bloat:** Pure Java + standard Android framework Views only (no AndroidX, Compose, or WebView). Tiny APK and minimal RAM footprint.
- **Compact Single-Row Top Bar:**
  - `FOXY OS` title + live digital clock (`HH:mm`)
  - Live **Temp & Clock Pill** reading `thermal_zone0/temp`, `scaling_max_freq`, and `mali-utgard.0/dvfs/manual` every 3s while visible — tap to launch **Thermal Control** (`com.a33.thermalcontrol`)
  - Quick **Settings** button
- **4 Category Tabs:**
  - **Games** — auto-categorizes installed games/emulators + user-pinned apps
  - **Books** — auto-categorizes e-book/PDF readers + user-pinned apps
  - **PC Display** — auto-categorizes display/monitor/remote tools + built-in shortcut for Thermal Control
  - **All Apps** — alphabetical 5-column (landscape) / 3-column (portrait) grid
- **Long-Press Menu:** Pin/move apps to Games / Books / PC Display (persisted in `SharedPreferences`), reset to auto, open App Info, or Uninstall.
- **Live Package Updates:** Listens to `PACKAGE_ADDED` / `PACKAGE_REMOVED` / `PACKAGE_REPLACED` broadcasts so new or removed apps update instantly.

## Building
GitHub Actions (`.github/workflows/build-apk.yml`) compiles and zipaligns the unsigned release APK using Android SDK build tools (`aapt2`, `javac --release 8`, `d8`, `zipalign`). Sign locally with your release keystore (`keystore/` is excluded via `.gitignore`).
