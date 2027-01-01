#!/system/bin/sh
# Glyph torch. Usage: glyph_torch.sh state|apply ON LEVEL FILL|save LEVEL FILL|red ON LEVEL|test|led N
# LEVEL (brightness) is 1-100, FILL is 0-100; the driver takes 0-4095
MOD=${0%/*}/..
LEDS=/sys/class/leds/aw210xx_led
ALL=$LEDS/all_white_leds_br
SINGLE=$LEDS/single_led_br
CONF=$MOD/glyph_torch.conf
# tmpfs, so it is gone after a reboot just like the light itself
FLAG=/dev/spacewar_glyph_on
REDFLAG=/dev/spacewar_red_on

# Ring LED numbers by position, seen from the back of the phone.
# If a ring piece lights in the wrong place, fix it here (check with: glyph_torch.sh led N)
R_BOTTOM_LEFT=2
R_RIGHT=3
R_TOP=4
R_LEFT=5
# Fill order, bottom to top: LED:START:END (tenths of a percent)
# Dot, 8-step strip, lower ring (full at 50%), upper ring, diagonal, camera
MAP="16:0:45 13:45:90 11:90:135 9:135:180 12:180:225 10:225:270 14:270:315 15:315:360 8:360:405
$R_RIGHT:405:500 $R_BOTTOM_LEFT:405:500 $R_TOP:500:750 $R_LEFT:500:750 1:750:875 7:875:1000"

valid() {
  case $1 in ''|*[!0-9]*) return 1 ;; esac
  [ "$1" -ge 1 ] && [ "$1" -le 100 ]
}
validfill() { [ "$1" = 0 ] || valid "$1"; }
# Squared curve: the eye sees small changes far better at the dim end
raw() {
  v=$(( (4095 * $1 * $1 + 5000) / 10000 ))
  [ "$v" -ge 1 ] || v=1
  echo "$v"
}
# light LEVEL FILL. The LED at the edge of the fill is dimmed in proportion
light() {
  full=$(raw "$1")
  pos=$(( $2 * 10 ))
  for entry in $MAP; do
    led=${entry%%:*}; range=${entry#*:}
    start=${range%:*}; end=${range#*:}
    if [ "$pos" -ge "$end" ]; then br=$full
    elif [ "$pos" -le "$start" ]; then br=0
    else br=$(( full * (pos - start) / (end - start) ))
    fi
    echo "$led $br" > "$SINGLE" || return 1
  done
}

case $1 in
  apply)
    valid "$3" && validfill "$4" && [ -w "$SINGLE" ] || exit 1
    if [ "$2" = 1 ]; then light "$3" "$4" || exit 1; : > "$FLAG"
    else echo 0 > "$ALL" || exit 1; rm -f "$FLAG"
    fi
    echo "$3 $4" > "$CONF" ;;
  save)
    # Slider moved while the torch is off: leave the LEDs to other Glyph effects
    valid "$2" && validfill "$3" || exit 1
    echo "$2 $3" > "$CONF" ;;
  state)
    [ -w "$SINGLE" ] && [ -w "$ALL" ] || { echo UNSUPPORTED; exit 0; }
    read -r level fill 2>/dev/null < "$CONF"
    valid "$level" || level=50
    validfill "$fill" || fill=100
    on=0; [ -e "$FLAG" ] && on=1
    red=0; [ -e "$REDFLAG" ] && red=1
    echo "READY $on $level $fill $red" ;;
  red)
    # LED 17 is the recording dot; all_white_leds_br does not touch it
    valid "$3" && [ -w "$SINGLE" ] || exit 1
    if [ "$2" = 1 ]; then echo "17 $(raw "$3")" > "$SINGLE" || exit 1; : > "$REDFLAG"
    else echo "17 0" > "$SINGLE" || exit 1; rm -f "$REDFLAG"
    fi ;;
  test)
    # Lights one LED per second in fill order, to check the order by eye
    echo 0 > "$ALL"
    for entry in $MAP; do
      led=${entry%%:*}
      echo "LED $led"
      echo "$led 2000" > "$SINGLE"; sleep 1; echo "$led 0" > "$SINGLE"
    done ;;
  led)
    # Lights one LED by number, to see where it is
    echo 0 > "$ALL"; echo "$2 2000" > "$SINGLE" ;;
  *) exit 1 ;;
esac
