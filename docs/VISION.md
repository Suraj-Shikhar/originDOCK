# Vision: one old phone, many modes

Replace Samsung's One UI with a **clean, light Android** (Pixel-style). On boot, or from settings, choose a mode:

| Mode | What it does |
|------|--------------|
| 📱 **Phone** | Normal clean phone: calculator, camera, etc. Calls are low priority (a BSNL SIM is the fallback if VoLTE breaks). SIM + microSD slots stay usable. |
| 💻 **PC Dock** | Two levels. **Plug-and-play on any laptop:** the phone shows up as a USB keyboard / media keys, nothing installed. **Full mode** with a small helper app on the laptop: macro/OBS hotkey tiles, PC app tiles, notifications (e.g. "Claude terminal task done"), **speaker for the laptop**. Connects over USB, Wi-Fi or Bluetooth. |
| 🏍️ **Bike Console** | Navigation, speed, music, call and notification info from the main phone. Exact features to be brainstormed. |
| 📷 **Camera Assist** | While filming on the main phone (Android/iOS), the A50 works as a monitor/viewfinder for it. Option: the A50's own camera as a laptop **webcam**. |

## Roadmap
| Phase | Goal | Risk / note |
|-------|------|-------------|
| ✅ 0 | **Prep:** back up the phone, download stock Samsung firmware + Odin (the way back if anything breaks) | none |
| ✅ 1 | **New OS:** unlock bootloader, flash LineageOS (or crDroid) | Wipes the phone. Permanently trips Samsung Knox (Samsung Pay, Secure Folder gone). **VoLTE calls (needed on Jio) are unconfirmed on A50 custom ROMs.** |
| 2 | **Mode picker:** a normal Android app that opens on "Choose mode" (PC Dock / Bike / Camera) | Phone mode + launcher role dropped in v0.11 (slow on the A50) |
| 3 | **PC Dock v1:** macro + OBS tiles, notifications (Claude Code hook → phone), connection over USB (`adb reverse`) + Wi-Fi | Small companion app on the PC |
| 4 | **Speaker:** test whether the phone can act as a Bluetooth speaker on the custom ROM; fallback: stream PC audio over USB/Wi-Fi | Stock Android doesn't support it, so unknown on custom ROMs |
| 5 | **Bike Console** | Brainstorm first |
| 6 | **Camera Assist** (viewfinder + webcam) | Brainstorm first |

## Custom ROM options found (2026-12-14)
- [ibralyam/A50-ROM](https://github.com/ibralyam/A50-ROM): ready-made installers for SM-A505F (`a50dd`) of LineageOS 23.2 and crDroid 12.12 (Android 16), RisingOS and PixelOS.
- [XDA: LineageOS 22.1 GSI for A50](https://xdaforums.com/t/rom-gsi-15-lineageos-22-1-for-galaxy-a50.4746835/) (Android 15). Mixed reports; some users hit a "failed to mount /vendor" error.
- [XDA A50 ROM forum](https://xdaforums.com/f/samsung-galaxy-a50-roms-kernels-recoveries-ot.8683/): One UI 8.5 ports exist, but VoLTE/calls are listed as broken/untested on some.
- [Bootloader unlock guide](https://github.com/abhi963007/Samsung-A50-bootloader-unlock-and-custom-rom-installation-/blob/main/README.md). Older (LOS 20), but useful steps (patched vbmeta).
- Must test after flashing: calls, **VoLTE**, mobile data, Bluetooth, camera, fingerprint, GPS (for bike mode).

## Decisions
- **ROM: LineageOS 23.2 (Android 16)** from the A50-ROM repack. It's the cleanest Pixel-style Android, and calls aren't critical. crDroid 12.12 is plan B.
- We **don't build our own ROM**: that's months of work. Our features come as our own app on top of LineageOS, plus small system tweaks via root (Magisk/KernelSU) where needed (Bluetooth speaker mode, USB keyboard mode).
- **Hardware limit:** the A50 has **one** loudspeaker (mono). Stereo with the earpiece as a second speaker would need a ROM/audio mod; test it but don't count on it.
- **USB keyboard mode** (plug-and-play) needs root + kernel support for USB HID gadgets. Check once LineageOS is on.

## Status (2026-12-15)
- ✅ LineageOS 23.2 (Android 16, vanilla) + Mint kernel + KernelSU root
- ✅ Vibration fixed with our own AIDL vibrator service (`files/vibrator-a50`)
- ⏳ Not yet tested: Bluetooth, calls/data (no SIM), camera apps, GPS fix, fingerprint (expected broken)
- ➡️ Next: phase 2 (mode launcher) + phase 3 (PC Dock v1)

## Fix before shipping (dev-only rough edges, user 2026-12-15)
- ✅ (v1.0) PC helper is one `.exe` with a window, Start with Windows, firewall button.
- ✅ (v1.0) Wi-Fi: discovery + 6-digit pairing + token on every request; USB still works.
- PC Dock rotation defaults to fixed Landscape. → default to following the phone.
- Bike link (phone ↔ phone) is still plain text on the local network → pair it like the PC.
- PC Dock traffic is token-protected but not encrypted (plain HTTP on the LAN) → TLS or an encrypted channel before a wide release.
- Sign the APK with a real release key (today: debug key) and the `.exe` (SmartScreen will warn on an unsigned exe).
- Weather sends the saved city's coordinates to Open-Meteo (from the PC) → mention it in the privacy policy.
- Remove test data (`Pictures/originDOCK-test`) and any dev-only paths.

## Distribution plan (decided 2026-12-15, for the publish phase)
1. **Phone app on the Play Store** (also an APK on GitHub / F-Droid). It works without root; root features are optional extras. Needs our own brand name (avoid "A50"/Samsung), an AAB build, a privacy policy, Data Safety, and a 12-tester / 14-day closed test.
2. **Onboarding** in the app: "Get the PC helper: <domain>/dock". The domain redirects to `github.com/<user>/<repo>/releases/latest/download/DockHelper.exe` (always the newest).
3. **PC helper = a tray app that auto-starts at login**, *not* a Windows Service. Services run in session 0 and can't touch the user's audio, brightness, media keys, lock or app launching. Packaged as a single `.exe` (PyInstaller) and built by GitHub Actions from public source.
4. **Wi-Fi pairing:** the helper is announced via mDNS. It shows a **QR** (one-time key + certificate fingerprint) → the phone scans it (Google code scanner; fallback: type a 6-digit code on phones without Google services). After that, encrypted connection and auto-reconnect. The USB/adb mode stays as an "advanced" option.
5. Users see a one-time Windows Firewall "allow on private networks" prompt, and a SmartScreen warning until the `.exe` is code-signed (Microsoft Trusted Signing, about $10/month).
