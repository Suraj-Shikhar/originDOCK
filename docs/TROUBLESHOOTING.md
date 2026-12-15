# Troubleshooting: what we hit and how we fixed it

Galaxy A50 (SM-A505F, firmware A505FDDS9CWA2) → LineageOS GSI. Every entry here actually happened during this build.
Format: **Symptom → Cause → Fix**.

## Preparing the PC
| Symptom | Cause | Fix |
|---------|-------|-----|
| `adb devices` shows the phone as **unauthorized** | You haven't tapped "Allow USB debugging" on the phone yet | Unlock the phone and tap **Allow** (tick *Always allow*). No popup? Replug the cable, or Developer options → *Revoke USB debugging authorisations* → replug |
| The phone **restarts by itself** right after you tap Allow | Normal on this phone | Wait about 80 s. It comes back connected |
| `adb: command not found` in Git Bash | winget's link folder isn't on Git Bash's PATH | Use PowerShell, or the full path `…/WinGet/Packages/Google.PlatformTools*/platform-tools/adb.exe` |
| A firmware downloader asks for an IMEI | Samsung's servers require one | Use **your own** IMEI (dial `*#06#`) in Bifrost. Never share or film it |

## Unlocking the bootloader
| Symptom | Cause | Fix |
|---------|-------|-----|
| The Volume Up + Volume Down combo doesn't work | Stiff or worn buttons, especially on old phones | Test them first (`adb shell getevent -l`, then press). Volume Up only registers on the **upper edge** of the rocker: press firmly there, with a fingernail, with the phone flat on a table |
| Hard to hold both volume keys while plugging in the cable | Awkward on a stiff rocker | Phone **off**, cable plugged into the phone but **unplugged at the laptop end** → hold Volume Up + Volume Down → plug the cable into the **laptop** |
| `adb reboot download` shows **"Downloading… Do not turn off target"** but no unlock option | That command skips the warning screen | For **unlocking**, use the button combo (above). For **flashing** afterwards, `adb reboot download` is perfect |
| Stuck on the Downloading screen | — | Hold Volume Down + Power for about 7 s → the phone restarts |

## Odin (flashing)
| Symptom | Cause | Fix |
|---------|-------|-----|
| Odin **doesn't open**, nothing on screen, nothing happens | Odin needs **administrator rights**, and the UAC prompt got lost behind other windows | Right-click Odin → **Run as administrator** |
| Odin opens but no blue `COM` box | Driver missing, or the phone isn't in download mode | Install the Samsung USB driver. Check Device Manager for *SAMSUNG Mobile USB CDC Composite Device* |
| Odin **FAIL**, phone says **"Only official released binaries are allowed to be flashed"**, Odin greys out | Samsung's anti-theft lock (KG/RMM) hasn't checked in online since the unlock. We hit this because **Wi-Fi was off** after the wipe | Close Odin (it's stuck) → Volume Down + Power to restart → **connect to Wi-Fi** → *Settings → Software update → Download and install* → wait until **OEM unlocking** is visible (greyed out) in Developer options → try again. Some phones need up to 7 days online |
| **OEM unlocking missing** from Developer options after the unlock | Same anti-theft lock, not yet checked in | Same fix: get online, run a software update check, wait |
| Phone boots into Samsung instead of TWRP after flashing | Auto Reboot was on, or the key timing was missed, and Samsung puts its own recovery back | Untick **Auto Reboot** in Odin. After PASS: Volume Down + Power until the screen goes black → **instantly** Volume Up + Power. If you missed it, just flash again |
| Can't put TWRP and vbmeta in at the same time | Odin takes one file per slot | Put both `recovery.img` and `vbmeta.img` into **one tar** for the AP slot |

## TWRP
| Symptom | Cause | Fix |
|---------|-------|-----|
| PC sees **nothing** in TWRP (no adb, no MTP, no sideload) even after **Format Data** | USB doesn't come up in TWRP 3.7.0_11 on this phone. The cable is fine (it works in download mode) | Use a **pen drive** (OTG) or **microSD** to move the files. In TWRP: Mount → tick **USB-OTG** |
| Pen drive shows as **USB-OTG (0 MB)** in TWRP → Select Storage | TWRP 3.7.0_11 can't read **exFAT** (suspected), or USB host doesn't work in this TWRP at all | Reformat the drive as **FAT32** (one partition ≤32 GB). If it's still 0 MB, use a **microSD card** (the card slot doesn't use USB) |
| Still **0 MB** after reformatting the pen drive to FAT32 | USB is completely dead in this TWRP (the PC connection too) | Skip USB: put the files on a **microSD card**. **No card reader?** Put the card in **another phone**, connect that phone to the PC as *File transfer (MTP)*, copy the files to its SD card, then move the card to the A50 |
| Storage unreadable in TWRP | Samsung encrypted `/data` | **Wipe → Format Data → type `yes`** → Reboot → Recovery |

