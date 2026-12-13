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

For automated GitHub Releases, store `TUTOUCH_KEYSTORE_BASE64`, `TUTOUCH_KEYSTORE_PASSWORD`, `TUTOUCH_KEY_ALIAS`, and `TUTOUCH_KEY_PASSWORD` in Repository Secrets—`.github/workflows/release.yml` signs and publishes the APK whenever you push a `v*` tag.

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

### Live HID & Sensor Logs

```powershell
adb logcat -s BluetoothHidManager BluetoothHidService GyroAirMouse
```

---

## Project Architecture

```text
app/src/main/java/com/tutouch/app/
├── TuTouchApp.kt                  # Application & HID notification channel setup
├── MainActivity.kt                # Compose host, edge-to-edge, sheets & navigation
├── bluetooth/
│   ├── BluetoothHidManager.kt     # BluetoothHidDevice proxy, registration, sendReport
│   ├── BluetoothHidService.kt     # connectedDevice ForegroundService + notification
│   └── ConnectionState.kt         # Connection state & BondedHost models
├── hid/
│   ├── HidConstants.kt            # Report IDs, sizes, USB HID usages & modifiers
│   ├── HidDescriptor.kt           # Composite Keyboard + Mouse + Consumer descriptor
│   ├── HidReportBuilder.kt        # Byte-array builders & delta clamping (-127..127)
│   ├── HostProfile.kt             # Universal, Samsung Tizen, LG webOS, Desktop presets
│   └── KeyCodeMapper.kt           # US ANSI ASCII -> HID keycode + modifier mapping
├── sensor/
│   └── GyroAirMouseEngine.kt      # GyroFilter (deadzone, smoothing) & SensorManager
├── data/
│   └── SettingsRepository.kt      # Preferences DataStore (MAC profiles, sensitivities)
└── ui/
    ├── RemoteViewModel.kt         # Binds BluetoothHidService, GyroAirMouseEngine & DataStore
    ├── theme/                     # Color, Shape, Typography & Material 3 tokens
    ├── components/                # ConnectionBanner, DevicePickerSheet, KeyboardSheet, PermissionGate, HardwareControls
    └── screens/                   # ControllerScreen (D-Pad/Trackpad + Thumb Deck), SettingsScreen
```
