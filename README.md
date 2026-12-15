# originDOCK

Turn an old Android phone into a dock/companion device for your laptop/PC. (Built and tested on a Samsung Galaxy A50, stock firmware.)

Status: **Session 1 — project setup.** Features not decided yet.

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
| `app/` | The phone app: home screen with "Choose mode", fullscreen dock view (plain SDK build, no Gradle) |
| `dock/` | PC helper + dock UI + Claude Code notifier |

## Reproduce it
Steps will be added as they're proven to work. See `docs/JOURNAL.md` for the full story.
