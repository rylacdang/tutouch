# Changelog

All notable changes and releases for **TuTouch**.

---

## [2.2.0] — 2026-12-23

Tactile feedback, in-app updates, and everyday polish update (`versionCode = 7`) — calibrated real button vibration (`Off | Light | Medium | Strong`) + optional mechanical click sound, GitHub Releases update checker with SHA-256 verified APK installer, custom per-device nicknames, instant Keyboard sheet opening + mode memory, and a built-in TV/PC pairing guide.

### Added
- **Calibrated Button Vibration & Optional Click Sound:** Replaced faint default haptics with real `VibratorManager` / `VibrationEffect` pulses selectable across **Off | Light | Medium | Strong** (with live test pulse in Settings) plus an optional synthesized mechanical **Button click sound** wired consistently across Remote, D-Pad wedges, Touchpad, Slides, and Keyboard.
- **In-App GitHub Release Update Checker & SHA-256 Verified Updater:** Checks GitHub Releases daily (and manually via **Settings → About → Check for updates**), displays release notes with **Update Now**, **Open GitHub Releases in browser**, **Later**, and **Skip version**, and verifies the downloaded APK against the published `.sha256` checksum before launching Android's installer.
- **Custom Device Nicknames:** Rename raw Bluetooth names (such as `[TV] Samsung AU7000 55 TV` → `Living Room TV`) per Bluetooth MAC address directly from **Paired devices**, updating the top device pill, active notification, Quick Settings tile, and home-screen widgets automatically.
- **Built-In Pairing Help Dialog:** Added a quick **Pairing help (TV & PC)** guide inside **Paired devices** summarizing Samsung Tizen, LG webOS, Android TV, Windows, and macOS pairing steps alongside the 2-minute discoverability flow.

### Changed
- **Instant Keyboard Sheet Open & Mode Memory:** Remembers your last used Keyboard tab (`Live`, `Batch`, or `Numpad`) and adds an **Auto-open phone keyboard** toggle (off by default) so tapping **Keyboard & Numpad** slides open smoothly without waiting on Android's IME resize animation until you tap a text field.
- **Cleaner Settings About & Paired Devices Rows:** Streamlined **Settings → About** down to a single **Check for updates** button and removed the redundant Power icon from **Paired devices** rows now that the main **Remote** screen has a dedicated guarded Power key.

---

## [2.1.0] — 2026-12-21

**Widget 2.0** update (`versionCode = 6`) — truly responsive multi-size skeuomorphic home-screen widgets (`4×1` bar, `4×2` quick remote, `4×4` Mini Couch D-Pad remote), Obsidian Dark / Ceramic White / Translucent Glass styles, and a per-widget live-preview customizer with host pinning and custom quick actions.

### Added
- **True Responsive Multi-Size Widget Layouts (`4×1`, `4×2`, `4×4`):** Resizing the TuTouch widget now swaps layouts live across three purpose-built tiers instead of stretching empty space — a compact `4×1` hardware bar (status LED, host name, Connect/Disconnect chip, customizable quick actions), a `4×2` quick remote (sculpted Volume Rocker, customizable button, and Prev / Play-Pause / Next media deck), and an expanded `4×4` **Mini Couch Remote** with a circular D-Pad (`↑ ↓ ← →` + Signal Vermilion `OK`), vertical `VOL ±` rocker, `Back`, `Home`, and customizable quick keys.
- **Skeuomorphic Widget Styles (`Match App` · `Dark` · `White` · `Glass Dark` · `Glass Light`):** Replaced flat widget cards with layered bevel and press-state hardware drawables matching v2's Obsidian Dark and Ceramic White finishes, plus wallpaper-friendly frosted Glass Dark and Glass Light styles; `Match App` refreshes widgets immediately whenever you switch themes in Settings.
- **Per-Widget Customizer & Reconfiguration (`Customize Widget`):** Placing or long-press reconfiguring any widget opens a live-preview customizer (`4×1 / 4×2 / 4×4` preview toggle) where each widget can independently pick its finish, follow your last connected device or pin a specific paired TV/PC, and choose its secondary and primary quick-action buttons (`Mute`, `Play/Pause`, `Back`, `Home`, `Source`, `Search`).
- **Generalized Service Action & Pinned-Host Dispatch:** Expanded `BluetoothHidService` with `ACTION_REMOTE_ACTION` (routing any `HostProfile`-aware `RemoteAction`, including Samsung Tizen overrides, from home-screen widgets) and `ACTION_CONNECT_HOST` for direct pinned-device connections.

