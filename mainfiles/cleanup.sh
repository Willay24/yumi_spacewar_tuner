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

cleanup_modules() {

    resetprop | awk -F'[][]' '/persist\.sys\.spacewar/ {print $2}' | while read -r prop; do
        resetprop -p --delete "$prop"
    done

    for prop in sys.spacewar.state sys.spacewar.service sys.spacewar.litemode; do
        resetprop --delete "$prop" 2>/dev/null
    done

    for prop in \
        persist.sys.rynx.learning_enabled \
        persist.sys.rynx.thermalcore-bigdata.path \
        persist.sys.rynx.thermal_path \
        persist.sys.rynx.actuator \
        persist.sys.rynx.thermalcore-debug \
        persist.sys.rianixia.learning_enabled \
        persist.sys.rianixia.thermalcore-bigdata.path; do
        resetprop -p --delete "$prop"
    done

    # Wait for PackageManager before uninstalling
    until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
    pm uninstall zx.spacewar >/dev/null 2>&1

    rm -rf \
        "/data/adb/.config/Spacewar" \
        "/data/Spacewar" \
        "/data/data/zx.spacewar" \
        "/data/local/tmp/spacewar_screenrec" \
        "/data/local/tmp/spacewar_gamelist"

    for dir in "/data/adb/ap/bin" "/data/adb/ksu/bin"; do
        rm -rf "$dir/zx"
        [ -d "$dir" ] && find "$dir" -name "sys.spacewar-*" -exec rm -f {} +
    done
}

if [ -f /data/adb/modules/Spacewar/disable ]; then
    [ -f /data/adb/modules/Spacewar/module.prop.orig ] && \
        cp -f /data/adb/modules/Spacewar/module.prop.orig /data/adb/modules/Spacewar/module.prop
    rm -f /data/adb/service.d/.spacewar_cleanup.sh
elif [ ! -d /data/adb/modules/Spacewar ]; then
    cleanup_modules
    rm -f /data/adb/service.d/.spacewar_cleanup.sh
fi
