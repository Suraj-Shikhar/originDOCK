# Video Script: Open/Closed Loops

**Format:** each loop = **Q** (open) → **A** (close) → next **Q** (open). Every loop ends on an unanswered question.
**Reels:** Reel N = Loop N's answer + Loop N+1's question → "answer in the next reel / full video link".
**Long video:** all loops back to back. The hook opens a question that only the finale answers.

Tags: `🎙` spoken line · `📝` on-screen text · `[B-ROLL]` shot to film · `✅ HAVE` footage already captured (`media/`) · `[VERIFY]` check before recording.

---

## Hook (cold open, ~15 s)
🎙 "This phone has been sitting in a drawer for four years. By the end of this video, every time I open it, it'll ask me one question. And depending on my answer, it becomes a completely different device."
📝 *"Dock? Bike? Camera? Gallery?"*
`[B-ROLL]` Drawer opens → dusty A50 → hard cut to black, with a single line of text on screen: "Choose mode".
> Big loop, opened here and closed only in the finale: *what's the question, and how does it work?*

---

## Loop 1: Can it just plug into a monitor?
🎙 **Q1:** "Some Samsung phones turn into a full computer with one cable. Can this one?"
🎙 **A1:** "No. No video out over USB-C, no DeX `[VERIFY]`, and the port is old USB 2.0. So it can't *be* the computer. It has to *work for* the computer."
`[B-ROLL]` USB-C → HDMI cable, monitor says "No signal".
🎙 **Open →** "So what can a seven-year-old phone actually do for my PC?"

---

## Loop 2: People already do this… sort of
🎙 **A2:** "Turns out people already do this, just in pieces. One app makes your phone a second screen. Another makes it a Stream Deck. A third shows your CPU temperature. That's four apps fighting over one old phone, and none of them is built for a phone that stays plugged in all day."
`[B-ROLL]` Quick cuts through Deskreen, Macro Deck, PC HW Monitor (screen recordings).
📝 *"4 apps. 0 that do it all."*
🎙 **Open →** "So do I install those… or build one thing that does it all?"

---

## Loop 3: One phone, many modes
🎙 **A3:** "I'm building it. And not just a dock: a phone that *becomes* what I need. A clean phone for calls. A dock on my desk, with OBS buttons, a speaker for my laptop, and an alert when my AI finishes a task. A console on my bike. A monitor when I'm filming."
`[B-ROLL]` Simple animated mockup: 4 mode tiles.
🎙 **Open →** "But to do that, I have to delete Samsung's software for good. And that comes with a price."

---

## Loop 4: The price
🎙 **A4:** "Unlocking this phone trips a fuse called Knox. It's permanent: Samsung Pay and Secure Folder are gone forever. And in India there's a second risk: custom software often breaks VoLTE, which Jio needs for calls. For me, calls aren't the priority, and I've got a BSNL SIM as backup. I'm in."
`[B-ROLL]` Developer options → "OEM unlocking" toggle (already on!). The terminal reading `warranty_bit 0`.
✅ HAVE `recordings/20261214-224225-first-phone-connect.mp4`, `snaps/20261214-224224-phone-first-connect-specs-screen2.png`
🎙 **Open →** "Now, there's a single file online that installs a new OS on this exact phone in one go. Why didn't I use it?"

---

## Loop 5: The ready-made ROM trap
🎙 **A5:** "Because nobody can check what's inside it. Where the checksum should be, it literally says 'paste hash here'. The download is just a Telegram link. If I'm showing *you* how to do this, you need to verify every file. So I'm building it from original parts, every one from its official source, every one with a hash."
`[B-ROLL]` Zoom on `<paste hash here>`. Then the terminal printing hashes, with "matches official ✅" on TWRP.
📝 *"Trust, but verify."*
🎙 **Open →** "And every version of that ROM had the same thing broken: the one feature I refused to lose."

---