---

## [2.0.0] — 2026-12-20

Major **v2.0.0** visual & ergonomic redesign (`versionCode = 5`) — tactile hardware skeuomorphism, sculpted physical TV remote layout, full-height giant micro-dot Touchpad, Obsidian Dark & Ceramic White theme switcher, and grouped hardware Settings cards (zero bottom navigation bar).

### Added
- **Tactile Hardware Skeuomorphism:** Sculpted top-lit keycap bevels, subtle specular rim highlights, recessed dishes/troughs, realistic drop shadows, and press-in depth feedback across `Remote`, `Touchpad`, `Slides`, `Keyboard`, `ConnectionBanner`, and `PermissionGate`.
- **Physical TV Remote Layout (`Remote`):** Replaced the v1 three-row permanent deck with authentic living-room remote ergonomics — 4 circular labeled top keys (**Power** with confirmation guard, **Source**, Burnished Sand **Home**, **Menu**), sculpted 4-wedge circular D-Pad wheel with full-wedge press feedback and raised Signal Vermilion **OK** dome, tall vertical **VOL + / −** and **MEDIA** (`Next` / Vermilion `Play/Pause` / `Prev`) pill rockers flanking generous **Mute**, **Back**, and **Search** keys, and one prominent bottom **Keyboard & Numpad** sheet trigger.
- **Ceramic White (Light) Theme & Settings Toggle:** Added a clean 2-way **Dark | White** appearance rocker at the top of Settings switching between **Obsidian Dark** (default) and high-contrast **Ceramic White** skeuomorphic hardware styling with reactive edge-to-edge system bar icon contrast.

### Changed
- **Giant Full-Height Touchpad (~70% Screen Height):** Reclaimed the lower remote deck space in **Touchpad** mode so the recessed micro-dot glass trackpad expands to fill most of the screen, tucking **Air Mouse** and **Drag Lock** into touch-isolated floating chips inside the top edge above `Left / Aim / Right` paddles and a slim `Back · Keyboard · Home` bar.
- **Settings, Header & Keyboard Sheet Polish:** Rebuilt **Settings** into grouped beveled hardware cards, streamlined the top **ConnectionBanner** with a glowing status LED pill, refined **Keyboard** icon-to-label optical alignment, static top-outline **Batch** labeling, classic `ABC–WXYZ` **Numpad** sublabels with a Signal Vermilion **Enter** key, and expanded **Slides** cleanly without TV buttons underneath.
- **Compact-Screen Responsiveness:** Added adaptive layout sizing for shorter screens (`< 740dp`) so the circular D-Pad, vertical rockers, and lower keys fit cleanly without clipping or overlap.

---

## [1.3.0] — 2026-12-19

Presenter & productivity update (`versionCode = 4`) — Samsung Tizen TV media playback fixes, Slides Presenter Mode, customizable Keyboard shortcuts, two-finger horizontal scrolling, a dark hardware Home Screen widget, and easier 1-tap Bluetooth visibility for PC & TV pairing.

### Added
- **Presenter Mode (`Slides`):** Dedicated presentation clicker stage with oversized **Next Slide** and **Previous Slide** controls, **Start (`F5`)**, **Black Screen (`B`)**, **End (`Esc`)**, **Hold to Aim Pointer** (Air Mouse laser pointer), and **Click** — automatically shown for Desktop hosts (keeping TV screens uncluttered) with an optional Settings override for all devices.
- **Customizable Keyboard Shortcuts:** Choose your favorite 4 one-tap shortcuts from a curated 12-action catalog (`Alt+Tab`, `F11`, `Ctrl+W`, `Win+L`, `Reopen (Ctrl+Shift+T)`, `Alt+F4`, `Undo (Ctrl+Z)`, `New Tab`, and YouTube `-10s (J)` / `Play (K)` / `+10s (L)` / `CC (C)`) in **Settings → Keyboard shortcuts**, with 1-tap Reset.
- **Two-Finger Horizontal Scroll (`Shift + Wheel`):** Swipe left or right with two fingers on the Touchpad to pan wide webpages, spreadsheets, and timelines smoothly alongside vertical scroll and pinch-to-zoom, with a Settings toggle and zero HID descriptor changes.
- **Home Screen Quick Remote Widget:** Resizable 4×2 Obsidian/Sand/Vermilion widget displaying live connection status LED, host name, 1-tap **Connect / Disconnect**, pill **Volume Rocker**, **Mute**, and **Play/Pause** controls.
- **In-App "Make Phone Visible for Pairing (2 min)":** Requests Bluetooth discoverability directly inside **Paired devices** so Windows, macOS, and Smart TVs detect TuTouch's Bluetooth HID service reliably during initial pairing, alongside an updated Windows/TV pairing guide in `docs/PAIRING.md`.

