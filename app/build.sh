#!/bin/sh
# Build the originDOCK app with plain SDK tools (no Gradle). Git Bash on Windows.
set -e
cd "$(dirname "$0")"
JDK=${JDK:-"/c/Program Files/Microsoft/jdk-21.0.13.103-hotspot"}
BT=${BT:-E:/DOCK/downloads/sdk/android-37.0}
AJ=${AJ:-E:/DOCK/downloads/sdk/android-36/android.jar}
export PATH="$JDK/bin:$PATH" JAVA_HOME="$JDK"
rm -rf build && mkdir -p build/classes
"$BT/aapt2.exe" compile --dir res -o build/res.zip
"$BT/aapt2.exe" link -I "$AJ" --manifest AndroidManifest.xml -A assets -R build/res.zip -o build/unsigned.apk
javac -nowarn --release 17 -cp "$AJ" -d build/classes src/dev/origindock/*.java
"$BT/d8.bat" --lib "$AJ" --min-api 30 --output build $(find build/classes -name '*.class')
python -I -c "import zipfile;z=zipfile.ZipFile('build/unsigned.apk','a');z.write('build/classes.dex','classes.dex');z.close()"
"$BT/zipalign.exe" -f 4 build/unsigned.apk build/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias dock -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=originDOCK" >/dev/null
"$BT/apksigner.bat" sign --ks debug.keystore --ks-pass pass:android --out build/origindock.apk build/aligned.apk
ls -la build/origindock.apk
