package com.tramsao.android;

public enum Skin {
    PILOT("Phi công", "Pilot", "Bộ đồ tiêu chuẩn", "Standard EVA Suit",
            0xFF62E4D9, 0xFFE9F3FF, Tier.NORMAL, "Tiêu chuẩn", "Standard", 0, 0, false),
    ENGINEER("Kỹ sư", "Engineer", "Giáp bảo trì", "Maintenance Armor",
            0xFFFFC878, 0xFFC86B36, Tier.NORMAL, "Tiêu chuẩn", "Standard", 1, 0, false),
    SCOUT("Trinh sát", "Scout", "Bộ đồ do thám", "Recon Suit",
            0xFFABB2FF, 0xFF6652AF, Tier.NORMAL, "Tiêu chuẩn", "Standard", -1, 40, false),
    WARDEN("Hộ vệ", "Warden", "Giáp gác trạm", "Station Guard Armor",
            0xFFFF9BAD, 0xFF9D385C, Tier.NORMAL, "Tiêu chuẩn", "Standard", 3, 0, false),
    POLAR("Bắc Cực", "Polar", "Bộ đồ vùng cực", "Cryo-Insulated Suit",
            0xFF85D8FF, 0xFF327BA8, Tier.NORMAL, "Tiêu chuẩn", "Standard", -1, 60, false),
    VANGUARD("Tiên phong", "Vanguard", "Bộ đồ sơ tán", "Evacuation Suit",
            0xFFF6DC87, 0xFF466F76, Tier.NORMAL, "Tiêu chuẩn", "Standard", 5, 0, false),
    BIOMED("Sinh học", "Biomed", "Giáp cách ly quang sinh", "Bio-Quarantine Armor",
            0xFF7AFF9E, 0xFF26664B, Tier.PREMIUM, "Hào quang sinh học xoay", "Rotating bio-aura", -1, 120, false),
    CYBER_PRISM("Lăng kính", "Cyber Prism", "Giáp phản quang laser", "Laser-Reflective Armor",
            0xFF6EF2FF, 0xFF563996, Tier.PREMIUM, "Lưới quang phổ đa sắc", "Prismatic light mesh", -1, 160, false),
    SOLAR_FLARE("Bão mặt trời", "Solar Flare", "Giáp lõi plasma", "Plasma Core Armor",
            0xFFFFB347, 0xFF9E3418, Tier.PREMIUM, "Vầng lửa plasma quỹ đạo", "Orbiting plasma flares", -1, 200, false),
    VOID_WALKER("Hư không", "Void Walker", "Giáp bước nhảy lượng tử", "Quantum Phase Armor",
            0xFFC98CFF, 0xFF2C2259, Tier.PREMIUM, "Vòng xoáy không gian", "Spatial rift rings", -1, 260, false),
    CELESTIAL("Thiên hà", "Celestial", "Giáp chỉ huy tối thượng", "Supreme Commander Armor",
            0xFFFFE27A, 0xFF1F4F6B, Tier.PREMIUM, "Cánh ánh sáng & tinh vân", "Radiant wings & nebula", 10, 0, false),
    OMEGA_PHANTOM("Bóng ma Omega", "Omega Phantom", "Giáp mật giao thức Omega", "Omega Protocol Stealth Suit",
            0xFF73FFE6, 0xFF3B1F54, Tier.PREMIUM, "Hào quang phản vật chất 2 tầng", "Dual antimatter aura", -1, 400, true);

    public enum Tier {
        NORMAL("Bình thường", "Standard"),
        PREMIUM("Cao cấp", "Premium");

        private final String vi;
        private final String en;

        Tier(String vi, String en) {
            this.vi = vi;
            this.en = en;
        }

        public String label() {
            return Lang.t(vi, en);
        }
    }

    private final String labelVi;
    private final String labelEn;
    private final String suitVi;
    private final String suitEn;
    public final int accent;
    public final int armor;
    public final Tier tier;
    private final String effectVi;
    private final String effectEn;
    public final int unlockStage;
    public final int price;
    public final boolean achievementUnlock;

    Skin(String labelVi, String labelEn, String suitVi, String suitEn, int accent, int armor, Tier tier,
            String effectVi, String effectEn, int unlockStage, int price, boolean achievementUnlock) {
        this.labelVi = labelVi;
        this.labelEn = labelEn;
        this.suitVi = suitVi;
        this.suitEn = suitEn;
        this.accent = accent;
        this.armor = armor;
        this.tier = tier;
        this.effectVi = effectVi;
        this.effectEn = effectEn;
        this.unlockStage = unlockStage;
        this.price = price;
        this.achievementUnlock = achievementUnlock;
    }

    public String label() {
        return Lang.t(labelVi, labelEn);
    }

    public String suit() {
        return Lang.t(suitVi, suitEn);
    }

    public String effect() {
        return Lang.t(effectVi, effectEn);
    }

    public boolean isShopSkin() {
        return price > 0;
    }

    public boolean isStageReward() {
        return unlockStage > 0;
    }

    public static Skin rewardForStage(int stageNumber) {
        for (Skin skin : values()) {
            if (skin.unlockStage == stageNumber) return skin;
        }
        return null;
    }
}
