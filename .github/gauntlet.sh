#!/usr/bin/env bash
set -uo pipefail

OUT=gauntlet
APK=gauntlet-apk/system.apk
PKG=com.ace.system

adb() { timeout "${ADB_TIMEOUT:-45}" adb "$@"; }

mkdir -p "$OUT"
ADB_TIMEOUT=90 adb wait-for-device
adb shell input keyevent 82 || true
adb shell settings put global hide_error_dialogs 1 || true
adb shell wm size 1080x2340 > "$OUT/wmsize.txt" 2>&1 || true
sleep 2
ADB_TIMEOUT=300 adb install -r "$APK" > "$OUT/install.txt" 2>&1 || { cat "$OUT/install.txt"; exit 1; }
adb shell pm clear "$PKG" > "$OUT/clear.txt" 2>&1 || true
adb logcat -c || true
sleep 3

SIZE=$(adb shell wm size | tr -d '\r' | grep -o '[0-9]*x[0-9]*' | tail -1)
W=${SIZE%x*}
H=${SIZE#*x}
echo "screen ${W}x${H}" > "$OUT/screen.txt"
: > "$OUT/checks.txt"
: > "$OUT/taps.txt"

check() {
  local name="$1" needle="$2" file="$3"
  if grep -qF -- "$needle" "$file" 2>/dev/null; then
    echo "$name: YES" >> "$OUT/checks.txt"
  else
    echo "$name: NO" >> "$OUT/checks.txt"
  fi
}

check_any() {
  local name="$1" needle="$2"; shift 2
  if grep -qF -- "$needle" "$@" 2>/dev/null; then
    echo "$name: YES" >> "$OUT/checks.txt"
  else
    echo "$name: NO" >> "$OUT/checks.txt"
  fi
}

launch() {
  adb shell am force-stop "$PKG" || true
  sleep 1
  adb shell am start -W -n "$PKG/.MainActivity" "$@" > "$OUT/last_start.txt" 2>&1 || true
}

shot() {
  sleep "$2"
  adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true
  if [ ! -s "$OUT/$1.png" ]; then
    sleep 2
    adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true
  fi
  echo "shot $1"
}

dump_ui() {
  rm -f "$OUT/$1.xml"
  adb shell rm -f /sdcard/ui.xml >/dev/null 2>&1 || true
  for _i in 1 2 3; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui.xml "$OUT/$1.xml" >/dev/null 2>&1 || true
    if [ -s "$OUT/$1.xml" ]; then return 0; fi
    sleep 2
  done
}

kb_shown() {
  if adb shell dumpsys input_method 2>/dev/null | tr -d '\r' | grep -q 'mInputShown=true'; then echo yes; else echo no; fi
}

kb_off() {
  if [ "$(kb_shown)" = "yes" ]; then
    adb shell input keyevent 4 || true
    sleep 1
    echo "keyboard closed with BACK" >> "$OUT/taps.txt"
  fi
}

scroll_down() {
  adb shell input swipe $((W / 2)) $((H * 78 / 100)) $((W / 2)) $((H * 38 / 100)) 320 || true
  sleep 2
}

scroll_top() {
  for _i in 1 2 3; do
    adb shell input swipe $((W / 2)) $((H * 35 / 100)) $((W / 2)) $((H * 86 / 100)) 250 || true
  done
  sleep 2
}

tap_text() {
  local want="$1"
  local mode="${2:-exact}"
  dump_ui last
  local coords
  coords=$(python3 - "$OUT/last.xml" "$want" "$mode" "$H" "$W" <<'PY'
import sys, re, xml.etree.ElementTree as ET
path, want, mode, H, W = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]), int(sys.argv[5])
try:
    root = ET.parse(path).getroot()
except Exception:
    print(''); sys.exit(0)
parent = {c: p for p in root.iter() for c in p}

def own_bounds(n):
    m = re.match(r'\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]', n.get('bounds') or '')
    if not m:
        return None
    x1, y1, x2, y2 = (int(m.group(i)) for i in (1, 2, 3, 4))
    if x2 > x1 and y2 > y1:
        return (x1, y1, x2, y2)
    return None

def bounds(n):
    cur = n
    for _ in range(6):
        if cur is None:
            return None
        b = own_bounds(cur)
        if b is not None:
            return b
        cur = parent.get(cur)
    return None

best_exact = None
best_any = None
for n in root.iter('node'):
    txt = (n.get('text') or '').strip()
    desc = (n.get('content-desc') or '').strip()
    b = bounds(n)
    if b is None:
        continue
    x1, y1, x2, y2 = b
    cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
    if not (10 <= cx < W - 10 and 10 <= cy < H - 10):
        continue
    area = (x2 - x1) * (y2 - y1)
    for cand in (txt, desc):
        if not cand:
            continue
        if cand == want:
            if best_exact is None or area > best_exact[0]:
                best_exact = (area, cx, cy)
        if mode != 'exact' and want.lower() in cand.lower():
            if best_any is None or area > best_any[0]:
                best_any = (area, cx, cy)
best = best_exact if best_exact is not None else (best_any if mode != 'exact' else None)
if best is not None:
    print(f"{best[1]} {best[2]}")
PY
)
  coords=$(echo "$coords" | tr -d '\r' | tail -1)
  if [ -n "$coords" ]; then
    adb shell input tap $coords
    sleep 1
    echo "tapped [$want] at $coords" | tee -a "$OUT/taps.txt"
    return 0
  else
    echo "NOT FOUND: [$want]" | tee -a "$OUT/taps.txt"
    return 1
  fi
}

