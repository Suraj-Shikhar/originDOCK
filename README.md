# originDOCK

Turn an old Android phone into a dock/companion device for your laptop/PC, a bike dashboard, a camera monitor or a photo frame. (Built and tested on a Samsung Galaxy A50 running LineageOS.)

Status: **v1.0** — PC Dock, Bike, Camera Assist and Gallery modes; Wi-Fi pairing with a one-file Windows helper.

## Use it (v1.0)

**Phone (any Android 11+):** install `originDOCK.apk` (from Releases). The intro screen explains everything on first start.

**Windows PC (only for PC Dock):**
1. Download and open **`originDOCK Helper.exe`**. No install, no Python. It shows a window with a **6-digit code**.
2. Click **Allow through Windows Firewall** in that window (once), so the phone can reach it over Wi-Fi.
3. Tick **Start with Windows** if you want it always ready.
4. On the phone: **PC Dock**. It finds the PC on the same Wi-Fi by itself; type the code once. Next time it connects automatically.

A USB cable also works (USB debugging on, adb on the PC): no code needed then.
Bike, Camera and Gallery don't need a PC at all.

Build them yourself: `app/build.sh` (Android, plain SDK) and `dock/build-helper.cmd` (Windows helper, PyInstaller).

## Repo layout
| Path | What |
|------|------|
| `docs/JOURNAL.md` | Step-by-step log of every session (source for the documentary) |
| `docs/HARDWARE.md` | Phone specs and limits that shape what's possible |
| `docs/TROUBLESHOOTING.md` | Every problem we hit: symptom → cause → fix |
| `docs/INSTALL-PLAN.md` | Parts, sources and checksums for the new OS |
| `docs/SCRIPT.md` | Video script (open/closed loops, reel map) |
| `docs/FEATURES.md` | Features per mode: v1 + final-version candidates |
| `docs/VISION.md` | Modes, roadmap, decisions |
| `files/` | Scripts: OBS control, screenshots, vbmeta, vibrator HAL, boot scripts |
| `app/` | The phone app (normal app, not a launcher): "Choose mode", fullscreen dock view (plain SDK build, no Gradle) |
| `dock/` | PC helper + dock UI + Claude Code notifier |

## Reproduce it
Steps will be added as they're proven to work. See `docs/JOURNAL.md` for the full story.
