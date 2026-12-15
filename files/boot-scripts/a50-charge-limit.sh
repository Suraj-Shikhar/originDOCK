#!/system/bin/sh
# KernelSU boot script (/data/adb/service.d/). Re-applies the charge cap after every boot,
# because Samsung resets batt_full_capacity on reboot. Change the cap: echo 85 > /data/adb/a50_charge_limit
LIMIT=$(cat /data/adb/a50_charge_limit 2>/dev/null || echo 80)
NODE=/sys/class/power_supply/battery/batt_full_capacity
until [ -w "$NODE" ]; do sleep 2; done
echo "$LIMIT" > "$NODE"