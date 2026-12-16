package com.tramsao.android;

public enum Achievement {
    // 10 Easy achievements
    FIRST_ESCAPE("Tín hiệu đầu tiên", "First Signal",
            "Thoát khỏi trạm lần đầu tiên ở bất kỳ màn nào.", "Escape the station for the first time on any stage.",
            'E', Palette.ACCENT, Tier.EASY, null, null),
    CLEAR_BLACKOUT("Vượt vùng mất áp", "Breach Runner",
            "Hoàn thành màn Vùng mất áp suất.", "Complete the Decompression Zone stage.",
            'K', Palette.ACCENT, Tier.EASY, null, null),
    CLEAR_GRID("Thuần hóa lưới điện", "Grid Tamer",
            "Hoàn thành màn Lưới điện quá tải.", "Complete the Overloaded Grid stage.",
            'A', Palette.ACCENT, Tier.EASY, null, null),
    CLEAR_FROST("Thoát khỏi băng giá", "Frostbreaker",
            "Hoàn thành màn Kho đông lạnh.", "Complete the Cryo Vault stage.",
            'C', Skin.POLAR.accent, Tier.EASY, null, null),
    SIDE_CONTRACT("Thợ săn vật tư", "Supply Hunter",
            "Hoàn thành nhiệm vụ phụ mở két tiếp tế X trước khi thoát hiểm.",
            "Complete the side quest by opening supply cache X before escaping.",
            'X', Skin.VANGUARD.accent, Tier.EASY, null, null),
    TWO_VICTORIES("Chuyến bay thứ hai", "Second Flight",
            "Đạt tổng cộng 2 lần thoát hiểm thành công.", "Achieve a total of 2 successful escapes.",
            'T', Palette.ACCENT, Tier.EASY, null, null),
    THREE_STAGES("Phi hành gia tập sự", "Cadet Astronaut",
            "Hoàn thành ít nhất 3 màn khác nhau trong chiến dịch.", "Clear at least 3 different campaign stages.",
            'M', Palette.ACCENT, Tier.EASY, null, null),
    USE_MED_GEAR("Bảo trì tại chỗ", "Field Maintenance",
            "Hoàn thành nhiệm vụ sau khi sử dụng bình oxy hoặc miếng vá.",
            "Complete a mission after using an oxygen tank or suit patch.",
            'O', Palette.ACCENT, Tier.EASY, null, null),
    NO_REFILL_NEEDED("Dự trữ thông minh", "Smart Reserves",
            "Hoàn thành màn mà không cần dùng trạm nạp oxy B.",
            "Clear a stage without using any oxygen refill station B.",
            'B', Palette.ACCENT, Tier.EASY, null, null),
    FIRST_TELEPORT("Bước nhảy đầu tiên", "First Leap",
            "Sử dụng cổng dịch chuyển lượng tử trong một nhiệm vụ thắng.",
            "Use a quantum portal during a victorious mission.",
            '1', Skin.VOID_WALKER.accent, Tier.EASY, null, null),