## After installing the GSI
| Symptom | Cause | Fix |
|---------|-------|-----|
| The `.img` file isn't listed in TWRP's Install screen | TWRP lists only `.zip` files by default | Tap **Install Image** (bottom right), then pick the `.img` → **System Image** |
| First boot seems stuck | The first boot is slow | Wait. Ours took about 6 min. Worry only after 15 min, or if it loops |
| **No vibration at all** on LineageOS 16 GSI | The Samsung vendor offers only an old **HIDL** vibrator driver; Android 16 only uses **AIDL** | ✅ Fixed. Our AIDL vibrator service (`files/vibrator-a50`): push the 4 files to `/data/local/tmp`, run `su -c "sh /data/local/tmp/install.sh"`, reboot. Check with `dumpsys vibrator_manager` → `vibratorIds = [0]`. Undo: `install.sh uninstall` |
| Can't find the KernelSU manager for the Mint kernel (the rsuntk legacy release is deleted) | The kernel only accepts managers signed with tiann's official key | Install the official **tiann/KernelSU v1.0.3** manager → shows *Working*. Don't tap its "new version" upgrade |
| `su: inaccessible or not found` over adb even though KernelSU shows Working | Shell is listed in Superuser, but its **Superuser switch is off** (the list only shows *UMOUNT*, not *ROOT*) | KernelSU → Superuser → Shell → turn **Superuser** on |
| Phone boot hangs after installing a vendor HAL | A declared VINTF service that never starts makes system_server wait | TWRP → Advanced → File Manager → delete the HAL's `.xml` from `/vendor/etc/vintf/manifest/` |
| Windows `clang++` ignores `-L/e/...` and links the wrong library | Windows tools don't understand Git Bash paths | Use `-LE:/...` |
| `pkill -f <path>` inside `su -c "…"` kills the whole command | `-f` matches its own command line | Use `killall <name>` |
| `adb pull /system/...` fails in Git Bash with a `C:/Program Files/Git/...` path | Git Bash rewrites Unix-style paths | `export MSYS_NO_PATHCONV=1` before the command, or use PowerShell |

## Building the dock
| Symptom | Cause | Fix |
|---------|-------|-----|
| `ksud module install` → *Mounting image: Function not implemented (os error 38)* | The legacy KernelSU on the Mint kernel can't mount module images | Use KernelSU boot scripts instead: put an executable `.sh` in `/data/adb/service.d/` |
| Charge cap needed | Samsung kernel node | `echo 80 > /sys/class/power_supply/battery/batt_full_capacity` (as root). It resets on reboot, so re-apply it from a `service.d` script |
| APK build makes no `classes.dex` | Wrong `javac` flag hidden by an error filter | Don't hide compiler errors. `javac` has no `-q` |
| Dock shows old UI / APIs say "not found" after an update | **Two helpers running.** On Windows, Python's server allows a second copy to bind the same port | Close old windows. The helper now sets `allow_reuse_address = False`, so a second copy refuses to start |
| `pc.ps1 bright -10` → *A parameter cannot be found that matches parameter name '10'* | PowerShell treats `-10` as an option name | Use words: `bright up` / `bright down` |
| Reading Bluetooth battery levels takes ~50 s | `Get-PnpDeviceProperty` called once per device | Query all device ids in **one** call (2.6 s), filter by the *connected* key `{83DA6326-…} 15`, and refresh in the background |
| "Choose mode" no longer shows at boot / Home opens the LineageOS launcher | **Reinstalling the app resets the default home** | Use `app/install.sh` (installs, then runs `cmd package set-home-activity dev.a50dock/.MainActivity`) |
| `error CS1010: Newline in constant` / Java `unclosed character literal` after a scripted edit | A `
` escape became a real line break when the edit was generated | Write the newline as `(char)10` (C#) or `10` (Java), or edit by hand |
| App **crash-loops on every Home press** after choosing *Phone* mode (`SecurityException … FallbackHome … DEVICE_POWER`) | Android 11+ package visibility: the app couldn't see the real launcher, only Settings' FallbackHome | Declare `<queries>` for MAIN/HOME in the manifest; skip `com.android.settings`; catch launch errors (fixed in v0.8) |
| Phone shows "Waiting for PC…" | Helper not running, or USB not forwarded | Start `dock/start-dock.cmd`. The helper re-applies `adb reverse` every 5 s |

## Preparing the pen drive
| Symptom | Cause | Fix |
|---------|-------|-----|
| A 64 GB drive shows only **32 GB** | A leftover partition from a Windows installer stick | Repartition as **administrator** (Disk Management, or `Clear-Disk`/`New-Partition`) |
| Windows won't format FAT32 above 32 GB | Windows limitation | Use **exFAT**. The phone and TWRP read it |
| "Eject" doesn't work | Windows is still holding the drive | Taskbar → *Safely Remove Hardware* |

## Tips that saved time
- **Check every download's checksum** against the official one. The ready-made A50 ROM zips had no checksums, which is why we built from original parts.
- Download your exact stock firmware **first**. It's the undo button.
- Keep the phone **charged above 50%** before flashing.
