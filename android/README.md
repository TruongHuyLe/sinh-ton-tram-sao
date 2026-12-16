# Sinh Tồn Trạm Sao — Phiên bản Android

Phiên bản di động Android độc lập nằm hoàn toàn trong thư mục `android/` (không thay đổi bất kỳ tệp nào của bản desktop Java Swing).

## Tính năng đầy đủ
- **Trọn bộ 10 màn chơi & 3 độ khó** (Dễ / Thường / Khó), đầy đủ cơ chế từ bản desktop: hợp kim `M`, lò phản ứng `R`, khoang thoát hiểm `E`, thẻ cửa `K–L`, vùng mất áp `V`, hồ quang `A`, sàn lạnh `C`, miếng vá `P`, trạm oxy `B`, lõi dẫn đường `N`, két phụ `X`, bẫy gai `^`, khí độc `G`, lưới laser `U–F`, cổng dịch chuyển `1–2`, Drone tuần tra và Sinh vật ký sinh `W`.
- **Điều khiển tối ưu cho màn hình cảm ứng**:
  - Cụm phím **D-Pad** (chạm đi từng ô hoặc giữ để bước liên tục) có thể bật/tắt trong Cài đặt.
  - **Vuốt trực tiếp trên bản đồ** để di chuyển theo 4 hướng, chạm để tương tác nhanh.
  - Các nút thao tác trực quan: **E** (đổi nhãn theo bối cảnh), **O₂ [F]**, **Vá [Q]**, **EMP [X]**.
  - Hỗ trợ cả màn hình dọc (Portrait), ngang (Landscape) và bàn phím vật lý (`WASD`/mũi tên, `E`, `F`, `Q`, `X`, `Esc`).
- **Đồ họa Android Canvas hoạt họa**: toàn bộ 12 trang phục phi hành gia (gồm 6 trang phục Cao cấp có hào quang, cánh ánh sáng, vòng lượng tử, ảnh ảo...), hiệu ứng va chạm, đổ máu, hạt coin, chế độ **Đèn pin (Fog of War)** và thông báo Toast.
- **Âm thanh đầy đủ**: 11 bản nhạc nền MIDI CC0 phát qua `MediaPlayer` và 13 hiệu ứng âm thanh sci-fi tổng hợp thời gian thực qua `AudioTrack`.
- **Lưu trữ Offline bằng SQLite trên điện thoại**: đăng ký/đăng nhập tài khoản ngay trên máy (mã hóa mật khẩu PBKDF2-HMAC-SHA256) không cần SQL Server, mở đủ 10 màn, lưu/tải lượt chơi checkpoint v8, lịch sử nhiệm vụ và Bảng xếp hạng lọc theo màn & độ khó.
- **46 Thành tích** (10 Dễ · 20 Khá · 10 Khó · 6 Ẩn), **12 Nhật ký trạm**, **Cửa hàng Coin** (Skin, Xung EMP, Pin Oxy +25%) và **Song ngữ Tiếng Việt / English**.

## Cài đặt lên điện thoại Android

### Cách 1: Copy tệp APK trực tiếp vào điện thoại
1. Lấy tệp APK tại:
   `android/dist/SinhTonTramSao-Android.apk` (bản gốc tại `android/app/build/outputs/apk/debug/app-debug.apk`)
2. Chép sang điện thoại (qua cáp USB, Zalo, Google Drive, Telegram...).
3. Mở tệp `.apk` trên điện thoại → cho phép cài đặt từ nguồn không xác định (nếu máy hỏi) → bấm **Cài đặt**.

### Cách 2: Cài qua cáp USB (ADB)
Bật **USB Debugging** trên điện thoại, cắm cáp vào máy tính rồi chạy:
```powershell
./android/build.ps1 -Install
```

### Build lại từ PowerShell hoặc Android Studio
- PowerShell:
  ```powershell
  ./android/build.ps1            # Chạy unit test + build APK
  ./android/build.ps1 -TestOnly  # Chỉ chạy unit test
  ```
- Android Studio: mở trực tiếp thư mục `android/` (**File → Open → `d:\Game Survival on Star Station\android`**) và nhấn **Run**.
