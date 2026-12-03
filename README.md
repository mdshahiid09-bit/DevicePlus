# Device Plus (`com.deviceplus.android`)

Device Plus is a native Android 14+ (API 34) device diagnostics, thermal monitoring, battery telemetry, storage analysis, and system utility application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **WorkManager**, and optional **Shizuku** integration.

## Key Features

### Standard Mode (No Root / No Shizuku Required)
- **Thermal & Cooling Center**: Real `BatteryManager` temperature, `PowerManager` thermal status & thermal headroom, accessible thermal zones, threshold alerts, and Room-backed thermal history.
- **Smart Cooling Engine**: Analyzes live thermal, battery, and memory pressure to recommend genuine supported actions (Battery Saver settings, Display brightness/timeout settings, App Usage settings, Do Not Disturb).
- **Battery Center**: Level, temperature, charging/discharging status, AC/USB/Wireless/Dock source, voltage (mV), health status, instant current (when exposed), and Battery Saver integration.
- **CPU & RAM Monitor**: Processor architecture, core count, ABI list, accessible frequencies/loadavg (or honest SELinux restriction notice), system-wide `ActivityManager` RAM vs. app-specific `Debug.MemoryInfo` PSS.
- **Gaming Center**: Discovers `CATEGORY_GAME` apps, tracks live session duration, battery delta, peak temperature, optional DND integration, and per-game profiles.
- **Storage Manager**: Internal `StatFs` capacity, `MediaStore` & `StorageStatsManager` category breakdown, large/download file discovery, SHA-256 duplicate detection, and user-confirmed deletion.
- **App Manager**: User/system app filtering, package details, permissions count, Open / App Settings / Uninstall actions.
- **Network Manager**: Active transport (`ConnectivityManager`), Wi-Fi link speed/RSSI/frequency/SSID (when permitted), `TrafficStats` counters, TCP latency test, and HTTPS download probe.
- **Device Information & Sensor Center**: Full `Build` & `Display.Mode` specs plus live `SensorManager` readings for physically detected hardware sensors.
- **Security & Privacy**: Runtime & special-access permission audit, security patch level, Privacy & Accessibility shortcuts.
- **Smart Automation & Diagnostic Export**: `WorkManager` periodic diagnostics, custom thresholds, Room history, and Markdown/JSON export via SAF & Share Sheet.

### Optional Shizuku Advanced Mode
- Uses `dev.rikka.shizuku:api:13.1.5` & `provider:13.1.5`.
- Detects Shizuku installation, binder state, and permission dynamically.
- Unlocks allowlisted shell operations (`am force-stop`, `pm enable/disable-user`, `dumpsys package`, `dumpsys thermalservice`, safe `settings put` keys).
- Automatically falls back to Standard Mode without crashing if Shizuku is stopped or permission is revoked.

## Technical Architecture
- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3 + 100% VectorDrawable XML icons
- **Architecture**: Clean Architecture + MVVM (`domain`, `data`, `ui`, `worker`, `util`)
- **Persistence**: Room (`device_plus.db`) + Jetpack DataStore Preferences
- **Background Work**: WorkManager (`DeviceMonitorWorker`)

## Android Studio & Gradle Setup
1. Open the `DevicePlus/` folder in **Android Studio Ladybug (2024.2)** or newer.
2. Ensure **JDK 17** and **Android SDK 34 / 35** are installed.
3. If `gradle-wrapper.jar` is not present locally, run `gradle wrapper --gradle-version 8.7` once or let Android Studio sync Gradle 8.7.
4. Build Debug APK: `./gradlew assembleDebug` (or `gradle assembleDebug`).

## Shizuku & Wireless Debugging Setup
1. Install the official **Shizuku** app (`moe.shizuku.privileged.api`).
2. Enable **Developer Options** and **Wireless Debugging** on Android 14+.
3. Open Shizuku -> **Start via Wireless Debugging** -> **Pairing** -> enter the pairing code.
4. Start Shizuku, then open **Device Plus -> Shizuku Center** and tap **Grant Permission**.

## GitHub Actions & Release Signing
- `.github/workflows/android-build.yml`: Runs unit tests (`testDebugUnitTest`), Android Lint (`lintDebug`), builds the Debug APK, verifies non-zero size, and uploads `DevicePlus-Debug-APK`.
- `.github/workflows/android-release.yml`: Builds and verifies a signed Release APK using GitHub Secrets:
  - `KEYSTORE_BASE64`: Base64-encoded `.jks` keystore file
  - `KEYSTORE_PASSWORD`: Keystore password
  - `KEY_ALIAS`: Signing key alias
  - `KEY_PASSWORD`: Key password
- **Never commit keystores or passwords to the repository.**

## Known Android Limitations & Troubleshooting
- **CPU Usage / Kernel Thermal Zones**: Android 14 SELinux blocks non-privileged apps from reading `/proc/stat` and most `/sys/class/thermal` nodes. Device Plus honestly reports these as restricted rather than fabricating numbers.
- **Per-App Storage**: Requires granting **Usage Access** in Android Settings.
- **Wi-Fi SSID**: Requires **Fine Location** or **Nearby Wi-Fi Devices** permission per Android privacy rules.
