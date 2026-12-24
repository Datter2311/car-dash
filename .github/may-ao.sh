#!/bin/bash
# Mở launcher trên máy ảo, giả lập xe chạy trên đường Nguyễn Văn Linh, chụp từng bố cục.
G=vn.dat.cardash; mkdir -p anh
chup() { adb exec-out screencap -p > "anh/$1.png"; }
adb shell wm size 1280x720; adb shell wm density 160
adb shell settings put system user_rotation 0; adb shell settings put system accelerometer_rotation 0
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell settings put secure location_mode 3
adb logcat -c
xe() { python3 - "$1" "$2" <<'PY'
import subprocess,sys,time
a,n=int(sys.argv[1]),int(sys.argv[2])
for i in range(a,a+n):
    subprocess.run(["adb","emu","geo","fix",f"{106.6950+i*0.000105:.6f}",f"{10.7290+i*0.00001:.6f}","5","8","22"],stdout=subprocess.DEVNULL); time.sleep(1)
PY
}
adb shell am start -W -n $G/.LauncherActivity | tee anh/khoi-dong.txt
xe 0 45; chup 1-ban-dem-hoac-ngay
adb shell "run-as $G sh -c 'mkdir -p shared_prefs; echo \"<map><string name=\\\"che_do\\\">ngay</string></map>\" > shared_prefs/autodrive.xml'"
adb shell am force-stop $G; adb shell am start -W -n $G/.LauncherActivity; xe 45 30; chup 2-ngay
adb shell input tap 731 105; xe 75 12; chup 3-ban-do-to
adb shell input keyevent BACK; sleep 2; adb shell input tap 945 255; xe 87 20; chup 4-tim-video
adb shell input keyevent BACK; adb shell input keyevent BACK; xe 107 5; chup 5-sau-khi-dong
adb shell am start -n $G/.LauncherActivity; sleep 1
adb shell input tap 48 660; sleep 4; chup 6-cai-dat
adb shell dumpsys meminfo $G > anh/ram.txt
adb logcat -d > anh/logcat.txt
grep -E "FATAL|AndroidRuntime|Mbgl|ParseStyle" anh/logcat.txt | head -60 > anh/loi.txt; cat anh/loi.txt
! grep -q "FATAL EXCEPTION" anh/logcat.txt
