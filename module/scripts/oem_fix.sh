#!/system/bin/sh
# Hide OEM unlock: removes sys.oem_unlock_allowed on Android 16+.
# Enabled unless the oem_fix.off flag exists. Usage: oem_fix.sh state|on|off|boot
# Method from the HideOEMUnlock module (willay; script from @DebugBoard).
MOD=${0%/*}/..
OFF=$MOD/oem_fix.off
PROP=sys.oem_unlock_allowed

supported() {
  [ "$(getprop ro.build.version.sdk)" -ge 36 ] && command -v resetprop >/dev/null 2>&1
}
apply() {
  supported && [ ! -f "$OFF" ] && [ -n "$(getprop $PROP)" ] && resetprop --delete $PROP
}

case $1 in
  boot) apply; exit 0 ;;
  on) rm -f "$OFF"; apply ;;
  off) touch "$OFF" ;;
esac
supported || { echo unsupported; exit 0; }
[ -f "$OFF" ] && flag=off || flag=on
[ -n "$(getprop $PROP)" ] && prop=present || prop=removed
echo "$flag $prop"