## Loop 6: The vibration mystery
🎙 **A6:** "Vibration. Dead on every custom ROM for this phone. So I looked inside, and the motor is controlled by one tiny file. You write a number of milliseconds into it, and the phone buzzes for exactly that long. That's it. If it's that simple, I can fix it."
`[B-ROLL]` Terminal: `/sys/class/timed_output/vibrator/enable` highlighted. Later: the phone buzzing on the new OS (✅ verified 2026-12-15, re-shoot on camera).
🎙 **Open →** "Then I hit a wall I never expected. My own AI assistant refused to do the next step. Twice."

---

## Loop 7: When the AI said no
🎙 **A7:** "The first time, it needed my phone's IMEI to download Samsung's firmware. It wouldn't fake one or use mine without me. Fair: that's my personal ID. The second time, it had to build a file that switches off Android's boot security. It stopped and said: you approve this, not me. I approved, it built it. Honestly? That's exactly what I want from an AI that has access to my phone."
`[B-ROLL]` Screen recording of the "Permission denied" message in the terminal → me typing "I approve". Bifrost downloading the firmware (blur the IMEI!).
✅ HAVE `snaps/20261214-235500-bifrost-firmware-download.png` (IMEI already redacted)
📝 *"AI + human = safer hacking."*
🎙 **Open →** "With every part ready, one choice was left: which Android?"

---

## Loop 8: Light like Linux
🎙 **A8:** "I wanted it to feel like Linux on an old laptop: light and fast, nothing running that I didn't ask for. So: LineageOS 23, Android 16, the *vanilla* build. No Google apps at all."
`[B-ROLL]` SourceForge download → checksum match.
🎙 **Open →** "But wait. No Google means no Google Maps. On a bike console?"

---

## Loop 9: Maps without Google
🎙 **A9:** "Turns out the best bike maps don't need Google at all. Organic Maps works completely offline, so no signal on a highway is no problem. And if I really want Google Maps, there's microG, an open-source stand-in for Google's services."
`[B-ROLL]` Organic Maps in airplane mode, still navigating `[VERIFY]`.
🎙 **Open →** "Everything's ready. Next step: wipe the phone. And there's no undo… or is there?"

---

## Loop 10: The undo button *(next session)*
🎙 **A10:** "There is. Before touching anything, I downloaded this phone's exact original firmware from Samsung, and all five parts passed Samsung's own checksums. Whatever happens, I can go back."
✅ HAVE terminal output: 5× `OK` checksum lines (re-shoot as a clean screen recording).
🎙 **Open →** *(next: unlocking the bootloader, the first boot of the new OS)*

---

## Loop 11: The point of no return
🎙 **Q11:** "To unlock it, Samsung makes you press a secret button combo. And on a four-year-old phone… my volume button barely works."
🎙 **A11:** "So my AI tested it. It listened to the phone's buttons through the cable: Volume Down, Volume Down, Volume Down… and no Volume Up. Turns out you have to hit the very top edge. Then the trick: unplug the cable at the *laptop* end, hold both buttons, plug it back in. Blue screen. Long press. Confirm. Unlocked. And Samsung's warranty fuse? Still intact… for exactly one more step."
`[B-ROLL]` Phone camera: thumb on the stiff rocker → blue Warning screen → "Unlock bootloader?" → wipe animation.
✅ HAVE `recordings/20261215-003054-unlock-prechecks-battery-oem.mp4`, `snaps/20261215-004555-unlock-easy-button-combo-steps.png` (the easy button-combo steps on screen)
📝 *"Bootloader: UNLOCKED. Knox: 0x0… for now."*
🎙 **Open →** "The next file I flash blows that fuse forever. And if I get it wrong, the phone won't boot at all."

---

