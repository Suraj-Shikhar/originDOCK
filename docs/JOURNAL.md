# Build Journal

One entry per session. Keep: goal, what we did, decisions + why, open questions.

---

## Session 1 — 2026-12-14 — Kickoff
**Goal:** Repurpose an unused Samsung Galaxy A50 (stock OS) as a dock for a laptop/PC; document everything for a documentary + public GitHub repo.

**Done**
- Created repo structure: `README.md`, `docs/JOURNAL.md`, `docs/HARDWARE.md`, `files/`.
- Wrote down known A50 hardware limits (no USB video out, USB 2.0, no DeX).

**Decisions**
- Docs live in-repo as Markdown so GitHub renders them with no extra tooling.
- Only add a step to the README once it's proven working; the journal keeps the full story incl. dead ends.

**Next session**
- Brainstorm dock features together.
- Verify the hardware table on the real phone.

---

## Session 1b — 2026-12-14 — Video script format
**Goal:** Write a script alongside the build for one long video plus a series of reels.

**Done**
- Added `docs/SCRIPT.md`, built from open/closed loops: question → answer → new question. Each reel closes one loop and opens the next.
- Wrote the hook and Loop 1 (why the A50 can't be a desktop: no video out, no DeX). Left Loop 2 open for the feature brainstorm.

**Decisions**
- Each loop can stand alone, so a reel is just "the answer to this loop + the question of the next one".
- Facts tagged `[VERIFY]` must be checked on the real phone before recording.

---

## Session 2 — 2026-12-14 — Specs + existing solutions
**Done**
- Checked the specs on the phone: One UI 3.1, Android 11, 4 GB RAM, 64 GB storage, India variant. Updated `HARDWARE.md`.
- Researched existing phone→PC dock tools and grouped them into 5 categories in `docs/RESEARCH.md`: second screen, macro pad, system monitor, phone↔PC integration, keeping the phone healthy.
- Added Loop 2 part 1 to `SCRIPT.md`.

**Decisions**
- The specs are more than enough. The PC does the heavy lifting, and the phone only displays things and sends taps.
- The gap: each tool does one job, and none is designed for an old phone that stays plugged in all the time. Our custom dock should fill that gap.

**Next**
- Brainstorm features for the custom dock and decide what to reuse vs. build.
- Check the model number and whether *Protect battery* exists on this firmware.

---

## Session 2b — 2026-12-14 — Capturing B-roll
**Done**
- Added `files/snap.ps1`, which takes a full-screen screenshot and saves it to `media/snaps/<time>-<label>.png`. Tested it and it works at 1920×1080.
- Added `.gitignore` with `media/` in it, so raw footage and screenshots never go into the repo.

**Decisions**
- Claude takes a screenshot at each milestone (a new tool running, the first time the phone connects, and so on).
- Live video is recorded with OBS (already installed). Use its Replay Buffer to save the last few minutes after something good happens.
- Clean up the desktop (personal files, wallpaper) before anything that will be published.

---

## Session 2c — 2026-12-14 — Dual-monitor capture + OBS
**Done**
- `snap.ps1` now captures every monitor (or one with `-Screen N`). Fixed cropping on the LG monitor: Windows shrinks screenshots when the two monitors use different display scaling, so the script now asks for each monitor's real pixels (per-monitor DPI awareness).
- Wrote `docs/RECORDING.md`: OBS settings, hotkeys, scenes, Replay Buffer, and a privacy checklist.

**Decisions**
- Before each planned B-roll moment, Claude stops and gives a 🎬 cue, and waits for "go" before doing anything.
- Replay Buffer stays on, to catch moments nobody planned.

---

## Session 2d — 2026-12-14 — Claude controls OBS
**Done**
- Added `files/obs.ps1`. It talks to OBS's built-in WebSocket server (protocol v5) using only .NET classes that ship with Windows, so nothing to install. Commands: start/stop recording, switch scene, turn on and save the replay buffer, status.
- Checked the error message for when OBS is closed. Not yet tested with OBS running.

**Decisions**
- When OBS is open, Claude starts and stops recordings around important actions, so the user doesn't have to press anything.
- The password stays in the `OBS_WS_PASSWORD` environment variable, never in the repo.
- Update: `obs.ps1` now points OBS's recording folder at `media/recordings` (OBS request `SetRecordDirectory`, needs OBS 30+) and renames each clip to `<time>-<label>` when it stops. That works for recordings and saved replays.
- ✅ Tested with OBS 33: Claude started and stopped a recording itself. The 5.6 s, 1920×1080 clip saved as `media/recordings/20261214-170554-obs-test.mp4`. The script now also reads the saved password from Windows, so a restart after `setx` isn't needed. Gotcha: the server stays off until *Enable WebSocket server* is ticked **and** Apply is pressed.
- OBS now records **MKV**, which survives a crash. `obs.ps1 stop` remuxes each clip to MP4 with ffmpeg (`-c copy`: no re-encoding, so no quality loss and it takes seconds) and deletes the MKV only if the remux succeeds. ✅ Tested: `20261214-171012-remux-test.mp4`, whose encoder tag `Lavf` shows ffmpeg did the remux.

---

## Session 3 — 2026-12-14 — Vision expanded
**Goal changed:** not just a laptop dock. Wipe One UI, install a clean light Android, and make the phone **multi-mode**: Phone / PC Dock / Bike Console / Camera Mirror, chosen at boot or from settings.

**Earlier picks (still valid for PC Dock v1):** macro buttons, notifications mirror, connection USB + Wi-Fi.
**New PC Dock wishes:** laptop speaker, OBS hotkeys, app tiles for PC apps, a notification when a Claude terminal task finishes.

**Done**
- Researched custom ROMs for SM-A505F. LineageOS 22.1/23.2, crDroid 12.12, PixelOS and RisingOS builds exist. VoLTE support is unclear.
- Speaker research: stock Android can't act as a Bluetooth speaker (A2DP sink). Might be possible on a custom ROM, needs testing; fallback is streaming audio over USB/Wi-Fi.
- Wrote `docs/VISION.md` with modes, a phased roadmap and risks.

**Open questions:** SIM carrier (VoLTE), what "camera mirror" means, whether "any laptop" means no install on the laptop.
- **Answers:** calls are not important (BSNL SIM as a fallback). "Camera mirror" = a monitor for the main phone while filming, plus a webcam option. "Any laptop" = both plug-and-play and full mode with a helper app. Wants dual-speaker audio.
- **Decided:** LineageOS 23.2 (plan B crDroid). No ROM of our own, our app sits on top. Told the user the A50 is mono (one speaker).
- Installed `adb`/`fastboot` (Google Platform-Tools 37.0.4) and scrcpy 5.0.1 via winget.

---

## Session 4 — 2026-12-14 — Phone connected
**Done**
- Enabled USB debugging. The phone restarted after "Allow" was tapped and came back about 80 s later. Connected over adb.
- Read the specs over adb (see `HARDWARE.md`): SM-A505F, firmware `A505FDDS9CWA2` (bootloader rev 9), **OEM unlocking already allowed**, Knox intact.
- 🎬 `media/recordings/20261214-224225-first-phone-connect.mp4`, 📸 `media/snaps/20261214-224224-phone-first-connect-specs-screen2.png`
- Checked ibralyam/A50-ROM in detail:
  - It packages each ROM (system image + vendor + Mint kernel with KernelSU + MultiDisabler) as one TWRP zip.
  - **Known broken on all its ROMs: fingerprint, vibration, ultrawide and macro cameras.**
  - It turns encryption off.
  - **No GitHub releases and no SHA-256 hashes.** The downloads apparently come via Telegram, so they can't be verified or linked for viewers.
  - Its parts do come from public sources. Mint kernel 1413 is on GitHub (FreshROMs) with Android 11 vendor builds.

**Open decision:** use the unverifiable one-zip repack, or assemble from the original GitHub sources (reproducible for viewers).
- **Decisions:** build from **original parts** (reproducible); **vibration is a must**.
- Vibration investigation:
  - The motor is `/sys/class/timed_output/vibrator/enable` (simple ms timer).
  - The stock vendor also exposes the standard `android.hardware.vibrator@1.3` HAL.
  - So it's fixable on a GSI: stock vendor HAL → KernelSU HAL module → root write from our app.
- Found official **TWRP 3.7.0 for a505f** (maintainer GiovanYCringe). Its notes say a vbmeta with verification disabled is required, or the phone won't boot.
- Device-specific LineageOS trees for the A50 are old (2022–2023), so we use the GSI route on the stock Android 11 vendor.
- Wrote `docs/INSTALL-PLAN.md`.

---

## Session 5 — 2026-12-14 — Gathering original parts
**Done**
- Downloaded into `downloads/` (gitignored) and hashed:
  - TWRP 3.7.0 for a505f, from dl.twrp.me. **Hash matches official** (`9034d7bf…`). The tar contains only `recovery.img`.
  - Mint kernel 1413 `A11.AOSP-Enforcing-KSU`, from FreshROMs' GitHub release (`ed93b5d4…`).
  - multidisabler v3.1, zipped from ianmacd's repo, commit `df9e06e` (`aac26721…`). Last commit was 2020, but it handles the A50.
- Switched the flash tool to **Odin3**, because Thor is archived.
- The firmware downloader is **Bifrost** (1.7k★, maintained).

**Blocked (needs the user)**
- Firmware download: Samsung's servers need the phone's real IMEI. Claude's attempt with a placeholder IMEI was blocked, rightly. The user downloads it in Bifrost with their own IMEI.
- Building `vbmeta_disabled.tar` with AOSP avbtool was blocked by Claude Code's safety system: switching off verified boot needs the user's explicit approval.

---

## Session 6 — 2026-12-14 — Firmware, vbmeta, OS choice
**Done**
- The user downloaded the stock firmware with Bifrost (their own IMEI). It went into `downloads/firmware/`, and Bifrost itself into `PHONE/` (gitignored).
  - Claude extracted it and checked Samsung's built-in MD5 trailers: **all 5 parts OK** (AP 4.8 GB, BL, CP, CSC, HOME_CSC).
  - The version `A505FDDS9CWA2` matches the phone exactly. That's the undo button.
- With the **user's explicit approval**, built `files/vbmeta/vbmeta_disabled.tar` using AOSP avbtool (`make_vbmeta_image --flags 3`, algorithm NONE). sha256 `f7a0ce14…7caddf92` (the hash changes per build because of the tar timestamp).
- **OS choice: MisterZtr LineageOS 23.2 GSI (Android 16), VANILLA-EXT4, 2026-05-24 build.**
  - The user wants it "light like Linux".
  - Its release notes say "Added support for Android 11 vendors".
  - EXT4 because EROFS needs kernel ≥5.4, and the A50 runs 4.14.113.
  - The image is 2.5 GB and the system partition is 5.0 GB, so it fits.
  - md5 from SourceForge: `341fd678e507d8bfe790c4910d443bea`.
- **Google decision:** vanilla + Aurora Store (Play Store apps without Google) + F-Droid. Organic Maps for bike navigation (offline). microG if Google Maps is wanted. Need to verify that this GSI supports microG's signature spoofing.
- Rewrote `docs/SCRIPT.md` as a full spoken script:
  - 10 loops, a hook that only the finale closes ("Choose mode"), and a bonus reel ("my AI presses record by itself").
  - Added the "AI said no" story beat and a list of footage already captured.
- GSI downloaded (about 50 min, roughly 350 KB/s from SourceForge). **md5 matches official** `341fd678…`. Extracted with 7-Zip (installed via winget): `LineageOS-23.2-20260524-VANILLA-EXT4-GSI.img`, 2.6 GB.
- **All parts are now ready and verified.** Next: unlock the bootloader (wipes the phone, trips Knox), which needs the user's go.

---

## Session 7 — 2026-12-15 — Bootloader unlock
**Done**
- Pre-checks: battery 83%, `oem_unlock_allowed=1`, `flash.locked=1`, `warranty_bit=0`.
- **Volume buttons are stiff.** An adb `getevent` test showed both work, but Volume Up needs a firm press on its upper half. The first test caught only Volume Down.
- Tried `adb reboot download`. It goes straight to "Downloading…" (Odin mode) with **no unlock option**, so the unlock screen needs the key combo.
- **Easy combo with stiff buttons:**
  1. Phone off, cable in the phone but **unplugged at the laptop end**.
  2. Hold Volume Up + Volume Down.
  3. Plug the cable into the laptop.
  - Result: Warning screen → long-press Volume Up → confirm with Volume Up → wipe.
- 🎬 `media/recordings/20261215-003054-unlock-prechecks-battery-oem.mp4`, 📸 `media/snaps/20261215-004555-unlock-easy-button-combo-steps.png` (the 45-min static unlock recording was replaced by this single frame).
- **Bootloader unlocked, phone wiped.** Verified over adb after setup: `flash.locked=0`, `verifiedbootstate=orange`. **Knox is still `0`.** It trips when the first custom binary (TWRP) is flashed, not at unlock.
- Samsung USB driver (`ssudbus`) was already installed. Odin isn't yet; the user downloads it (there's no official source).

