#!/system/bin/sh

#
# Copyright (C) 2026-2027 Zexshia
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#

readonly MODDIR="${0%/*}"
readonly BIN_MON="$MODDIR/system/bin/sys.spacewar-appmonitoring"
readonly BIN_SVC="$MODDIR/system/bin/sys.spacewar-service"

# Wait boot to complete
until [ "$(getprop sys.boot_completed)" = "1" ]; do 
    sleep 1
done

# Reset anti bootloop
echo "BOOTCOUNT=0" > "$MODDIR/count.sh"

# Clear Old Logs and reboot flag (skip when restarted via --rerun so crash logs & pending reboot stay intact)
if [ "${SPACEWAR_KEEP_LOGS:-0}" != "1" ]; then
    "$BIN_SVC" --clearlogs
    rm -f "$MODDIR/reboot"
fi

# Create/update Cleanup Script atomically
CLEANUP_DEST="/data/adb/service.d/.spacewar_cleanup.sh"
if [ -f "$MODDIR/cleanup.sh" ]; then
    if [ ! -f "$CLEANUP_DEST" ] || ! cmp -s "$MODDIR/cleanup.sh" "$CLEANUP_DEST" 2>/dev/null; then
        mkdir -p /data/adb/service.d
        cp -f "$MODDIR/cleanup.sh" "$CLEANUP_DEST.tmp" && \
            chmod +x "$CLEANUP_DEST.tmp" && \
            mv -f "$CLEANUP_DEST.tmp" "$CLEANUP_DEST"
    fi
fi

# Refresh Spacewar daemon state
STATE=$(getprop sys.spacewar.state)
{ [ -z "$STATE" ] || { [ "$STATE" = "running" ] && [ -z "$(/system/bin/toybox pidof sys.spacewar-service)" ]; }; } && {
    setprop sys.spacewar.state stopped
    setprop sys.spacewar.service ""
}

# Expose public read access on CPU/GPU telemetry sysfs nodes and API mirror so the app reads via File IO without shell polling
"$BIN_SVC" --setup-access

# Exec Binder Companion Daemon
"$BIN_MON"

# Spacewar Tuner: restore touch and OEM unlock settings
sh /data/adb/modules/Spacewar/scripts/touch.sh boot
sh /data/adb/modules/Spacewar/scripts/oem_fix.sh boot

# Run Spacewar service
sleep 1 && exec "$BIN_SVC" --run
