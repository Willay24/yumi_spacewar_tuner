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

# Install the manager app bundled in the zip (needs a booted system, not recovery)
APK="$(ls "$MODPATH"/Spacewar-Tuner*.apk 2>/dev/null | head -n 1)"
PKG=com.willay.spacewartuner
if [ -n "$APK" ]; then
  ui_print "- Installing Spacewar Tuner app..."
  TMP=/data/local/tmp/spacewar.apk   # package manager cannot read the module folder
  cp "$APK" "$TMP" && chmod 644 "$TMP"
  OUT="$(pm install -r -d --user 0 "$TMP" 2>&1)"
  case "$OUT" in
    *UPDATE_INCOMPATIBLE*|*INCONSISTENT_CERTIFICATES*|*"signatures do not match"*)
      ui_print "- Signing key changed, reinstalling"
      pm uninstall --user 0 "$PKG" >/dev/null 2>&1
      OUT="$(pm install --user 0 "$TMP" 2>&1)" ;;
  esac
  case "$OUT" in
    *Success*) ui_print "- App installed"; rm -f "$APK" ;;
    *)
      cp "$TMP" /sdcard/Download/Spacewar-Tuner.apk 2>/dev/null
      ui_print "! App install failed: $OUT"
      ui_print "! Install Download/Spacewar-Tuner.apk by hand" ;;
  esac
  rm -f "$TMP"
fi
