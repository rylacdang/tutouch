# Pairing & Troubleshooting Guide

TuTouch connects over standard **Bluetooth HID** (Human Interface Device), so nothing needs to be installed on your TV, computer, or tablet.

---

## 1. Pairing a Host Device

Pair your phone and target device once using Bluetooth settings:

- **Samsung Tizen TV:** `Settings → General → External Device Manager → Input Device Manager → Bluetooth Device List`
- **LG webOS TV:** `Settings → General → Devices → External Devices → Connect Bluetooth Controller / Keyboard & Mouse`
- **Android TV / Google TV / Fire TV:** `Settings → Remotes & Accessories → Pair accessory`
- **Windows / macOS / Linux:** Standard **Bluetooth Settings → Add Bluetooth device**

Once paired:
1. Open **TuTouch** and grant the Bluetooth permission prompt.
2. Tap the host pill at the top of the screen to open **Paired devices**.
3. Tap **Connect** next to your TV or PC (and optionally override its profile chip).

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
| **Media (Prev / Play / Next)** | Consumer Media | Consumer Media | Consumer Media | Consumer Media |

---

## 3. Troubleshooting

### TV connects, but buttons move the wrong way or do nothing
- **Only one HID peripheral app at a time:** Android allows one registered `BluetoothHidDevice` app at a time. Close or uninstall any other Bluetooth remote/air-mouse app, toggle Bluetooth off and back on, and tap **Retry registration**.
- **Stale Samsung TV Bluetooth cache:** If you previously paired the same phone with another Bluetooth mouse/remote app, Samsung Tizen caches the old app's HID descriptor by MAC address. To clear it:
  1. Unpair/delete the phone on the TV and forget the TV on your phone.
  2. **Cold-reboot the TV** (hold the Samsung remote Power button ~5 seconds until the Samsung logo appears, or unplug for 10 seconds).
  3. Open **TuTouch** first, then pair from the TV's Bluetooth Device List.

### Connection drops when the phone screen turns off
- Aggressive OEM battery managers (`HiOS`, `MIUI / HyperOS`, `OneUI`, `ColorOS`, `FunTouchOS`) may suspend background services.
- In TuTouch, open **Settings → Battery** and set battery usage to **Unrestricted / Don't optimize**.

### Air Mouse option shows "Air Mouse (No Gyro)"
- Your phone does not expose a physical `Sensor.TYPE_GYROSCOPE` sensor. Touchpad, D-Pad, media keys, and Keyboard continue working normally.

### Mouse cursor does not appear on Smart TV home screen
- Some Smart TVs (including Samsung Tizen) hide the mouse cursor on the system home menu and only display the pointer inside web browsers or supported apps. Use **D-Pad** mode on system menus and switch to **Touchpad** mode inside browsers.
