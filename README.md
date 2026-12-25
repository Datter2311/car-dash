# Car Dash (AutoDrive)

Launcher Android cho màn hình ICAR Elliview (UIS7862, Android 10, 1280×720, RAM 3 GB) trên xe.

## Màn hình chính

- **Trái:** cột mỏng gồm tất cả app, 4 ô app (nhấn giữ để đổi), dọn RAM, cài đặt.
- **Giữa:** bản đồ OpenStreetMap chạy theo xe, tên đường, phường, tốc độ GPS, thời gian và quãng đường của chuyến. Nhấn giữ một điểm để đi tới đó hoặc lưu làm Nhà / Công ty.
- **Phải:** giờ, âm lịch, thời tiết; YouTube; bộ nút điều khiển dùng chung cho YouTube và app nhạc.
- **Dẫn đường** mở bảng nhập điểm đến; chọn xong thì chỉ đường ngay trong ô bản đồ, có giọng đọc nếu máy có giọng Việt. Từ bảng này cũng mở được Vietmap / Google Maps.

Chỉ đường dùng dữ liệu OpenStreetMap: không có kẹt xe, không báo tốc độ giới hạn, số nhà ở Việt Nam còn thiếu nhiều.

## Màn chính bằng app thật

Cài đặt > "App bản đồ thật và app YouTube thật": Google Maps / Vietmap nằm dải dọc, app YouTube nằm phần rộng, là app gốc trong cửa sổ tự do của Android 10. Cần bật "Enable freeform windows" và "Force activities to be resizable" trong Tùy chọn nhà phát triển rồi khởi động lại. Máy không hỗ trợ thì launcher tự trả về màn chính thường.

## Dữ liệu gửi ra ngoài

Bản đồ: OpenFreeMap. Tên phường: Nominatim (OpenStreetMap), hỏi khi xe đi quá 700 m. Tìm địa điểm: Photon. Tính tuyến: OSRM (FOSSGIS, dự phòng project-osrm.org), nhận vị trí xe và điểm đến. Thời tiết: Open-Meteo. Các dịch vụ này nhận vị trí gần đúng hoặc tọa độ xe, không kèm tài khoản.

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
