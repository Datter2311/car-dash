#!/bin/bash
# Thử video chạy ở từng cỡ khung và phím media, bằng một trang giả có cấu trúc như m.youtube.com/watch.
G=vn.dat.cardash; mkdir -p anh web
which ffmpeg >/dev/null || sudo apt-get install -y -qq ffmpeg >/dev/null
ffmpeg -loglevel error -y -f lavfi -i testsrc=size=1280x720:rate=30 -f lavfi -i sine=frequency=300 -t 90 -c:v libx264 -preset veryfast -pix_fmt yuv420p -c:a aac -movflags +faststart web/v.mp4
cat > web/s.py <<'PY'
import http.server,re,os
P=b"""<!doctype html><html><head><title>Bai thu %s - YouTube</title></head><body><div id=player-container-id><div id=player><div class=html5-video-container><video autoplay playsinline src=/v.mp4 style="width:480px;height:270px"></video></div></div></div><p>phan con lai</p><script>addEventListener("click",e=>{document.title="Cham "+e.clientX+","+e.clientY+" trang "+innerWidth+"x"+innerHeight+" - YouTube"})</script><a href="/watch?v=hai">hai</a><a href="/watch?v=ba">ba</a></body></html>"""
class H(http.server.BaseHTTPRequestHandler):
    protocol_version="HTTP/1.1"
    def log_message(s,*a): pass
    def do_GET(s):
        if s.path.startswith("/watch"):
            b=P.replace(b"%s",s.path.split("=")[-1].encode()); s.send_response(200); s.send_header("Content-Type","text/html"); s.send_header("Content-Length",str(len(b))); s.end_headers(); s.wfile.write(b); return
        d=open("web/v.mp4","rb").read(); r=re.match(r"bytes=(\d+)-(\d*)",s.headers.get("Range",""))
        a,b=(int(r[1]),int(r[2]) if r[2] else len(d)-1) if r else (0,len(d)-1)
        s.send_response(206 if r else 200); s.send_header("Content-Type","video/mp4"); s.send_header("Accept-Ranges","bytes")
        if r: s.send_header("Content-Range",f"bytes {a}-{b}/{len(d)}")
        s.send_header("Content-Length",str(b-a+1)); s.end_headers()
        try: s.wfile.write(d[a:b+1])
        except Exception: pass
http.server.ThreadingHTTPServer(("127.0.0.1",8000),H).serve_forever()
PY
python3 web/s.py >/dev/null 2>&1 </dev/null &
MAY=$!; trap "kill $MAY" EXIT
chup() { adb exec-out screencap -p > "anh/$1.png"; }
adb root; sleep 3; adb reverse tcp:8000 tcp:8000
adb shell wm density 240; adb shell wm size 1280x680
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell "mkdir -p /data/data/$G/shared_prefs; echo '<map><string name=\"che_do\">ngay</string><string name=\"video_url\">http://localhost:8000/watch?v=mot</string><string name=\"video_ten\">Bai thu mot</string></map>' > /data/data/$G/shared_prefs/autodrive.xml; chmod 777 /data/data/$G/shared_prefs; chmod 666 /data/data/$G/shared_prefs/autodrive.xml"
adb emu geo fix 106.7050 10.7286; adb logcat -c
adb shell am start -W -n $G/.LauncherActivity | tee anh/khoi-dong.txt; sleep 12
adb shell input tap 1120 222; sleep 14; chup v1-nho-a; sleep 2; chup v1-nho-b
adb shell input tap 1028 279; sleep 3; chup v1c-cham-giua
adb shell input tap 1154 470; sleep 5; chup v2-rong-a; sleep 2; chup v2-rong-b
adb shell dumpsys media_session | grep -A14 "AutoDrive" | head -24 >> anh/khoi-dong.txt
adb shell input tap 1109 624; sleep 5; chup v3-nho-lai-a; sleep 2; chup v3-nho-lai-b
adb shell input keyevent 85; sleep 3; chup v4-phim-dung
adb shell input keyevent 85; sleep 2; adb shell input keyevent 87; sleep 6; chup v5-phim-toi
# launcher bị app khác che: phím phải đi qua MediaSession
adb shell am start -a android.settings.SETTINGS; sleep 3; adb shell input keyevent 87; sleep 5; adb shell am start -n $G/.LauncherActivity; sleep 4; chup v6-phim-khi-bi-che
adb logcat -d > anh/logcat.txt; grep "Phím" anh/logcat.txt | tail -8 >> anh/khoi-dong.txt
grep -E "FATAL|chromium.*rror" anh/logcat.txt | head -20 > anh/loi.txt; cat anh/loi.txt
! grep -q "FATAL EXCEPTION" anh/logcat.txt
