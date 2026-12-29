#!/system/bin/sh
# Nothing Touch control. Usage: touch.sh state|scan|apply ON GLOVE CHARGER EDGE|boot
MOD=${0%/*}/..
NT=/sys/class/ntouch/ntouch_dev
CONF=$MOD/touch_tune.conf

supported() {
  for n in glove_mode charger_mode edge_mode; do
    [ -w "$NT/$n" ] && cat "$NT/$n" >/dev/null 2>&1 || return 1
  done
}
# Unlocked only after a successful Scan on the running kernel
linked() { supported && [ "$(cat "$MOD/nt_scan" 2>/dev/null)" = "$(uname -r)" ]; }

# set_node NAME VALUE: write, then read back what the driver accepted
set_node() { echo "$2" > "$NT/$1" && [ "$(cat "$NT/$1")" = "$2" ]; }
# tune GLOVE CHARGER EDGE
tune() { set_node glove_mode "$1" && set_node charger_mode "$2" && set_node edge_mode "$3"; }

case $1 in
  scan)
    if supported; then uname -r > "$MOD/nt_scan"; else rm -f "$MOD/nt_scan"; fi ;;
  apply)
    linked || exit 1
    if [ "$2" = 1 ]; then tune "$3" "$4" "$5" || exit 1
    else tune 0 0 0 || exit 1
    fi
    echo "$2 $3 $4 $5" > "$CONF"
    exit 0 ;;
  boot)
    linked && read -r on g c e < "$CONF" 2>/dev/null &&
      [ "$on" = 1 ] && tune "$g" "$c" "$e"
    exit 0 ;;
esac
# LINKED on glove charger edge
if linked; then
  on= g= c= e=
  [ -f "$CONF" ] && read -r on g c e < "$CONF"
  echo "LINKED ${on:-0} ${g:-0} ${c:-0} ${e:-0}"
fi