## Loop 12: "Only official binaries allowed"
🎙 **Q12:** "First flash. Odin won't even open. Then it opens… and the phone throws this at me: *Only official released binaries are allowed.*"
🎙 **A12:** "Two problems. Odin needs administrator rights, or it silently does nothing. And Samsung has one last guard: after you unlock, the phone has to phone home before it accepts anything custom. Mine had Wi-Fi switched off. Wi-Fi on, check for updates, and the hidden 'OEM unlocking' switch came back. Second try: PASS."
`[B-ROLL]` Phone camera: the red "Only official released binaries" text. Odin's green PASS.
✅ HAVE `recordings/20261215-014919-odin-wont-open-run-as-admin.mp4`, `recordings/20261215-020248-odin-fail-only-official-binaries.mp4`, `recordings/20261215-021140-odin-pass-twrp-boots-usb-dead.mp4`
📝 *"FAIL → Wi-Fi → PASS"*
🎙 **Open →** "TWRP booted. And then the cable just… stopped working."

---

## Loop 13: The cable that died
🎙 **A13:** "In TWRP, my laptop couldn't see the phone at all. Not as storage, not over adb, nothing, even though the same cable worked a minute earlier. So: an old Windows installer pen drive, wiped, formatted to its full 64 gigs, three files copied, every checksum matching. Plugged straight into the phone."
`[B-ROLL]` Pen drive into the phone via OTG. TWRP showing the USB-OTG storage.
✅ HAVE `snaps/20261215-023745-usb-drive-ready-files-verified-screen2.png`
🎙 **Open →** "Three files. Three swipes. And then the first boot of an OS this phone was never meant to run."

---

## Loop 14: First boot
🎙 **A14:** "Samsung logo… then nothing. Three minutes. Five. And then: LineageOS. Android 16 on a phone Samsung abandoned at Android 11. My AI ran a full health check over the cable: cameras, Wi-Fi, GPS, speaker all alive, and more free RAM than it ever had on Samsung."
`[B-ROLL]` Phone camera: the LineageOS boot animation → home screen. Terminal health-check table.
✅ HAVE `recordings/20261215-033932-lineageos-first-boot-health-check.mp4`
📝 *"Android 11 → Android 16"*
🎙 **Open →** "Everything worked. Except the one thing I said I couldn't live without."

---

## Loop 15: The motor is alive, Android just can't hear it *(in progress)*
🎙 **A15:** "Vibration: dead. But the motor isn't broken. Samsung's driver is running right now. It just speaks an old language Android 16 doesn't understand anymore. So I need a translator: a tiny service that takes Android's 'vibrate' and writes it straight into that one file from before."
`[B-ROLL]` `vibratorIds = []` on screen vs the Samsung vibrator service running.
🎙 **Open →** "And to install a translator that deep into the system, I need the one thing this phone has never had: root."

---

## Loop 16: Root, and a 105 KB translator
🎙 **A16:** "Root was one switch away, literally: KernelSU said *Working*, but the switch for my terminal was off. Then the first root command: write 400 into that one file… and the phone buzzed in my hand. The motor was fine all along. So we wrote the translator: about 60 lines of C++, compiled with Google's own tools, built from Android's official vibration blueprint. 105 kilobytes. Installed exactly where Samsung would put a driver. Reboot… `vibratorIds: [0]`. Android can feel again."
`[B-ROLL]` Phone screenshots: KernelSU *Working* → Superuser switch. Terminal: `echo 400` → (phone camera: buzz). Compile output, `vibratorIds = []` → `[0]`.
✅ HAVE `snaps/20261215-034332-kernelsu-manager-first-open-phone.png`, `snaps/20261215-034635-kernelsu-working-superusers-0-phone.png`, `snaps/20261215-034645-kernelsu-superuser-tab-phone.png`, `snaps/20261215-034654-kernelsu-shell-profile-phone.png`
📝 *"vibratorIds = [ ] → [0]"*
🎙 **Open →** "The phone is fixed. Now it's time to turn it into what I actually wanted: a dock." (feature build)

---

## Loop 17: 17 kilobytes
🎙 **A17:** "First, the hidden danger: a phone on a charger 24/7 can swell. Samsung hid an answer in the kernel: one file, write 80, and the charger stops at 80%. Then the app: no Android Studio, just Google's raw tools. The whole home screen is 17 kilobytes. Every boot it asks one question…"
`[B-ROLL]` Terminal: `status=Charging` → `Not charging`. Phone: boot → "Choose mode" → tap PC Dock → dock screen with real OBS scenes → a Claude notification slides in and the phone buzzes.
✅ HAVE `snaps/20261215-041635-choose-mode-v1-phone.png`, `snaps/20261215-041759-pc-dock-v1-first-run-phone.png`
📝 *"17 KB"*
🎙 **Open →** "It controls my stream and tells me when my AI is done. But my laptop speakers still sound terrible…" (speaker)

