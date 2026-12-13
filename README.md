<p align="center">
  <img src="docs/assets/tutouch-icon.png" width="112" height="112" alt="TuTouch App Icon" />
</p>

<h1 align="center">TuTouch</h1>

<p align="center">
  <strong>Universal Bluetooth HID Remote, Multi-Touch Trackpad, Air Mouse &amp; Keyboard for Android 9+</strong>
</p>

<p align="center">
  <a href="https://github.com/rylacdang/tutouch/releases"><img src="https://img.shields.io/github/v/release/rylacdang/tutouch?label=Download%20APK&color=F25C2A&style=for-the-badge" alt="Download Latest APK" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-2A2825?style=for-the-badge" alt="MIT License" /></a>
</p>

---

**TuTouch** (*Tutok + Touch*) is an ad-free, native Android Bluetooth HID controller built for **Android 9+ (API 28+)** phones.

It uses Android's native `BluetoothHidDevice` peripheral profile—your Smart TV, PC, Mac, Linux machine, or tablet recognizes your phone as a standard wireless keyboard, mouse, and media controller with **zero companion app** required on the target device.

---

## Highlights

- **Single-Screen Unified Controller:** No repetitive tab switching. Flip the center stage in place between **D-Pad** and **Touchpad / Air Mouse**, while **Keyboard**, **Back**, **Home**, **Source**, **Mute**, **Vol ±**, and **Media Playback** remain reachable at all times.
- **Composite Bluetooth HID Peripheral:** Single standard descriptor combining Boot Keyboard (Report ID 1), 3-Button Relative Mouse + Scroll Wheel (Report ID 2), and 16-bit Consumer Control (Report ID 3).
- **Multi-Touch Trackpad & Gyroscope Air Mouse:** Single-finger pointer tracking, tap-to-click, two-finger right-click, two-finger vertical scroll, Drag Lock, physical Left / Aim / Right paddles, and low-pass filtered gyroscope aiming (gracefully disabled on phones without a physical gyroscope).
- **Wireless Keyboard Sheet:** Opens cleanly from the main controller with **Live** keystroke mode, **Batch** text send mode, and quick keys (`Esc`, `Tab`, `Super`, `Del`, `Space`, `Back`, `Enter`, `Select All`, `Copy`, `Paste`).
- **Per-Host Profiles (Saved per Bluetooth MAC):** Automatically adapts navigation, home, source, and volume keys per paired device:
  - **Universal HID** *(Default)* — Android TV, Google TV, Fire TV, Steam Deck, Tablets
  - **Samsung Tizen TV** — `Back → Esc`, `Home → F5`, `Source → F6`, `Mute → F8`, `Vol − → F9`, `Vol + → F10`
  - **LG webOS TV** — `Back → Esc`, `Home → AC Home`, Consumer Volume & Media
  - **Desktop / PC** — `Back → Esc`, `Home → Super/Meta`, `Source/Apps → Alt+Tab`
- **Background Connection Service:** Runs inside a `connectedDevice` Foreground Service with quick-disconnect notification controls and optional auto-reconnect.

---

## Installation

1. Download the latest signed APK from [**GitHub Releases**](https://github.com/rylacdang/tutouch/releases).
2. Open the APK on your Android 9+ phone and allow installing from that source if prompted.
3. Pair your phone once with your TV or computer in Bluetooth settings, then open **TuTouch** and pick the device from the top bar.

See [docs/PAIRING.md](docs/PAIRING.md) for TV-specific pairing instructions and OEM battery tips.

---

## Documentation

- [Pairing & Host Profiles Guide](docs/PAIRING.md) — TV/PC pairing steps, per-host key mappings, and troubleshooting
- [Development & Build Guide](docs/DEVELOPMENT.md) — CLI Gradle commands, signing, architecture, and ADB testing
- [Changelog](CHANGELOG.md) — Version history and updates
- [License](LICENSE) — MIT License
