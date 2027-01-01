#!/system/bin/sh
# Nothing Touch control. Usage: touch.sh state|scan|apply ON GLOVE CHARGER EDGE GAME DEADZONE SLOP RETAP|boot|profile 0|1
MOD=${0%/*}/..
NT=/sys/class/ntouch/ntouch_dev
CONF=$MOD/touch_tune.conf
# Present while the performance profile runs; /dev is cleared on reboot
PERF=/dev/.spacewar_nt_perf

supported() {
  for n in glove_mode charger_mode edge_mode; do
    [ -w "$NT/$n" ] && cat "$NT/$n" >/dev/null 2>&1 || return 1
  done
}
extras() {
  for n in game_mode edge_deadzone tap_slop retap_ms; do
    [ -w "$NT/$n" ] && cat "$NT/$n" >/dev/null 2>&1 || return 1
  done
}
# Unlocked only after a successful Scan on the running kernel
linked() { supported && [ "$(cat "$MOD/nt_scan" 2>/dev/null)" = "$(uname -r)" ]; }

# One run at a time: the app and the daemon both call this script.
# 9>&9 hands the descriptor to flock, which Android's mksh otherwise closes.
case $1 in
  apply|profile|boot)
    exec 9>"$MOD/.touch.lock" && flock -x 9 9>&9 || exit 1 ;;
esac

# set_node NAME VALUE: write, then read back what the driver accepted
set_node() { echo "$2" > "$NT/$1" && [ "$(cat "$NT/$1")" = "$2" ]; }
# tune GLOVE CHARGER EDGE GAME DEADZONE SLOP RETAP
tune() {
  set_node glove_mode "${1:-0}" && set_node charger_mode "${2:-0}" &&
    set_node edge_mode "${3:-0}" || return 1
  extras || return 0
  game=${4:-0} dz=${5:-0}
  # in games: low latency, and no side guard over on-screen buttons
  [ $# -gt 0 ] && [ -f "$PERF" ] && game=1 dz=0
  set_node game_mode "$game" && set_node edge_deadzone "$dz" &&
    set_node tap_slop "${6:-0}" && set_node retap_ms "${7:-0}"
}

case $1 in
  scan)
    if supported; then uname -r > "$MOD/nt_scan"; else rm -f "$MOD/nt_scan"; fi ;;
  apply)
    linked || exit 1
    shift
    if [ "$1" = 1 ]; then tune "$2" "$3" "$4" "$5" "$6" "$7" "$8" || exit 1
    else tune || exit 1
    fi
    echo "$@" > "$CONF"
    exit 0 ;;
  profile)
    # AZenith profile hook: game_mode and edge_deadzone follow the profile.
    # edge_mode is left alone, the system may write it on rotation
    if [ "$2" = 1 ]; then : > "$PERF"; else rm -f "$PERF"; fi
    linked && extras && read -r on g c e game dz rest < "$CONF" 2>/dev/null &&
      [ "$on" = 1 ] || exit 0
    [ -f "$PERF" ] && game=1 dz=0
    set_node game_mode "${game:-0}" && set_node edge_deadzone "${dz:-0}"
    exit ;;
  boot)
    linked && read -r on g c e game dz slop retap < "$CONF" 2>/dev/null &&
      [ "$on" = 1 ] && tune "$g" "$c" "$e" "$game" "$dz" "$slop" "$retap"
    exit 0 ;;
esac
# LINKED extras on glove charger edge game deadzone slop retap
if linked; then
  on= g= c= e= game= dz= slop= retap=
  [ -f "$CONF" ] && read -r on g c e game dz slop retap < "$CONF"
  x=0; extras && x=1
  echo "LINKED $x ${on:-0} ${g:-0} ${c:-0} ${e:-0} ${game:-0} ${dz:-0} ${slop:-0} ${retap:-0}"
fi