tap_scroll() {
  local want="$1" tries="${2:-4}"
  for _j in $(seq 1 "$tries"); do
    if tap_text "$want" exact; then return 0; fi
    scroll_down
  done
  return 1
}

scroll_up() {
  adb shell input swipe $((W / 2)) $((H * 40 / 100)) $((W / 2)) $((H * 82 / 100)) 300 || true
  sleep 2
}

tap_up_scroll() {
  local want="$1" tries="${2:-4}"
  for _j in $(seq 1 "$tries"); do
    if tap_text "$want" exact; then return 0; fi
    scroll_up
  done
  return 1
}

# ---------- 1. onboarding ----------
launch
shot 01-onboarding 2
dump_ui 01-onboarding
check "onboarding qualifications" "QUALIFICATIONS" "$OUT/01-onboarding.xml"
check "onboarding accept button" "ACCEPT THE SYSTEM" "$OUT/01-onboarding.xml"
check "onboarding feature line" "DAILY QUESTS · FOCUS GATES" "$OUT/01-onboarding.xml"
tap_text "ENTER YOUR NAME" exact || true
sleep 1
adb shell input text "Ace" || true
sleep 1
kb_off
sleep 1
tap_text "ACCEPT THE SYSTEM" exact || true
sleep 2
shot 02-awakened 1
dump_ui 02-awakened
check "arise awakened" "AWAKENED" "$OUT/02-awakened.xml"
check "awakened name" "ACE" "$OUT/02-awakened.xml"
tap_text "TAP TO CONTINUE" exact || adb shell input tap $((W / 2)) $((H * 88 / 100))
sleep 2

# ---------- 2. status ----------
shot 03-status 1
dump_ui 03-status
check "status name" "Ace" "$OUT/03-status.xml"
check "status level" "LEVEL 1" "$OUT/03-status.xml"
check "status attributes" "ATTRIBUTES" "$OUT/03-status.xml"
check "status shadow" "SHADOW COMPANION" "$OUT/03-status.xml"
check "status streak" "STREAK" "$OUT/03-status.xml"
check "status streak calendar" "STREAK CALENDAR" "$OUT/03-status.xml"
check "status streak 14 days" "LAST 14 DAYS" "$OUT/03-status.xml"
check "status next rank" "NEXT RANK" "$OUT/03-status.xml"
adb shell input swipe $((W / 2)) $((H * 78 / 100)) $((W / 2)) $((H * 34 / 100)) 300 || true
sleep 2
shot 03-status-mid 1
dump_ui 03-status-mid
check "status hunter record" "HUNTER RECORD" "$OUT/03-status-mid.xml"
check "status total xp" "TOTAL XP" "$OUT/03-status-mid.xml"
check "status active days" "ACTIVE DAYS" "$OUT/03-status-mid.xml"
check "status shadow army" "SHADOW ARMY" "$OUT/03-status-mid.xml"
check "status shadow ash wraith" "ASH WRAITH" "$OUT/03-status-mid.xml"
check "status shadow gate xp" "+5% GATE XP" "$OUT/03-status-mid.xml"
ASK_OK=0
for _i in 1 2 3 4 5 6; do
  dump_ui "03-status-s$_i"
  if grep -qF "ASK PALLY ABOUT MY STATUS" "$OUT/03-status-s$_i.xml"; then ASK_OK=1; break; fi
  adb shell input swipe $((W / 2)) $((H * 78 / 100)) $((W / 2)) $((H * 36 / 100)) 300 || true
  sleep 2
