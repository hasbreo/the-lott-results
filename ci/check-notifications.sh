set -eu
pkg=com.hasbreo.lottresults
adb install -g build/outputs/apk/debug/*.apk
adb shell am start -n "$pkg/.Main"
readprefs(){ adb exec-out run-as "$pkg" cat shared_prefs/draws.xml; }
for n in $(seq 1 45); do
  if readprefs 2>/dev/null | grep -q 'name="last1"'; then break; fi
  sleep 2
done
readprefs > "$RUNNER_TEMP/draws.xml"
grep -q 'name="last0"' "$RUNNER_TEMP/draws.xml"
grep -q 'name="last1"' "$RUNNER_TEMP/draws.xml"
adb shell input keyevent KEYCODE_HOME
pid=$(adb shell pidof "$pkg" | tr -d '\r')
adb shell run-as "$pkg" kill -9 "$pid"
sleep 2
sed -E 's/(name="last[01]" value=")[0-9]+/\11/' "$RUNNER_TEMP/draws.xml" | adb shell -T run-as "$pkg" sh -c "'cat > shared_prefs/draws.xml'"
adb shell cmd jobscheduler run -f "$pkg" 11
for n in $(seq 1 40); do
 adb shell dumpsys notification --noredact > "$RUNNER_TEMP/notifications.txt"
 if grep -q 'The numbers are in' "$RUNNER_TEMP/notifications.txt"; then break; fi
 sleep 2
done
grep -q 'The numbers are in' "$RUNNER_TEMP/notifications.txt"
grep -q 'Weekday Windfall' "$RUNNER_TEMP/notifications.txt"
grep -q 'Set for Life' "$RUNNER_TEMP/notifications.txt"