---

## Loop 18: "This UI is bad"
🎙 **A18:** "Version one worked… and I hated it. Portrait, everything on one page, scrolling to find the record button. So I told my AI exactly that, and it rebuilt it: landscape, my PC's live stats next to the phone's, tiles I choose, a smartwatch-style pull-down for Wi-Fi, torch and rotation, video wallpapers. Every OBS scene on one screen. No scrolling."
`[B-ROLL]` Before/after: v1 portrait screenshot → v2 landscape home → OBS screen → swipe-down drawer.
✅ HAVE `snaps/20261215-041759-pc-dock-v1-first-run-phone.png` (before), `snaps/20261215-043913-pc-dock-v2-home-phone.png`, `snaps/20261215-043941-pc-dock-v2-obs-phone.png`, `snaps/20261215-043945-pc-dock-v2-drawer-phone.png`
📝 *"v1 → v2"*
🎙 **Open →** "It looks like a real product now… until I realised I'd rebuilt half of Windows' quick settings, badly."

---

## Loop 19: Windows, on a phone
🎙 **A19:** "So I copied the best one: Windows 11's own panel. My Wi-Fi name, Bluetooth, airplane mode, brightness and volume sliders, and the thing I use most: switching between my speakers and my headphones, one tap, from the phone. It even shows my mouse battery: 45%. And a little button in the phone's own notification bar switches modes from anywhere."
`[B-ROLL]` Split screen: Windows quick-settings flyout ↔ the dock's panel. Tap the sound sheet → the output switches on the PC. Mouse battery close-up.
✅ HAVE `snaps/20261215-050801-pc-dock-v4-home-phone.png`, `snaps/20261215-050814-pc-dock-v4-sound-sheet-phone.png`, `snaps/20261215-050821-quick-settings-dock-mode-tile-phone.png`
🎙 **Open →** "It worked. But honestly? It looked like 2015."

---

## Loop 20: Six designs, one pick
🎙 **A20:** "So I asked my AI to be brutally honest, and it was: mismatched emoji icons, half the screen empty, no hierarchy. Then it designed six completely different dashboards with my real data: glass, a Nothing-phone dot matrix, a fighter-jet HUD, a Swiss poster… and I picked this one: Bento Lime. Clock and PC stats in one big block, my own app shortcuts, my mouse battery, now playing. Built and running on the phone the same evening."
`[B-ROLL]` Slow pan across `all-concepts.png` → zoom into #2 → cut to the real phone showing the Bento dock. Before/after: v4 → Bento.
✅ HAVE `docs/design/all-concepts.png`, `docs/design/concepts/*.png`, `snaps/20261215-051644-pc-dock-v4-home-current-phone.png` (before), `snaps/20261215-053201-pc-dock-bento-v1-home-phone.png` (after)
📝 *"Pick one."* (poll the audience in the reel: "Which would YOU pick?")
🎙 **Open →** "But my laptop speakers still sound terrible…"

---

## Loop 21: The phone that stopped being a phone
🎙 **A21:** "The app opened instantly on every other phone, but on the A50 it dragged, because it was trying to *be* the phone's home screen. So I cut the Phone mode. originDOCK is just an app now. And the freed tile became something I wanted all along: a digital photo frame. Pick any folder, and the old phone plays your photos and videos forever, fading between them."
`[B-ROLL]` Old 4-tile picker with 📱 → new picker with 🖼️ Gallery → folder pick → slow crossfade on the slideshow.
✅ HAVE `snaps/20261215-211830-picker-four-modes-phone.png`, `snaps/20261215-211910-gallery-slideshow-photo-phone.png`, `snaps/20261215-211935-gallery-slideshow-video-crossfade-phone.png`
📝 *"Less phone. More frame."*
🎙 **Open →** "But my photos live in Google Drive, not on this phone…"