    // 20 Medium achievements
    CLEAR_DOCK("Rời bến đỗ cuối", "Final Departure",
            "Hoàn thành màn Cửa thoát cuối.", "Complete the Final Airlock stage.",
            'N', Palette.GOLD, Tier.MEDIUM, null, null),
    CLEAR_BIOLAB("Thoát khu cách ly", "Quarantine Escape",
            "Hoàn thành màn Khoang cách ly sinh học.", "Complete the Bio-Quarantine Bay stage.",
            'G', Skin.BIOMED.accent, Tier.MEDIUM, null, null),
    CLEAR_LASER("Cắt đứt lưới laser", "Laser Severer",
            "Hoàn thành màn Mê cung laser.", "Complete the Laser Maze stage.",
            'U', Skin.CYBER_PRISM.accent, Tier.MEDIUM, null, null),
    CLEAR_PLASMA("Vượt lõi plasma", "Plasma Walker",
            "Hoàn thành màn Lõi plasma hỗn loạn.", "Complete the Chaotic Plasma Core stage.",
            'H', Skin.SOLAR_FLARE.accent, Tier.MEDIUM, null, null),
    CLEAR_QUANTUM("Chủ nhân cổng dịch chuyển", "Portal Master",
            "Hoàn thành màn Hầm dịch chuyển lượng tử.", "Complete the Quantum Vault stage.",
            '2', Skin.VOID_WALKER.accent, Tier.MEDIUM, null, null),
    UNSCATHED("Giáp không vết xước", "Unscathed",
            "Thoát hiểm thành công khi độ bền bộ đồ đạt 100%.", "Escape with 100% suit integrity remaining.",
            'P', Skin.POLAR.accent, Tier.MEDIUM, null, null),
    SPEEDRUNNER("Chạy đua với thời gian", "Speedrunner",
            "Hoàn thành nhiệm vụ trong 45 giây trở xuống.", "Complete a mission in 45 seconds or less.",
            'R', Palette.GOLD, Tier.MEDIUM, null, null),
    OXYGEN_MASTER("Hơi thở thép", "Iron Lungs",
            "Thoát hiểm với lượng oxy còn lại từ 75% trở lên.", "Escape with at least 75% oxygen remaining.",
            'O', Palette.ACCENT, Tier.MEDIUM, null, null),
    DRONE_EVADER("Bóng ma hành lang", "Corridor Ghost",
            "Vượt qua màn có drone tuần tra mà không bị drone va trúng.",
            "Clear a stage with a patrol drone without getting hit by it.",
            'Z', Palette.RED, Tier.MEDIUM, null, null),
    TRAP_DODGER("Bước chân khéo léo", "Nimble Footwork",
            "Thoát màn từ màn 6 trở đi mà không dính bất kỳ cạm bẫy nào.",
            "Clear stage 6 or later without triggering any trap damage.",
            '^', Palette.GOLD, Tier.MEDIUM, null, null),
    MONSTER_EVADER("Thoát khỏi kẻ săn mồi", "Predator Evader",
            "Thoát màn có sinh vật ký sinh mà không bị tấn công lần nào.",
            "Clear a stage with a parasite without taking a single hit from it.",
            'W', Palette.RED, Tier.MEDIUM, null, null),
    KEYMASTER("Chìa khóa vạn năng", "Keymaster",
            "Mở cửa an toàn bằng thẻ K trước khi thoát hiểm.", "Unlock a security door using keycard K before escaping.",
            'K', Palette.GOLD, Tier.MEDIUM, null, null),
    LASER_BREAKER("Ngắt mạch an toàn", "Circuit Breaker",
            "Ngắt công tắc laser U trước khi thoát hiểm.", "Trip laser switch U before escaping.",
            'U', Palette.ACCENT, Tier.MEDIUM, null, null),
    VETERAN_PILOT("Phi công kỳ cựu", "Veteran Pilot",
            "Đạt tổng cộng 5 lần thoát hiểm thành công.", "Achieve a total of 5 successful escapes.",
            'T', Palette.GOLD, Tier.MEDIUM, null, null),
    SIX_STAGES("Chinh phục sáu khu", "Six-Sector Clear",
            "Hoàn thành ít nhất 6 màn khác nhau trong chiến dịch.", "Clear at least 6 different campaign stages.",
            'M', Palette.GOLD, Tier.MEDIUM, null, null),
    SIDE_THREE("Kiện hàng tin cậy", "Reliable Courier",
            "Hoàn thành nhiệm vụ phụ X tại ít nhất 3 màn khác nhau.",
            "Complete side quest X on at least 3 different stages.",
            'X', Skin.VANGUARD.accent, Tier.MEDIUM, null, null),
    HOARDER("Kho dự trữ di động", "Mobile Depot",
            "Thoát hiểm khi trong túi vẫn còn ít nhất 2 bình oxy hoặc miếng vá.",
            "Escape with at least 2 oxygen tanks or patches left in your pack.",
            'O', Palette.GOLD, Tier.MEDIUM, null, null),
    HIGH_SCORER_2500("Điểm số ấn tượng", "High Scorer",
            "Đạt ít nhất 2.500 điểm trong một lần thoát hiểm.", "Score at least 2,500 points in a single escape.",
            'R', Palette.GOLD, Tier.MEDIUM, null, null),
    DOUBLE_TELEPORT("Du hành lượng tử", "Quantum Traveler",
            "Sử dụng cổng dịch chuyển ít nhất 2 lần trong một nhiệm vụ.",
            "Use quantum portals at least twice in one mission.",
            '1', Skin.VOID_WALKER.accent, Tier.MEDIUM, null, null),
    CORE_RUNNER("Người giữ lõi dẫn đường", "Core Runner",
            "Thoát hiểm cùng lõi dẫn đường N với ít nhất 60% độ bền.",
            "Escape carrying navigation core N with at least 60% suit integrity.",
            'N', Skin.SCOUT.accent, Tier.MEDIUM, null, null),

