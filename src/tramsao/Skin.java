package tramsao;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

enum Skin {
    PILOT("Phi công", "Pilot", "Bộ đồ tiêu chuẩn", "Standard EVA Suit",
            0x62e4d9, 0xe9f3ff, Tier.NORMAL, "Tiêu chuẩn", "Standard", 0, 0, false),
    ENGINEER("Kỹ sư", "Engineer", "Giáp bảo trì", "Maintenance Armor",
            0xffc878, 0xc86b36, Tier.NORMAL, "Tiêu chuẩn", "Standard", 1, 0, false),
    SCOUT("Trinh sát", "Scout", "Bộ đồ do thám", "Recon Suit",
            0xabb2ff, 0x6652af, Tier.NORMAL, "Tiêu chuẩn", "Standard", -1, 40, false),
    WARDEN("Hộ vệ", "Warden", "Giáp gác trạm", "Station Guard Armor",
            0xff9bad, 0x9d385c, Tier.NORMAL, "Tiêu chuẩn", "Standard", 3, 0, false),
    POLAR("Bắc Cực", "Polar", "Bộ đồ vùng cực", "Cryo-Insulated Suit",
            0x85d8ff, 0x327ba8, Tier.NORMAL, "Tiêu chuẩn", "Standard", -1, 60, false),
    VANGUARD("Tiên phong", "Vanguard", "Bộ đồ sơ tán", "Evacuation Suit",
            0xf6dc87, 0x466f76, Tier.NORMAL, "Tiêu chuẩn", "Standard", 5, 0, false),
    BIOMED("Sinh học", "Biomed", "Giáp cách ly quang sinh", "Bio-Quarantine Armor",
            0x7aff9e, 0x26664b, Tier.PREMIUM, "Hào quang sinh học xoay", "Rotating bio-aura", -1, 120, false),
    CYBER_PRISM("Lăng kính", "Cyber Prism", "Giáp phản quang laser", "Laser-Reflective Armor",
            0x6ef2ff, 0x563996, Tier.PREMIUM, "Lưới quang phổ đa sắc", "Prismatic light mesh", -1, 160, false),
    SOLAR_FLARE("Bão mặt trời", "Solar Flare", "Giáp lõi plasma", "Plasma Core Armor",
            0xffb347, 0x9e3418, Tier.PREMIUM, "Vầng lửa plasma quỹ đạo", "Orbiting plasma flares", -1, 200, false),
    VOID_WALKER("Hư không", "Void Walker", "Giáp bước nhảy lượng tử", "Quantum Phase Armor",
            0xc98cff, 0x2c2259, Tier.PREMIUM, "Vòng xoáy không gian", "Spatial rift rings", -1, 260, false),
    CELESTIAL("Thiên hà", "Celestial", "Giáp chỉ huy tối thượng", "Supreme Commander Armor",
            0xffe27a, 0x1f4f6b, Tier.PREMIUM, "Cánh ánh sáng & tinh vân", "Radiant wings & nebula", 10, 0, false),
    OMEGA_PHANTOM("Bóng ma Omega", "Omega Phantom", "Giáp mật giao thức Omega", "Omega Protocol Stealth Suit",
            0x73ffe6, 0x3b1f54, Tier.PREMIUM, "Hào quang phản vật chất 2 tầng", "Dual antimatter aura", -1, 400, true);

    enum Tier {
        NORMAL("Bình thường", "Standard"),
        PREMIUM("Cao cấp", "Premium");

        private final String vi;
        private final String en;

        Tier(String vi, String en) {
            this.vi = vi;
            this.en = en;
        }

        String label() {
            return Lang.t(vi, en);
        }
    }

    private final String labelVi;
    private final String labelEn;
    private final String suitVi;
    private final String suitEn;
    final Color accent;
    final Color armor;
    final Tier tier;
    private final String effectVi;
    private final String effectEn;
    final int unlockStage;
    final int price;
    final boolean achievementUnlock;

    Skin(String labelVi, String labelEn, String suitVi, String suitEn, int accent, int armor, Tier tier,
            String effectVi, String effectEn, int unlockStage, int price, boolean achievementUnlock) {
        this.labelVi = labelVi;
        this.labelEn = labelEn;
        this.suitVi = suitVi;
        this.suitEn = suitEn;
        this.accent = new Color(accent);
        this.armor = new Color(armor);
        this.tier = tier;
        this.effectVi = effectVi;
        this.effectEn = effectEn;
        this.unlockStage = unlockStage;
        this.price = price;
        this.achievementUnlock = achievementUnlock;
    }

    String label() {
        return Lang.t(labelVi, labelEn);
    }

    String suit() {
        return Lang.t(suitVi, suitEn);
    }

    String effect() {
        return Lang.t(effectVi, effectEn);
    }

    boolean isShopSkin() {
        return price > 0;
    }

    boolean isStageReward() {
        return unlockStage > 0;
    }

    static Skin rewardForStage(int stageNumber) {
        for (Skin skin : values()) {
            if (skin.unlockStage == stageNumber) return skin;
        }
        return null;
    }

