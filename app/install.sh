#!/bin/sh
# Install the built app on the connected phone.
set -e
cd "$(dirname "$0")"
ADB=${ADB:-adb}
"$ADB" install -r build/origindock.apk