    // 10 Hard achievements
    HARD_SURVIVOR("Bản lĩnh sinh tồn", "Hard Survivor",
            "Vượt qua một màn bất kỳ ở độ khó Khó.", "Clear any stage on Hard difficulty.",
            'H', Palette.RED, Tier.HARD, null, null),
    CAMPAIGN_MASTER("Chinh phục trạm sao", "Station Conqueror",
            "Hoàn thành cả 10 khu vực trong chiến dịch.", "Clear all 10 campaign sectors.",
            'N', Palette.GOLD, Tier.HARD, null, null),
    HARD_FIVE("Thép tôi trong lửa", "Forged in Fire",
            "Hoàn thành ít nhất 5 màn khác nhau ở độ khó Khó.", "Clear at least 5 different stages on Hard difficulty.",
            'H', Palette.RED, Tier.HARD, null, null),
    HARD_ALL_TEN("Đế chế khắc nghiệt", "Relentless Empire",
            "Hoàn thành toàn bộ 10 màn ở độ khó Khó.", "Clear all 10 stages on Hard difficulty.",
            'Z', Palette.GOLD, Tier.HARD, null, null),
    NEXUS_CONQUEROR("Chủ nhân Tâm điểm", "Nexus Conqueror",
            "Vượt qua màn cuối Tâm điểm trạm sao.", "Complete the final Star Station Nexus stage.",
            'E', Skin.CELESTIAL.accent, Tier.HARD, null, null),
    NEXUS_HARD("Chinh phục Tâm điểm Khó", "Hardcore Nexus",
            "Vượt qua Tâm điểm trạm sao ở độ khó Khó.", "Complete Star Station Nexus on Hard difficulty.",
            'W', Palette.RED, Tier.HARD, null, null),
    PURE_STEALTH("Bóng đêm tuyệt đối", "Absolute Shadow",
            "Vượt màn có sinh vật ký sinh ở độ khó Thường hoặc Khó với 100% giáp và 0 lần trúng đòn/bẫy.",
            "Clear a parasite stage on Normal or Hard with 100% suit and zero enemy/trap hits.",
            'W', Skin.OMEGA_PHANTOM.accent, Tier.HARD, null, null),
    BLITZ_30("Tia chớp quỹ đạo", "Orbital Blitz",
            "Hoàn thành nhiệm vụ chỉ trong 30 giây trở xuống.", "Complete a mission in 30 seconds or less.",
            'R', Palette.GOLD, Tier.HARD, null, null),
    HIGH_SCORER_5000("Kỷ lục trạm sao", "Station Record",
            "Đạt ít nhất 5.000 điểm trong một lượt thoát hiểm.", "Score at least 5,000 points in a single escape.",
            'N', Palette.GOLD, Tier.HARD, null, null),
    SIDE_ALL_TEN("Tổng thu hồi tiếp vận", "Total Supply Recovery",
            "Hoàn thành nhiệm vụ phụ X tại cả 10 màn trong chiến dịch.",
            "Complete side quest X on all 10 campaign stages.",
            'X', Skin.VANGUARD.accent, Tier.HARD, null, null),

