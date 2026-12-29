#!/system/bin/sh
#
# ########################################################################################
# ########################################################################################


if [ -x "/data/adb/magisk/busybox" ]; then
  BUSYBOX="/data/adb/magisk/busybox"
elif [ -x "/data/adb/ksu/bin/busybox" ]; then
  BUSYBOX="/data/adb/ksu/bin/busybox"
elif [ -x "/data/adb/ap/bin/busybox" ]; then
  BUSYBOX="/data/adb/ap/bin/busybox"
fi

MSG_WELCOME="Welcome to Spacewar-Tuner!"


ui_print " "
ui_print "$MSG_WELCOME"
ui_print " "

# 保留模块默认配置不变，不进行任何文件操作
# keep touch settings across module updates
for f in touch_tune.conf nt_scan; do
  [ -f "/data/adb/modules/yumi/$f" ] && cp "/data/adb/modules/yumi/$f" "$MODPATH/$f"
done
