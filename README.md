# Sinh Tồn Trạm Sao

Game sinh tồn desktop viết bằng Java Swing. Người chơi khám phá trạm, chế tạo bộ sửa chữa, cấp điện cho lò phản ứng và rời đi bằng khoang thoát hiểm.

## Chạy trong Eclipse

1. Cài JDK 17 trở lên và thêm vào **Window → Preferences → Java → Installed JREs**. Chọn JDK này cho môi trường thực thi `JavaSE-17` nếu Eclipse yêu cầu ánh xạ.
2. Chọn **File → Import → General → Existing Projects into Workspace**, trỏ tới thư mục chứa `.project`, chọn **SinhTonTramSao** rồi bấm **Finish**.
3. Mở `src/tramsao/GameApp.java` và chọn **Run As → Java Application**. Có thể chọn cấu hình chạy **SinhTonTramSao** đã lưu trong `SinhTonTramSao.launch`.
4. Chọn **Bắt đầu nhiệm vụ**, chọn màn đã mở rồi chọn độ khó. Chế độ khách lưu các màn đã vượt và trang phục trên máy. Trạng thái của lượt đang chơi ở chế độ khách được giữ trong phiên hiện tại.

## Chạy và kiểm tra từ PowerShell

Mở PowerShell 7 (`pwsh`) tại thư mục dự án. Nếu thiếu `javac` hoặc `jar`, đặt `JAVA_HOME` trỏ tới thư mục JDK 17 trở lên.

```powershell
./run.ps1 -Check      # Biên dịch, đóng gói và kiểm tra gameplay + Swing
./run.ps1 -BuildOnly  # Chỉ đóng gói build/SinhTonTramSao.jar
./run.ps1 -Package    # Đóng gói bản Windows độc lập (.exe và .zip trong dist/)
./run.ps1             # Build rồi mở game desktop
```

Lệnh `-Check` kiểm tra thu thập, khôi phục tiến độ, chế tạo, sửa lò phản ứng, thoát hiểm và cạn oxy. Khi có màn hình, nó cũng kiểm tra chuyển màn hình và xuất ảnh menu và gameplay trong `build/`. JAR có thể chạy chế độ khách bằng `java -jar build/SinhTonTramSao.jar`.

DevAgent đang chặn tác vụ với cấu hình **Auto Check** vì dự án Eclipse này không có `pom.xml`. Nhóm tiếp tục kiểm thử trực tiếp với `./run.ps1 -Check`. Nếu dùng lại DevAgent, dự án cần cấu hình **Custom argv command** cho lệnh `pwsh -NoProfile -File run.ps1 -Check`.

## Điều khiển

| Phím | Hành động |
| --- | --- |
| WASD hoặc phím mũi tên | Di chuyển giữa các ô |
| E | Thu vật phẩm, sửa lò phản ứng hoặc khởi động khoang, tùy vị trí |
| F | Dùng một bình để nạp tối đa 50% oxy |
| Q | Dùng một miếng vá để hồi tối đa 35% độ bền bộ đồ |
| X | Kích hoạt Xung EMP làm choáng Drone & Quái vật 4 giây (nếu mang theo) |
| I / M / J | Mở túi đồ, bản đồ hoặc nhiệm vụ |
| Esc | Tạm dừng hoặc quay lại |
| - / + | Giảm hoặc tăng âm lượng nhạc nền |

Chọn **Hướng dẫn chơi** trong menu để xem thao tác, vật tư và chướng ngại. Trong màn chơi, nút **E** đổi theo vị trí. Nhặt hai mảnh hợp kim **M**, nhấn **E** trên ô trống để chế tạo, rồi nhấn **E** trên ô **R** để sửa lò. Nếu đến **R** với đủ hợp kim, một lần nhấn **E** sẽ chế tạo và sửa lò. Đến ô khoang **E** và nhấn **E** để thoát hiểm. Túi đồ, bản đồ và danh sách nhiệm vụ cũng có thể mở từ menu tạm dừng.

| Độ khó | Thay đổi trong lượt chơi mới |
| --- | --- |
| Dễ | Thêm trạm oxy ở lối vào, hồ quang bật 1 trong 4 giây và hư hại nhẹ hơn |
| Thường | Bố trí tiêu chuẩn, hồ quang bật 2 trong 4 giây |
| Khó | Xuất phát với 85% oxy và 80% độ bền, thêm ô rò ngay lối vào, giảm vật tư oxy và hồ quang bật 3 trong 4 giây |

Luật sinh tồn và bản đồ của các lượt đã lưu từ phiên bản trước được giữ theo định dạng lưu của lượt.

