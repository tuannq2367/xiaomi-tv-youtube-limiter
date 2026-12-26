# Giới hạn YouTube cho Xiaomi TV (Android TV / Google TV)

Ứng dụng Android TV giúp phụ huynh giới hạn thời gian xem **YouTube / YouTube Kids / SmartTube** của trẻ em (mặc định **2 giờ/ngày**). Khi hết giờ, YouTube sẽ tự động bị khóa cho đến 00:00 ngày hôm sau, trong khi **FPT Play** và các ứng dụng khác của người lớn vẫn sử dụng hoàn toàn bình thường.

---

## Tính năng chính

- **Giới hạn 2 giờ/ngày cho YouTube** (có thể chỉnh từ 15 phút đến 10 giờ trong phần Cài đặt Phụ huynh).
- **Không ảnh hưởng đến FPT Play**: Bộ đếm chỉ tính thời gian khi mở YouTube. Khi YouTube bị khóa, màn hình khóa có sẵn nút **Mở FPT Play** để người lớn chuyển sang xem ngay.
- **Tự động reset mỗi ngày** vào 00:00.
- **Mã PIN Phụ huynh** (mặc định `0000`, hỗ trợ điều khiển bằng phím mũi tên D-pad trên remote Xiaomi TV) để:
  - Thưởng thêm `+30 phút` hoặc `+60 phút` khi cần.
  - Mở khóa YouTube cả ngày hôm nay.
  - Đổi giới hạn ngày hoặc đổi mã PIN.
- **Cảnh báo trước khi hết giờ** (còn 5 phút và còn 1 phút).
- **Tự động chạy lại khi bật TV** (`BootReceiver`).

---

## Bước 1: Tạo file cài đặt `.apk`

Vì máy tính hiện chưa cài Java / Android Studio, bạn có 2 cách để lấy file `app-debug.apk`:

### Cách A: Tự động build bằng GitHub (Không cần cài Android Studio)
1. Tạo một repository mới trên GitHub và đẩy toàn bộ thư mục dự án này lên nhánh `main`.
2. Vào tab **Actions** trên GitHub -> chọn workflow **Build Android TV APK** -> bấm **Run workflow** (hoặc nó sẽ tự chạy khi push).
3. Chờ ~2 phút rồi tải file `XiaomiTVYouTubeLimiter-debug-apk` về máy và giải nén lấy `app-debug.apk`.

### Cách B: Build trực tiếp bằng Android Studio
1. Cài **Android Studio** trên Windows.
2. Mở thư mục `d:\VIBE_CODING\ANTIGRAVITY\Xiaomi`.
3. Chờ Gradle đồng bộ xong, chọn menu **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.

---

## Bước 2: Bật ADB trên Xiaomi TV

1. Trên Xiaomi TV, vào **Cài đặt (Settings)** -> **Tùy chọn thiết bị (Device Preferences)** -> **Giới thiệu (About)**.
2. Bấm liên tục **7 lần** vào mục **Bản dựng (Build)** cho đến khi hiện thông báo *"Bạn đã là nhà phát triển"*.
3. Quay lại **Tùy chọn thiết bị** -> **Tùy chọn nhà phát triển (Developer options)** -> bật **Gỡ lỗi USB / Gỡ lỗi qua mạng (USB debugging / Network debugging)**.
4. Xem địa chỉ IP của TV trong **Cài đặt -> Mạng & Internet** (ví dụ: `192.168.1.50`).

---

## Bước 3: Cài đặt APK và cấp quyền lên Xiaomi TV

Tải **Android Platform Tools (ADB)** trên máy tính Windows, mở PowerShell tại thư mục chứa `adb.exe` và chạy các lệnh sau:

```powershell
# 1. Kết nối tới Xiaomi TV (thay bằng IP TV của bạn, rồi bấm "Cho phép" trên màn hình TV)
.\adb.exe connect 192.168.1.50:5555

# 2. Cài đặt file APK
.\adb.exe install -r app-debug.apk

# 3. Cấp 2 quyền quan trọng nhất (Xiaomi TV thường ẩn 2 mục này trong Cài đặt)
.\adb.exe shell appops set com.xiaomitv.youtubelimiter android:get_usage_stats allow
.\adb.exe shell appops set com.xiaomitv.youtubelimiter SYSTEM_ALERT_WINDOW allow
```

Sau đó mở ứng dụng **Giới hạn YouTube TV** trên màn hình chính Xiaomi TV:
- Kiểm tra mục **1. Quyền xem thời gian sử dụng** và **2. Quyền hiển thị trên ứng dụng khác** đã hiện **Đã cấp ✓**.
- (Khuyên dùng) Bấm **Cấp quyền** ở mục **3. Dịch vụ Trợ năng (Accessibility)** và bật dịch vụ **Bảo vệ giới hạn giờ YouTube** để TV khóa YouTube tức thì ngay khi trẻ vừa bấm mở.
- Bấm **Cài đặt Phụ huynh (PIN)** (mã mặc định `0000`) để đổi mã PIN riêng của bạn.