    // 6 Hidden achievements (Secret quest chains)
    HIDDEN_SHADOW_CHAIN("Chuỗi bóng ma", "Phantom Chain",
            "Vượt 3 màn có drone hoặc quái khác nhau với 100% giáp và không trúng bất kỳ đòn hay bẫy nào.",
            "Clear 3 different drone or parasite stages with 100% suit and zero hits.",
            'Z', Skin.VOID_WALKER.accent, Tier.HIDDEN,
            "Gợi ý: Đạt 100% giáp và không bị chạm tại 3 khu vực tuần tra khác nhau.",
            "Hint: Finish 3 different patrolled sectors at 100% suit with zero hits."),
    HIDDEN_DARK_PROTOCOL("Giao thức bóng tối", "Dark Protocol",
            "Hoàn thành chuỗi 3 màn sử dụng lưới laser & lượng tử (Mê cung laser, Hầm lượng tử, Tâm điểm).",
            "Clear all 3 laser & quantum sectors (Laser Maze, Quantum Vault, Nexus).",
            'U', Skin.CYBER_PRISM.accent, Tier.HIDDEN,
            "Gợi ý: Chinh phục toàn bộ chuỗi khu vực trang bị laser và cổng dịch chuyển.",
            "Hint: Conquer every sector equipped with laser grids and quantum portals."),
    HIDDEN_IRON_CHAIN("Chuỗi thép bất diệt", "Unbreakable Iron Chain",
            "Vượt màn 1, màn 5 và màn 10 ở độ khó Khó.",
            "Clear Stage 1, Stage 5, and Stage 10 on Hard difficulty.",
            'H', Skin.SOLAR_FLARE.accent, Tier.HIDDEN,
            "Gợi ý: Chinh phục điểm đầu, điểm giữa và tâm điểm cuối cùng ở độ khó Khó.",
            "Hint: Conquer the beginning, midpoint, and final Nexus on Hard."),
    HIDDEN_SUPPLY_CONSPIRACY("Mạng lưới ngầm", "Underground Network",
            "Mở két tiếp tế X ở màn đầu (1), màn giữa (5) và màn cuối (10).",
            "Open supply cache X on the first (1), middle (5), and final (10) stages.",
            'X', Skin.VANGUARD.accent, Tier.HIDDEN,
            "Gợi ý: Giải mã két tiếp tế phụ tại các nút trọng yếu 1, 5 và 10.",
            "Hint: Decrypt the side supply caches at key nodes 1, 5, and 10."),
    HIDDEN_PERFECT_NEXUS("Kỳ tích Tâm điểm", "Flawless Nexus",
            "Hoàn thành màn 10 kèm két tiếp tế X mà không bị drone, quái hay bẫy đánh trúng.",
            "Clear Stage 10 with supply cache X without taking any drone, monster, or trap hits.",
            'N', Skin.CELESTIAL.accent, Tier.HIDDEN,
            "Gợi ý: Thoát khỏi Tâm điểm trạm sao không tì vết và mang theo két tiếp tế.",
            "Hint: Escape Star Station Nexus untouched while securing its supply cache."),
    HIDDEN_OMEGA_PROTOCOL("Giao thức Omega", "Omega Protocol",
            "Hoàn thành 10 màn, 5 màn Khó, mở cả 5 thành tựu ẩn khác và đạt tối thiểu 35 thành tựu.",
            "Clear all 10 stages, 5 on Hard, unlock the other 5 hidden achievements, and reach 35+ total.",
            'W', Skin.OMEGA_PHANTOM.accent, Tier.HIDDEN,
            "Gợi ý: Hoàn tất cả chuỗi nhiệm vụ ẩn trước khi kích hoạt giao thức tối thượng.",
            "Hint: Complete every hidden quest chain before activating the ultimate protocol.");

    public enum Tier {
        EASY("Dễ", "Easy", Palette.ACCENT),
        MEDIUM("Khá", "Medium", Palette.GOLD),
        HARD("Khó", "Hard", Palette.RED),
        HIDDEN("Ẩn", "Hidden", Skin.VOID_WALKER.accent);

        private final String vi;
        private final String en;
        public final int color;

        Tier(String vi, String en, int color) {
            this.vi = vi;
            this.en = en;
            this.color = color;
        }

        public String label() {
            return Lang.t(vi, en);
        }
    }

    private final String titleVi;
    private final String titleEn;
    private final String descVi;
    private final String descEn;
    public final char icon;
    public final int color;
    public final Tier tier;
    private final String hintVi;
    private final String hintEn;

    Achievement(String titleVi, String titleEn, String descVi, String descEn, char icon, int color, Tier tier,
            String hintVi, String hintEn) {
        this.titleVi = titleVi;
        this.titleEn = titleEn;
        this.descVi = descVi;
        this.descEn = descEn;
        this.icon = icon;
        this.color = color;
        this.tier = tier;
        this.hintVi = hintVi;
        this.hintEn = hintEn;
    }

    public String title() {
        return Lang.t(titleVi, titleEn);
    }

    public String description() {
        return Lang.t(descVi, descEn);
    }

    public String hiddenHint() {
        return hintVi == null ? null : Lang.t(hintVi, hintEn);
    }

