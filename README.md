# Car Dash

App Android cho màn hình ICAR Elliview (UIS7862, Android 10, 1280×720) trên xe.

## Màn hình chính (toàn màn hình)

Chạm icon Car Dash mở ra màn tối ưu cho xe: thanh mỏng giờ/thời tiết/âm lịch + nút dọn RAM; hai ô lớn **Bản đồ** và **YouTube**; nút **chia đôi màn hình**; hàng dưới một dòng: đang phát + app hay dùng. Không thay launcher ICAR. Nút bánh răng mở phần Cài đặt.

## Widget (đặt lên màn ICAR)

| Widget | Nội dung |
|---|---|
| Đồng hồ · Thời tiết · Âm lịch | Giờ lớn, thứ ngày, âm lịch + năm can chi, thời tiết Open-Meteo theo GPS (mặc định TP.HCM), tự cập nhật 30 phút |
| Thanh mở nhanh | 6 ứng dụng, chọn lại bằng nút ⋮ (mặc định: Vietmap, Maps, Zalo, Spotify, Camera 360, YouTube) |
| Điều khiển nhạc | Tên bài, lùi bài, phát/dừng, chuyển bài; dùng với Spotify, YouTube, app nhạc bất kỳ |
| Dọn RAM | Ô vuông, chạm để tắt tiến trình nền của app không thiết yếu, cho camera lùi và máy nhẹ hơn (không đụng app camera/vô lăng/Bluetooth) |

App chính: cấp quyền, tải thời tiết, hướng dẫn, và **Dọn dẹp** (danh sách ứng dụng, chạm để Gỡ/Tắt, chia sẻ danh sách tên gói).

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
