#!/usr/bin/env bash
# Drives the debug APK on a running emulator. Results are GitHub annotations.
set -u
APP=io.github.bozinsky2023.ingameassistant
APK=app/build/outputs/apk/debug/app-debug.apk
HERE=$(dirname "$0")
LOG= ; FAILED=0

sh_() { adb shell "$@" < /dev/null; }
note() { echo "$1"; LOG+="$1%0A"; }
check() { # check NAME ok|other DETAIL
  if [ "$2" = ok ]; then note "PASS $1 ${3:-}"; else note "FAIL $1 ${3:-}"; FAILED=$((FAILED + 1)); fi
}
finish() {
  if [ $FAILED -gt 0 ]; then
    local crash
    crash=$(adb logcat -d -s inGameAssistant:V AndroidRuntime:E 2> /dev/null | grep -v '^-' | tail -15 | cut -c1-200 | sed 's/%/%25/g' | sed ':a;N;$!ba;s/\n/%0A/g')
    echo "::error title=e2e log::${crash:-no log}"
  fi
  echo "::notice title=e2e::$LOG"
  [ $FAILED -eq 0 ]; exit $?
}
wait_boot() {
  adb wait-for-device
  for _ in $(seq 180); do
    [ "$(sh_ getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 2
  done
  sleep 20
  sh_ input keyevent 82; sh_ svc power stayon true
}
frame() { # frame WINDOW_TITLE -> l t r b
  sh_ dumpsys window windows | tr -d '\r' | awk -v t="$1}" '
    /^ *Window #/ { on = index($0, t) > 0 }
    on && match($0, / frame=\[[-0-9,]+\]\[[-0-9,]+\]/) {
      s = substr($0, RSTART + 7, RLENGTH - 7); gsub(/[^-0-9]+/, " ", s); print s; exit }' | xargs
}
wait_frame() { # wait_frame TITLE shown|gone
  local f
  for _ in $(seq 20); do
    f=$(frame "$1")
    # A window that was just added has an empty frame until its first layout.
    if [ "$2" = shown ] && [ -n "$f" ] && [ "$f" != "0 0 0 0" ]; then echo "$f"; return 0; fi
    if [ "$2" = gone ] && [ -z "$f" ]; then return 0; fi
    sleep 1
  done
  echo "${f:-none}"; return 1
}
mode() { # windowing mode of the task of a package
  sh_ am stack list | tr -d '\r' | awk -v p="$1/" '
    /(RootTask|Stack) id=/ { m = "?" }
    match($0, /mWindowingMode=[a-z-]+/) { m = substr($0, RSTART + 15, RLENGTH - 15) }
    /taskId=/ && index($0, p) { print m; exit }'
}
start() { sh_ am start -W -n "${COMP[$1]}" > /dev/null 2>&1; }
home() { sh_ input keyevent KEYCODE_HOME; sleep 2; }
dump() { sh_ uiautomator dump --windows /sdcard/w.xml > /dev/null 2>&1; adb exec-out cat /sdcard/w.xml > w.xml 2> /dev/null; }
tap() {
  local at
  for _ in 1 2 3 4; do
    dump
    if at=$(python3 "$HERE/find_node.py" w.xml $APP "$1" 2> /dev/null); then sh_ input tap $at; return 0; fi
    sleep 1
  done
  note "     '$1' not found among: $(python3 "$HERE/find_node.py" w.xml $APP 2>&1 | tail -1 | cut -c1-300)"
  return 1
}
prefs() { sh_ "run-as $APP cat shared_prefs/assistant.xml"; }
expected() { # expected WIDTH HEIGHT of the display -> frame of the bar
  python3 -c "
import sys, math
w, h, d = map(int, sys.argv[1:])
bw, bh = (math.floor(v * d / 160 + .5) for v in (15, 180))
t = min(max(h // 3 - bh // 2, 0), h - bh)
print(0, t, bw, t + bh)" "$1" "$2" "$DENSITY"
}
open_drawer() { # with the game in front
  local f y
  f=$(wait_frame inGameAssistant:bar shown) || return 1
  read -r _ t _ b <<< "$f"; y=$(((t + b) / 2))
  sh_ input swipe 20 $y 400 $y 200
  wait_frame inGameAssistant:drawer shown > /dev/null && return 0
  note "     drawer not opened by a swipe at y=$y, bar [$f] now [$(frame inGameAssistant:bar)], $(state)"
  return 1
}
state() { # what the device is showing
  echo "$(sh_ dumpsys window displays | tr -d '\r' | grep -oE 'cur=[0-9x]+|mCurrentFocus=.*|mFocusedApp=.*|mRotation=[A-Z0-9_]+|mUserRotation(Mode)?=[A-Z0-9_]+' | sort -u | cut -c1-110 | xargs) user_rotation=$(sh_ settings get system user_rotation | tr -d '\r') accelerometer=$(sh_ settings get system accelerometer_rotation | tr -d '\r')"
}

wait_boot
declare -A COMP LABEL
APPS=()
list=$(sh_ cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER | tr -d '\r ' | grep /)
while IFS='|' read -r pkg label; do
  comp=$(grep -m1 "^$pkg/" <<< "$list") || continue
  APPS+=("$pkg"); COMP[$pkg]=$comp; LABEL[$pkg]=$label
done <<'T'
com.google.android.contacts|Contacts
com.google.android.deskclock|Clock
com.android.deskclock|Clock
com.google.android.calendar|Calendar
com.google.android.dialer|Phone
com.google.android.apps.messaging|Messages
com.android.chrome|Chrome
com.google.android.apps.photos|Photos
com.google.android.apps.maps|Maps
com.google.android.apps.docs|Drive
T
if [ ${#APPS[@]} -lt 4 ]; then check "four test apps" no "$(tr '\n' ' ' <<< "$list")"; finish; fi
GAME=${APPS[0]} FAV=${APPS[1]} OTHER=${APPS[2]} NEW=${APPS[3]}
note "game=$GAME favourite=$FAV recent=$OTHER added=$NEW"

read -r W H <<< "$(sh_ wm size | tr -d '\r' | tail -1 | grep -o '[0-9]*x[0-9]*' | tr x ' ')"
DENSITY=$(sh_ wm density | tr -d '\r' | tail -1 | grep -o '[0-9]*$')
sh_ settings put system accelerometer_rotation 0
sh_ settings put system user_rotation 0
sh_ cmd overlay enable com.android.internal.systemui.navbar.gestural > /dev/null 2>&1
adb install -r $APK > /dev/null || { check install no; finish; }
for p in "${APPS[@]}" $APP; do
  for r in POST_NOTIFICATIONS READ_CONTACTS WRITE_CONTACTS GET_ACCOUNTS READ_CALENDAR WRITE_CALENDAR; do
    sh_ pm grant "$p" android.permission.$r > /dev/null 2>&1
  done
done
sh_ appops set $APP SYSTEM_ALERT_WINDOW allow
sh_ appops set $APP GET_USAGE_STATS allow
printf '<map><set name="games"><string>%s</string></set><string name="favorites">%s</string></map>\n' "$GAME" "$FAV" > prefs.xml
adb shell "run-as $APP sh -c 'mkdir -p shared_prefs; cat > shared_prefs/assistant.xml'" < prefs.xml
sh_ am start -W -n $APP/.MainActivity > /dev/null
sleep 4

# --- stock Android 16
home
f=$(wait_frame inGameAssistant:bar gone) && r=ok || r=no; check "no bar on Home" $r "$f"
start "$OTHER"; sleep 6
f=$(frame inGameAssistant:bar); [ -z "$f" ] && r=ok || r=no; check "no bar on an app not selected" $r "$f"
start "$GAME"
f=$(wait_frame inGameAssistant:bar shown); e=$(expected "$W" "$H")
[ "$f" = "$e" ] && r=ok || r=no; check "bar in portrait" $r "[$f] expected [$e]"
open_drawer && r=ok || r=no; check "swipe opens the drawer" $r
tap "${LABEL[$FAV]}" && sleep 5
note "INFO stock Android 16 opens the favourite in: $(mode "$FAV")"
sh_ am force-stop "$FAV"

# --- freeform windows enabled, as on phones that support them
sh_ settings put global enable_freeform_support 1
sh_ settings put global force_resizable_activities 1
adb reboot; sleep 15; wait_boot
start "$GAME"
f=$(wait_frame inGameAssistant:bar shown) && r=ok || r=no; check "bar after a reboot, app never opened" $r "$f"
if [ $r = no ]; then sh_ am start -W -n $APP/.MainActivity > /dev/null; sleep 3; start "$OTHER"; sleep 3; start "$GAME"; fi

open_drawer; tap "${LABEL[$FAV]}"; sleep 5
m=$(mode "$FAV"); [ "$m" = freeform ] && r=ok || r=no; check "favourite opens floating" $r "mode=$m"
sh_ am force-stop "$FAV"

home; start "$OTHER"; sleep 4; home; start "$GAME"
open_drawer; tap "${LABEL[$OTHER]}"; sleep 5
m=$(mode "$OTHER"); [ "$m" = freeform ] && r=ok || r=no; check "recent opens floating" $r "mode=$m"
sh_ am force-stop "$OTHER"

home; start "$GAME"
open_drawer; tap "Choose favourite apps"; sleep 3; tap "${LABEL[$NEW]}"; sleep 2
p=$(prefs | grep -o 'favorites">[^<]*'); [ "$p" = "favorites\">$FAV,$NEW" ] && r=ok || r=no; check "+ adds a favourite at the bottom" $r "$p"
home
f=$(wait_frame inGameAssistant:bar gone) && r=ok || r=no; check "bar leaves with the game" $r "$f"

sh_ settings put system accelerometer_rotation 0
sh_ settings put system user_rotation 1
start "$GAME"; sleep 4
note "INFO landscape: $(state)"
f=$(wait_frame inGameAssistant:bar shown); e=$(expected "$H" "$W")
[ "$f" = "$e" ] && r=ok || r=no; check "bar in landscape" $r "[$f] expected [$e]"
open_drawer; f=$(frame inGameAssistant:drawer)
[ "$f" = "0 0 $H $W" ] && r=ok || r=no; check "drawer in landscape" $r "[$f] expected [0 0 $H $W]"
n=$(adb logcat -d -s AndroidRuntime:E | grep -c "Process: $APP"); [ "$n" = 0 ] && r=ok || r=no; check "no crash" $r
finish
