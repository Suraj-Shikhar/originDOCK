# Features

Decided with the user on 2026-12-15. **v1** = build now. **Final** = candidates from researching real products, to implement in the final version.

## Global
| | Feature | Status |
|---|---|---|
| Boot | **"Choose mode" screen every boot (always asks)**: 📱 Phone · 💻 PC Dock · 🏍️ Bike · 📷 Camera Assist | v1 |
| Switch | Change mode from a quick-settings tile / settings, no reboot | v1 |
| Battery | **Charging capped at 80%** (root), for a phone that's always plugged in | v1 |
| UI | **Minimal**, dark, big touch targets. The screen is an aftermarket **LCD**, so no burn-in tricks are needed | v1 |

## 💻 PC Dock
**v1:** OBS buttons (record / scene / mute / replay) · Claude Code "task done" notifications (vibrate + tile) · laptop speaker (PC audio → phone)

**Final version candidates** (inspired by: Elgato Stream Deck / Stream Deck+, Razer Stream Controller, Logitech MX Creative Console, Touch Portal, Bitfocus Companion, Turing Smart Screen)
| Feature | Inspired by |
|---|---|
| Pages + folders of buttons; **auto-switch page by the active PC app** (OBS in front → OBS page) | Stream Deck profiles |
| **Live buttons** that show state: REC timer, mic muted, CPU °C on the key | Stream Deck / Razer LCD keys |
| **Multi-actions**: one tap = a chain of steps (e.g. scene + mute + start recording) | Stream Deck multi-action |
| **Dial/slider strip**: per-app volume mixer, mic gain, brightness | Stream Deck+ dials, MX Creative Console dial |
| Hotkeys, text snippets, open URL / file / app, lock / sleep the PC | Touch Portal, Bitfocus Companion |
| Media controls + now playing with album art | all of them |
| **System monitor page**: CPU / GPU / RAM / temps / network graphs | Turing Smart Screen |
| Discord / Meet / Zoom mute & deafen buttons | Razer, Stream Deck plugins |
| Clock, calendar, pomodoro / timers | desk dashboards |
| Clipboard sync + file drop (phone ↔ PC) | KDE Connect |
| Phone **mic → PC microphone** | DroidCam / WO Mic |
| Phone as touchpad / keyboard | KDE Connect |
| **Plug-and-play mode on any laptop**: the phone acts as a USB keyboard / media keys, no install | Stream Deck "no software" wish |
| Auto-connect: USB first (`adb reverse`), Wi-Fi fallback | — |

## 🏍️ Bike Console
**Final version candidates** (inspired by: Chigee AIO-6, Royal Enfield Tripper Dash, Beeline Moto II)
| Feature | Inspired by |
|---|---|
| Turn-by-turn navigation, **offline** (Organic Maps), with a big-arrow simple mode | Beeline, Tripper Dash |
| **Own GPS**: works even if the main phone dies (the Chigee goes dead without the phone) | our advantage |
| GPS speedometer + trip computer (distance, average speed, ride time) | Beeline / Triumph |
| Ride logging, route tracking & sharing (GPX) | Beeline |
| Speed-limit alerts | Beeline |
| Calls / SMS / notifications from the main phone over Bluetooth | Tripper Dash |
| Music control | Chigee, Tripper |
| **Dashcam**: loop recording with the A50's own rear camera | Chigee (paid add-on there) |
| Tire pressure with cheap Bluetooth (BLE) TPMS sensors | Chigee add-on |
| Lean angle (gyroscope) + **crash detection → SOS SMS with location** (needs a SIM) | our idea |
| Glove-friendly huge UI, auto brightness | Chigee |
| Auto-start on bike USB power / Bluetooth connect | Tripper |
| Fuel log + service reminders | our idea |

## 📷 Camera Assist
**Final version candidates** (inspired by: FieldMonitor, Sony Monitor+ / Creators' Cloud Monitor & Control)
| Feature | Inspired by |
|---|---|
| Live **viewfinder** of the main phone's camera (Android first; iOS is limited by Apple) | FieldMonitor, Monitor+ |
| Remote record start/stop + shutter | all of them |
| Framing grid, histogram, zebra, focus peaking | FieldMonitor, Sony |
| **Teleprompter** for talking-head shots | creator extra |
| **A50 as a PC webcam** (USB) | DroidCam |
| Recording timer + main-phone battery on screen | Sony app |

Sources: [PCGamesN Best Stream Deck 2026](https://www.pcgamesn.com/best-stream-deck), [Stream Deck vs Razer vs MX Creative Console 2026](https://tech-insider.org/sv/elgato-stream-deck-vs-razer-stream-controller-vs-mx-creative-console-2026/), [SlashGear alternatives](https://www.slashgear.com/1992204/best-stream-deck-alternatives/), [Turing Smart Screen (CNX)](https://www.cnx-software.com/2022/04/29/turing-smart-screen-a-low-cost-3-5-inch-usb-type-c-information-display/), [Chigee AIO-6](https://www.chigee.com/pages/aio-6), [Cycle News AIO-6 review](https://www.cyclenews.com/2025/10/article/chigee-aio-6-lte-4g-smart-riding-display-review/), [Royal Enfield Tripper Dash](https://www.royalenfield.com/in/en/tripper-dash), [Bennetts Beeline Moto II review](https://bennetts.co.uk/bikesocial/reviews/products/motorcycle-technology/beeline-moto-ii-2-review), [FieldMonitor](https://apps.apple.com/us/app/fieldmonitor/id1101913786), [Sony Monitor & Control](https://creatorscloud.sony.net/catalog/en-gb/monitorcontrol/?cid=son-1)
