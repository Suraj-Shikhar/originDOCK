# PC Dock

Landscape-first, minimal dark UI. The phone shows it full screen in PC Dock mode, served by a helper on the PC over USB.

| File | What |
|------|------|
| `server.py` | PC helper (Python stdlib only). Serves `ui/`, keeps `adb reverse` active, and provides **PC stats** (CPU/RAM via Win32, GPU via `nvidia-smi`, disk, laptop battery), **PC controls** (brightness, Wi-Fi/Bluetooth radios, lock), **media keys**, **now playing**, **OBS** (via `../files/obs.ps1`) and **notifications** (server-sent events + last 50 in history) |
| `ui/` | `index.html` + `style.css` + `app.js` |
| `audio/audio.cs` | Tiny C# tool (Windows Core Audio): list output/input devices, volume, mute, switch default device. **Built automatically on first start** with the C# compiler that ships with Windows |
| `btbattery.ps1` | Battery of connected Bluetooth devices (mouse, earbuds), as Windows reports it. Refreshed once a minute in the background |
| `pc.ps1` | PC brightness (WMI, absolute or up/down) + Wi-Fi/Bluetooth/all radios (airplane) via WinRT `Windows.Devices.Radios`. No admin needed |
| `nowplaying.ps1` | Reads the Windows media session (Spotify, browser, …) |
| `notify.py` | `python dock/notify.py "message"`. Used by the Claude Code hooks |
| `start-dock.cmd` | Double-click to start the helper. **Run only one**: a second copy fails to start instead of silently sharing the port |

**Settings and the background live on the phone** (the app's own storage), not on the PC. Pick a background in Settings → *Choose from phone* (image or video). The app copies it into its storage, so it survives mode switches, reboots and the original being deleted.

## Screens (design: **Bento Lime**, picked from 6 concepts in `docs/design/`)
- **Home, page 1:**
  - **Lime block:** date, network, clock, and CPU / GPU °C / RAM / Disk.
  - **4 squares:** Mute + **3 Windows app buttons**. Tap `+` to pick any Start-menu app; **long-press** to change it.
  - **Wi-Fi** (network name) and **Bluetooth** tiles.
  - **Batteries:** 💻 laptop, 📱 phone, 🖱/🎧 connected Bluetooth devices.
  - **Sliders** for brightness and volume, plus 🎧 sound sheet, ✈ airplane, 🎙 PC mic, 🔒 lock.
  - **Now playing.**
- **Home, page 2** (swipe left): Clock, Notifications, Music, OBS, Settings.
- **Floating notification** on any screen. Tap to dismiss; double-buzz (switch it off in Settings).
- **Phone quick-settings tile "Dock mode"** opens *Choose mode* from anywhere.
- **Fonts** (Space Grotesk + a 17 KB Material Symbols subset) are served from `ui/fonts/`, so it works offline.
- App buttons can only launch apps listed by Windows' `Get-StartApps`. The phone can't send arbitrary commands.

Wi-Fi/Bluetooth toggles need root for the app: KernelSU → Superuser → **originDOCK** → Superuser on.
Limits: USB only (localhost); the OBS mic button toggles the input named `Mic/Aux`.
