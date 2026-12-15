# Vibration fix for Galaxy A50 on Android 16 GSIs

**Problem:** no vibration at all. Samsung's vendor ships only a HIDL vibrator, and Android 16 only talks to an **AIDL** `IVibrator` that is declared in VINTF.
**Fix:** a tiny AIDL vibrator service (v1) that writes milliseconds to `/sys/class/timed_output/vibrator/enable`. It's installed into `/vendor` like a factory driver.

## Install (root via KernelSU, Shell granted)
```sh
adb push android.hardware.vibrator-service.a50 android.hardware.vibrator-service.a50.rc \
         android.hardware.vibrator-service.a50.xml install.sh /data/local/tmp/
adb shell su -c "sh /data/local/tmp/install.sh"
adb reboot
adb shell dumpsys vibrator_manager | grep vibratorIds   # expect [0]
```
Uninstall: `adb shell su -c "sh /data/local/tmp/install.sh uninstall"`, then reboot.
If boot ever hangs: TWRP → File Manager → delete `/vendor/etc/vintf/manifest/android.hardware.vibrator-service.a50.xml`.

## Build it yourself
`sh build.sh`. See the comments in it. It fetches AOSP sources, generates the stubs, and compiles with NDK r30.

Limits: on/off only (no amplitude or haptic effects). Android falls back to timed pulses for clicks and patterns.
