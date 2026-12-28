#!/system/bin/sh
# Collects touch/display diagnostics. Usage: touch_log.sh [capture_seconds]
# Read-only apart from a temporary wake lock. Progress goes to $MOD/touch_log.status
MOD=${0%/*}/..
STATUS=$MOD/touch_log.status
SECS=${1:-45}
OUT=/sdcard/spacewar_touch_$(date +%Y%m%d_%H%M%S).txt

# one collector at a time
LOCK=$MOD/touch_log.lock
mkdir "$LOCK" 2>/dev/null || { kill -0 "$(cat "$LOCK/pid" 2>/dev/null)" 2>/dev/null && exit 1; }
echo $$ > "$LOCK/pid"
trap 'echo spacewar_touch_log > /sys/power/wake_unlock 2>/dev/null; rm -rf "$LOCK"' EXIT

sec() { printf '\n===== %s =====\n' "$1"; }
# show FILE...: print each readable node with its name, never block
show() {
  for f in "$@"; do
    [ -f "$f" ] && [ -r "$f" ] || continue
    echo "--- $f"; timeout 3 cat "$f" 2>&1; echo
  done
}
KEY='fts|focal|goodix|touch|tap|gesture|doze|fod|udfps|ntouch|nothing_touch|spi_geni|geni_spi|dsi|drm_panel'

# Nodes that are safe to read. Reading the tap/fod "pressed" nodes or the raw
# data nodes would disturb what we are trying to measure.
nodes() {
  for d in /sys/bus/spi/devices/*; do
    [ -e "$d/fts_fw_version" ] || continue
    echo "touch device: $d -> $(readlink -f "$d/driver")"
    ls -l "$d"
    for n in fts_fw_version fts_driver_info fts_dump_reg fts_gesture_mode fts_edge_mode \
             fts_glove_mode fts_cover_mode fts_charger_mode fts_irq fts_esd_mode \
             fts_log_level fts_boot_mode fts_prc fts_pen fts_touch_size; do
      show "$d/$n"
    done
  done
  ls -l /sys/class/ntouch/*/ /sys/class/touch/*/ 2>&1
  show /sys/class/ntouch/ntouch_dev/touch_mode /sys/class/ntouch/ntouch_dev/game_mode \
       /sys/class/ntouch/ntouch_dev/palm_sensor
}

report() {
  sec "kernel"; uname -a; cat /proc/version; cat /proc/cmdline
  sec "rom"; getprop ro.build.fingerprint; getprop ro.build.display.id; getprop ro.product.device
  sec "kernel config"
  zcat /proc/config.gz 2>/dev/null | grep -E 'TOUCHSCREEN|NOTHING_TOUCH|SPI_QCOM|SPI_MSM|QTI_BATTERY|HZ=|PREEMPT|RCU_' || echo "no /proc/config.gz"
  sec "props"; getprop | grep -iE "$KEY|fingerprint|refresh|display"
  sec "settings"
  for k in doze_enabled doze_always_on doze_tap_gesture doze_pulse_on_double_tap \
           double_tap_to_wake doze_pick_up_gesture; do
    echo "secure/$k=$(settings get secure $k 2>&1)"
  done
  for k in min_refresh_rate peak_refresh_rate; do echo "system/$k=$(settings get system $k 2>&1)"; done
  sec "doze overlays"
  for r in config_dozeTapSensorType config_dozeDoubleTapSensorType config_dozeAlwaysOnDisplayAvailable; do
    echo "$r: $(cmd overlay lookup android android:bool/$r 2>/dev/null || cmd overlay lookup android android:string/$r 2>&1)"
  done
  sec "tap rules in init"
  grep -rnE 'fts_gesture|ntouch|single_tap|double_tap' /vendor/etc/init /system/etc/init /odm/etc/init /system_ext/etc/init 2>/dev/null

  sec "spi"; ls -l /sys/class/spi_master/ /sys/bus/spi/devices/ /sys/bus/spi/drivers/*/ 2>&1
  sec "touch nodes"; nodes
  sec "input devices"; cat /proc/bus/input/devices; getevent -lp 2>&1
  sec "idc files"; ls /vendor/usr/idc /odm/usr/idc /system/usr/idc 2>/dev/null
  show /vendor/usr/idc/*.idc /odm/usr/idc/*.idc
  sec "device tree"
  find /proc/device-tree/ -type d \( -name '*focal*' -o -name '*fts*' -o -name '*touch*' -o -name '*goodix*' \) 2>/dev/null |
    while read -r n; do
      echo "--- $n"
      for p in "$n"/*; do [ -f "$p" ] && echo "${p##*/}: $(head -c 64 "$p" | od -An -tx1 | tr -d '\n')"; done
    done
  sec "interrupts (before capture)"; grep -iE 'CPU0|fts|focal|touch|goodix|spi' /proc/interrupts
  sec "tuner state"
  show "$MOD/nothing_touch.conf" "$MOD/nt_scan" "$MOD/current_mode.txt" "$MOD/rules.yaml"
  tail -n 100 "$MOD/logs/daemon.log" 2>/dev/null

  sec "live capture ${SECS}s: lock, tap once, wait, double tap, wait, unlock, swipe"
  echo spacewar_touch_log > /sys/power/wake_lock 2>/dev/null &&
    echo "(wake lock held: the system cannot fully suspend during this capture)"
  echo "SPACEWAR_CAPTURE_START" > /dev/kmsg 2>/dev/null
  echo "capture $SECS" > "$STATUS"
  timeout "$SECS" getevent -lt 2>&1
  echo "SPACEWAR_CAPTURE_END" > /dev/kmsg 2>/dev/null
  echo spacewar_touch_log > /sys/power/wake_unlock 2>/dev/null
  echo "saving" > "$STATUS"

  sec "interrupts (after capture)"; grep -iE 'CPU0|fts|focal|touch|goodix|spi' /proc/interrupts
  sec "touch nodes (after capture)"; nodes
  sec "dumpsys input"; dumpsys input 2>&1
  sec "dumpsys sensorservice (tap)"; dumpsys sensorservice 2>&1 | grep -iE 'tap|touch|gesture|doze|fod'
  sec "dumpsys display"; dumpsys display 2>&1 | grep -iE 'mState|mode|fps|refresh|brightness' | head -n 200
  sec "dumpsys power"; dumpsys power 2>&1 | grep -iE 'wakefulness|wake_reason|last.*wake|sleep' | head -n 60
  sec "logcat (touch and doze)"
  logcat -d -v time -b all -t 20000 2>&1 | grep -iE "$KEY|DozeTriggers|DozeSensors|PowerManagerService|avc:.*(spi|touch)"
  sec "dmesg (touch)"; dmesg | grep -iE "$KEY|SPACEWAR_CAPTURE|avc:.*touch"
  sec "dmesg (errors)"; dmesg | grep -iE 'error|fail|warn|BUG|Call trace|hung|stall' | tail -n 400
  sec "dmesg (full tail)"; dmesg | tail -n 3000
}

echo "running" > "$STATUS"
report 2>&1 | sed -E 's/(serialno[]=: ["]*)[A-Za-z0-9]+/\1REDACTED/g' > "$OUT"
if gzip -f "$OUT"; then OUT=$OUT.gz; fi
if [ -s "$OUT" ]; then echo "done $OUT" > "$STATUS"; else echo "failed" > "$STATUS"; fi
