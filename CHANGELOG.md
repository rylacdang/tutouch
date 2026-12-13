# Changelog

All notable changes and releases for **TuTouch**.

---

## [1.0.0] — 2026-12-13

Ad-free native Android Bluetooth HID remote, multi-touch trackpad, air mouse, and wireless keyboard for **Android 9+ (API 28+)**—with zero companion app required on the TV or PC.

### Added
- **Composite Bluetooth HID Peripheral:** Emulates a standard Boot Keyboard (Report ID 1), 3-Button Mouse with scroll wheel (Report ID 2), and 16-bit Consumer Control device (Report ID 3) over native `BluetoothHidDevice`.
- **Single-Screen Unified Controller:** Eliminates tab switching by flipping the center stage in place between **D-Pad** and **Touchpad / Air Mouse**, while keeping **Keyboard**, **Menu**, **Back**, **Home**, **Source**, **Mute**, **Vol − / Vol +**, and **Media Playback** permanently in thumb reach.
- **Multi-Touch Trackpad & Gyroscope Air Mouse:**
  - Single-finger cursor tracking, tap-to-click, two-finger right-click, two-finger vertical scroll, Drag Lock, and physical **Left / Aim / Right** paddles.
  - Low-pass filtered gyroscope Air Mouse with deadzone suppression and automatic fallback (`Air Mouse (No Gyro)`) on phones without a physical gyroscope.
- **Slide-Up Wireless Keyboard:** Supports both **Live** keystroke mode and **Batch** text send mode with quick keys (`Esc`, `Tab`, `Super`, `Del`, `Space`, `Back`, `Enter`, `Select All`, `Copy`, `Paste`).
- **Per-Host Profiles (Saved per Bluetooth MAC):**
  - **Universal HID** (Android TV, Google TV, Fire TV, Steam Deck, Tablets)
  - **Samsung Tizen TV** (`Back → Esc`, `Home → F5`, `Source → F6`, `Mute → F8`, `Vol − → F9`, `Vol + → F10`)
  - **LG webOS TV** (`Back → Esc`, `Home → AC Home`, Consumer Volume & Media)
  - **Desktop / PC** (`Back → Esc`, `Home → Left Super`, `Source/Apps → Alt+Tab`)
- **Background Session Reliability:** Runs inside a `connectedDevice` Foreground Service with quick-disconnect notification controls, auto-reconnect, and a shortcut to Android battery optimization settings.
- **Custom Hardware Identity:** Warm Matte Obsidian, Burnished Sand, and Signal Vermilion dark UI with bundled Space Grotesk, Plus Jakarta Sans, and JetBrains Mono fonts, plus custom `T-Pad & Signal Dot` adaptive & Android 13+ monochrome launcher icons.

### Fixed
- Prevented duplicate `getProfileProxy` / `registerApp` calls during startup and added one-tap **Retry registration** in the permission gate.
- Aligned HID Report IDs (`1 = Keyboard`, `2 = Mouse`, `3 = Consumer`) and Samsung Tizen `F8–F10` volume/mute shortcuts for Smart TV compatibility.
- Optimized Compose trackpad drawing (`drawWithCache` + `graphicsLayer`) to keep high-frequency touch and gyro motion smooth.

### Requirements
- Android 9.0 (API 28) or higher with Bluetooth enabled
- Target host supporting standard Bluetooth HID (Smart TV, Windows, macOS, Linux, or Tablet)
- Physical gyroscope required only for Air Mouse aiming (all other modes work without one)
