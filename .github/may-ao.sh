#!/bin/bash
# Mở launcher trên máy ảo, giả lập xe chạy trên đường Nguyễn Văn Linh, chụp từng bố cục.
G=vn.dat.cardash; mkdir -p anh
chup() { adb exec-out screencap -p > "anh/$1.png"; }
adb shell wm size; adb shell wm density 160
adb shell wm size 1280x680   # bằng vùng thật còn lại dưới thanh ICAR
adb root; sleep 3; adb shell service call alarm 3 s16 Asia/Ho_Chi_Minh
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell settings put secure location_mode 3
adb logcat -c
xe() { python3 - "$1" "$2" <<'PY'
import subprocess,sys,time
a,n=int(sys.argv[1]),int(sys.argv[2])
for i in range(a,a+n):
    subprocess.run(["adb","emu","geo","fix",f"{106.6950+i*0.000105:.6f}",f"{10.72835+i*0.000003:.6f}","5","8","22"],stdout=subprocess.DEVNULL); time.sleep(1)
PY
}
che() { adb shell am force-stop $G; adb shell "mkdir -p /data/data/$G/shared_prefs; echo '<map><string name=\"che_do\">$1</string><string name=\"video_url\">https://m.youtube.com/watch?v=aqz-KE-bpKQ</string><string name=\"video_ten\">Big Buck Bunny</string></map>' > /data/data/$G/shared_prefs/autodrive.xml; chmod 777 /data/data/$G/shared_prefs; chmod 666 /data/data/$G/shared_prefs/autodrive.xml"; }
che dem
adb shell am start -W -n $G/.LauncherActivity | tee anh/khoi-dong.txt
xe 0 12; chup 0-dem-12-giay; xe 12 30; chup 1-dem
che ngay
adb shell am start -W -n $G/.LauncherActivity; xe 45 25; chup 2-ngay
adb shell input tap 940 261; xe 70 15; chup 3-tim-video
adb shell am start -n $G/.LauncherActivity; sleep 1
adb shell input tap 1154 470; xe 85 8; chup 4-video-rong
adb shell input tap 432 136; xe 93 8; chup 5-rong-doi-cho
che dem; adb shell am start -W -n $G/.LauncherActivity; xe 101 12
adb shell input tap 1115 261; xe 113 22; chup 6-video
adb shell dumpsys media_session | grep -A14 "AutoDrive" | head -20 > anh/phien.txt
adb shell input keyevent 87; sleep 2; adb shell input keyevent 85; sleep 1
adb shell input tap 1218 470; xe 135 6; chup 7-video-to
adb shell input tap 1226 632; sleep 2; adb shell input tap 732 136; xe 141 8; chup 8-vua-doi-cho
che ngay; adb shell am start -W -n $G/.LauncherActivity; xe 60 12
adb shell input tap 665 620; sleep 4; adb shell input tap 500 82; sleep 2; adb shell input text "Ben%sThanh"; xe 72 10; chup 9-tim-duong
adb shell input tap 380 160; xe 82 25; chup 10-chi-duong
adb shell input tap 1218 470; xe 107 8; chup 11-chi-duong-hep
adb shell dumpsys input_method | grep -E "mInputShown|mServedView" | head -3 >> anh/khoi-dong.txt
cat anh/phien.txt >> anh/khoi-dong.txt; adb logcat -d | grep 'Phím' | tail -5 >> anh/khoi-dong.txt
adb shell dumpsys meminfo $G > anh/ram.txt
adb logcat -d > anh/logcat.txt
grep -E "Mbgl" anh/logcat.txt | head -14 | cut -c1-170 > anh/khoi-dong.txt.2; cat anh/khoi-dong.txt.2 >> anh/khoi-dong.txt
grep -E "FATAL|E AndroidRuntime|[EW] Mbgl|chromium" anh/logcat.txt | head -60 > anh/loi.txt; cat anh/loi.txt
! grep -q "FATAL EXCEPTION" anh/logcat.txt
