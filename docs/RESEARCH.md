# Research: existing ways to use a phone as a PC dock

Checked 2026-12-14. Goal: reuse what already exists before building anything custom.
🔓 = open source · 💰 = paid/freemium · 📶 = Wi-Fi · 🔌 = USB

## 1. Second screen (extend/mirror the PC display)
| Tool | Notes |
|------|-------|
| [Deskreen](https://github.com/pavlobu/deskreen) 🔓📶 | Phone just opens a browser page, no app. One listing marks it discontinued, so check recent commits first. Needs a dummy HDMI plug or virtual display driver to *extend* the screen. |
| [Weylus](https://github.com/H-M-H/Weylus) 🔓📶 | Phone becomes a touch screen / graphics tablet for the PC, works in the browser. |
| [FlexDisplay](https://github.com/FitzVB/FlexDisplay) 🔓🔌📶 | Touch-enabled second monitor over USB. New and small project; license unconfirmed. |
| spacedesk 📶🔌 | Free, closed source, most tutorials. |
| SuperDisplay 💰🔌 | Paid, USB, low latency. |

## 2. Macro pad / Stream Deck (buttons that run PC actions)
| Tool | Notes |
|------|-------|
| [Macro Deck](https://github.com/SuchByte/Macro-Deck) 🔓📶 | Windows server, phone app or browser. Plugins: OBS, Spotify, Discord, hotkeys. |
| Touch Portal 💰📶🔌 | Polished, freemium. |
| Deckboard, MATRIC, LioranBoard 💰/free | MATRIC can also mirror part of the PC screen and act as a touchpad. |
| DIY web page | Any local web page + a fullscreen browser = a custom deck (Hackaday trick). |

## 3. PC system monitor (CPU/GPU temps, usage)
| Tool | Notes |
|------|-------|
| [PC HW Monitor](https://f-droid.org/packages/com.Obscrum.pchwmonitor/) 🔓📶 | AGPL, on F-Droid. Single-file Windows server; CPU/GPU/RAM temps, clocks, per-core load. |
| Pulse Monitor 📶 | Server on GitHub, app has in-app purchases. |
| Remote System Monitor (Trigone), HWMonitor PRO 💰📶 | Commercial. |

## 4. Phone ↔ PC integration (already-solved basics)
| Tool | Notes |
|------|-------|
| [KDE Connect](https://kdeconnect.kde.org/) 🔓📶 | Clipboard sync, file send, notifications, media control, phone as touchpad/keyboard. Has a Windows build. |
| [scrcpy](https://github.com/Genymobile/scrcpy) 🔓🔌📶 | The opposite direction: control the phone from the PC. Handy for setup and for recording B-roll. |
| Phone Link (Windows) | Built in. Notifications, messages, calls. |

## 5. Keeping the phone healthy 24/7
| Item | Notes |
|------|-------|
| Samsung "Protect battery" (85% cap) | Officially on One UI 3.1.1+. Not sure the A50's One UI 3.1 has it: check *Settings → Battery and device care → Battery → More battery settings*. `[VERIFY]` |
| AccA / ACC 🔓 | Exact charge limits, but **needs root**. Skip unless Protect battery is missing. |
| Burn-in | AMOLED + a static UI → dark theme, small pixel shifts, screen timeout when idle. |

## Takeaways
- Every category is already covered by existing tools, mostly over Wi-Fi. Nobody combines them: you have to juggle 3–4 apps.
- Our gap and opportunity: **one dock app** (deck + monitor + integration) that's built for an always-on, always-charging old phone.
- 4 GB RAM / One UI 3.1 is more than enough: the PC does the heavy work and the phone just shows things and sends taps.

Sources: [Hackaday phone→Stream Deck](https://hackaday.com/2022/07/18/quick-hack-the-phone-to-stream-deck-conversion), [PCWorld](https://www.pcworld.com/article/3268834/who-needs-a-fancy-stream-deck-when-you-have-your-phone.html), [Tom's Guide system monitor](https://www.tomsguide.com/computing/i-turned-an-old-phone-into-a-system-monitor-for-my-computer-and-the-results-blew-me-away), [Windows Central](https://www.windowscentral.com/use-remote-system-monitor-turn-your-android-smartphone-pc-monitor), [AlternativeTo: spacedesk alternatives](https://alternativeto.net/software/spacedesk/?license=opensource), [Samsung IN: Protect battery](https://www.samsung.com/in/support/mobile-devices/battery-protection-feature-in-samsung-galaxy-phones), [9to5Google](https://9to5google.com/2021/08/31/samsung-battery-health-protect-toggle/)
