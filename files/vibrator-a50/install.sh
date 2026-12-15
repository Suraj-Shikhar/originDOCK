#!/system/bin/sh
# Install/uninstall the AIDL vibrator bridge into /vendor (needs root).
# Usage (files pushed to /data/local/tmp first):  su -c "sh /data/local/tmp/install.sh [uninstall]"
set -e
N=android.hardware.vibrator-service.a50
BIN=/vendor/bin/hw/$N
RC=/vendor/etc/init/$N.rc
XML=/vendor/etc/vintf/manifest/$N.xml
SRC=/data/local/tmp

mount -o rw,remount /vendor
trap 'sync; mount -o ro,remount /vendor' EXIT

if [ "$1" = uninstall ]; then
    rm -f "$BIN" "$RC" "$XML"
    echo "removed - reboot to finish"
    exit 0
fi

cp "$SRC/$N" "$BIN"
cp "$SRC/$N.rc" "$RC"
cp "$SRC/$N.xml" "$XML"
chown root:shell "$BIN"; chmod 755 "$BIN"
chmod 644 "$RC" "$XML"
chcon u:object_r:hal_vibrator_default_exec:s0 "$BIN"
chcon u:object_r:vendor_configs_file:s0 "$RC" "$XML"
ls -lZ "$BIN" "$RC" "$XML"
echo "installed - reboot to start"