---

## Loop 22: "Audit every tile"
🎙 **A22:** "I asked my AI for a full audit, and it went inside every single screen. It found a bug I'd never have caught: the Back gesture was quietly closing the whole app, because Android 16 changed how Back works. Hindi song titles were showing as gibberish. Then it rebuilt the clock: a dark stage with a glow that drifts in my accent colour, laps, a focus timer. And when the phone is charging and I walk away, it turns into a desk clock all by itself."
`[B-ROLL]` Garbled title → fixed Hindi title; clock glow; stopwatch laps; walk away → StandBy dims; tap wakes.
✅ HAVE `snaps/20261215-2330-pc-dock-v6-clock-redesign-phone.png`, `…-stopwatch-laps-phone.png`, `…-standby-phone.png`, `…-music-cover-phone.png`, `…-sound-mixer-phone.png`
📝 *"It went inside every tile."*
🎙 **Open →** "Now the bike…"

---

## Loop 23: "Now every mode"
🎙 **A23:** "One look for everything: whatever colour and font I pick in the dock follows me into Bike, Camera and Gallery. If the colour is 'Auto', it comes from the album cover. Gallery became a real photo frame with a blurred fill and a clock; Bike got a speed arc, heading and a speed warning; the camera monitor got a framing grid."
`[B-ROLL]` Picker → Gallery swipe → Bike gauge → camera grid; accent changing with the album cover.
✅ HAVE `snaps/20261215-2350-modes-v2-*.png`

---

## Loop 24: "Make it work for normal people"
🎙 **A24:** "Everything so far needed a cable, a terminal and me. Normal people won't do that. So the PC side became one file: double-click it, and it shows a six-digit code. On the phone, open PC Dock; it finds the laptop on the Wi-Fi by itself, you type the code once, and from then on it just connects. Even the phone's speaker works over Wi-Fi. And nobody else on the network can touch your PC: no code, no access."
`[B-ROLL]` Double-click `originDOCK Helper.exe` → window with the big lime code → phone: "Looking for your PC…" → pair screen → type code → dock appears. Unplug the cable on camera: it keeps working.
✅ HAVE `media/origindock-icon-512.png`, `snaps/*-modes-v2-*.png`  ·  📸 TO FILM: `broll/24-*` (see shot list)
📝 *"One file. One code. Done."*
🎙 **Open →** finale.

---