    void paint(Graphics2D graphics, int x, int y, int size) {
        paint(graphics, x, y, size, System.currentTimeMillis(), 0, 1, 0.0, false);
    }

    void paint(Graphics2D graphics, int x, int y, int size, long millis) {
        paint(graphics, x, y, size, millis, 0, 1, 0.0, false);
    }

    void paint(Graphics2D graphics, int x, int y, int size, long millis,
            int facingX, int facingY, double walkPhase, boolean lowVital) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size / 64.0, size / 64.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double phase = (millis % 3600L) * Math.PI * 2.0 / 3600.0;
        double breathe = Math.sin(millis * 0.0052) * 1.1;
        double stride = walkPhase > 0.0 ? Math.sin(walkPhase * Math.PI) : 0.0;
        double bobY = breathe - stride * 2.8;
        double legSwing = walkPhase > 0.0 ? Math.sin(walkPhase * Math.PI * 2.0) * 3.0 : 0.0;
        boolean backView = facingY < 0 && facingX == 0;
        int lookX = Integer.signum(facingX);
        int lookY = Integer.signum(facingY);

        if (tier == Tier.PREMIUM) paintPremiumBackdrop(g, phase);

        // Ground shadow scales subtly with bounce
        int shadowW = 54 - (int) Math.round(stride * 8.0);
        g.setColor(new Color(0, 0, 0, 130));
        g.fillOval((64 - shadowW) / 2, 54, shadowW, 9);

