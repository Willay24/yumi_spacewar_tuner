#!/system/bin/sh
# Nothing Touch control. Usage: touch.sh state|scan|apply ON SENS TOL EDGE PROFILE|boot
MOD=${0%/*}/..
NT=/sys/class/ntouch/ntouch_dev
CONF=$MOD/nothing_touch.conf

supported() {
  for n in touch_mode game_mode palm_sensor; do [ -w "$NT/$n" ] || return 1; done
}
# Unlocked only after a successful Scan on the running kernel
linked() { supported && [ "$(cat "$MOD/nt_scan" 2>/dev/null)" = "$(uname -r)" ]; }

set_mode() { echo "$1 $2" > "$NT/touch_mode"; }
# The driver updates its current value only after the panel write succeeds
is_mode() { grep -qx "$1 $2" "$NT/touch_mode"; }

# gaming SENS TOL EDGE: modes 2=sensitivity 3=tolerance 7=edge, 0=game mode.
# The values are stored first and reach the panel when game mode is switched on.
gaming() {
  set_mode 2 "$1" && set_mode 3 "$2" && set_mode 7 "$3" && set_mode 0 1 &&
    is_mode 0 1 && is_mode 2 "$1" && is_mode 3 "$2" && is_mode 7 "$3"
}
# Game mode off makes the driver restore the panel's own defaults
stock() { set_mode 0 0 && is_mode 0 0; }

case $1 in
  scan)
    if supported; then uname -r > "$MOD/nt_scan"; else rm -f "$MOD/nt_scan"; fi ;;
  apply)
    linked || exit 1
    if [ "$2" = 1 ] && [ "$6" = gaming ]; then gaming "$3" "$4" "$5" || exit 1
    else stock || exit 1
    fi
    echo "$2 $3 $4 $5 $6" > "$CONF"
    exit 0 ;;
  boot)
    linked && read -r on s t e p < "$CONF" 2>/dev/null &&
      [ "$on" = 1 ] && [ "$p" = gaming ] && gaming "$s" "$t" "$e"
    exit 0 ;;
esac
# LINKED on sens tol edge profile game_mode_is_live
if linked; then
  on= s= t= e= p=
  [ -f "$CONF" ] && read -r on s t e p < "$CONF"
  live=0; is_mode 0 1 && live=1
  echo "LINKED ${on:-0} ${s:-3} ${t:-2} ${e:-1} ${p:-default} $live"
fi