done
STATUS_ALL="$OUT/03-status.xml $OUT/03-status-mid.xml $OUT/03-status-s1.xml $OUT/03-status-s2.xml $OUT/03-status-s3.xml $OUT/03-status-s4.xml $OUT/03-status-s5.xml $OUT/03-status-s6.xml"
check_any "status rank ladder" "RANK LADDER" $STATUS_ALL
check_any "status rank ladder monarch" "SHADOW MONARCH" $STATUS_ALL
check_any "status achievements" "ACHIEVEMENTS" $STATUS_ALL
check_any "status achievement first gate" "FIRST GATE" $STATUS_ALL
check_any "status army level" "ARMY LEVEL" $STATUS_ALL
check_any "status share progress" "SHARE PROGRESS CARD" $STATUS_ALL
check_any "status ask pally" "ASK PALLY ABOUT MY STATUS" $STATUS_ALL

# ---------- 3. quests ----------
tap_text "QUESTS" exact || true
sleep 2
shot 04-quests 1
dump_ui 04-quests
check "quests daily" "DAILY QUEST" "$OUT/04-quests.xml"
check "quests weekly" "WEEKLY QUEST" "$OUT/04-quests.xml"
check "quests weekly gates" "CLEAR 5 GATES THIS WEEK" "$OUT/04-quests.xml"
check "quests weekly daily" "HOLD THE DAILY QUEST 3 DAYS" "$OUT/04-quests.xml"
check "quests preset plan" "PRESET PLAN" "$OUT/04-quests.xml"
check "quests standard preset" "STANDARD" "$OUT/04-quests.xml"
check "quests pushups" "PUSH-UPS" "$OUT/04-quests.xml"
check_any "quests cardio in place" "CARDIO · HIGH KNEES" "$OUT/04-quests.xml" "$OUT/04-quests2.xml"
check "quests resets in" "RESETS IN" "$OUT/04-quests.xml"
check "quests penalty" "PENALTY" "$OUT/04-quests.xml"
scroll_down
sleep 1
dump_ui 04-quests2
scroll_top
check_any "quests today modifier" "TODAY'S MODIFIER" "$OUT/04-quests.xml" "$OUT/04-quests2.xml"
check_any "quests weekly reset countdown" "WEEKLY RESETS IN" "$OUT/04-quests.xml" "$OUT/04-quests2.xml"
check_any "quests this week row" "THIS WEEK" "$OUT/04-quests.xml" "$OUT/04-quests2.xml"
# one-tap preset switch to HARD and back to STANDARD
tap_scroll "HARD" 4 || true
sleep 2
dump_ui 04a-preset-hard
scroll_down
sleep 1
dump_ui 04a-preset-hard2
check_any "preset hard plank" "PLANK" "$OUT/04a-preset-hard.xml" "$OUT/04a-preset-hard2.xml"
check_any "preset hard cardio" "CARDIO · BURPEES" "$OUT/04a-preset-hard.xml" "$OUT/04a-preset-hard2.xml"
scroll_top
tap_scroll "STANDARD" 5 || true
sleep 2
scroll_down
sleep 1
dump_ui 04a2-preset-standard
scroll_down
sleep 1
dump_ui 04a2-preset-standard2
check_any "preset standard restored" "CARDIO · HIGH KNEES" "$OUT/04a2-preset-standard.xml" "$OUT/04a2-preset-standard2.xml" "$OUT/04a2-preset-power.xml"
check_any "preset standard reps" "30 REPS" "$OUT/04a2-preset-standard.xml" "$OUT/04a2-preset-standard2.xml"
check_any "quests power preset" "POWER" "$OUT/04-quests.xml" "$OUT/04-quests2.xml" "$OUT/04a-preset-hard.xml" "$OUT/04a2-preset-standard.xml"
scroll_top
# optional editor still opens
tap_scroll "edit Cardio" 6 || true
sleep 1
dump_ui 04b-edit-cardio
check "cardio editor mode" "CARDIO MODE" "$OUT/04b-edit-cardio.xml"
check "cardio editor inplace option" "IN-PLACE" "$OUT/04b-edit-cardio.xml"
tap_text "CANCEL" exact || adb shell input keyevent 4 || true
sleep 1
# complete sit-ups and squats; push-ups and cardio are cleared from Training logging
tap_scroll "check Sit-ups" 6 || true
sleep 1
tap_scroll "check Squats" 4 || true
sleep 2
shot 04c-quests-partial 1
# custom quest
tap_scroll "ADD QUEST" 4 || true
sleep 1
dump_ui 04d-add-dialog
check "add quest dialog" "NEW CUSTOM QUEST" "$OUT/04d-add-dialog.xml"
tap_text "e.g. Read 10 pages" exact || true
sleep 1
adb shell input text "Read" || true
sleep 1
kb_off
sleep 1
tap_text "HARD" exact || true
sleep 1
tap_text "CREATE QUEST" exact || true
sleep 2
tap_scroll "check custom Read" 3 || true
sleep 2
dump_ui last
if grep -qF "TAP TO CONTINUE" "$OUT/last.xml"; then tap_text "TAP TO CONTINUE" exact || true; sleep 2; fi
kb_off
dump_ui 04e-custom-done
check "custom quest row" "READ" "$OUT/04e-custom-done.xml"
check "custom quest hard" "HARD" "$OUT/04e-custom-done.xml"

