#!/bin/sh
# Install the built app on the connected phone and keep it as the home screen
# (reinstalling resets the default home to the LineageOS launcher, and then "Choose mode" no longer shows at boot).
set -e
cd "$(dirname "$0")"
ADB=${ADB:-adb}
"$ADB" install -r build/origindock.apk
MSYS_NO_PATHCONV=1 "$ADB" shell cmd package set-home-activity dev.origindock/.MainActivity
MSYS_NO_PATHCONV=1 "$ADB" shell cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME | grep -m1 packageName
