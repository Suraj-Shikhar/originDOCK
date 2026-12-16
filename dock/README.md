# PC Dock

Landscape-first, minimal dark UI. The phone shows it full screen in PC Dock mode, served by a helper on the PC over USB.

| File | What |
|------|------|
| `server.py` | PC helper (Python stdlib only). Serves `ui/`, keeps `adb reverse` active, and provides **PC stats** (CPU/RAM via Win32, GPU via `nvidia-smi`, disk, laptop battery), **PC controls** (brightness, Wi-Fi/Bluetooth radios, lock), **media keys**, **now playing**, **OBS** (via `../files/obs.ps1`) and **notifications** (server-sent events + last 50 in history) |
| `ui/` | `index.html` + `style.css` + `app.js` |
| `audio/audio.cs` | Tiny C# tool (Windows Core Audio): list output/input devices, volume, mute, switch default device, **per-app volume** (`apps`, `appvol`). **Built automatically on first start** with the C# compiler that ships with Windows |
| `btbattery.ps1` | Battery of connected Bluetooth devices (mouse, earbuds), as Windows reports it. Refreshed once a minute in the background |
| `pc.ps1` | PC brightness (WMI, absolute or up/down) + Wi-Fi/Bluetooth/all radios (airplane) via WinRT `Windows.Devices.Radios`. No admin needed |
| `nowplaying.ps1` | Reads the Windows media session (Spotify, browser, …): title, position/length, cover art (`-art <file>`), seek (`<seconds>`) |
| `notify.py` | `python dock/notify.py "message"`. Used by the Claude Code hooks |
| `start-dock.cmd` | Double-click to start the helper. **Run only one**: a second copy fails to start instead of silently sharing the port |

**Settings and the background live on the phone** (the app's own storage), not on the PC. Pick a background in Settings → *Choose from phone* (image or video). The app copies it into its storage, so it survives mode switches, reboots and the original being deleted.

## Screens (design: **Bento Lime**, picked from 6 concepts in `docs/design/`)
- **Home, page 1:**
  - **Clock tile:** date, weather, unread notifications, clock (hours bold / minutes light, in the *clock font*), **batteries** (laptop, phone, connected Bluetooth devices), CPU / GPU / RAM **mini graphs** (last 2 min) + disk. Tap → Clock app. Shows "PC not responding" when the helper is gone.
  - **4 Windows app slots** (coloured letter per app). Tap `+` to pick any Start-menu app; **hold** → change / empty.
  - **Wi-Fi** (tap toggles, **hold** → known networks to connect) and **Bluetooth** (hold → Bluetooth settings on the PC).
  - **Quick tiles:** Lock, Mute, Phone speaker (Off → Phone + PC → Phone only), Mic.
  - **Sliders** for brightness and volume, ✈ airplane (**two taps**), 🎧 sound sheet (output, input, **per-app volume**).
  - **Now playing** with the **cover art** and a progress line. Tap → Music.
- **Home, page 2** (swipe left): Clock, Notifications, Music, Apps, Clipboard, OBS, Settings. **Hold a tile and drag** to reorder; hold and let go → hide.
- **Clock app:** dark stage with a slow glow in the accent colour; tabs **Clock / Stopwatch (laps) / Timer (+1/+5/+10) / Focus (25/5, rounds)**. Timers keep running on other screens and across page reloads, and buzz when done.
- **StandBy:** while the phone charges and nobody touches it for 1/5/15 min, the dock turns into a dimmed desk clock with what's playing. Any touch wakes it.
- **Music:** big cover, blurred cover behind, timeline you can drag to seek, media and volume keys.
- **Notifications:** swipe one away (also gone on the PC), Clear all.
- **Apps:** any number of Windows apps; hold → remove (with undo).
- **Clipboard:** see the PC's and the phone's clipboard; copy either way.
- **OBS:** record, replay buffer, mic, scenes; friendly message + *Open OBS* when it isn't running.
- **Settings:** tiles, **accent colour** (8, or *Auto* = taken from the album cover), **clock font** and **text font** (6 bundled fonts), background (image/video from the phone), weather city, StandBy delay, rotation, notification buzz, tap feedback.
- **Floating notification** on any screen. Tap to dismiss.
- **Fonts** (Space Grotesk, Inter, Outfit, Sora, JetBrains Mono, Doto + a Material Symbols subset) are served from `ui/fonts/`, so it works offline.
- Weather comes from **Open-Meteo** (free, no key) through the PC; only the saved city's coordinates are sent.
App buttons can only launch apps listed by Windows' `Get-StartApps`. The phone can't send arbitrary commands.

Limits: USB only (localhost); the OBS mic button toggles the input named `Mic/Aux`.