# ---------- 4. training + preset routines ----------
tap_text "TRAIN" exact || true
sleep 2
shot 05-train 1
dump_ui 05-train
check "train preset routines" "PRESET ROUTINES" "$OUT/05-train.xml"
check "train routine home standard" "HOME STANDARD" "$OUT/05-train.xml"
check "train routine last done" "LAST:" "$OUT/05-train.xml"
check "train routine log button" "log routine Home Standard" "$OUT/05-train.xml"
scroll_down
sleep 1
dump_ui 05-train2
scroll_down
sleep 1
dump_ui 05-train3
check_any "train quick 10 routine" "QUICK 10" "$OUT/05-train.xml" "$OUT/05-train2.xml" "$OUT/05-train3.xml"
check_any "train shadow circuit routine" "SHADOW CIRCUIT" "$OUT/05-train.xml" "$OUT/05-train2.xml" "$OUT/05-train3.xml"
check_any "train workout log" "WORKOUT LOG" "$OUT/05-train2.xml" "$OUT/05-train3.xml"
check_any "train log set" "LOG SET" "$OUT/05-train2.xml" "$OUT/05-train3.xml"
scroll_top
# log push-ups 30 -> auto clears the push-ups daily quest and levels up (sit 20 + squat 20 + custom 35 + log 20 + quest 20 = 115)
tap_scroll "TYPE" 6 || true
sleep 1
adb shell input text "30" || true
sleep 1
kb_off
sleep 1
tap_text "LOG SET" exact || true
sleep 2
kb_off
sleep 1
dump_ui 05b-set-logged
check "train set 1" "SET 1" "$OUT/05b-set-logged.xml"
check "train rest timer" "REST 00:" "$OUT/05b-set-logged.xml"
tap_scroll "FINISH WORKOUT" 4 || true
sleep 3
kb_off
sleep 1
shot 06-levelup 1
dump_ui 06-levelup
if grep -q "LEVEL UP\|RANK UP" "$OUT/06-levelup.xml"; then echo "arise level up: YES" >> "$OUT/checks.txt"; else echo "arise level up: NO" >> "$OUT/checks.txt"; fi
tap_text "TAP TO CONTINUE" exact || adb shell input tap $((W / 2)) $((H * 88 / 100))
sleep 2
# in-place cardio 20 min -> auto clears the cardio daily quest and the whole daily quest
tap_up_scroll "IN-PLACE CARDIO" 5 || true
sleep 1
tap_text "TYPE" exact || true
sleep 1
adb shell input text "20" || true
sleep 1
kb_off
sleep 1
tap_text "LOG SET" exact || true
sleep 2
kb_off
dump_ui 06b-cardio-set
check "cardio set logged" "20 min" "$OUT/06b-cardio-set.xml"
tap_scroll "FINISH WORKOUT" 4 || true
sleep 3
kb_off
sleep 1
dump_ui last
if grep -qF "TAP TO CONTINUE" "$OUT/last.xml"; then tap_text "TAP TO CONTINUE" exact || true; sleep 2; fi
shot 06c-after-cardio 1
# timer
tap_scroll "START TIMER" 5 || true
sleep 1
dump_ui 06d-timer-run
check "timer running" "STOP TIMER" "$OUT/06d-timer-run.xml"
tap_text "STOP TIMER" exact || true
sleep 1
kb_off
sleep 1
for _i in 1 2 3 4; do
  adb shell input swipe $((W / 2)) $((H * 78 / 100)) $((W / 2)) $((H * 26 / 100)) 300 || true
  sleep 1
