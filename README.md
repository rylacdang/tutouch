<p align="center">
  <img src="docs/assets/tutouch-icon.png" width="112" height="112" alt="TuTouch App Icon" />
</p>

<h1 align="center">TuTouch</h1>

<p align="center">
  <strong>Universal Bluetooth HID Remote, Multi-Touch Trackpad, Air Mouse, Keyboard &amp; Presenter for Android 9+</strong>
</p>

<p align="center">
  <a href="https://github.com/rylacdang/tutouch/releases"><img src="https://img.shields.io/github/v/release/rylacdang/tutouch?label=Download%20APK&color=F25C2A&style=for-the-badge" alt="Download Latest APK" /></a>
  <img src="https://img.shields.io/badge/Android-9%2B%20(API%2028%2B)-2A2825?style=for-the-badge&logo=android&logoColor=C8A97E" alt="Android 9+ (API 28+)" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-2A2825?style=for-the-badge" alt="MIT License" /></a>
</p>

---

**TuTouch** (*Tutok + Touch*) is an ad-free, open-source Android Bluetooth HID controller built for **Android 9+ (API 28+)** phones.

Using Android's native `BluetoothHidDevice` peripheral profile, your Smart TV, Windows PC, Mac, Linux machine, or tablet recognizes your phone as a standard wireless keyboard, mouse, and media remote — with **zero companion app**, **zero Wi-Fi setup**, and **zero ads**.

---

## Features

### Unified Controller Stage
- **Single-Screen Layout:** Flip the center stage in place between **D-Pad**, **Touchpad / Air Mouse**, and **Slides** while **Keyboard**, **Back**, **Home**, **Source**, **Search**, **Mute**, **Vol ±**, and **Media Playback** stay in thumb reach.
- **Multi-Touch Trackpad & Gyroscope Air Mouse:** Single-finger pointer tracking with optional velocity acceleration, tap-to-click, two-finger right-click, two-finger vertical & horizontal scroll (`Shift + Wheel`, with reverse-scroll option), pinch-to-zoom (`Ctrl + Scroll`), Drag Lock, physical **Left / Aim / Right** paddles, and low-pass filtered gyroscope aiming *(automatically disabled on phones without a physical gyroscope)*.
- **Presenter Mode (`Slides`):** Presentation clicker with oversized **Next** / **Previous Slide** triggers, **Start (`F5`)**, **Black Screen (`B`)**, **End (`Esc`)**, and **Hold-to-Aim** laser pointer + Click — shown automatically for Desktop hosts (or toggleable for all devices in Settings).
- **Per-Host Mode Memory:** Defaults TVs to **D-Pad** and computers to **Touchpad**, while remembering your last used mode per Bluetooth MAC address.

### Wireless Keyboard, Voice & Numpad
- **Live & Batch Input:** Type live keystrokes directly to the host, or compose longer passwords and text in **Batch** mode and send them at once.
- **Voice-to-TV Dictation:** Tap **Dictate** to speak search queries or messages via Android's native speech recognizer with zero extra microphone permissions.
- **Big-Button Numpad:** High-contrast oversized `0–9` keypad built for TV channels, PINs, and effortless living-room use.
- **1-Tap Clipboard Paste & Custom Shortcuts:** Paste text straight from your phone clipboard, and customize 4 quick shortcut keys from a 12-action catalog (`Alt+Tab`, `F11`, `Ctrl+W`, `Win+L`, `Reopen Tab`, `Alt+F4`, `Undo`, `New Tab`, plus YouTube `-10s` / `Play` / `+10s` / `CC`).

### Always-Reachable Controls
- **Hardware Volume Buttons:** Adjust TV or PC volume eyes-free using your phone's physical Volume + / − keys while connected (automatically reverting to phone volume when disconnected or toggled off).
- **Home Screen Quick Remote Widget:** Resizable 4×2 dark hardware widget with live connection status LED, host name, 1-tap **Connect / Disconnect**, pill **Volume Rocker**, **Mute**, and **Play/Pause**.
- **Notification Controls & Quick Settings Tile:** Control **Play/Pause**, **Mute**, and **Disconnect** from the notification shade, or connect/disconnect in one tap from Android Quick Settings.
- **Session Reliability:** Runs in a `connectedDevice` Foreground Service with optional auto-reconnect, keep-screen-awake while connected, and a confirmation-guarded **Power / Sleep** control.

---

## Host Profiles & Compatibility

TuTouch auto-detects common devices on first connect and saves your chosen profile per Bluetooth MAC address:

| Profile | Best For | Key Highlights |
| :--- | :--- | :--- |
| **Universal HID** *(Default)* | Android TV, Google TV, Fire TV, Steam Deck, Tablets | `AC Back`, `AC Home`, `AC Search`, Consumer Volume & Media |
| **Samsung Tizen TV** | Samsung Smart TVs | `Back → Esc`, `Home → F5`, `Source → F6`, `Mute → F8`, `Vol ± → F9/F10`, `Media → Left / Space / Right` |
| **LG webOS TV** | LG Smart TVs | `Back → Esc`, `Home → AC Home`, Consumer Volume & Media |
| **Desktop / PC** | Windows, macOS, Linux | `Back → Esc`, `Home → Super/Meta`, `Source → Alt+Tab`, `Search → Ctrl+F`, auto-shows **Slides** |

---

## Installation & Quick Pairing

1. Download the latest signed APK (and optional `.sha256` checksum) from [**GitHub Releases**](https://github.com/rylacdang/tutouch/releases).
2. Open the APK on your Android 9+ phone and allow installing from that source if prompted.
3. Open **TuTouch**, grant Bluetooth permissions, then tap the top device pill → **"Make phone visible for pairing (2 min)"**.
4. Pair your phone from your TV or computer's Bluetooth settings, then return to **TuTouch** and tap **Refresh → Connect**.

> **Pairing a Windows PC or Smart TV?** Opening TuTouch and tapping **"Make phone visible for pairing (2 min)"** *before* pairing ensures Windows and TVs register the Bluetooth HID keyboard/mouse profile immediately. See [docs/PAIRING.md](docs/PAIRING.md) for TV-specific menus, Windows tips, and battery optimization steps.

---

## Requirements

- **Phone:** Android 9.0 (API 28) or higher with Bluetooth enabled
- **Target Device:** Any host supporting standard Bluetooth HID (Smart TV, Windows, macOS, Linux, Steam Deck, or Tablet)
- **Gyroscope:** Optional — required only for Air Mouse aiming (all other modes work without one)

---

## Under the Hood

TuTouch registers a single composite Bluetooth HID descriptor combining **Boot Keyboard** (Report ID `1`), **3-Button Relative Mouse + Scroll Wheel** (Report ID `2`), and **16-bit Consumer Control** (Report ID `3`) — built natively with Kotlin, Jetpack Compose, Material 3, and Preferences DataStore.

---

## Documentation

- [Pairing & Host Profiles Guide](docs/PAIRING.md) — TV/PC pairing steps, full key-mapping table, and troubleshooting
- [Development & Build Guide](docs/DEVELOPMENT.md) — CLI Gradle commands, release signing, architecture, and ADB debugging
- [Changelog](CHANGELOG.md) — Full version history and release notes

---

## License

Released under the [MIT License](LICENSE).