## Finale (closes the hook, ~60 s)
🎙 "Remember the question from the start? Here it is." *(tap the app icon)* "Choose mode."
`[B-ROLL]` Phone on the desk, cinematic push-in. Tap originDOCK → *Choose mode* → **PC Dock** (stats, music cover, notification buzz) → Change mode → **Gallery** (photo frame with clock) → **Bike** (mounted on the handlebar, speed arc moving) → **Camera** (monitor showing the main phone's camera, grid on).
🎙 "Same old phone. Four different devices. No new hardware. And you can do it too: the app and the PC helper are free, links below."
📝 *"originDOCK · link in description"*
🎙 *(last line, over the drawer shot reversed)* "Before you throw your old phone in a drawer… ask it one question."

---

## Bonus reel: "My AI presses record by itself"
🎙 "Every clip in this video was recorded by my AI. Before it does something important, it starts OBS on its own, names the file, and stops when it's done."
✅ HAVE `recordings/20261214-170554-obs-test.mp4`, `recordings/20261214-171012-remux-test.mp4`
`[B-ROLL]` Split screen: terminal running `obs.ps1 start` + OBS's red REC dot lighting up.

## Saved for later
- **Honest loop: "Did I even need to wipe it?"** Most dock and bike features would run as apps on Samsung's OS too. What the clean OS + root actually bought: a lighter system (1.46 GB free RAM), a real boot-time mode picker, an exact 80% charge cap, USB-keyboard mode, and full control (we wrote our own driver). Viewers respect honesty, so use it near the end.
- **Battery danger:** answered in Loop 17 (80% cap).
- **Finale:** close the hook. Open originDOCK → "Choose mode" → tap Dock / Bike / Camera / Gallery.

---

## Reel map
| Reel | Closes | Opens |
|------|--------|-------|
| 1 | Hook + Q1 (no DeX) | "What can a 7-year-old phone do for my PC?" |
| 2 | Q2 (4 apps in pieces) | "Install them, or build one thing?" |
| 3 | Q3 (one phone, many modes) | "Deleting Samsung comes with a price" |
| 4 | Q4 (Knox, VoLTE) | "Why not the one-click ROM?" |
| 5 | Q5 (ROM trap) | "The one feature I refused to lose" |
| 6 | Q6 (vibration) | "My AI refused. Twice." |
| 7 | Q7 (AI said no) | "Which Android?" |
| 8 | Q8 (vanilla LineageOS) | "No Google Maps on a bike?" |
| 9 | Q9 (offline maps) | "No undo… or is there?" |
| 10 | Q10 (stock firmware) | "Secret button combo, broken button" |
| 11 | Q11 (unlock, stiff buttons) | "The next file blows the fuse" |
| 12 | Q12 (admin rights + phone-home check) | "The cable just stopped working" |
| 13 | Q13 (pen drive → SD via another phone) | "First boot of an OS it was never meant to run" |
| 14 | Q14 (first boot, health check) | "Except the one thing I couldn't live without" |
| 15 | Q15 (vibration: wrong language) | "I need root" |
| 16 | Q16 (root + our own vibrator HAL) | "Now: build the dock" |
| 17 | Q17 (charge cap + Choose mode + PC Dock) | "…and I hated it" |
| 18 | Q18 (UX rebuild, before/after) | "I rebuilt Windows' quick settings, badly" |
| 19 | Q19 (Windows panel, sound switch, mouse battery) | "It looked like 2015" |
| 20 | Q20 (6 designs → Bento Lime; audience poll) | "My laptop speakers still sound terrible" |
| 21 | Q21 (Phone mode cut → Gallery photo frame) | "My photos live in Google Drive" |
| 22 | Q22 (full audit: Back bug, Hindi titles, clock redesign, StandBy) | "Now the bike" |
| 23 | Q23 (every mode redesigned) | "Make it work for normal people" |
| 24 | Q24 (one file, one code, Wi-Fi) | Finale |
| Bonus | AI records itself | (standalone; link the full video) |


---

# Director's notes (how to shoot and cut this)

## Format
- **Long video:** 14–18 min, 16:9, 4K/30 (or 1080p/30). Hook → Loops 1–24 → Finale. Cut loops 2, 8, 9 if it runs long; they work as standalone reels.
- **Reels/Shorts:** 9:16, 30–60 s each. Reel N = answer N + question N+1 (see Reel map). First 2 s = the most visual frame, not a talking head.
- **Narration:** voice-over for most of it; face-cam only for the hook, Loop 7 (the AI said no), Loop 21 and the finale. Calm, conversational, "watch what happens" energy, not hype.

## Look
- **Colour:** dark desk, one lime accent (matches the app: `#c6f432`). Grade slightly cool, crush blacks a little, keep the phone screen readable (expose for the screen).
- **Light:** one soft key from the side (window or softbox 45°), screen brightness ~60% so it doesn't blow out, no overhead light reflections on the glass (angle the phone 10–15°).
- **Camera:** main phone on a small tripod or overhead arm. Lenses: 1x for desk, 2x for screen close-ups. Slow push-ins (2–3 s) on every "it works" moment; hard cuts on failures.
- **Screen footage:** use the raw `snaps/*.png` (phone screenshots) and OBS recordings for anything on the PC. Zoom/pan them in the edit (Ken Burns 3–5%), never full-screen static for more than 2 s.

## Sound
- Music bed: lo-fi/electronic, 85–100 BPM, ducked −18 dB under voice; drop it to silence for failures (Loops 5, 7, 12, 13) and bring it back on the fix.
- SFX: real phone sounds (vibration buzz, USB connect chime, Windows notification). Record the double-buzz for Loop 19 close to the phone.
- Voice: record in a closet/blanket corner, −16 LUFS for YouTube, −14 for reels.

## Pacing rules
- Every loop ends on its question **on screen** (`📝`) for 1.5 s, then cut.
- Failures get 2–3 s of silence + the error on screen before the explanation.
- Any terminal text: show it, highlight one line, move on (viewers don't read logs).

## Titles + thumbnail
- **Title options:** "I gave my old phone 4 new jobs" · "My 7-year-old phone is now a PC dock, bike computer and camera monitor" · "Don't throw your old phone away (do this instead)".
- **Thumbnail:** the A50 on the desk showing the lime *Choose mode* screen, big text "4 JOBS", the drawer in the background, slightly out of focus. Lime + black only.
- **Description:** links to the GitHub repo, the APK, `originDOCK Helper.exe`, chapters per loop.

---

# B-roll shot list

**Already captured** (`media/`): `recordings/*.mp4` (setup, Odin, TWRP, first boot, dock sessions), `snaps/*.png` (every screen, 58+), `origindock-icon-512.png`.
**Naming for new shots:** `media/broll/<loop>-<what>.mp4` so the edit timeline sorts by loop.

| File to film | Loop | What to shoot | How |
|---|---|---|---|
| `broll/00-drawer-open.mp4` | Hook | Drawer slides open, dusty A50 inside, hand picks it up | Side light, slow, 4 s; reverse it for the finale |
| `broll/00-choose-mode-black.mp4` | Hook | Black screen, phone lights up with *Choose mode* | Dark room, only the screen lit |
| `broll/01-hdmi-no-signal.mp4` | 1 | USB-C→HDMI into the A50, monitor says "No signal" | Monitor in focus, phone soft |
| `broll/11-oem-unlock-warning.mp4` | 11 | Re-enact the warning screen on the phone | Screen close-up, 2x |
| `broll/13-cable-dead.mp4` | 13 | Plug/unplug the cable, PC shows nothing | Hand + laptop in one frame |
| `broll/14-first-boot.mp4` | 14 | LineageOS boot animation | Dark, screen close-up |
| `broll/15-vibration-macro.mp4` | 15 | Phone buzzing on a wooden desk, macro | Phone face down, 2x, sound on |
| `broll/17-charge-80.mp4` | 17 | Battery stuck at 80% while plugged in | Screen close-up |
| `broll/19-double-buzz.mp4` | 19 | Claude finishes on the laptop → phone buzzes + lime toast | Laptop + phone in one frame |
| `broll/20-concepts-pan.mp4` | 20 | Slow pan over `docs/design/all-concepts.png` | Screen recording, then zoom |
| `broll/21-gallery-frame.mp4` | 21 | Gallery mode on a stand: photos crossfading, clock overlay | Phone on a small easel, warm light |
| `broll/22-clock-glow.mp4` | 22 | Clock app glow drifting; StandBy dimming when you walk away | Locked-off tripod, 30 s, speed it up |
| `broll/22-cover-accent.mp4` | 22 | Change song on the laptop → dock colour changes to the cover | Phone close-up |
| `broll/23-bike-mount.mp4` | 23 | A50 on the handlebar mount, speed arc moving | GoPro-style from behind the rider, daylight |
| `broll/23-camera-grid.mp4` | 23 | Main phone filming, A50 monitor with grid on | Both phones in frame |
| `broll/24-helper-doubleclick.mp4` | 24 | Double-click `originDOCK Helper.exe`, window with the code | Screen recording (OBS) |
| `broll/24-pair-code.mp4` | 24 | Type the 6 digits on the phone, dock appears | Over-the-shoulder |
| `broll/24-unplug.mp4` | 24 | Pull the USB cable; dock keeps working over Wi-Fi | Hands in frame, 2x |
| `broll/99-finale-montage.mp4` | Finale | Choose mode → all four modes, one per beat | Cut to the music, 1.5 s per mode |
