set -eu
pkg=com.hasbreo.lottresults
adb install -g build/outputs/apk/debug/*.apk
adb shell am start -W -n "$pkg/.ScheduleFixture"
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell cmd jobscheduler run -f "$pkg" 11
for n in $(seq 1 40); do
 adb shell dumpsys notification --noredact > "$RUNNER_TEMP/notifications.txt"
 if grep -q 'The numbers are in' "$RUNNER_TEMP/notifications.txt"; then break; fi
 sleep 2
done
grep -q 'The numbers are in' "$RUNNER_TEMP/notifications.txt"
grep -q 'Weekday Windfall' "$RUNNER_TEMP/notifications.txt"
grep -q 'Set for Life' "$RUNNER_TEMP/notifications.txt"