    public boolean earnedBy(Mission run, Campaign campaign) {
        return switch (this) {
            case FIRST_ESCAPE -> true;
            case CLEAR_BLACKOUT -> run.scenario == Mission.Scenario.BLACKOUT;
            case CLEAR_GRID -> run.scenario == Mission.Scenario.GRID;
            case CLEAR_FROST -> run.scenario == Mission.Scenario.FROST;
            case SIDE_CONTRACT -> run.sideQuestDone();
            case TWO_VICTORIES -> campaign.wins() >= 2;
            case THREE_STAGES -> campaign.distinctStagesCleared() >= 3;
            case USE_MED_GEAR -> run.tanksUsed() + run.patchesUsed() >= 1;
            case NO_REFILL_NEEDED -> !run.usedRefill();
            case FIRST_TELEPORT -> run.teleports >= 1;
            case CLEAR_DOCK -> run.scenario == Mission.Scenario.DOCK;
            case CLEAR_BIOLAB -> run.scenario == Mission.Scenario.BIOLAB;
            case CLEAR_LASER -> run.scenario == Mission.Scenario.LASER_MAZE;
            case CLEAR_PLASMA -> run.scenario == Mission.Scenario.PLASMA_CORE;
            case CLEAR_QUANTUM -> run.scenario == Mission.Scenario.QUANTUM_VAULT;
            case UNSCATHED -> run.health == 100;
            case SPEEDRUNNER -> run.seconds <= 45;
            case OXYGEN_MASTER -> run.oxygen >= 75;
            case DRONE_EVADER -> run.hasDrone() && run.droneHits == 0;
            case TRAP_DODGER -> run.scenario.ordinal() >= 5 && run.trapHits == 0;
            case MONSTER_EVADER -> run.hasMonster() && run.monsterHits == 0;
            case KEYMASTER -> run.hasKeycard();
            case LASER_BREAKER -> run.lasersOff();
            case VETERAN_PILOT -> campaign.wins() >= 5;
            case SIX_STAGES -> campaign.distinctStagesCleared() >= 6;
            case SIDE_THREE -> Integer.bitCount(campaign.sideStageMask()) >= 3;
            case HOARDER -> run.tanks + run.patches >= 2;
            case HIGH_SCORER_2500 -> run.score() >= 2500;
            case DOUBLE_TELEPORT -> run.teleports >= 2;
            case CORE_RUNNER -> run.hasNavCore() && run.health >= 60;
            case HARD_SURVIVOR -> run.difficulty == Mission.Difficulty.HARD;
            case CAMPAIGN_MASTER -> campaign.distinctStagesCleared() >= Mission.Scenario.values().length;
            case HARD_FIVE -> Integer.bitCount(campaign.hardStageMask()) >= 5;
            case HARD_ALL_TEN -> Integer.bitCount(campaign.hardStageMask()) >= Mission.Scenario.values().length;
            case NEXUS_CONQUEROR -> run.scenario == Mission.Scenario.NEXUS;
            case NEXUS_HARD -> run.scenario == Mission.Scenario.NEXUS && run.difficulty == Mission.Difficulty.HARD;
            case PURE_STEALTH -> run.hasMonster() && run.difficulty != Mission.Difficulty.EASY
                    && run.health == 100 && run.droneHits == 0 && run.monsterHits == 0 && run.trapHits == 0;
            case BLITZ_30 -> run.seconds <= 30;
            case HIGH_SCORER_5000 -> run.score() >= 5000;
            case SIDE_ALL_TEN -> Integer.bitCount(campaign.sideStageMask()) >= Mission.Scenario.values().length;
            case HIDDEN_SHADOW_CHAIN -> Integer.bitCount(campaign.stealthStageMask()) >= 3;
            case HIDDEN_DARK_PROTOCOL -> campaign.hasStage(Mission.Scenario.LASER_MAZE)
                    && campaign.hasStage(Mission.Scenario.QUANTUM_VAULT)
                    && campaign.hasStage(Mission.Scenario.NEXUS);
            case HIDDEN_IRON_CHAIN -> campaign.hasHardStage(Mission.Scenario.RESCUE)
                    && campaign.hasHardStage(Mission.Scenario.DOCK)
                    && campaign.hasHardStage(Mission.Scenario.NEXUS);
            case HIDDEN_SUPPLY_CONSPIRACY -> campaign.hasSideStage(Mission.Scenario.RESCUE)
                    && campaign.hasSideStage(Mission.Scenario.DOCK)
                    && campaign.hasSideStage(Mission.Scenario.NEXUS);
            case HIDDEN_PERFECT_NEXUS -> campaign.perfectNexusWithSide();
            case HIDDEN_OMEGA_PROTOCOL -> campaign.distinctStagesCleared() >= Mission.Scenario.values().length
                    && Integer.bitCount(campaign.hardStageMask()) >= 5
                    && campaign.hasAllOtherHidden(this)
                    && campaign.achievementCount() >= 35;
        };
    }
}
