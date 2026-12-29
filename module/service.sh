#!/system/bin/sh
#
#

until [ "$(getprop sys.boot_completed)" = "1" ]; do
  sleep 1
done

[ -z "$MODDIR" ] && MODDIR=${0%/*}

DAEMON_PATH="$MODDIR/core/bin/yumi"
SCRIPTS_DIR="$MODDIR/scripts"
LOG_DIR="$MODDIR/logs"
LOG_FILE="$LOG_DIR/service.log"

mkdir -p "$LOG_DIR"

# if [ "$(getprop persist.sys.oiface.enable)" = "1" ]; then
#   setprop persist.sys.oiface.enable 0
#   echo "$(date): Oiface disabled." >> "$LOG_FILE"
# fi

# PACKAGE_NAME="com.xiaomi.joyose"
# if pm list packages -e | grep -q "$PACKAGE_NAME"; then
#   pm disable-user "$PACKAGE_NAME" >/dev/null 2>&1
#   pm clear "$PACKAGE_NAME" >/dev/null 2>&1
#   echo "$(date): Joyose service disabled and data cleared." >> "$LOG_FILE"
# fi

killall -9 yumi > /dev/null 2>&1

chmod 755 "$DAEMON_PATH"
if [ -d "$SCRIPTS_DIR" ]; then
  chmod -R 755 "$SCRIPTS_DIR"
fi

# if [ -f "$SCRIPTS_DIR/disable_boost.sh" ]; then
#   echo "$(date): Executing disable_boost.sh" >> "$LOG_FILE"
#   "$SCRIPTS_DIR/disable_boost.sh"
# else
#   echo "$(date): disable_boost.sh not found" >> "$LOG_FILE"
# fi

sh "$SCRIPTS_DIR/touch.sh" boot
sh "$SCRIPTS_DIR/oem_fix.sh" boot

nohup "$DAEMON_PATH" > /dev/null 2>&1 &

# nohup "$DAEMON_PATH" > "$LOG_DIR/boot_error.log" 2>&1 &
# Status notification; ignored if the app is not installed
sleep 5
if pidof yumi >/dev/null; then
  am broadcast --user 0 --include-stopped-packages -n com.willay.spacewartuner/.StatusReceiver \
    --es mode "$(cat "$MODDIR/current_mode.txt" 2>/dev/null)" >/dev/null 2>&1
fi