**Next:** re-enable USB debugging, then confirm `flash.locked=0`. Then Odin: TWRP + vbmeta.

---

## Session 8 — 2026-12-15 — Flashing TWRP with Odin
**Prep**
- Odin3 v3.14.4 (downloaded by the user, no official source). Unsigned, **Windows Defender: no threats**. sha256 `695479DF1D37953538E89005B6C9ECF5397261F4B49F9B6C1A99FC5967E83723`.
- Combined TWRP `recovery.img` + `vbmeta.img` into one Odin AP file: `downloads/twrp/AP_twrp-3.7.0_vbmeta-disabled.tar` (sha256 `838da4eb…9a241a366f`).
- `adb reboot download` puts the phone straight into Odin mode, with no button combo needed for flashing.

**Problems hit**
- ⚠️ **Odin didn't open.** It needs **administrator rights**, and the UAC prompt got lost, so the window never appeared and nothing showed on the PC. Windows *did* see the phone (`SAMSUNG Mobile USB CDC Composite Device`, `VID_04E8&PID_685D`). Fix: right-click → *Run as administrator* (or `Start-Process … -Verb RunAs`). Odin then showed `0:[COM8]` and "Added!!".
- Python on Windows can't open Git Bash `/e/...` paths, so use `E:/...`.
- ❌ **Odin FAIL:** the phone said **"Only official released binaries are allowed to be flashed"**. The user tried twice. Odin greyed out after the failure.
  - Cause: Samsung's anti-theft lock (KG/RMM). After an unlock it blocks custom binaries until it verifies over the internet.
  - Nothing was written, and the phone is unharmed.
  - Next: read `KG STATE` on the download screen, boot to Android on Wi-Fi, check OEM unlocking, retry.