## Chiến dịch và trang phục

| Màn | Cơ chế | Mở khóa |
| --- | --- | --- |
| Tín hiệu cuối | Tìm hợp kim, chế tạo, mở két **X** (phụ) và khôi phục lò phản ứng | Kỹ sư (Thường) |
| Vùng mất áp suất | Thẻ **K** mở cửa **L**, vùng mất áp **V** và drone tuần tra | Trinh sát (Thường) |
| Lưới điện quá tải | Hồ quang **A** bật theo chu kỳ và drone tuần tra | Hộ vệ (Thường) |
| Kho đông lạnh | Sàn lạnh **C**, miếng vá **P**, trạm **B** và drone tuần tra (từ màn 4 cần đăng nhập) | Bắc Cực (Thường) |
| Cửa thoát cuối | Cửa an ninh, drone tuần tra và lõi dẫn đường **N** | Tiên phong (Thường) |
| Khoang cách ly sinh học | Sinh vật ký sinh **W** truy đuổi và rò rỉ khí độc **G** | Sinh học (Cao cấp) |
| Mê cung laser | Lưới laser **F**, công tắc **U**, bẫy gai **^** và sinh vật **W** | Lăng kính (Cao cấp) |
| Lõi plasma hỗn loạn | Kết hợp hồ quang **A**, rò **H**, bẫy gai **^**, khí độc **G** và quái **W** | Bão mặt trời (Cao cấp) |
| Hầm dịch chuyển lượng tử | Cổng dịch chuyển **1–2**, công tắc **U** ngắt laser **F** và sàn lạnh **C** | Hư không (Cao cấp) |
| Tâm điểm trạm sao | Tổng hợp khóa **K–L**, laser **U–F**, cổng **1–2**, lõi **N**, bẫy và quái **W** | Thiên hà (Cao cấp) |

Chế độ khách chỉ mở tối đa **3 màn đầu**; đăng nhập tài khoản SQL Server để chơi trọn bộ **10 màn**, đồng bộ tiến độ/ví coin/trang phục/thành tích/trang bị qua bảng `dbo.PlayerProgress`, lọc **Bảng xếp hạng** theo màn & độ khó, đổi mật khẩu trong **Hồ sơ** và xóa lượt lưu cũ. Hoàn thành thử thách mở **46 Thành tích**, **12 Nhật ký trạm** và **12 Trang phục**; có thể mua **Xung EMP** (`25 Coin`) và **Pin Oxy +25%** (`20 Coin`) tại **Kho trang phục**. Game hỗ trợ song ngữ **Tiếng Việt / English**, **chế độ Đèn pin (Fog of War)**, nhạc nền CC0 (`src/tramsao/music/`) và hiệu ứng âm thanh sci-fi (`Sfx.java`). Lượt lưu v8 tương thích ngược hoàn toàn với các lượt v1–v7.

## Kết nối SQL Server

Trong SSMS trên máy này, kết nối `lpc:localhost` bằng **Windows Authentication** để xem `SinhTonTramSao`. Cấu hình Eclipse **SinhTonTramSao - SQL Local** dùng cổng TCP ứng dụng `127.0.0.1:14330` và tài khoản Windows.

Nếu instance mặc định mới chỉ mở cổng quản trị TCP `1434`, chạy `pwsh -NoProfile -File sql/enable-local-tcp.ps1` từ PowerShell có quyền quản trị. Script kiểm tra instance chỉ chứa CSDL của game, thêm cổng trên địa chỉ loopback và khởi động lại dịch vụ **MSSQLSERVER**. Sau đó, trong Eclipse chọn **Run → Run Configurations → Java Application → SinhTonTramSao - SQL Local**. Cấu hình này dùng driver và DLL x64 trong `lib/`. Có thể đặt cùng biến từ PowerShell trước khi chạy:

```powershell
$env:TRAMSAO_DB_URL = 'jdbc:sqlserver://127.0.0.1:14330;databaseName=SinhTonTramSao;integratedSecurity=true;encrypt=true;trustServerCertificate=true'
./run.ps1
```

Để thiết lập trên máy khác:

1. Mở `sql/setup.sql` bằng SQL Server Management Studio (SSMS) và chạy một lần trên instance muốn dùng. Script tạo CSDL `SinhTonTramSao`, bảng `dbo.Players` và `dbo.Runs`. Nếu đã được cấp sẵn CSDL cùng tên, script tạo các bảng trong CSDL đó.
2. Xác định cổng TCP của instance và chuẩn bị tài khoản SQL Server có quyền `SELECT` và `INSERT` trên `dbo.Players`, cùng `SELECT`, `INSERT` và `UPDATE` trên `dbo.Runs`.
3. Tải tệp `mssql-jdbc-*.jre11.jar` từ [Microsoft JDBC Driver for SQL Server](https://learn.microsoft.com/en-us/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server) và đặt trong `lib/`. Eclipse đã tham chiếu phiên bản `13.6.2.jre11`; nếu dùng bản khác, cập nhật **Project → Properties → Java Build Path → Libraries → Classpath**.
4. Đặt các biến môi trường dưới đây. Trong Eclipse, dùng thẻ **Environment** của **Run Configurations**. Trong PowerShell, đặt biến trong phiên terminal trước khi chạy `./run.ps1`. Thay máy chủ và cổng bằng giá trị thực tế.

| Biến | Giá trị |
| --- | --- |
| `TRAMSAO_DB_URL` | `jdbc:sqlserver://localhost:1433;databaseName=SinhTonTramSao;encrypt=true` |
| `TRAMSAO_DB_USER` | Tên đăng nhập SQL Server |
| `TRAMSAO_DB_PASSWORD` | Mật khẩu của tài khoản SQL Server |

URL mẫu dùng kết nối mã hóa và xác thực chứng chỉ máy chủ. Với instance thử nghiệm chạy trên máy cá nhân và dùng chứng chỉ tự ký, có thể thêm `;trustServerCertificate=true` vào URL trong môi trường thử nghiệm đó. Hướng dẫn chi tiết tại [Microsoft Learn — Kết nối SQL Server bằng TLS](https://learn.microsoft.com/en-us/sql/connect/jdbc/connecting-with-ssl-encryption).

Trong game, vào **Cài đặt → Kiểm tra SQL Server**, rồi **Đăng ký** hoặc **Đăng nhập**. Chọn **Tạm dừng → Lưu tiến độ** để tải lại lượt đang chơi. Chọn **Lưu kết quả** khi nhiệm vụ kết thúc để cập nhật lịch sử và bảng xếp hạng. Mỗi lượt có một ID, lưu lại sẽ cập nhật cùng một lượt. Bảng xếp hạng dùng điểm thắng cao nhất của mỗi tài khoản.

## 20 màn hình JFrame

| Nhóm | Màn hình |
| --- | --- |
| Điều hướng và tài khoản | Menu, Đăng nhập, Đăng ký, Hồ sơ, Hướng dẫn, Cài đặt, Chọn nhiệm vụ, Kho trang phục, Thành tích, Nhật ký trạm, Tải lượt chơi, Lịch sử nhiệm vụ, Bảng xếp hạng |
| Gameplay | Điều khiển trạm, Bản đồ trạm, Túi đồ, Nhiệm vụ, Tạm dừng, Thoát hiểm thành công, Nhiệm vụ thất bại |

`GameApp.java` quản lý 20 màn hình. `Mission.java` xử lý luật chơi 10 màn, quái vật, cạm bẫy, drone tuần tra, xung EMP, pin oxy, nhiệm vụ phụ và checkpoint v8. `StationMap.java` vẽ bản đồ hoạt họa, quái vật/drone, Toast và chế độ Đèn pin (Fog of War). `Database.java` xử lý tài khoản, đổi mật khẩu, lọc BXH và đồng bộ JDBC (`dbo.Players`, `dbo.Runs`, `dbo.PlayerProgress`). `Campaign.java`, `Achievement.java`, `StationLog.java`, `Skin.java`, `Soundtrack.java`, `Sfx.java` và `Lang.java` quản lý chiến dịch, trang bị chiến thuật, 46 thành tích, 12 nhật ký, 12 trang phục hoạt họa, nhạc nền CC0, SFX và song ngữ VI/EN.

Ảnh menu nằm tại `src/tramsao/station-hero.png`, tạo bằng ImageGen với lời nhắc sau.

> Create one widescreen cinematic key-art background for a premium Vietnamese sci-fi survival desktop game. Illustration only, no render of a UI, no text, no letters, no border. Wide 16:9 horizontal composition. A lone white and teal EVA astronaut with a reflective dark visor stands in the foreground right third inside the shattered circular airlock of an orbital research station. Through the opening a blue planet, star field, floating debris, and a huge dark station ring. Left 40% should be mostly quiet deep navy negative space, soft smoky blue light, suitable for white interface text overlay; lighting and focal point right. Rich photoreal concept art with industrial materials, realistic clean hard-sci-fi, restrained cyan highlights and cool violet shadows, highly produced indie videogame key-art quality. No weapons, logos, HUD, captions or lettering.
