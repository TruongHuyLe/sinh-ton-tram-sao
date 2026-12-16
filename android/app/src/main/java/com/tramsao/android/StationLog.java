package com.tramsao.android;

public enum StationLog {
    INCIDENT("LOG-00",
            "Tín hiệu khẩn toàn trạm", "Station-Wide Distress Signal",
            "Khu vực trung tâm", "Central Hub",
            "Hệ thống cảnh báo tự động", "Automated Alert System",
            "Trạm nghiên cứu quỹ đạo mất liên lạc với mặt đất sau đợt dao động từ trường bất thường. "
                    + "Toàn bộ hệ thống hỗ trợ sự sống chuyển sang chế độ tiết kiệm khẩn cấp, còn các khoang "
                    + "thoát hiểm bị ngắt nguồn từ lò phản ứng chính.\n\n"
                    + "Quy trình sơ tán yêu cầu phi hành gia thu thập ít nhất 2 mảnh hợp kim M để chế tạo "
                    + "bộ sửa chữa, khôi phục lò R rồi tiến tới khoang E trước khi cạn oxy.",
            "The orbital research station lost contact with ground control after an anomalous magnetic surge. "
                    + "Life support switched to emergency reserve mode while escape pods were cut off from the main reactor.\n\n"
                    + "Evacuation protocol requires collecting at least 2 alloy shards (M) to craft a repair kit, "
                    + "restoring reactor R, and reaching escape pod E before oxygen runs out.",
            "Có thể mang 2 hợp kim đến thẳng ô R và nhấn nút E để chế tạo lẫn sửa lò trong một thao tác.",
            "Bring 2 alloys directly to reactor R and tap E to craft and repair in a single action.",
            0, false),
    REACTOR("LOG-01",
            "Nhật ký kỹ sư trưởng", "Chief Engineer's Log",
            "Khoang Tín hiệu cuối", "Last Signal Bay",
            "Kỹ sư bảo trì H. Minh", "Maintenance Eng. H. Minh",
            "Vỏ bọc thứ cấp của lò phản ứng số 1 đã nứt sau cú va chạm mảnh vỡ. Chúng tôi đã phát tín hiệu "
                    + "cầu cứu cuối cùng trước khi điện áp sụt giảm hoàn toàn.\n\n"
                    + "Một số điểm đấu nối trong hành lang vẫn rò rỉ năng lượng H; nếu bộ đồ bị ăn mòn, hãy "
                    + "chủ động tìm bình oxy dự trữ và két tiếp tế ẩn ở góc khoang dưới.",
            "Reactor 1's secondary casing fractured after debris impact. We transmitted our last distress beacon "
                    + "moments before total voltage collapse.\n\n"
                    + "Several corridor junctions still leak energy (H); watch your suit integrity and look for "
                    + "spare oxygen tanks and the hidden supply cache in the lower bay.",
            "Rò rỉ năng lượng H chỉ gây hư hại khi bạn bước vào ô đó, không rút thêm khi đứng yên.",
            "Energy leaks (H) only deal damage when stepped onto, not while standing still.",
            1, false),
    DECOMPRESSION("LOG-02",
            "Biên bản vỡ khoang áp suất", "Hull Breach Report",
            "Vùng mất áp suất", "Decompression Zone",
            "Sĩ quan điều phối L. An", "Coordinator L. An",
            "Cửa an toàn khu đông đã tự khóa sau khi khoang phía nam bị thủng vỏ. Thẻ mở khóa K vẫn nằm ở "
                    + "hành lang phía tây nam cho đội cứu hộ tiếp cận.\n\n"
                    + "Trong trường hợp mất thời gian, lối tắt qua vùng chân không V dẫn thẳng tới lò phản ứng "
                    + "nhưng mỗi bước vào vùng mất áp sẽ làm thất thoát tức thì lượng lớn oxy.",
            "The eastern bulkhead sealed automatically after the southern hull breach. Keycard K remains in "
                    + "the southwest corridor for recovery crews.\n\n"
                    + "If short on time, the vacuum shortcut (V) leads straight to the reactor, but stepping into "
                    + "unpressurized tiles rapidly vents your oxygen reserves.",
            "Drone tuần tra bắt đầu hoạt động ở hành lang phía đông từ khu vực này; quan sát đường nét đứt đỏ.",
            "Patrol drones begin operating in the eastern corridor from here—watch the red dashed route.",
            2, false),
    OVERLOAD("LOG-03",
            "Cảnh báo lưới điện & Drone", "Power Grid & Drone Alert",
            "Lưới điện quá tải", "Overloaded Grid",
            "Trưởng ca vận hành T. Khải", "Shift Lead T. Khai",
            "Dao động điện áp đang kích hoạt các hồ quang A theo chu kỳ cố định 4 giây trên hành lang chính. "
                    + "Tệ hơn nữa, xung điện làm hệ thống định danh của drone tuần tra tự động bị lỗi, khiến chúng "
                    + "quét thẳng vào mọi chuyển động trong tuyến hành lang.\n\n"
                    + "Đừng cố chạy qua hồ quang đang bật hoặc đối đầu trực diện với drone; hãy canh nhịp di chuyển.",
            "Voltage spikes fire high-energy arcs (A) on a fixed 4-second cycle along the main corridor. "
                    + "Worse, the surge scrambled patrol drone IFF, making them strike anything moving on their lane.\n\n"
                    + "Never rush live arcs or collide with drones—time your crossing between pulses.",
            "Quan sát chùm radar đỏ phía trước drone để đoán hướng di chuyển kế tiếp của nó.",
            "Watch the crimson radar cone ahead of each drone to predict its next step.",
            3, false),
    CRYOGENICS("LOG-04",
            "Báo cáo kho đông lạnh", "Cryo Vault Report",
            "Kho đông lạnh", "Cryo Vault",
            "Chuyên viên vật tư N. Hà", "Logistics Spec. N. Ha",
            "Ống dẫn nitơ lỏng bị vỡ đã đóng băng toàn bộ sảnh giữa. Sàn lạnh C làm giòn lớp đệm giáp mỗi giây "
                    + "nếu phi hành gia dừng lại quá lâu trên băng.\n\n"
                    + "Đội hậu cần đã để lại miếng vá bộ đồ P và một trạm nạp oxy B ở nhánh nam. "
                    + "Lưu ý: chế độ khách chỉ truy cập tới hết màn 3; hãy đăng nhập tài khoản để mở đủ 10 màn.",
            "Ruptured liquid nitrogen pipes froze the entire central hall. Cryo floor tiles (C) embrittle suit "
                    + "plating every second you linger on the ice.\n\n"
                    + "Logistics left a suit patch (P) and an oxygen refill station (B) in the southern wing. "
                    + "Note: Guest mode accesses up to stage 3; sign in to unlock deeper sectors.",
            "Đứng trên ô bình thường để kiểm tra nhịp drone và nhấn nút Q để vá giáp trước khi qua sảnh lạnh.",
            "Wait on a normal tile to time the drone, and tap Q to patch your suit before crossing the ice.",
            4, false),
    EVACUATION("LOG-05",
            "Hành lang cửa thoát", "Final Airlock Corridor",
            "Cửa thoát cuối", "Final Airlock",
            "Chỉ huy sơ tán V. Quân", "Evacuation Cmdr. V. Quan",
            "Khoang thoát hiểm khu trung tâm không thể tự tính quỹ đạo hồi quyển nếu thiếu lõi dẫn đường N đang "
                    + "cất ở khu vực phía bắc.\n\n"
                    + "Khi lò phản ứng được cấp điện trở lại, cửa khoang sẵn sàng phóng khi lõi N được đưa vào E — "
                    + "nhưng phía sau cánh cửa này là khu nghiên cứu sinh học bị niêm phong hoàn toàn.",
            "The central escape pod cannot compute a reentry trajectory without navigation core N stored in "
                    + "the northern chamber.\n\n"
                    + "Once the reactor is restored, deliver core N to pod E to launch—beyond this bulkhead lies "
                    + "the sealed biological research wing.",
            "Bạn có thể nhặt lõi N trước hoặc sau khi sửa lò phản ứng R tùy tuyến đường an toàn hơn.",
            "You can grab navigation core N either before or after repairing reactor R—choose the safer path.",
            5, false),
    BIOHAZARD("LOG-06",
            "Hồ sơ sinh vật ký sinh", "Parasite Containment File",
            "Khoang cách ly sinh học", "Bio-Quarantine Bay",
            "Bác sĩ trưởng K. Vy", "Chief Medical Officer K. Vy",
            "Mẫu sinh vật ký sinh trong khu cách ly đã thoát khỏi lồng kính. Nó sẽ truy đuổi khi phát hiện "
                    + "phi hành gia trong bán kính 6 ô và rút thêm oxy mỗi khi va chạm.\n\n"
                    + "Hệ thống ống dẫn cũng rò rỉ khí độc G màu lục, làm suy giảm đồng thời độ bền lẫn bình oxy.",
            "The quarantined parasite specimen breached containment. It actively hunts astronauts within a 6-tile "
                    + "radius and ruptures oxygen lines on contact.\n\n"
                    + "Damaged conduits also vent green toxic gas (G), corroding both suit integrity and oxygen.",
            "Giữ khoảng cách trên 6 ô hoặc dụ sinh vật ký sinh vòng qua các hành lang chữ U trước khi chạy tiếp.",
            "Stay beyond 6 tiles or kite the parasite around U-shaped corridors before sprinting past.",
            6, false),
    LASER_GRID("LOG-07",
            "Sơ đồ mê cung laser", "Laser Maze Blueprint",
            "Mê cung laser", "Laser Maze",
            "Kỹ sư an ninh D. Bảo", "Security Eng. D. Bao",
            "Hệ thống phòng thủ kích hoạt hàng rào laser F chặn toàn bộ cánh đông cùng các bẫy gai cơ khí ^ "
                    + "bật tắt theo chu kỳ 3 giây.\n\n"
                    + "Đừng cố đâm xuyên qua tia laser đang hoạt động — hãy lần tìm công tắc ngắt mạch U ở khu bắc.",
            "Defense protocols raised laser barriers (F) across the eastern wing alongside mechanical spike traps (^) "
                    + "cycling every 3 seconds.\n\n"
                    + "Do not walk into active laser beams—locate breaker switch U in the northern section first.",
            "Bẫy gai ^ mở rất nhanh ở độ khó Khó (2 trong 3 giây), hãy dừng quan sát một nhịp trước khi bước qua.",
            "Spike traps (^) stay extended 2 out of every 3 seconds on Hard—pause one beat before crossing.",
            7, false),
    PLASMA_SURGE("LOG-08",
            "Báo cáo lõi plasma", "Plasma Core Telemetry",
            "Lõi plasma hỗn loạn", "Chaotic Plasma Core",
            "Kỹ sư năng lượng P. Toàn", "Energy Eng. P. Toan",
            "Khu lõi plasma kết hợp đồng thời hồ quang cao áp A, điểm rò H, bẫy gai ^ và khí độc G. "
                    + "Mọi bước đi vội vàng ở đây đều trả giá đắt bằng độ bền bộ đồ.\n\n"
                    + "Hãy thu miếng vá P ở nhánh tây trước khi vượt hành lang trung tâm.",
            "The plasma core combines high-voltage arcs (A), leaks (H), spike traps (^), and toxic gas (G). "
                    + "Every rushed step here costs heavy suit damage.\n\n"
                    + "Grab the suit patch (P) in the western wing before crossing the central gauntlet.",
            "Kết hợp trạm nạp B và két phụ X giúp giữ đầy cả oxy lẫn độ bền cho chặng thoát hiểm cuối.",
            "Pair refill station B with side cache X to stay topped up on oxygen and suit armor for the final push.",
            8, false),
    QUANTUM_LOG("LOG-09",
            "Nhật ký cổng lượng tử", "Quantum Portal Log",
            "Hầm dịch chuyển lượng tử", "Quantum Vault",
            "Tiến sĩ vật lý H. Nam", "Dr. H. Nam, Physics",
            "Vách ngăn trung tâm của hầm lượng tử đã sập hoàn toàn. Lối đi duy nhất sang khu đông là bước vào "
                    + "cổng dịch chuyển 1 ở phía tây nam để xuất hiện tại cổng 2 phía đông bắc.\n\n"
                    + "Sau khi qua cổng, cần ngắt công tắc U để tắt hàng rào laser F bảo vệ khoang sơ tán E.",
            "The vault's central bulkhead collapsed completely. The only way into the eastern sector is stepping "
                    + "into quantum portal 1 in the southwest to emerge at portal 2 in the northeast.\n\n"
                    + "After teleporting, flip switch U to drop laser barrier F guarding escape pod E.",
            "Luôn kiểm tra vị trí drone và quái trước khi kích hoạt cổng 1–2 để tránh dịch chuyển trúng mục tiêu.",
            "Check drone and monster positions before activating portals 1–2 so you never warp directly into them.",
            9, false),
    NEXUS_LOG("LOG-10",
            "Giải mã Tâm điểm trạm sao", "Decrypting the Star Nexus",
            "Tâm điểm trạm sao", "Star Station Nexus",
            "Chỉ huy sơ tán V. Quân", "Evacuation Cmdr. V. Quan",
            "Tất cả hệ thống an ninh của trạm — từ khóa thẻ K, lưới laser U–F, cổng dịch chuyển 1–2 đến "
                    + "lõi dẫn đường N — đều hội tụ tại Tâm điểm.\n\n"
                    + "Khi bạn thoát khỏi khu vực này an toàn, toàn bộ dữ liệu hộp đen của trạm sao đã được gửi về Trái Đất.",
            "Every security system on the station—keycard K, laser grid U–F, quantum portals 1–2, and navigation "
                    + "core N—converges inside the Nexus.\n\n"
                    + "Escaping this sector safely transmits the station's complete black-box telemetry back to Earth.",
            "Thử hoàn thành Tâm điểm kèm két X mà không dính đòn để kích hoạt thành tựu ẩn Kỳ tích Tâm điểm.",
            "Try clearing the Nexus with cache X and zero hits to unlock the hidden Flawless Nexus achievement.",
            10, false),
    SUPPLY_CACHE("LOG-11",
            "Mạng lưới két tiếp tế phụ", "Emergency Supply Network",
            "Toàn bộ các khoang", "All Sectors",
            "Đội tiếp vận khẩn cấp", "Emergency Logistics Team",
            "Trước khi trạm bị niêm phong, đội tiếp vận đã bố trí các két tiếp tế mã hiệu X tại những nhánh "
                    + "khuất của từng khu vực.\n\n"
                    + "Mỗi két X chứa sẵn 1 bình oxy dự trữ, 1 miếng vá giáp, +20 coin và bộ mã thưởng điểm "
                    + "ưu tiên (+200 điểm) cho đội thu hồi dữ liệu hoàn chỉnh.",
            "Before lockdown, logistics stashed emergency caches marked X inside hidden alcoves of every sector.\n\n"
                    + "Each cache X holds 1 spare oxygen tank, 1 suit patch, +20 coins, and priority data codes "
                    + "(+200 bonus score) for full recovery runs.",
            "Mở két X ở màn 1, 5 và 10 sẽ kích hoạt chuỗi nhiệm vụ ẩn Mạng lưới ngầm.",
            "Opening cache X on stages 1, 5, and 10 triggers the hidden Underground Network achievement.",
            0, true);