- 🎬 `media/recordings/20261215-020248-odin-fail-only-official-binaries.mp4`
- After the failure, **OEM unlocking was missing** from Developer options. adb showed **Wi-Fi off, no internet** (`INTERFACE_DISABLED`, no default network).
  - Samsung's KG client (`com.samsung.android.kgclient` 2.3.16) needs to contact Samsung after an unlock before custom binaries are allowed.
  - Turned Wi-Fi on (ping OK) and ran *Software update* to force a check-in.
- Gotcha: `adb` isn't on PATH in Git Bash (winget link dir). Use the full path: `.../WinGet/Packages/Google.PlatformTools*/platform-tools/adb.exe`.
- ✅ **Retry after the KG check-in:** OEM unlocking visible again → Odin **PASS** → booted straight into **TWRP** with Vol Down+Power → Vol Up+Power. Knox is now tripped.
- TWRP: **Format Data** (`yes`) → Reboot → Recovery.
- ❌ **USB is dead in TWRP 3.7.0_11 on this phone.** Windows enumerates no device at all: not adb, not MTP, not even sideload mode. The same cable works in download mode, so it's TWRP. Plan B: copy the files via microSD or an OTG pen drive.
- 🎬 `media/recordings/20261215-022229-twrp-flashed-usb-dead.mp4`
- Plan B: a **SanDisk 64 GB USB pen drive (H:)**.
  - It was a leftover Windows installer stick (32 GB FAT32 partition, the rest unallocated).
  - Repartitioning needed **admin rights** (the same issue as Odin). Repartitioned to the full **57.3 GB as exFAT** (Windows can't make FAT32 above 32 GB), label `DOCK`.
  - Copied multidisabler, Mint kernel and the GSI image to `H:\dock\`. **All 3 sha256 match** the sources.
  - 📸 `media/snaps/20261215-023745-usb-drive-ready-files-verified-screen2.png`
- **Rule change (user feedback):** don't record the static PC screen while the work happens on the phone. Take a snapshot instead, and film the phone with a camera.
- Renamed the B-roll files: remuxed the 2 unnamed OBS `.mkv` clips to `.mp4` with descriptive names, and renamed the user's `Bifrost.png` (IMEI already redacted). The script lists all footage under `✅ HAVE`. Added Loops 12 (Odin admin + KG check) and 13 (dead TWRP USB → pen drive).
- ❌ **The pen drive also shows USB-OTG (0 MB), even as FAT32** (repartitioned to 32 GB FAT32 as admin, files re-verified). So it's not the file system: **USB (host and device) is completely dead in official TWRP 3.7.0_11** on this phone.
- Found a fallback recovery: **ibralyam Hybrid TWRP 3.7.1_12**. It's built by public GitHub Actions CI (run 44709240838) for the A505F + Mint kernel. The `TWRP_hybrid_A50.zip` sha256 `62807a09…3ce33d` matches its SHA256SUMS. Not flashed.
- **Card route:** no card reader was found, so the user put the microSD into their **OnePlus Nord CE5** and connected it over MTP.
  - Claude copied the files over MTP (Windows Shell COM) into `SD card/A50-DOCK/{1-install,2-fallback,3-apps}`.
  - The SD card is 16 GB. The user's own files were left untouched.
  - All sizes match.
- Apps downloaded for after the first boot (official sources):
  - F-Droid `dac55a0d…` (+ .asc)
  - Organic Maps 2026.12.02 `d2cf20e0…`
  - microG GmsCore 0.3.18 `1094fa60…`
  - microG Companion `3f1bde2f…`
  - **KernelSU Manager is missing:** the rsuntk `v1.0.3-38-legacy` release has gone from GitHub. Get a matching manager after boot.

---

## Session 9 — 2026-12-15 — 🎉 LineageOS boots
**Install (in TWRP, from the microSD):** multidisabler → Install Image → LineageOS `.img` → **System Image** → Mint kernel zip → Reboot System.
- The `.img` was hidden at first: TWRP lists only zips until you tap **Install Image**.
- First boot: USB showed up at about 220 s, and `sys.boot_completed=1` at **about 350 s**.

**Health check over adb** (🎬 `media/recordings/20261215-033932-lineageos-first-boot-health-check.mp4`)
| Item | Result |
|------|--------|
| OS | LineageOS `23.2-20260524-VANILLA-EXT4-GSI`, Android 16, patch 2026-05-01 |
| Kernel | `4.14.194 - Mint Beta 1413` |
| RAM | MemAvailable **1.46 GB** / 3.5 GB, zram swap 2.75 GB. 566 processes, biggest: system 242 MB, SystemUI 208 MB |
| Storage | /data 50 GB free; SD card mounted (`894D-1D1D`) |
| Camera | 3 camera devices exposed |
| Audio | speaker OK |
| Wi-Fi / GPS | on / providers enabled |
| USB | works in Android (unlike TWRP) |
| Bluetooth | off (not tested yet) |
| SIM | none inserted |
| **Vibration** | ❌ `vibratorIds = []`. The Samsung `vendor.samsung.hardware.vibrator@2.2-service` **runs**, but it only offers **HIDL** `android.hardware.vibrator@1.x`. The Android 16 framework only uses **AIDL** vibrators, so it sees none. The phh Treble app (with an `a50` overlay) has no vibrator toggle |
| Root | `su` not available; KernelSU needs its manager app (the matching version is not yet found) |

**Next**
1. Get a KernelSU manager that matches the Mint 1413 KSU (legacy).
2. Vibration fix: a root module adding an **AIDL** vibrator service that writes to `/sys/class/timed_output/vibrator/enable`.

---

## Session 10 — 2026-12-15 — Root (KernelSU)
- The Mint kernel's KernelSU comes from the **rsuntk/KernelSU** submodule, commit `32548de` (2025-04-13). Its manager signature check is `KSU_EXPECTED_HASH c371061b…`, which is **tiann's official key**. So the official manager is accepted, and a self-built one would be rejected.
- The rsuntk `v1.0.3-38-legacy` manager is gone from GitHub, so we used the official **tiann/KernelSU v1.0.3** (`KernelSU_v1.0.3_12018-release.apk`, sha256 `63c69478…6c23430`).
- Result: **KernelSU Working, kernel KSU version 12132**, SELinux Enforcing. 📸 `media/snaps/20261215-034332-kernelsu-manager-first-open-phone.png` (captured with `adb exec-out screencap`).
- ⚠️ Ignore the in-app "New version 32767" upgrade prompt. Newer managers drop non-GKI kernels.
- Phone screen B-roll can now come straight from adb screencap / scrcpy.

---

## Session 11 — 2026-12-15 — 🎉 Vibration fixed (our own AIDL vibrator HAL)
**Diagnosis**
- With root: `echo 400 > /sys/class/timed_output/vibrator/enable` → **the motor buzzes**, so the hardware and kernel driver are fine.
- The Samsung HIDL service runs, but Android 16 only binds **AIDL** `android.hardware.vibrator.IVibrator/default`, and only if it's **declared in VINTF**.

**Built** `files/vibrator-a50/` (about 60 lines of our own C++)
- Toolchain from dl.google.com, SHA-1 verified: **NDK r30** + **build-tools 37** (`aidl.exe`).
- Interface: AOSP frozen **IVibrator v1** (`aidl_api/android.hardware.vibrator/1`, hash `eeab78b6…`) → `aidl --lang=ndk --stability=vintf --version=1 --hash=…`.
- Binder C++ headers come from AOSP tag `android-16.0.0_r1` (`frameworks/native/libs/binder/ndk/include_{ndk,cpp,platform}`). The NDK alone lacks them.
- Links against the phone's own `/system/lib64/libbinder_ndk.so` (pulled over adb) for `AServiceManager_addService` / `ABinderProcess_*`. Result: a 105 KB arm64 binary.
- `on(ms)` → writes ms to timed_output; `off()` → 0. Effects, amplitude and composition are reported as unsupported, so Android falls back to timed pulses.
- Installed with `install.sh` (also `install.sh uninstall`) into `/vendor`:
  - `bin/hw/android.hardware.vibrator-service.a50` (`hal_vibrator_default_exec`)
  - `etc/init/….rc` (class hal, user system)
  - `etc/vintf/manifest/….xml` (AIDL v1 IVibrator/default)

**Testing path**
1. `--test` self-pulse OK.
2. As root, it registered "found", but the framework still showed `vibratorIds = []` after a soft restart, because it wasn't declared in VINTF.
3. Ran under `runcon u:r:hal_vibrator_default:s0` before rebooting. It registered, with no AVC denials for the service.
4. Rebooted. Boot completed in about 50 s. init started it as `system` in `hal_vibrator_default`. **`vibratorIds = [0]`**. `cmd vibrator_manager synced -f oneshot 700` returned OK.

**Mistakes made along the way:** Git Bash paths again (Windows clang ignored `-L/e/...`, so use `-LE:/...`), and `pkill -f` killed its own `su -c` shell (use `killall <name>`).
**Recovery if boot ever hangs:** TWRP → File Manager → delete `/vendor/etc/vintf/manifest/android.hardware.vibrator-service.a50.xml`.
- ✅ **User confirmed** they felt the 700 ms buzz sent through Android (`cmd vibrator_manager`). Vibration is fixed end to end.

---

## Session 12 — 2026-12-15 — Feature decisions
- **Boot:** always ask for the mode (no auto-pick). **v1 PC Dock:** OBS buttons, Claude Code notifications, laptop speaker. **Minimal UI.** **Charge cap 80%.**
- The screen is an **aftermarket LCD** (not AMOLED), so burn-in mitigation isn't needed. HARDWARE.md updated.
- Researched real products (Stream Deck/+, Razer Stream Controller, MX Creative Console, Touch Portal, Bitfocus Companion, Turing Smart Screen, Chigee AIO-6, Tripper Dash, Beeline Moto II, FieldMonitor, Sony Monitor & Control) → final-version candidate list in `docs/FEATURES.md`.

---

## Session 13 — 2026-12-15 — V1 build: charge cap, "Choose mode", PC Dock
**Charge cap 80%**
- Samsung's "Protect battery" node is `/sys/class/power_supply/battery/batt_full_capacity`. `echo 80 >` → status changed instantly from *Charging* to *Not charging* (battery was at 92%). The hardware does it, so it costs nothing.
- ❌ Installing as a KernelSU module failed (`ksud module install` → "Mounting image: Function not implemented (os error 38)"). This legacy KSU can't mount module images on the Mint kernel.
- ✅ Used KernelSU's general boot scripts instead: `files/boot-scripts/a50-charge-limit.sh` → `/data/adb/service.d/` (the cap is read from `/data/adb/a50_charge_limit`, default 80). *Not yet checked after a reboot.*

**Phone app `app/` (17 KB APK)**
- Built with plain SDK tools, no Gradle: Microsoft OpenJDK 21 (winget), `platform-36_r02` android.jar (SHA-1 ✅), build-tools 37 (aapt2, d8, zipalign, apksigner). `app/build.sh`.
- It's a HOME activity. It shows **"Choose mode" on every boot** (detected with `Settings.Global.BOOT_COUNT`), then: Phone → hands over to the LineageOS launcher; PC Dock → fullscreen WebView of `http://127.0.0.1:8765/`; Bike/Camera → "coming soon".
- JS bridge: `Dock.setMode / chooseMode / vibrate / retry`. Set as home with `cmd package set-home-activity dev.a50dock/.MainActivity`.
- 📸 `snaps/20261215-041635-choose-mode-v1-phone.png`

**PC Dock `dock/`**
- `server.py` (stdlib) + `ui.html` + `notify.py`. `adb reverse tcp:8765` is refreshed every 5 s, so USB replug works.
- OBS buttons go through `files/obs.ps1` (new commands: `scenes`, `mute`). The UI loaded the user's real OBS scenes.
- Notifications use server-sent events → tile + vibration. Claude Code hooks were added to `~/.claude/settings.json` (Stop → "✅ Task done", Notification → "⏳ Needs your input"); backup at `settings.json.bak-dock`.
- 📸 `snaps/20261215-041759-pc-dock-v1-first-run-phone.png`

**Hiccups:** `javac -q` isn't a valid flag, and `grep || true` hid the error, so no classes were built. A folder stayed locked while the shell's cwd was inside it.
**Still to do in v1:** laptop **speaker**; check the charge cap after a reboot; Wi-Fi fallback (later).

---

## Session 14 — 2026-12-15 — PC Dock UX rebuild (user feedback)
**Feedback:** "minimal" meant the colour palette and design, not the UX. The v1 dock was portrait, needed scrolling for OBS, and had everything on one page.
**Rebuilt** (`dock/ui/`, app v0.2, 21 KB):
- **Landscape.** Home = PC stats (CPU/RAM via Win32 `GetSystemTimes`/`GlobalMemoryStatusEx`, GPU via `nvidia-smi` [RTX 3050 Ti], disk, laptop battery, uptime) + phone info (Wi-Fi, Bluetooth, battery) + **tiles** the user picks.
- Each tile opens its own full screen: **Clock**, **Notifications** (history), **Music** (media keys + Windows now-playing via `nowplaying.ps1`), **OBS** (REC/replay/mic + all scenes, **no scrolling**), **Settings** (tile multi-select, background).
- **Floating notification** on every screen (5 s + vibration).
- **Smartwatch-style drawer** (swipe down from the top): Wi-Fi, Bluetooth (via root `cmd wifi` / `cmd bluetooth_manager`), Torch, **Rotate** (Landscape → Flipped → Portrait → Auto; the user asked mid-build), Mode, Settings, brightness (window only).
- **Image/video backgrounds** (muted loop; the server supports HTTP Range so videos stream).
- **Settings saved on the PC** (`dock/data/settings.json`), so mode switches don't lose them. The app keeps the last mode in its own prefs.
- 📸 `snaps/20261215-043913-pc-dock-v2-home-phone.png`, `…043941-pc-dock-v2-obs-phone.png`, `…043945-pc-dock-v2-drawer-phone.png`

**Bug hit:** two helpers ran at once (the user's `start-dock.cmd` + mine). Windows let both bind :8765, and the old one answered. Fixed with `allow_reuse_address = False`.
**Pending:** root grant for the app (Wi-Fi/BT toggles), background test with a real video, laptop speaker.

---

## Session 15 — 2026-12-15 — Dock v3 (user feedback #2)
**Feedback:** store settings and the background on the **phone**, with a button to pick the background; add PC brightness, volume, Wi-Fi and Bluetooth controls under the stats; add a small clock on home; move phone Wi-Fi/BT off home (drawer/Settings); show 💻 laptop and 📱 phone battery together.
**Done** (app v0.3, 29 KB)
- Settings are in the app's SharedPreferences (`Dock.getSettings/saveSettings`). Background: Settings → *Choose from phone* (`ACTION_OPEN_DOCUMENT`, image/video) → copied to app storage → served to the page at `/phone-bg` by `shouldInterceptRequest`, with Range support for looping video. Removed the PC-side `dock/data` and `dock/backgrounds`.
- `dock/pc.ps1`: brightness via WMI (tested 100 → 90 → 100%) and Wi-Fi/Bluetooth radios via WinRT `Windows.Devices.Radios`, no admin. **Radio toggling not live-tested**, because it could cut the session's internet or the user's BT devices. `LockWorkStation` for Lock. Volume uses the media keys.
- 📸 `snaps/20261215-045244-pc-dock-v3-home-phone.png`, `snaps/20261215-045253-pc-dock-v3-settings-phone.png`
**Not tested yet:** picking a background (needs the user to pick a file), PC Wi-Fi/BT toggles, Lock.

---

## Session 16 — 2026-12-15 — Dock v4 (user feedback #3)
**Feedback:** remove the swipe-down drawer (the phone's own notification bar exists); put the Windows 11 quick-settings controls (Wi-Fi/SSID, Bluetooth, airplane, brightness + volume sliders, output/input device switch) on the main page next to the stats; tiles on a second page you swipe to; show the mouse and Bluetooth device batteries; make Mode reachable from the notification bar.
**Done** (app v0.4, 25 KB)
- `dock/audio/audio.cs`: a C# Core Audio tool (`IMMDeviceEnumerator`, `IAudioEndpointVolume`, undocumented-but-stable `IPolicyConfig` for the default device). Compiled with Windows' built-in `csc.exe` (no install), and auto-built on first helper start. Takes 0.28 s. Matched the user's Windows flyout exactly (3 outputs, 2 inputs, volume 66). Set-volume and set-default tested idempotently.
- `dock/btbattery.ps1`: Windows' Bluetooth battery property `{104EA319-…} 2`, filtered by connected `{83DA6326-…} 15`. Found **EvoFox BT (mouse) 45%**. The first version took 50 s; batching made it 2.6 s; it runs in the background every minute.
- `pc.ps1`: absolute brightness (slider) + `All` radios = airplane. SSID from `netsh wlan show interfaces` every 15 s.
- UI: page 1 = stats + batteries + Windows-style panel + sound sheet; page 2 = tiles (scroll-snap, page dots). Drawer removed; rotation and mode moved to Settings.
- Android: **quick-settings tile "Dock mode"** (`TileService` → `startActivityAndCollapse(PendingIntent)` → *Choose mode*), added first with `cmd statusbar add-tile`. Removed the unused torch/brightness bridges.
- 📸 `snaps/20261215-050801-pc-dock-v4-home-phone.png`, `…050814-pc-dock-v4-sound-sheet-phone.png`, `…050818-pc-dock-v4-tiles-page2-phone.png`, `…050821-quick-settings-dock-mode-tile-phone.png`

---

## Session 17 — 2026-12-15 — Fixes + 6 UI concepts
**Fixes (app v0.5)**
- Vibration "not working": `dumpsys vibrator_manager` showed `dev.a50dock … finished 400ms`, so it **did** vibrate. A single 0.4 s pulse is just easy to miss. Now it's a **double buzz** (250 ms / 120 ms / 250 ms, confirmed finished in 626 ms), plus a **Vibrate on/off** switch in Settings.
- The floating notification can be **tapped to dismiss**.
- The OBS quick button is replaced by a **PC microphone mute** (`audio.exe micmute`, default capture endpoint). OBS stays a tile.
- Gotcha: Git Bash rewrote `csc /nologo` into a path. Compile from PowerShell.

**Design review (honest):** the dock didn't look modern. Mixed emoji icons with no single icon family, an empty bottom half, no visual hierarchy, and a Windows-blue accent clashing with the stat bars.
**6 concepts** (`docs/design/concepts/*.html` → PNG at the phone's exact 2340×1080 with headless Chrome; overview `docs/design/all-concepts.png`). All use real data and Google **Material Symbols** icons:
1. Aurora Glass (frosted glass on aurora gradient, Inter)
2. Bento Lime (bento grid, Space Grotesk, lime accent)
3. Dot Matrix (Nothing-OS style, Doto + Space Mono, red accent)
4. Material You (Android 16 tonal pills, ring gauges, Roboto Flex)
5. Cockpit HUD (gauges + segmented bars, JetBrains Mono/Rajdhani, cyan/amber)
6. Paper Swiss (light theme, huge Inter Tight type, orange accent)
- Headless Chrome needs its own `--user-data-dir` when Chrome is already open, otherwise it silently writes nothing.

---

## Session 18 — 2026-12-15 — Bento Lime implemented
**User picked concept #2 (Bento Lime)** with changes: a smaller clock with the analytics under it inside the lime block; the 4 stat squares replaced by **Mute + 3 Windows-app buttons**.
**Done**
- Windows apps: `Get-StartApps` (111 apps, 1.7 s, cached by the helper). `/api/launch` only accepts AppIDs from that list → `explorer.exe shell:AppsFolder\<AppID>`. App picker sheet with search; tap `+` to add, long-press to change; saved in phone settings.
- Fonts served locally (`dock/ui/fonts/`): Space Grotesk latin (22 KB) + a **Material Symbols Rounded subset of ~40 icons (17 KB)** via Google Fonts `icon_names=`.
- `index.html` / `style.css` / `app.js` rewritten. Page 1 is a bento grid with real data (clock + stats, slots, Wi-Fi/BT, batteries, sliders/icons, now playing polled every 5 s). Page 2 and all other views restyled to match.
- 📸 `snaps/20261215-053201-pc-dock-bento-v1-home-phone.png`, `…053251-pc-dock-bento-app-search-phone.png`, `…053254-pc-dock-bento-home-app-added-phone.png`
**Note:** the test assignment put "7-Zip File Manager" in slot 1. The user can long-press to change it.
- **Distribution decided:** Play Store app → onboarding link to <domain>/dock → GitHub latest-release DockHelper.exe (tray app, auto-start, not a Windows Service) → QR/6-digit pairing over Wi-Fi. Saved in VISION.md.
- App v0.6: the **Phone** tile in "Choose mode" only shows when the app is the default home screen (`Dock.isHomeScreen()`). Kept on the dedicated A50, hidden automatically for normal (Play Store) installs.
- Found: reinstalling the APK had reset the default home to `com.android.launcher3`, so the boot picker would no longer appear. Re-set it, and added `app/install.sh`, which does install + `set-home-activity` every time.

---

## Session 19 — 2026-12-15 — Phone as PC speaker
**Goal:** the PC's sound also plays on the phone, ideally together with the laptop speakers.
- `audio.exe loopback`: WASAPI **loopback** capture of the default output (`IAudioClient` + `AUDCLNT_STREAMFLAGS_LOOPBACK`) → header `PCM <rate> 2\n` + 16-bit stereo on stdout. Tested with a 440 Hz tone: 48 kHz stereo captured.
  - **The capture still gets the sound while the laptop is muted** (peak 944 while muted). So "phone only" = mute the laptop + keep streaming.
- Helper: a TCP server on **:8766** (also `adb reverse`). Each phone connection starts `audio.exe loopback` and pumps it to the socket.
- App v0.7: `runSpeaker()` connects to 127.0.0.1:8766 and plays through `AudioTrack` (USAGE_MEDIA, PERFORMANCE_MODE_LOW_LATENCY). If more than ~150 ms is queued it skips ahead, so the delay can't grow. It reconnects every 1 s if the helper isn't up.
- UI: a 📱 speaker button next to ✈ 🎙 🔒 cycles **Off → Phone + laptop → Phone only (laptop muted) → Off** (unmutes the laptop if we muted it). The icon font was re-subset to add `speaker`/`speaker_phone`. Final placement is up to the user.
- **"Both phone speakers":** the A50 has one loudspeaker plus an earpiece; Android won't normally play media to both. That's an experiment for later.
- Gotcha (again): Python `"\n"` inside heredoc replacements became real newlines inside C#/Java literals. Use `(char)10` / `10`.
**Status:** built and installed. **End-to-end playback not yet tested.** The user was using the phone (Clock app), so the test was left to them.
- ❌→✅ **App crash-looped (user report).**
  - Cause: choosing **Phone** mode asked Android for "other home apps". On Android 11+ (**package visibility**) the app couldn't see the LineageOS launcher, only Settings' `FallbackHome`. Starting that needs `DEVICE_POWER` → `SecurityException` → crash. Because the app is HOME and remembers the mode, **every Home press crashed it again**.
  - Fix (v0.8): `<queries>` for MAIN/HOME in the manifest; skip `com.android.settings`; launch with a plain MAIN intent; catch failures and fall back to the picker instead of crashing.
  - Verified: Phone → `com.android.launcher3/.uioverrides.QuickstepLauncher`, 0 crashes.
- ✅ **Speaker end-to-end:** tap 📱 → PC runs `audio.exe loopback` → phone `AudioTrack` USAGE_MEDIA 48 kHz stereo LOW_LATENCY "started" while a 660 Hz tone played. Latency not measured yet.
- 📸 `snaps/20261215-062328-pc-dock-with-speaker-button-phone.png` (the user had set app slots: Prime Video, Riot Client, Genshin Impact)
- Speaker echo in "Phone + laptop" mode (user: "noticeably echoish", delay was about 100–200 ms). v0.9: AudioTrack buffer = minimum, backlog cap 150 → **40 ms**. Expected about 50–70 ms total; it cannot go below the ~20–30 ms echo threshold over USB/adb + the Android mixer. "Phone only" mode (laptop muted) has no echo. Waiting for user feedback on the new delay and crackle.
- User rule: one more crash → remove Phone mode and make the dock a normal app. Moving on to Camera mode; fine-tuning comes later.

---

## Session 20 — 2026-12-15 — Camera Assist (native camera mirroring), part 1
**User picked option 2:** record in the main phone's **own camera app**; the A50 mirrors its screen. Webcam goes through OBS (later). iPhone needs an AirPlay receiver: research after Android works, with a browser-link fallback.
- `MirrorService` (sender, on the main phone): MediaProjection (foreground service type `mediaProjection`) → VirtualDisplay → **H.264** MediaCodec encoder (≤1280 px long side, 4 Mbps, 30 fps, 1 s keyframes, low latency) → TCP. It finds the A50 via **NSD/mDNS** `_a50dock._tcp`, so there's no IP to type. After permission it **opens the phone's video camera app** (`INTENT_ACTION_VIDEO_CAMERA`).
- `MirrorMonitor` (on the A50): announces "A50 Dock monitor" via NSD, accepts the stream, hardware-decodes it to a SurfaceView, letterboxed, showing only the newest frames.
- Wire format: `int w, int h`, then `[int len, int flags, bytes]`.
- App v0.10 (46 KB). The Camera tile now opens `camera.html`: **Show the camera here** / **Send my screen** / Stop / Change mode.
- ✅ On the A50: the monitor shows "Waiting…", logcat `MdnsAdvertiser Adding service name: A50 Dock monitor, type: _a50dock._tcp`, 0 crashes. 📸 `snaps/20261215-064049-camera-assist-monitor-waiting-phone.png`
- **Next:** install the same APK on the main phone (OnePlus Nord CE5) and test streaming.

---

## End of day — 2026-12-15 (state saved for the next session)
- **Working:** LineageOS 23.2 + KernelSU, vibration (our HAL), charge-cap script, app v0.10 (Choose mode, Phone mode fixed, QS tile, PC Dock Bento Lime UI, notifications with double-buzz, phone speaker, Camera Assist monitor), PC helper with stats/controls/audio devices/BT batteries/app launch/OBS/now playing.
- **Next session:** Camera Assist part 2. Install `app/build/a50dock.apk` on the OnePlus Nord CE5 → same Wi-Fi → A50 "Show the camera here" + OnePlus "Send my screen" → measure latency and quality. Then the OBS webcam, then iPhone (AirPlay receiver research / browser fallback).
- **Parked:** UI polish (placement to be decided by the user), speaker echo tuning, verify the charge cap after a reboot, Bike mode, publish phase (see VISION.md → Distribution plan).
- **Rule:** if the app crashes once more, remove Phone mode (the dock becomes a normal app).
