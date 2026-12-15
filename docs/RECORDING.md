# Recording setup (B-roll)

Two monitors: **Screen 1** = laptop (main), **Screen 2** = LG (terminal / Claude Code).

## Screenshots
`powershell -File files/snap.ps1 -Label <what>` saves every monitor (add `-Screen 2` for the LG only) to `media/snaps/`.

## OBS: one-time setup
1. **Settings → Output** (Output Mode: Simple)
   - Recording Path: no need to set it. `obs.ps1` points OBS at `E:\DOCK\media\recordings` automatically.
   - Recording Quality: *High Quality, Medium File Size*
   - Recording Format: **MKV**. A crash or power cut won't corrupt it. `obs.ps1 stop` converts it to MP4 automatically (ffmpeg, lossless).
   - Encoder: **NVIDIA NVENC H.264** (uses the GPU, no lag).
   - ✅ **Enable Replay Buffer**, Maximum Replay Time **300 s**.
2. **Settings → Video**: Base = LG resolution, Output = **1920×1080**, FPS = **60**.
3. **Settings → Hotkeys**
   - Start/Stop Recording: `Ctrl+Alt+R`
   - Start/Stop Replay Buffer: `Ctrl+Alt+B`
   - Save Replay: `Ctrl+Alt+S`
4. **Scenes** (in the *Scenes* box, press `+`)
   - `Terminal`: add a *Display Capture* source, set to the LG monitor.
   - `Desktop`: add a *Display Capture* source, set to the laptop screen.
   - `Phone` (later): add a *Window Capture* source of the scrcpy window (the phone's screen on the PC). For hands on the real phone, add a *Video Capture Device* source (webcam, or the phone camera via DroidCam).

## Automatic recording (Claude controls OBS)
One-time setup:
1. OBS → **Tools → WebSocket Server Settings** → ✅ Enable WebSocket server, port **4455**, keep authentication on → *Show Connect Info* → copy the password.
2. In a terminal: `setx OBS_WS_PASSWORD "<password>"`, then restart Claude Code so it picks the password up.

Then, while OBS is open, Claude runs `files/obs.ps1`:
| Command | Does |
|---------|------|
| `obs.ps1 start -Scene Terminal` | switch to the scene and start recording |
| `obs.ps1 stop -Label first-connect` | stop, and save as `media/recordings/<time>-first-connect.mkv` |
| `obs.ps1 scene Phone` | switch scenes mid-recording |
| `obs.ps1 replay-on` / `replay-save -Label x` | turn the Replay Buffer on, and save the last 5 minutes as `<time>-x.mkv` |
| `obs.ps1 status` | is it recording, and for how long |

If OBS is closed, Claude falls back to asking you to record manually (🎬 cue, then wait for "go").

## Manual hotkeys (fallback)
- Replay Buffer: `Ctrl+Alt+B` turns it on, `Ctrl+Alt+S` saves the last 5 minutes.
- Recording: `Ctrl+Alt+R` starts and stops it.

## Before recording
- Turn on **Do Not Disturb** (Win+N → Do not disturb), so WhatsApp and Discord popups don't end up in the footage.
- Hide desktop icons (right-click the desktop → View → uncheck *Show desktop icons*).
- `media/` is gitignored, so footage never goes to GitHub.
