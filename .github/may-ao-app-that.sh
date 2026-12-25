#!/bin/bash
# Thử màn chính bằng Google Maps + YouTube thật trong cửa sổ tự do.
G=vn.dat.cardash; mkdir -p anh
chup() { adb exec-out screencap -p > "anh/$1.png"; }
adb root; sleep 3
anh() { adb shell "mkdir -p /data/data/$G/shared_prefs; echo '<map><string name=\"che_do\">ngay</string><string name=\"app_dan_duong\">com.google.android.apps.maps</string><boolean name=\"app_that\" value=\"true\" /><boolean name=\"video_rong\" value=\"true\" /></map>' > /data/data/$G/shared_prefs/autodrive.xml; chmod 777 /data/data/$G/shared_prefs; chmod 666 /data/data/$G/shared_prefs/autodrive.xml"; }
adb shell settings put global enable_freeform_support 1
adb shell settings put global force_resizable_activities 1
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell wm density 160
# Bật tùy chọn nhưng CHƯA khởi động lại: cửa sổ chưa chạy, launcher phải tự trả về màn cũ
anh; adb shell am force-stop $G; adb shell am start -W -n $G/.LauncherActivity; sleep 25; chup b0-chua-khoi-dong-lai; adb shell input keyevent HOME; sleep 8; chup b1-bam-home
adb shell grep app_that /data/data/$G/shared_prefs/autodrive.xml | tee -a anh/khoi-dong0.txt
anh
adb reboot; adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 2; done; sleep 15; adb root; sleep 3
adb shell settings put secure location_mode 3
anh
adb emu geo fix 106.7050 10.7286; adb logcat -c
adb shell am force-stop $G; adb shell am start -W -n $G/.LauncherActivity | tee anh/khoi-dong.txt
cat anh/khoi-dong0.txt >> anh/khoi-dong.txt
sleep 30; chup a1-lan-dau
adb shell dumpsys activity activities | grep -E "Stack #|mBounds|mode=|mResumed|Hist #" | cut -c1-200 | head -40 >> anh/khoi-dong.txt
adb shell am start -a android.settings.SETTINGS; sleep 5; chup a2-mo-app-khac
adb shell input keyevent HOME; sleep 8; adb shell input keyevent HOME; sleep 8; chup a3-bam-home-hai-lan
# Maps đang mở toàn màn hình từ trước, bấm Home phải về dạng cửa sổ
adb shell am force-stop com.google.android.apps.maps; adb shell monkey -p com.google.android.apps.maps -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 6; chup a4-maps-to
adb shell input keyevent HOME; sleep 8; chup a4b-ve-home
# Đổi chỗ: bấm nút, đóng hai cửa sổ, chạm ô trống
adb shell input tap 48 599; sleep 2; adb shell input tap 1246 56; sleep 3; adb shell input tap 454 56; sleep 3; chup a5-da-dong
adb shell input tap 400 600; sleep 9; chup a5b-cho-moi
adb shell input tap 48 669; sleep 5; chup a6-cai-dat
adb logcat -d > anh/logcat.txt
grep -E "FATAL|AutoDrive|START u0" anh/logcat.txt | cut -c1-260 | head -50 > anh/loi.txt; cat anh/loi.txt
! grep -A3 "FATAL EXCEPTION" anh/logcat.txt | grep -q "$G"
