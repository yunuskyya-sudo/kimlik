#!/usr/bin/env bash
# Kucultulmus (R8) release APK'sini emulatore kurar, acar ve cokmedigini dogrular.
set -euo pipefail
APK="$1"
PKG="com.aistudio.kimlikiz.vktmpr"
adb install -r "$APK"
adb logcat -c
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell am start -W -n "$PKG/com.example.MainActivity"
sleep 15
mkdir -p smoke
adb exec-out screencap -p > smoke/release.png || true
adb logcat -d > smoke/logcat.txt
if grep -A25 "FATAL EXCEPTION" smoke/logcat.txt; then
  echo "::error::Release APK açılışta çöktü"; exit 1
fi
adb shell pidof "$PKG" > /dev/null || { echo "::error::Release APK çalışmıyor"; exit 1; }
adb shell uiautomator dump /sdcard/ui.xml > /dev/null
adb shell cat /sdcard/ui.xml > smoke/ui.xml
grep -q "Kitap\|Bugün\|Ben" smoke/ui.xml || { echo "::error::Ana ekran görünmüyor"; head -c 3000 smoke/ui.xml; exit 1; }
echo "Release APK açıldı ve ana ekran göründü."