        // Jetpack thrust flare while stepping
        if (walkPhase > 0.05) {
            int flameAlpha = (int) Math.round(185 * stride);
            int fx = 32 - lookX * 14;
            int fy = 40 - lookY * 12;
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), Math.max(0, flameAlpha)));
            g.fillOval(fx - 7, fy - 4, 14, 10);
            g.setColor(new Color(255, 240, 190, Math.max(0, flameAlpha)));
            g.fillOval(fx - 4, fy - 2, 8, 6);
        }

        g.translate(0, bobY);

        // Backpack silhouette behind torso
        g.setColor(Theme.BG);
        g.fillRoundRect(11 - lookX * 2, 23, 42, 26, 8, 8);
        if (this == ENGINEER || this == WARDEN || this == SOLAR_FLARE) {
            g.setColor(accent.darker());
            g.fillRoundRect(8, 25, 13, 22, 6, 6);
            g.fillRoundRect(43, 25, 13, 22, 6, 6);
        } else if (this == SCOUT || this == VANGUARD || this == CYBER_PRISM) {
            int antX = lookX < 0 ? 15 : 49;
            int tipX = lookX < 0 ? 11 : 53;
            g.setColor(accent);
            g.setStroke(new BasicStroke(2f));
            g.drawLine(antX, 28, tipX, 10);
            int blink = (millis / 450L) % 2 == 0 ? 255 : 150;
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), blink));
            g.fillOval(tipX - 3, 6, 6, 6);
        }

        // Animated legs & boots
        int leftLegY = 43 + (int) Math.round(legSwing);
        int rightLegY = 43 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(18, 43, armor, 30, 58, armor.darker()));
        g.fillRoundRect(18, leftLegY, 12, 16, 5, 5);
        g.fillRoundRect(34, rightLegY, 12, 16, 5, 5);
        // Metallic boot cuffs
        g.setColor(Theme.BG);
        g.fillRoundRect(17, leftLegY + 11, 14, 5, 3, 3);
        g.fillRoundRect(33, rightLegY + 11, 14, 5, 3, 3);
        g.setColor(accent.darker());
        g.drawLine(19, leftLegY + 12, 29, leftLegY + 12);
        g.drawLine(35, rightLegY + 12, 45, rightLegY + 12);

        // Animated arms
        int leftArmY = 30 - (int) Math.round(legSwing * 0.7);
        int rightArmY = 30 + (int) Math.round(legSwing * 0.7);
        g.setPaint(new GradientPaint(8, 29, armor.brighter(), 18, 47, armor.darker()));
        g.fillRoundRect(8, leftArmY, 10, 17, 6, 6);
        g.fillRoundRect(46, rightArmY, 10, 17, 6, 6);

        // Torso plate
        g.setPaint(new GradientPaint(18, 21, armor.brighter(), 44, 52, armor.darker()));
        g.fillRoundRect(15, 25, 34, 24, 11, 11);
        g.setColor(new Color(255, 255, 255, 45));
        g.drawRoundRect(16, 26, 32, 22, 10, 10);

        if (backView) {
            // Back EVA thruster pack & twin O2 tanks
            g.setColor(armor.darker().darker());
            g.fillRoundRect(17, 26, 30, 22, 7, 7);
            g.setColor(accent.darker());
            g.fillRoundRect(20, 28, 10, 16, 4, 4);
            g.fillRoundRect(34, 28, 10, 16, 4, 4);
            g.setColor(Theme.BG);
            g.fillRoundRect(22, 43, 6, 4, 2, 2);
            g.fillRoundRect(36, 43, 6, 4, 2, 2);
            int glow = 135 + (int) (80 * Math.abs(Math.sin(millis * 0.01)));
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), glow));
            g.fillOval(23, 45, 4, 4);
            g.fillOval(37, 45, 4, 4);
        } else {
            // Belt & pulsing chest core
            g.setColor(Theme.BG);
            g.fillRect(16, 43, 32, 3);
            double corePulse = 0.5 + 0.5 * Math.sin(millis * 0.008);
            Color coreColor = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(),
                    140 + (int) (110 * corePulse)));
            g.fillRoundRect(24 + lookX, 35, 16, 6, 3, 3);
            g.setColor(Theme.TEXT);
            g.fillOval(30 + lookX, 37, 4, 2);
        }

        // Hood / Collar for Polar & Biomed
        if (this == POLAR || this == BIOMED) {
            g.setColor(this == POLAR ? Theme.TEXT : accent.darker().darker());
            g.fillRoundRect(11, 8, 42, 27, 14, 14);
        }

        // Helmet shell
        g.setPaint(new GradientPaint(20, 8, armor.brighter(), 42, 31, armor.darker()));
        g.fillRoundRect(15, 4, 34, 29, (this == WARDEN || this == OMEGA_PHANTOM) ? 8 : 16, 15);
        g.setColor(new Color(255, 255, 255, 65));
        g.drawArc(18, 6, 26, 16, 25, 115);

        if (backView) {
            g.setColor(armor.darker().darker());
            g.drawLine(32, 6, 32, 29);
            g.setColor(lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent);
            g.fillOval(29, 14, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(Theme.BG);
            g.fillRoundRect(18 + vx, 12 + vy, 28, 17, 9, 9);
            g.setPaint(new GradientPaint(20 + vx, 13 + vy, accent, 42 + vx, 28 + vy, accent.darker().darker()));
            g.fillRoundRect(21 + vx, 14 + vy, 22, 11, 7, 7);

            // Animated sweeping visor gleam
            double sweep = ((millis % 2800L) / 2800.0);
            g.setColor(new Color(255, 255, 255, 200));
            g.drawLine(24 + vx, 16 + vy, 33 + vx, 16 + vy);
            if (sweep < 0.35) {
                int gx = 22 + vx + (int) Math.round((sweep / 0.35) * 16.0);
                g.setColor(new Color(255, 255, 255, 170));
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(gx, 15 + vy, gx - 3, 23 + vy);
            }
        }

        // Low-vital flashing helmet alert light
        if (lowVital && ((millis / 220L) % 2 == 0)) {
            g.setColor(new Color(255, 70, 82, 220));
            g.fillOval(29, 2, 6, 4);
        }

        if (tier == Tier.PREMIUM) paintPremiumOverlay(g, phase);
        g.dispose();
    }

    private void paintPremiumBackdrop(Graphics2D g, double phase) {
        double pulse = 0.5 + 0.5 * Math.sin(phase * 2.0);
        int auraAlpha = 45 + (int) (45 * pulse);
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), auraAlpha));
        g.fillOval(3, 3, 58, 58);

        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 135));
        int ringPad = 3 + (int) Math.round(2 * pulse);
        g.drawOval(ringPad, ringPad, 64 - 2 * ringPad, 64 - 2 * ringPad);

        if (this == CELESTIAL) {
            int span = (int) Math.round(2 * pulse);
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 160));
            g.fillPolygon(new int[] {15, 2 - span, 7, 15}, new int[] {28, 16 - span, 36, 39}, 4);
            g.fillPolygon(new int[] {49, 62 + span, 57, 49}, new int[] {28, 16 - span, 36, 39}, 4);
        } else if (this == VOID_WALKER || this == OMEGA_PHANTOM) {
            g.setColor(new Color(201, 140, 255, 130));
            int sweep = (int) Math.toDegrees(phase);
            g.drawArc(2, 2, 60, 60, sweep, 100);
            g.drawArc(2, 2, 60, 60, sweep + 180, 100);
        }
    }

    private void paintPremiumOverlay(Graphics2D g, double phase) {
        int orbs = this == OMEGA_PHANTOM ? 4 : 3;
        for (int i = 0; i < orbs; i++) {
            double angle = phase + i * (Math.PI * 2.0 / orbs);
            double rx = 28.0;
            double ry = 26.0;
            int ox = (int) Math.round(32 + Math.cos(angle) * rx);
            int oy = (int) Math.round(32 + Math.sin(angle) * ry);
            Color particle = (this == CYBER_PRISM && i % 2 == 1) ? Theme.GOLD : accent;
            g.setColor(new Color(particle.getRed(), particle.getGreen(), particle.getBlue(), 210));
            if (this == CYBER_PRISM || this == CELESTIAL) {
                g.fillPolygon(new int[] {ox, ox + 3, ox, ox - 3}, new int[] {oy - 3, oy, oy + 3, oy}, 4);
            } else {
                g.fillOval(ox - 2, oy - 2, 5, 5);
            }
        }
        if (this == OMEGA_PHANTOM || this == CELESTIAL) {
            g.setColor(Theme.GOLD);
            g.fillPolygon(new int[] {32, 36, 32, 28}, new int[] {2, 6, 10, 6}, 4);
        }
    }
}
