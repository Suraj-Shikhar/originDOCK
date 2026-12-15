# Hardware: Samsung Galaxy A50

Verify on the device: *Settings → About phone* (model number, Android version, One UI version).

| Item | Expected | Verified |
|------|----------|----------|
| Model | **SM-A505F** (India, CSC `INS`, codename `a50dd`) | ✅ |
| SoC | Exynos 9610, 8 cores | ☐ |
| RAM / storage | 4 GB / 64 GB | ✅ |
| Display | 6.4" 1080×2340. **Aftermarket replacement LCD** (original was Super AMOLED) | ✅ user |
| Port | USB-C, **USB 2.0** (no video out) | ☐ |
| OS | Android 11 / One UI 3.1 (final official) | ✅ |
| Samsung DeX | **Not supported** | ☐ |

## Constraints worth knowing
- No video output over USB-C → the phone can't drive an external monitor; it works as a *secondary screen/controller* for the PC, not the other way round.
- USB 2.0 → fine for input/control/data, limited for high-bandwidth streaming (Wi-Fi may be faster).
- The screen is an aftermarket **LCD**, so burn-in isn't a concern. The fingerprint sensor under the display probably doesn't work with it either way.
- Battery kept at 100% on a charger for months → swelling risk; plan a charge limit.

## Read from the phone via adb (2026-12-14)
| Property | Value | Meaning |
|----------|-------|---------|
| Firmware / bootloader | `A505FDDS9CWA2` | Bootloader revision **9** (the digit after `DDS`). Samsung doesn't allow downgrading below it. |
| Security patch | 2023-01-01 | Last Samsung update |
| `sys.oem_unlock_allowed` | 1 | OEM unlocking already enabled, no waiting period |
| `ro.boot.flash.locked` | 1 | Bootloader still locked |
| `ro.boot.warranty_bit` | 0 | Knox not tripped yet |
| `ro.treble.enabled` | true | Can run generic Android builds (GSIs) |
| Battery | 57%, 30.2 °C, health good | |
| Storage | 52 GB data partition, 3.2 GB used | |
