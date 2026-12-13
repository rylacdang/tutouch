# TuTouch — Universal Bluetooth HID Air Mouse & Remote

**TuTouch** (*Tutok + Touch*) is an ad-free, native Android Bluetooth HID Air Mouse, Multi-Touch Trackpad, Wireless Keyboard, and Universal TV Remote for **Android 9+ (API 28+)** phones.

It uses Android's native `BluetoothHidDevice` peripheral profile—meaning your Smart TV, PC, Mac, Linux machine, or tablet sees your phone as a standard wireless mouse, keyboard, and media remote with **zero companion app** required on the target device.

---

## Features

- **Composite Bluetooth HID Peripheral:** Single standard descriptor supporting Mouse (3 buttons + relative X/Y + scroll wheel), Boot Keyboard (US ANSI + 6-key rollover + modifiers), and 16-bit Consumer Control media keys.
- **Per-Host Profiles (Saved per Bluetooth MAC):**
  - **Universal HID** *(Default)* — Android TV, Google TV, Fire TV, Steam Deck, Tablets
  - **Samsung Tizen TV** — Maps `Back → Esc`, `Home → F5`, `Source → F6`, and Consumer Volume/Media
  - **LG webOS TV** — Maps `Back → Esc`, `Home → AC Home`, and Consumer Volume/Media
  - **Desktop / PC** — Maps `Back → Esc`, `Home → Super/Meta`, `Source/Apps → Alt+Tab`
- **Universal Remote Tab:** Circular D-Pad + OK, Back, Home, Source/Apps, Menu, Volume ±, Mute, and Media Playback with haptic feedback and press-and-hold key repeat.
- **Multi-Touch Touchpad & Gyroscope Air Mouse:** Single-finger cursor tracking, tap-to-click, two-finger right-click, two-finger vertical scroll, Drag Lock, physical L/M/R buttons, plus Gyroscope Air Mouse toggle & Hold-to-Aim (gracefully disabled on phones without a gyroscope).
- **Wireless Keyboard Tab:** Live typing mode, Batch Send mode (compose URLs/search queries and send at once), and Quick Keys (`Esc`, `Tab`, `Super`, `Del`, `Space`, `Backspace`, `Enter`, `Select All`, `Copy`, `Paste`).
- **Foreground Connection Service:** Runs as a `connectedDevice` Foreground Service with quick-disconnect notification controls and optional auto-reconnect.

---

## Build & Test Commands (CLI — No Android Studio Needed)

Requires **JDK 17+** (tested with JDK 21 LTS) and Android SDK (`platforms;android-35`, `build-tools;35.0.0`, `platform-tools`).

```powershell
# Build debug APK -> app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat assembleDebug

# Run JVM unit tests
.\gradlew.bat testDebugUnitTest

# Run Android Lint
.\gradlew.bat lintDebug

# Build R8-optimized release APK -> app\build\outputs\apk\release\
.\gradlew.bat assembleRelease
```

### Optional Signed Release APK

Set these environment variables before running `.\gradlew.bat assembleRelease` to sign the release APK with your own keystore:

```powershell
$env:TUTOUCH_KEYSTORE_PATH = "C:\path\to\tutouch-release.jks"
$env:TUTOUCH_KEYSTORE_PASSWORD = "your-store-password"
$env:TUTOUCH_KEY_ALIAS = "tutouch"
$env:TUTOUCH_KEY_PASSWORD = "your-key-password"
.\gradlew.bat assembleRelease
```

---

## Installing & Debugging via ADB

1. On your Android 9+ phone: **Settings → About Phone → tap Build Number 7× → Developer Options → enable USB Debugging**.
2. Connect via USB and run:

```powershell
# Confirm phone is detected
adb devices

# Install or update the debug APK
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Watch Bluetooth HID and Air Mouse logs
adb logcat -s BluetoothHidManager BluetoothHidService GyroAirMouse

# Uninstall
adb uninstall com.tutouch.app
```

---

## Pairing on Target Host Devices

Pair your phone once in Bluetooth settings, then open **TuTouch** and select the host from the top connection banner:

- **Android TV / Google TV / Fire TV:** `Settings → Remotes & Accessories → Pair accessory`
- **Samsung Tizen TV:** `Settings → General → External Device Manager → Input Device Manager → Bluetooth Device List`
- **LG webOS TV:** `Settings → General → Devices → External Devices → Connect Bluetooth Controller / Keyboard & Mouse`
- **Windows / macOS / Linux:** Standard Bluetooth Settings → Add Bluetooth device

---

## Troubleshooting & OEM Background Tips

- **Background Disconnects (HiOS, MIUI/HyperOS, OneUI, ColorOS, FunTouchOS):** Open **Settings → Battery Settings** inside TuTouch and set battery usage to **Unrestricted / Don't optimize** so the OS does not kill the Foreground Service when the screen dims.
- **"Bluetooth HID Not Supported" Warning:** Some budget/custom Android ROMs disable Android's `BluetoothProfile.HID_DEVICE` service or allow only one HID peripheral app at a time. Close any other Bluetooth remote/HID app and retry.
- **No Gyroscope Detected:** Phones without a physical `TYPE_GYROSCOPE` sensor automatically disable Air Mouse controls while keeping Touchpad, Remote, and Keyboard fully functional.
