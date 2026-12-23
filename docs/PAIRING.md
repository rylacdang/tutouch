# Pairing & Troubleshooting Guide

TuTouch connects over standard **Bluetooth HID** (Human Interface Device), so nothing needs to be installed on your TV, computer, or tablet.

---

## 1. Pairing a Host Device

**Important (Windows, macOS & Smart TVs):** Open **TuTouch** *before* pairing so your PC or TV detects your phone as a Bluetooth HID keyboard & mouse (`UUID 00001124`) during initial pairing:

1. Open **TuTouch** and grant the Bluetooth permissions (confirm the **"TuTouch Ready"** notification is showing).
2. Tap the host pill at the top → tap **"Make phone visible for pairing (2 min)"** → tap **Allow**.
3. On your target device, add/pair your phone from Bluetooth settings:
   - **Samsung Tizen TV:** `Settings → General → External Device Manager → Input Device Manager → Bluetooth Device List`
   - **LG webOS TV:** `Settings → General → Devices → External Devices → Connect Bluetooth Controller / Keyboard & Mouse`
   - **Android TV / Google TV / Fire TV:** `Settings → Remotes & Accessories → Pair accessory`
   - **Windows 10 / 11:** `Settings → Bluetooth & devices → Add device → Bluetooth` *(or `More devices and printer settings → Add a device` if your phone does not appear in the modern dialog)*
   - **macOS / Linux:** Standard **Bluetooth Settings → Connect / Pair**
4. Return to **TuTouch**, tap **Refresh** in **Paired devices**, and tap **Connect** next to your TV or PC.

> **Tip:** You can view these steps anytime inside the app via **Paired devices → Pairing help (TV & PC)**, and tap the pencil icon beside any device to set a friendly nickname (like `Living Room TV` or `Work Laptop`) across the app, notifications, tile, and widgets.

---

## 2. Host Profiles & Key Mappings

TuTouch remembers your selected profile per Bluetooth MAC address and auto-detects common device names (`Samsung`, `QLED`, `LG`, `webOS`, `Desktop`, `MacBook`, etc.) on first connect.

| Action | Universal HID | Samsung Tizen TV | LG webOS TV | Desktop / PC |
| :--- | :--- | :--- | :--- | :--- |
| **D-Pad / OK** | Arrows + Enter | Arrows + Enter | Arrows + Enter | Arrows + Enter |
| **Back** | `AC Back` (`0x0224`) | `Esc` | `Esc` | `Esc` |
| **Home** | `AC Home` (`0x0223`) | `F5` | `AC Home` (`0x0223`) | `Left Super` |
| **Source** | Consumer `Menu` | `F6` | Consumer `Menu` | `Alt + Tab` |
| **Menu** | Keyboard `Menu` | Consumer `Menu` | Keyboard `Menu` | Keyboard `Menu` |
| **Vol − / Vol + / Mute** | Consumer Audio | `F9` / `F10` / `F8` | Consumer Audio | Consumer Audio |
| **Media (Prev / Play / Next)** | Consumer Media | `Left` / `Space` / `Right` | Consumer Media | Consumer Media |
| **Search** | `AC Search` (`0x0221`) | `AC Search` (`0x0221`) | `AC Search` (`0x0221`) | `Ctrl + F` |
| **Power / Sleep** *(confirmation-guarded)* | `Consumer Power` (`0x0030`) | `Consumer Power` (`0x0030`) | `Consumer Power` (`0x0030`) | `Consumer Power` (`0x0030`) |

---

## 3. Troubleshooting

### Windows laptop always stays "Disconnected" when tapping Connect
- Windows only checks whether your phone supports **Bluetooth HID (`00001124`)** at initial pairing time. If your phone was paired to your laptop *before* TuTouch was running, Windows never installed the Bluetooth HID driver.
- **Fix:**
  1. Remove/unpair your phone on Windows (`Settings → Bluetooth & devices → Devices → Remove device`) and **Forget** the laptop in Android Bluetooth settings.
  2. Open **TuTouch** first, tap the top device pill → **"Make phone visible for pairing (2 min)"** → **Allow**.
  3. Add your phone from Windows **`Add device → Bluetooth`** (or **`More devices and printer settings → Add a device`**), accept the PIN on both screens, then tap **Refresh → Connect** in TuTouch.

### TV connects, but buttons move the wrong way or do nothing
- **Only one HID peripheral app at a time:** Android allows one registered `BluetoothHidDevice` app at a time. Close or uninstall any other Bluetooth remote/air-mouse app, toggle Bluetooth off and back on, and tap **Retry registration**.
- **Stale Samsung TV Bluetooth cache:** If you previously paired the same phone with another Bluetooth mouse/remote app, Samsung Tizen caches the old app's HID descriptor by MAC address. To clear it:
  1. Unpair/delete the phone on the TV and forget the TV on your phone.
  2. **Cold-reboot the TV** (hold the Samsung remote Power button ~5 seconds until the Samsung logo appears, or unplug for 10 seconds).
  3. Open **TuTouch** first, then pair from the TV's Bluetooth Device List.

### Connection drops when the phone screen turns off
- Aggressive OEM battery managers (`HiOS`, `MIUI / HyperOS`, `OneUI`, `ColorOS`, `FunTouchOS`) may suspend background services.
- In TuTouch, open **Settings → Battery** and set battery usage to **Unrestricted / Don't optimize**.

### Air Mouse shows "No Gyro"
- Your phone does not expose a physical `Sensor.TYPE_GYROSCOPE` sensor. Touchpad, Remote, Slides, media keys, and Keyboard continue working normally.

### Mouse cursor does not appear on Smart TV home screen
- Some Smart TVs (including Samsung Tizen) hide the mouse cursor on the system home menu and only display the pointer inside web browsers or supported apps. Use **Remote** mode on system menus and switch to **Touchpad** mode inside browsers.

### In-app update prompts for "Install unknown apps"
- Android requires a one-time permission before TuTouch can launch the system package installer for a verified GitHub Release APK. Tap **Allow & Install**, enable **Allow from this source** for TuTouch, return to the app, and tap **Install APK** — or tap **Open GitHub Releases in browser** to download manually.
