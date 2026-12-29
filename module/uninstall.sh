#!/system/bin/sh

if [ -n "$(getprop persist.sys.oiface.enable)" ]; then
  setprop persist.sys.oiface.enable 1
fi

PACKAGE_NAME="com.xiaomi.joyose"
if pm list packages | grep -q "$PACKAGE_NAME"; then
  pm enable "$PACKAGE_NAME" >/dev/null 2>&1
fi


echo "Spacewar-Tuner uninstalled. Please reboot your phone."
pm uninstall com.willay.spacewartuner >/dev/null 2>&1
