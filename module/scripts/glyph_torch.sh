#!/system/bin/sh
# Glyph torch. Usage: glyph_torch.sh state|apply ON LEVEL|save LEVEL
# LEVEL is 1-100; the driver takes 0-4095
MOD=${0%/*}/..
NODE=/sys/class/leds/aw210xx_led/all_white_leds_br
CONF=$MOD/glyph_torch.conf

valid() {
  case $1 in ''|*[!0-9]*) return 1 ;; esac
  [ "$1" -ge 1 ] && [ "$1" -le 100 ]
}
# Squared curve: the eye sees small changes far better at the dim end
raw() {
  v=$(( (4095 * $1 * $1 + 5000) / 10000 ))
  [ "$v" -ge 1 ] || v=1
  echo "$v"
}

case $1 in
  apply)
    valid "$3" && [ -w "$NODE" ] || exit 1
    if [ "$2" = 1 ]; then raw "$3" > "$NODE" || exit 1
    else echo 0 > "$NODE" || exit 1
    fi
    echo "$3" > "$CONF" ;;
  save)
    # Slider moved while the torch is off: leave the LEDs to other Glyph effects
    valid "$2" || exit 1
    echo "$2" > "$CONF" ;;
  state)
    [ -w "$NODE" ] || { echo UNSUPPORTED; exit 0; }
    level=$(cat "$CONF" 2>/dev/null)
    valid "$level" || level=50
    on=0; [ "$(cat "$NODE" 2>/dev/null)" -gt 0 ] 2>/dev/null && on=1
    echo "READY $on $level" ;;
  *) exit 1 ;;
esac
