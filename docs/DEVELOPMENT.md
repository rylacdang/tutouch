# Development & Build Guide

TuTouch is built with Kotlin, Jetpack Compose, Material 3, and Gradle Kotlin DSL (`minSdk = 28`, `compileSdk = 35`, `targetSdk = 35`). No Android Studio installation is required.

---

## Prerequisites

- **JDK 17+** (verified with JDK 21 LTS) with `JAVA_HOME` set
- **Android SDK** with:
  - `platforms;android-35`
  - `build-tools;35.0.0`
  - `platform-tools` (`adb`)
- **Physical Android 9+ Phone:** Android emulators do not support `BluetoothHidDevice` peripheral hardware or real gyroscope input.

---

## CLI Build, Test & Lint Commands

Run from the repository root (`tutouch/`):

```powershell
# Run JVM unit tests
.\gradlew.bat testDebugUnitTest

# Run Android Lint
.\gradlew.bat lintDebug

# Build debug APK -> app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat assembleDebug

# Build R8-minified release APK -> app\build\outputs\apk\release\
.\gradlew.bat assembleRelease
```

On macOS/Linux, use `./gradlew` instead of `.\gradlew.bat`.

### Signed Release Builds

`app/build.gradle.kts` reads signing credentials from environment variables (`*.jks` / `*.keystore` stay untracked via `.gitignore`):

```powershell
# One-time keystore creation
keytool -genkey -v -keystore tutouch-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tutouch

# Local signed APK -> app\build\outputs\apk\release\app-release.apk
$env:TUTOUCH_KEYSTORE_PATH = "C:\path\to\tutouch-release.jks"
$env:TUTOUCH_KEYSTORE_PASSWORD = "your-store-password"
$env:TUTOUCH_KEY_ALIAS = "tutouch"
$env:TUTOUCH_KEY_PASSWORD = "your-key-password"
.\gradlew.bat assembleRelease
```

For automated GitHub Releases, store `TUTOUCH_KEYSTORE_BASE64`, `TUTOUCH_KEYSTORE_PASSWORD`, `TUTOUCH_KEY_ALIAS`, and `TUTOUCH_KEY_PASSWORD` in Repository Secrets — `.github/workflows/release.yml` signs the APK, generates a `.sha256` checksum (verified by TuTouch's in-app updater), and publishes the GitHub Release whenever you push a `v*` tag.

---

## Installing & Debugging via ADB

### USB Debugging
1. On your phone: **Settings → About Phone → tap Build Number 7× → Developer Options → enable USB Debugging**.
2. Connect via USB and run:

```powershell
adb devices
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Wireless Debugging (Android 11+)
1. Enable **Developer Options → Wireless debugging** on the same Wi-Fi network as your PC.
2. Pair once using the 6-digit code (`adb pair <IP>:<PAIR_PORT>`), then connect and install:

```powershell
adb connect <IP>:<CONNECT_PORT>
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Live HID, Sensor & Feedback Logs

```powershell
adb logcat -s BluetoothHidManager BluetoothHidService GyroAirMouse TactileFeedback
```

---

## Project Architecture

```text
app/src/main/java/com/tutouch/app/
├── TuTouchApp.kt                    # Application & HID notification channel setup
├── MainActivity.kt                  # Compose host, edge-to-edge theming, volume keys & dialogs
├── bluetooth/
│   ├── BluetoothHidManager.kt       # BluetoothHidDevice proxy, registration & HID reports
│   ├── BluetoothHidService.kt       # connectedDevice ForegroundService, notification & widget dispatch
│   ├── ConnectionState.kt           # Connection state & BondedHost models
│   └── TuTouchTileService.kt        # Android Quick Settings tile (1-tap connect/disconnect)
├── data/
│   └── SettingsRepository.kt        # DataStore (MAC profiles/modes/nicknames, theme, vibration, updates)
├── hid/
│   ├── HidConstants.kt              # Report IDs, sizes, USB HID usages & modifiers
│   ├── HidDescriptor.kt             # Composite Keyboard + Mouse + Consumer descriptor
│   ├── HidReportBuilder.kt          # Byte-array builders & delta clamping (-127..127)
│   ├── HostProfile.kt               # Universal, Samsung Tizen, LG webOS & Desktop key mappings
│   ├── KeyCodeMapper.kt             # US ANSI ASCII -> HID keycode + modifier mapping
│   ├── QuickShortcut.kt             # 12-action customizable keyboard shortcut catalog
│   └── TrackpadMotionMath.kt        # Pointer acceleration & 2-finger scroll/pinch gesture math
├── sensor/
│   └── GyroAirMouseEngine.kt        # Low-pass filtered gyroscope aiming & deadzone suppression
├── update/
│   ├── SemVerComparator.kt          # Semantic version parsing & comparison (v-prefix & prereleases)
│   ├── GitHubReleaseChecker.kt      # Zero-dependency GitHub /releases/latest JSON checker
│   └── ApkUpdater.kt                # Progress download, SHA-256 verification & FileProvider install
├── widget/
│   ├── WidgetSizeTier.kt            # Responsive 4x1 / 4x2 / 4x4 breakpoint resolver
│   ├── WidgetPalette.kt             # Obsidian Dark, Ceramic White, Glass Dark & Glass Light styles
│   ├── WidgetConfigStore.kt         # Per-appWidgetId DataStore (style, pinned host, quick buttons)
│   ├── TuTouchWidgetProvider.kt     # Resizable multi-size AppWidget provider & action binding
│   └── TuTouchWidgetConfigActivity.kt # Compose live-preview widget customizer & reconfiguration
└── ui/
    ├── RemoteViewModel.kt           # Binds BluetoothHidService, GyroAirMouseEngine, DataStore & updater
    ├── feedback/
    │   └── TactileFeedback.kt       # Calibrated VibratorManager pulses & SoundPool keycap clicks
    ├── theme/                       # Obsidian Dark & Ceramic White hardware tokens, typography & shapes
    ├── components/                  # ConnectionBanner, DevicePickerSheet, KeyboardSheet, UpdateDialog,
    │                                # PermissionGate & skeuomorphic HardwareControls
    └── screens/                     # ControllerScreen (Remote / Touchpad / Slides), SettingsScreen
```

Unit tests live under `app/src/test/java/com/tutouch/app/` covering HID report builders, host profile overrides, trackpad gesture math, gyroscope filtering, keyboard shortcuts, responsive widget tiers/configs, SemVer comparison, SHA-256 parsing, vibration migration, and custom nicknames (`.\gradlew.bat testDebugUnitTest`).