done
sleep 2
shot 06e-records 1
dump_ui 06e-records
check "train records" "PERSONAL RECORDS" "$OUT/06e-records.xml"
check "train pr count" "PR TIME" "$OUT/06e-records.xml"
check "train cardio history" "IN-PLACE CARDIO" "$OUT/06e-records.xml"
check "train progress" "PROGRESS" "$OUT/06e-records.xml"

# ---------- 5. quests all complete ----------
tap_text "QUESTS" exact || true
sleep 2
scroll_top
shot 07-quests-done 1
dump_ui 07-quests-done
check "daily quest complete" "4 / 4 COMPLETE" "$OUT/07-quests-done.xml"
check "daily streak secured" "STREAK 1 SECURED" "$OUT/07-quests-done.xml"
scroll_down
dump_ui 07-quests-done2
scroll_top
check_any "daily complete banner" "DAILY QUEST COMPLETE" "$OUT/07-quests-done.xml" "$OUT/07-quests-done2.xml"

# ---------- 6. focus gate (1 min) ----------
tap_text "GATE" exact || true
sleep 2
shot 08-gate 1
dump_ui 08-gate
check "gate focus" "FOCUS GATE" "$OUT/08-gate.xml"
check "gate rank label" "GATE RANK" "$OUT/08-gate.xml"
check "gate start" "START GATE" "$OUT/08-gate.xml"
check "gate modifier" "TODAY'S MODIFIER" "$OUT/08-gate.xml"
scroll_down
sleep 1
dump_ui 08-gate2
scroll_down
sleep 1
dump_ui 08-gate3
check_any "gate history calendar" "GATE HISTORY" "$OUT/08-gate.xml" "$OUT/08-gate2.xml" "$OUT/08-gate3.xml"
scroll_top
tap_text "1 MIN" exact || true
sleep 1
tap_text "START GATE" exact || true
sleep 4
shot 09-gate-run 1
dump_ui 09-gate-run
check "gate running leave" "LEAVE GATE" "$OUT/09-gate-run.xml"
check "gate running boss hp" "BOSS HP" "$OUT/09-gate-run.xml"
check "gate running boss name" "GOBLIN SCOUT" "$OUT/09-gate-run.xml"
check "gate running phase" "PHASE 1" "$OUT/09-gate-run.xml"
GATE_OK=0
for _i in $(seq 1 42); do
  sleep 2
  dump_ui 09b-gate-wait
  if grep -qF "GATES 1 ·" "$OUT/09b-gate-wait.xml"; then GATE_OK=1; break; fi
