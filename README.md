# Car Dash (AutoDrive)

Launcher Android cho màn hình ICAR Elliview (UIS7862, Android 10, 1280×720, RAM 3 GB) trên xe.

## Màn hình chính

- **Trái:** cột mỏng gồm tất cả app, 4 ô app (nhấn giữ để đổi), dọn RAM, cài đặt.
- **Giữa:** bản đồ OpenStreetMap chạy theo xe, tên đường, phường, tốc độ GPS, thời gian và quãng đường của chuyến. Nhấn giữ một điểm để đi tới đó hoặc lưu làm Nhà / Công ty.
- **Phải:** giờ, âm lịch, thời tiết; YouTube; bộ nút điều khiển dùng chung cho YouTube và app nhạc.
- **Dẫn đường** mở Vietmap / Google Maps toàn màn hình, hoặc nửa màn cạnh app YouTube (chọn trong Cài đặt).

Bản đồ nền không chỉ từng ngã rẽ và không báo tốc độ giới hạn.

## Dữ liệu gửi ra ngoài

Bản đồ: OpenFreeMap. Tên phường: Nominatim (OpenStreetMap), hỏi khi xe đi quá 700 m. Thời tiết: Open-Meteo. Cả ba đều nhận vị trí gần đúng hoặc tọa độ xe, không kèm tài khoản.

## Tải thẳng lên màn hình xe (màn có mạng)

Mở Chrome trên màn hình → `github.com/<tài-khoản>/car-dash/releases/latest` → tải `CarDash.apk` → mở ra cài. Không cần USB.

## Tải và cài

1. Mỗi lần đẩy lên `main`, GitHub Actions tự dựng `CarDash.apk` và đăng ở mục **Releases → latest**.
2. Tải `CarDash.apk`, chép vào USB, cắm vào màn hình, mở bằng **Quản lý tập tin** → Cài đặt.
3. Bản sau cài đè lên bản trước (cùng khóa ký `app/cardash.keystore`), không cần gỡ.

## Quyền

- **Vị trí**: để lấy thời tiết đúng nơi xe đang đi.
- **Truy cập thông báo**: chỉ để đọc tên bài nhạc đang phát (không đọc tin nhắn). Nếu màn hình ẩn mục này, cấp bằng ADB:
  `adb shell cmd notification allow_listener vn.dat.cardash/vn.dat.cardash.MediaListenerService`

## Dọn dẹp bằng ADB (khi có Tùy chọn nhà phát triển)

```
adb shell pm disable-user --user 0 <tên.gói>     # tắt, bật lại bằng: pm enable <tên.gói>
adb shell pm uninstall --user 0 <tên.gói>        # gỡ cho người dùng hiện tại, khôi phục được bằng cmd package install-existing
```
Không tắt: ứng dụng camera 360 / camera lùi, Điều khiển vô lăng, Bluetooth, Radio, Tự khởi động, launcher ICAR.
