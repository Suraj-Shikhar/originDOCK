#!/bin/sh
# Rebuild the vibrator service from scratch (Git Bash on Windows; adjust NDK/SDK paths for Linux/macOS).
# Needs: Android NDK r30, build-tools 37 (aidl), adb with a connected A50 (to pull libbinder_ndk.so).
set -e
NDK=${NDK:-E:/DOCK/downloads/sdk/android-ndk-r30}
AIDL=${AIDL:-E:/DOCK/downloads/sdk/android-37.0/aidl.exe}
T=android-16.0.0_r1
B=https://android.googlesource.com/platform/frameworks/native/+/refs/tags/$T/libs/binder/ndk
A=https://android.googlesource.com/platform/hardware/interfaces/+/refs/heads/main/vibrator/aidl/aidl_api/android.hardware.vibrator/1

# 1. Frozen IVibrator v1 interface + its hash
mkdir -p aidl/android/hardware/vibrator
for n in CompositeEffect CompositePrimitive Effect EffectStrength IVibrator IVibratorCallback; do
  curl -sfL "$A/android/hardware/vibrator/$n.aidl?format=TEXT" | base64 -d > aidl/android/hardware/vibrator/$n.aidl
done
curl -sfL "$A/.hash?format=TEXT" | base64 -d > aidl/hash.txt

# 2. Binder C++ headers matching Android 16 (the NDK ships only the C ones)
for d in include_ndk include_cpp include_platform; do
  mkdir -p binder-headers/$d/android
  for n in $(curl -sfL "$B/$d/android/?format=JSON" | tail -c +6 | python -c "import json,sys;print(' '.join(e['name'] for e in json.load(sys.stdin)['entries']))"); do
    curl -sfL "$B/$d/android/$n?format=TEXT" | base64 -d > binder-headers/$d/android/$n
  done
done

# 3. Generate NDK stubs (run aidl with Windows-style relative paths)
rm -rf gen && mkdir gen
"$AIDL" --lang=ndk --structured --stability=vintf --version=1 --hash="$(cat aidl/hash.txt)" -I aidl -o gen -h gen \
  $(cd aidl && ls android/hardware/vibrator/*.aidl | sed 's#^#aidl\#; s#/#\#g')

# 4. Link against the phone's own libbinder_ndk (platform symbols aren't in the NDK stub)
mkdir -p device-libs && MSYS_NO_PATHCONV=1 adb pull /system/lib64/libbinder_ndk.so device-libs/
"$NDK/toolchains/llvm/prebuilt/windows-x86_64/bin/clang++.exe" --target=aarch64-linux-android34 -std=c++20 -O2 \
  -Ibinder-headers/include_ndk -Ibinder-headers/include_cpp -Ibinder-headers/include_platform -Igen \
  -o android.hardware.vibrator-service.a50 service.cpp gen/android/hardware/vibrator/*.cpp \
  -L"$(cygpath -m "$PWD/device-libs" 2>/dev/null || echo device-libs)" -lbinder_ndk -static-libstdc++ -Wl,--gc-sections -s
echo built: android.hardware.vibrator-service.a50
