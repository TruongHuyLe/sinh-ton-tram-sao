# Sinh Tồn Trạm Sao — Ghi chú tiến độ (cập nhật 12/12/2026)

## Bản hiện tại

- Game desktop Java Swing, dự án Eclipse dùng JDK 17 trở lên. Có **20 màn hình JFrame** (`GameApp.Screen`) và **10 màn chơi mê cung**, hỗ trợ **song ngữ Việt / Anh** (`Lang.java`, lưu tại `~/.sinh-ton-tram-sao/lang.txt`).
- **Giới hạn chế độ khách**: Khách chỉ chơi tối đa **3 màn đầu**; từ màn 4–10 yêu cầu đăng nhập tài khoản SQL Server.
- **Nhân vật & Bản đồ sống động** (`Skin.java`, `StationMap.java`, `Mission.java`):
  - **Phi hành gia hoạt họa**: trượt mượt giữa các ô, nhún chân/thở nhịp, quay theo 4 hướng (có mặt lưng balo phản lực khi đi lên), ánh lướt trên kính mũ, luồng khí phản lực khi bước và đèn cảnh báo đỏ khi oxy/máu thấp.
  - **Quái vật & Drone hoạt họa**: sinh vật ký sinh **W** có xúc tu động và mắt đỏ theo dõi người chơi; drone tuần tra **Z** bay lơ lửng kèm cánh ổn định xoay và chùm radar quét đỏ; cả hai hiển thị hiệu ứng choáng xanh khi trúng EMP.
  - **Môi trường sống động & Đèn pin (Fog of War)**: nền không gian sao lấp lánh, tường vách nổi khối có đinh tán/đèn hành lang, sàn lưới kim loại, lò phản ứng xoay sáng, tia hồ quang giật, laser có hạt năng lượng, mây khí độc trôi, cổng xoáy lượng tử, vệt máu/hiệu ứng trúng đòn và **chế độ Đèn pin / Tầm nhìn tối (Fog of War)** bật/tắt trong **Cài đặt**.
- **Âm thanh SFX, Thông báo nổi & Trang bị chiến thuật** (`Sfx.java`, `Soundtrack.java`, `Campaign.java`):
  - **Nhạc nền CC0** (11 bản MIDI từ OpenGameArt.org) + chỉnh âm lượng 0–100% (phím `-`/`+` và trong **Cài đặt**).
  - **Hiệu ứng âm thanh sci-fi (SFX)** tổng hợp qua `javax.sound.sampled` cho bước chân, nhặt coin/vật phẩm, chế tạo, sửa lò, dịch chuyển, xung EMP, trúng đòn, mở khóa và thắng/thua (có bật/tắt và chỉnh âm lượng riêng).
  - **Thông báo nổi (Toast)** góc màn chơi khi hoàn tất nhiệm vụ phụ, sửa lò, ngắt laser hoặc kích hoạt EMP.
  - **Trang bị chiến thuật mua bằng Coin** trong **Kho trang phục**: **Xung EMP** (`25 Coin`, tối đa 3, phím **X**, làm choáng drone & quái 4 giây) và **Pin Oxy +25%** (`20 Coin`, tối đa 5, tăng oxy tối đa & khởi đầu lên 125%). Checkpoint nâng lên **v8**, giữ tương thích ngược hoàn toàn với v1–v7.
- **46 Thành tựu, 12 Nhật ký trạm & 12 Trang phục** (`Achievement.java`, `StationLog.java`, `Skin.java`):
  - 10 Dễ, 20 Khá, 10 Khó, 6 Ẩn; 12 bản ghi nhật ký (`LOG-00`–`LOG-11`); 6 trang phục Bình thường + 6 Cao cấp có hiệu ứng động.
- **SQL Server nâng cao** (`Database.java`, `sql/setup.sql`):
  - Bảng `dbo.PlayerProgress` (tự tương thích/tự khởi tạo) đồng bộ tiến độ màn, ví coin, trang phục, thành tích và trang bị giữa nhiều máy.
  - **Bảng xếp hạng lọc theo Màn chơi & Độ khó**, **Đổi mật khẩu** trong **Hồ sơ** và **Xóa lượt lưu cũ** trong **Tải lượt chơi**.
- **Kiểm thử & Đóng gói** (`run.ps1`, `GameCheck.java`):
  - Đạt `./run.ps1 -Check` (biên dịch `--release 17 -Xlint:all` 0 lỗi/cảnh báo, kiểm thử gameplay, SFX, EMP/O2, checkpoint v8, SQL sync, đồ họa & Swing).
  - Đóng gói `build/SinhTonTramSao.jar`, đồng bộ `bin/tramsao/` cho Eclipse và xuất bản chạy độc lập Windows (`./run.ps1 -Package` → `dist/SinhTonTramSao/SinhTonTramSao.exe` và `dist/SinhTonTramSao-Windows-x64.zip`).

## Mở lại game

- Có SQL Server: **Eclipse → Run → Run Configurations → Java Application → SinhTonTramSao - SQL Local → Run** (bấm **F5** chọn project trước khi chạy).
- Chế độ khách / độc lập: chạy `dist\SinhTonTramSao\SinhTonTramSao.exe` hoặc `java -jar .\build\SinhTonTramSao.jar`.
- Kiểm tra kết nối CSDL tại **Cài đặt → Kiểm tra SQL Server** (`127.0.0.1:14330`, Windows Authentication).

## Ghi chú cần theo dõi tiếp

- Xác nhận với giảng viên nếu tiêu chí chấm đếm số lớp Java kế thừa `JFrame` riêng thay vì số màn hình được mở bằng `JFrame`.
- Chạy lại `sql/setup.sql` trên máy mới để tạo đủ 3 bảng (`dbo.Players`, `dbo.Runs`, `dbo.PlayerProgress`); trên instance cũ đã có sẵn `Players`/`Runs`, game tự khởi tạo `dbo.PlayerProgress` khi đồng bộ.