done
shot 09c-gate-cleared 1
dump_ui 09c-gate-cleared
scroll_down
sleep 1
dump_ui 09c-gate-cleared2
scroll_top
if [ "$GATE_OK" = "1" ]; then echo "gate cleared and counted: YES" >> "$OUT/checks.txt"; else echo "gate cleared and counted: NO" >> "$OUT/checks.txt"; fi
check_any "gate history row" "E- GATE · 1 MIN" "$OUT/09c-gate-cleared.xml" "$OUT/09c-gate-cleared2.xml"
dump_ui last
if grep -qF "TAP TO CONTINUE" "$OUT/last.xml"; then tap_text "TAP TO CONTINUE" exact || true; sleep 2; fi
# second gate: leaving the app collapses it with no reward
tap_scroll "1 MIN" 3 || true
sleep 1
tap_scroll "START GATE" 3 || true
sleep 3
shot 09d-gate-again 1
dump_ui 09d-gate-again
check "gate second run active" "LEAVE GATE" "$OUT/09d-gate-again.xml"
adb shell input keyevent 3 || true
sleep 3
adb shell am start -W -n "$PKG/.MainActivity" > "$OUT/09e-restart.txt" 2>&1 || true
sleep 3
shot 09e-gate-collapsed 1
dump_ui 09e-gate-collapsed
scroll_down
sleep 1
dump_ui 09e-gate-collapsed2
scroll_top
if grep -qF "GATES 1 ·" "$OUT/09e-gate-collapsed.xml" || grep -qF "GATES 1 ·" "$OUT/09e-gate-collapsed2.xml"; then echo "gate collapse no reward: YES" >> "$OUT/checks.txt"; else echo "gate collapse no reward: NO" >> "$OUT/checks.txt"; fi
if grep -qF "LEAVE GATE" "$OUT/09e-gate-collapsed.xml"; then echo "gate collapse stopped run: NO" >> "$OUT/checks.txt"; else echo "gate collapse stopped run: YES" >> "$OUT/checks.txt"; fi

# ---------- 7. armory ----------
tap_text "ARMORY" exact || true
sleep 2
shot 10-armory 1
dump_ui 10-armory
check "armory coins" "COINS" "$OUT/10-armory.xml"
check "armory shop" "SHOP" "$OUT/10-armory.xml"
check "armory titles" "TITLES" "$OUT/10-armory.xml"
check "armory rusty dagger" "RUSTY DAGGER" "$OUT/10-armory.xml"
tap_scroll "buy Rusty Dagger" 5 || true
sleep 2
dump_ui 10b-armory-bought
if grep -qF "RUSTY DAGGER" "$OUT/10b-armory-bought.xml" && (grep -qF "OWNED" "$OUT/10b-armory-bought.xml" || grep -qF "equip Rusty Dagger" "$OUT/10b-armory-bought.xml"); then
  echo "armory rust dagger owned: YES" >> "$OUT/checks.txt"
else
  echo "armory rust dagger owned: NO" >> "$OUT/checks.txt"
fi
scroll_top
tap_scroll "equip Rusty Dagger" 8 || true
sleep 2
shot 10c-armory-equipped 1
dump_ui 10c-armory-equipped
if grep -qF "RUSTY DAGGER" "$OUT/10c-armory-equipped.xml" && ! grep -qF "equip Rusty Dagger" "$OUT/10c-armory-equipped.xml"; then
  echo "armory rust dagger equipped: YES" >> "$OUT/checks.txt"
else
  echo "armory rust dagger equipped: NO" >> "$OUT/checks.txt"
fi