    public final String code;
    private final String titleVi;
    private final String titleEn;
    private final String sectorVi;
    private final String sectorEn;
    private final String authorVi;
    private final String authorEn;
    private final String bodyVi;
    private final String bodyEn;
    private final String tipVi;
    private final String tipEn;
    public final int requiredClears;
    public final boolean requiresSideQuest;

    StationLog(String code, String titleVi, String titleEn, String sectorVi, String sectorEn,
            String authorVi, String authorEn, String bodyVi, String bodyEn, String tipVi, String tipEn,
            int requiredClears, boolean requiresSideQuest) {
        this.code = code;
        this.titleVi = titleVi;
        this.titleEn = titleEn;
        this.sectorVi = sectorVi;
        this.sectorEn = sectorEn;
        this.authorVi = authorVi;
        this.authorEn = authorEn;
        this.bodyVi = bodyVi;
        this.bodyEn = bodyEn;
        this.tipVi = tipVi;
        this.tipEn = tipEn;
        this.requiredClears = requiredClears;
        this.requiresSideQuest = requiresSideQuest;
    }

    public String title() { return Lang.t(titleVi, titleEn); }
    public String sector() { return Lang.t(sectorVi, sectorEn); }
    public String author() { return Lang.t(authorVi, authorEn); }
    public String body() { return Lang.t(bodyVi, bodyEn); }
    public String tip() { return Lang.t(tipVi, tipEn); }

    public boolean unlocked(Campaign campaign) {
        return requiresSideQuest
                ? campaign.unlocked(Achievement.SIDE_CONTRACT)
                : campaign.cleared() >= requiredClears;
    }

    public String unlockRequirement() {
        if (requiresSideQuest) {
            return Lang.t(
                    "Hoàn thành nhiệm vụ phụ mở két tiếp tế X trước khi thoát hiểm để giải mã bản ghi này.",
                    "Complete the side quest (open supply cache X) before escaping to decrypt this log.");
        }
        if (requiredClears <= 0) {
            return Lang.t("Bản ghi đã mở sẵn.", "Log is already unlocked.");
        }
        String stageName = Mission.Scenario.values()[requiredClears - 1].label();
        return Lang.t(
                "Vượt màn " + requiredClears + " (" + stageName + ") để giải mã bản ghi này.",
                "Clear Stage " + requiredClears + " (" + stageName + ") to decrypt this log.");
    }

    @Override
    public String toString() {
        return code + "  ·  " + title();
    }
}