### Fixed
- **Samsung Tizen TV Media Playback Controls:** Mapped `Play/Pause` (`Space`), `Previous` (`Left Arrow`), and `Next` (`Right Arrow`) for the **Samsung Tizen TV** profile so both in-app media keys and notification/widget playback buttons work on Samsung Smart TVs (including YouTube TV).
- **Two-Finger Gesture & Modified Wheel Reliability:** Improved 2-finger pinch vs scroll locking using signed net finger travel and continuous `Shift` / `Ctrl` modifier hold across horizontal scrolling and pinch-to-zoom gestures.

---

## [1.2.0] — 2026-12-15

Power ergonomics update (`versionCode = 3`) — voice-to-TV dictation, elder-friendly big-button Numpad, notification shade & Quick Settings control, trackpad acceleration + pinch-to-zoom, and guarded Power/Search shortcuts.

### Added
- **Voice-to-TV Typing (Dictation):** Added a **Dictate** microphone button inside **Keyboard** using Android's native speech recognizer (`RecognizerIntent`) with zero extra microphone permissions—auto-typing spoken phrases in Live mode or inserting them for review in Batch mode.
- **Big-Button Numpad Mode:** Added **Numpad** alongside **Live** and **Batch** inside **Keyboard** with large 58dp high-contrast `0–9`, Backspace, and Enter keys for effortless TV channel, PIN, and numeric password entry.
- **Notification Remote Controls & Android Quick Settings Tile:** Added **Play/Pause** and **Mute** quick buttons (honoring the connected host's profile, including Samsung Tizen `F8` mute) to the active connection notification with a Settings toggle, plus a **TuTouch** Quick Settings tile for 1-tap connect/disconnect from anywhere.
- **Trackpad Pointer Acceleration & Pinch-to-Zoom:** Added an optional velocity-based pointer acceleration curve (steady micro-movements + fast wide-screen swipes) and 2-finger pinch-to-zoom (`Ctrl + Scroll`) with clean scroll/pinch gesture separation and zero HID descriptor changes.
- **Guarded Host Power, Search & PC Shortcuts:** Added a confirmation-protected **Power / Sleep** (`CONSUMER_POWER`) button for the connected host in the Device Picker, a profile-aware **Search** key (`CONSUMER_AC_SEARCH` on TVs, `Ctrl+F` on Desktop), and quick PC shortcut keys (`Alt+Tab`, `F11`, `Ctrl+W`, `Win+L`) inside **Keyboard**.

---

## [1.1.0] — 2026-12-14

Daily living-room ergonomics update (`versionCode = 2`) — eyes-free hardware volume control, instant phone clipboard paste, screen-awake handling, per-host mode memory, and reverse two-finger scroll.

### Added
- **Hardware Volume Keys → TV/PC Volume:** Use your phone's physical Volume + / − buttons to control volume on the connected TV or PC eyes-free (automatically following the active host profile, such as `F9`/`F10` on Samsung Tizen or Consumer Audio elsewhere) and falling back to normal phone audio when disconnected or disabled in Settings.
- **One-Tap "Paste Clipboard" in Wireless Keyboard:** Send text copied on your phone straight to the connected TV or PC from either Live or Batch keyboard modes, with inline status feedback and safe HID pacing for longer strings.
- **Keep Screen Awake While Connected:** Keeps the phone display awake during active Bluetooth HID sessions and clears the flag automatically on disconnect, app backgrounding, or when toggled off in Settings.
- **Per-Host Mode Memory (`D-Pad` ↔ `Touchpad`):** Automatically opens **Touchpad** for Desktop hosts and **D-Pad** for TV hosts, while remembering manual mode switches per Bluetooth MAC address.
- **Reverse Two-Finger Scroll Toggle:** Flip two-finger vertical scroll direction in **Settings → Pointer & motion** to match TV browsers, Windows, or macOS scrolling preferences.
- **Developer Attribution in Settings:** Added a subtle `Built by @rylacdang ↗` link in the Settings footer opening the GitHub profile.

### Changed
- Settings footer now reads the installed app version dynamically from `PackageManager` instead of a hardcoded version string.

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