# ---------- 8. settings, backup, dark lock ----------
tap_text "MENU" exact || true
sleep 2
shot 11-settings 1
dump_ui 11-settings
check "settings title" "SETTINGS" "$OUT/11-settings.xml"
check "settings reset stat points" "RESET STAT POINTS" "$OUT/11-settings.xml"
scroll_down
sleep 1
dump_ui 11-settings-a
check_any "settings export" "EXPORT BACKUP" "$OUT/11-settings.xml" "$OUT/11-settings-a.xml"
check_any "settings import" "IMPORT BACKUP" "$OUT/11-settings.xml" "$OUT/11-settings-a.xml"
check_any "settings dark lock button" "OPEN DARK LOCK" "$OUT/11-settings.xml" "$OUT/11-settings-a.xml"
check_any "settings reminders" "DAILY REMINDERS" "$OUT/11-settings.xml" "$OUT/11-settings-a.xml"
check_any "settings reset today" "RESET TODAY'S QUESTS" "$OUT/11-settings.xml" "$OUT/11-settings-a.xml"
scroll_top
tap_scroll "EXPORT BACKUP" 5 || true
sleep 2
adb shell ls /sdcard/Download/System 2>/dev/null | tr -d '\r' > "$OUT/export_ls.txt" || true
if grep -qi "system-backup.json" "$OUT/export_ls.txt"; then echo "settings backup exported: YES" >> "$OUT/checks.txt"; else echo "settings backup exported: NO" >> "$OUT/checks.txt"; fi
scroll_top
scroll_down
scroll_down
shot 11b-settings-log 1
dump_ui 11b-settings-log
check_any "settings system log" "SYSTEM LOG" "$OUT/11-settings-a.xml" "$OUT/11b-settings-log.xml"
check_any "settings log gate collapsed" "GATE COLLAPSED" "$OUT/11b-settings-log.xml"
check_any "settings log daily complete" "DAILY QUEST COMPLETE" "$OUT/11-settings-a.xml" "$OUT/11b-settings-log.xml"
scroll_down
scroll_down
scroll_down
sleep 1
dump_ui 11c-settings-about
SETTINGS_ALL="$OUT/11-settings.xml $OUT/11-settings-a.xml $OUT/11b-settings-log.xml $OUT/11c-settings-about.xml"
check_any "settings sound" "SOUND" $SETTINGS_ALL
check_any "settings sound level toggle" "SOUND · LEVEL UP" $SETTINGS_ALL
check_any "settings reminder times" "REMINDER TIMES" $SETTINGS_ALL
check_any "settings ask pally" "ASK PALLY ABOUT MY STATUS" $SETTINGS_ALL
check_any "settings version" "SYSTEM v1.4" $SETTINGS_ALL
check_any "settings about lore" "THE SYSTEM CHOSE YOU" $SETTINGS_ALL
scroll_top
tap_scroll "OPEN DARK LOCK" 5 || true
sleep 3
shot 12-lock 1
dump_ui 12-lock
check "lock title" "DARK LOCK" "$OUT/12-lock.xml"
check "lock usage access" "USAGE ACCESS" "$OUT/12-lock.xml"
check "lock overlay" "DRAW OVER OTHER APPS" "$OUT/12-lock.xml"
check "lock grant usage" "grant USAGE ACCESS" "$OUT/12-lock.xml"
check "lock daily limits" "DAILY LIMITS" "$OUT/12-lock.xml"
tap_text "BACK" exact || true
sleep 2
tap_text "BACK" exact || true
sleep 2

# ---------- 9. final status ----------
tap_text "STATUS" exact || true
sleep 2
scroll_top
shot 13-status-final 1
dump_ui 13-status-final
if grep -qE "LEVEL 2|LEVEL 3" "$OUT/13-status-final.xml"; then echo "status level 2: YES" >> "$OUT/checks.txt"; else echo "status level 2: NO" >> "$OUT/checks.txt"; fi
if grep -qE "3 POINTS|6 POINTS|9 POINTS" "$OUT/13-status-final.xml"; then echo "status points after level up: YES" >> "$OUT/checks.txt"; else echo "status points after level up: NO" >> "$OUT/checks.txt"; fi

# ---------- logs ----------
adb logcat -d | grep -i "FATAL EXCEPTION" > "$OUT/crash.txt" || true
adb logcat -d > "$OUT/logcat.txt" || true
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
echo "pid: $PID" > "$OUT/pid.txt"
if [ -n "$PID" ]; then echo "app alive at end: YES" >> "$OUT/checks.txt"; else echo "app alive at end: NO" >> "$OUT/checks.txt"; fi
if [ -s "$OUT/crash.txt" ]; then echo "crash: YES" >> "$OUT/checks.txt"; else echo "crash: NO" >> "$OUT/checks.txt"; fi
echo "--- checks ---"
cat "$OUT/checks.txt" || true
echo "--- taps ---"
cat "$OUT/taps.txt" || true
exit 0
