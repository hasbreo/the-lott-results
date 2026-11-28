set -eu
pkg=com.hasbreo.lottresults
adb shell wm size 1080x2400
adb shell wm density 440
adb install /tmp/old.apk
adb install -r distribution/The-Lott-Results.apk
adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/.Main"
for attempt in $(seq 1 12); do
 adb shell uiautomator dump /sdcard/window.xml >/dev/null
 adb exec-out cat /sdcard/window.xml > /tmp/ui.xml
 if grep -q 'Set for Life' /tmp/ui.xml && grep -q 'Weekday Windfall' /tmp/ui.xml; then exit 0; fi
 sleep 2
done
adb logcat -d -b crash
exit 1
