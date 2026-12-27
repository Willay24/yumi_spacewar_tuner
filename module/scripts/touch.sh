#!/system/bin/sh
# Nothing Touch control. Usage: touch.sh state|scan|apply ON SENS TOL EDGE|boot
MOD=${0%/*}/..
NT=/sys/class/ntouch/ntouch_dev
CONF=$MOD/nothing_touch.conf

supported() {
  for n in touch_mode game_mode palm_sensor; do [ -w "$NT/$n" ] || return 1; done
}
# Unlocked only after a successful Scan on the running kernel
linked() { supported && [ "$(cat "$MOD/nt_scan" 2>/dev/null)" = "$(uname -r)" ]; }
write() {
  echo "2 $1" > $NT/touch_mode && echo "3 $2" > $NT/touch_mode && echo "7 $3" > $NT/touch_mode
}

case $1 in
  scan)
    if supported; then uname -r > "$MOD/nt_scan"; else rm -f "$MOD/nt_scan"; fi ;;
  apply)
    linked || exit 1
    if [ "$2" = 1 ]; then write "$3" "$4" "$5" || exit 1
    elif grep -q '^1 ' "$CONF" 2>/dev/null; then write 2 2 0 || exit 1
    fi
    echo "$2 $3 $4 $5" > "$CONF"
    exit 0 ;;
  boot)
    linked && read -r on s t e < "$CONF" 2>/dev/null && [ "$on" = 1 ] && write "$s" "$t" "$e"
    exit 0 ;;
esac
linked && echo "LINKED $(cat "$CONF" 2>/dev/null)"
