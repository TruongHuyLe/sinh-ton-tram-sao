package tramsao;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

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

    void paintCardBackdrop(Graphics2D graphics, int width, int height, long millis) {
        if (width <= 0 || height <= 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double cx = width * 0.5;
        double cy = height * 0.52;
        double r = Math.max(24.0, Math.min(width, height) * 0.66);
        double pulse = 0.5 + 0.5 * Math.sin(millis * 0.0038);

        if (tier == Tier.NORMAL) {
            radialGlow(g, cx, cy, r * 0.88, rgba(accent, 32), rgba(accent, 0));
            g.setColor(rgba(accent, 34));
            g.fillOval((int) Math.round(cx - 34), height - 18, 68, 12);
            g.dispose();
            return;
        }

        Color primary = this == CYBER_PRISM ? prismColor(millis, 0.0) : accent;
        Color secondary = switch (this) {
            case BIOMED -> new Color(0x00d977);
            case CYBER_PRISM -> prismColor(millis, 0.42);
            case SOLAR_FLARE -> new Color(0xff3b1f);
            case VOID_WALKER -> new Color(0x7d3cff);
            case CELESTIAL -> new Color(0x52c8ff);
            case OMEGA_PHANTOM -> new Color(0xff38b8);
            default -> accent;
        };

        // Soft themed energy stage glow
        radialGlow(g, cx, cy, r * 1.15, rgba(primary, 52 + (int) (24 * pulse)), rgba(secondary, 0));
        radialGlow(g, cx, height - 10.0, r * 0.72, rgba(secondary, 44), rgba(secondary, 0));

        // Subtle futuristic VIP pedestal rings at bottom
        double pedW = Math.min(width - 28.0, 118.0);
        double pedH = 16.0;
        double pedX = cx - pedW * 0.5;
        double pedY = height - 20.0;
        g.setColor(rgba(primary, 28 + (int) (20 * pulse)));
        g.fill(new Ellipse2D.Double(pedX, pedY, pedW, pedH));
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(rgba(primary, 95 + (int) (45 * pulse)));
        g.draw(new Ellipse2D.Double(pedX + 6, pedY + 2, pedW - 12, pedH - 4));
        g.setColor(rgba(secondary, 85));
        g.draw(new Ellipse2D.Double(pedX - 4, pedY + 1, pedW + 8, pedH - 1));

        // Ambient micro-sparks inside showcase stage
        double t = millis * 0.0014;
        for (int i = 0; i < 6; i++) {
            double frac = (t * 0.45 + i / 6.0) % 1.0;
            double sx = cx + Math.sin(i * 2.1 + t * 0.9) * (pedW * 0.46);
            double sy = (height - 14.0) - frac * (height - 20.0);
            int alpha = (int) Math.round(Math.sin(frac * Math.PI) * 150.0);
            Color spark = (i % 2 == 0) ? primary : secondary;
            g.setColor(rgba(spark, alpha));
            if (this == CELESTIAL || this == CYBER_PRISM || this == OMEGA_PHANTOM) {
                drawStar(g, sx, sy, 3.2, 1.1, 4, t + i);
            } else {
                g.fill(new Ellipse2D.Double(sx - 1.6, sy - 1.6, 3.2, 3.2));
            }
        }
        g.dispose();
    }

    void paintTrail(Graphics2D graphics, int cx, int cy, int tileSize, double walkPhase, long millis) {
        double fade = Math.max(0.0, 1.0 - walkPhase);
        if (fade <= 0.02) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double baseR = Math.max(3.0, tileSize * 0.22);

        switch (this) {
            case BIOMED -> {
                radialGlow(g, cx, cy, baseR * 1.45, rgba(accent, (int) (125 * fade)), rgba(accent, 0));
                g.setColor(rgba(new Color(0x9bffb8), (int) (185 * fade)));
                for (int i = 0; i < 3; i++) {
                    double a = millis * 0.008 + i * 2.1;
                    double bx = cx + Math.cos(a) * baseR * 0.7;
                    double by = cy + Math.sin(a) * baseR * 0.5 - walkPhase * 4.0;
                    g.draw(new Ellipse2D.Double(bx - 2.0, by - 2.0, 4.0, 4.0));
                }
            }
            case CYBER_PRISM -> {
                Color p1 = prismColor(millis, 0.0);
                Color p2 = prismColor(millis, 0.35);
                g.setColor(rgba(p1, (int) (165 * fade)));
                drawDiamond(g, cx, cy, baseR * (0.95 - walkPhase * 0.35), baseR * (0.75 - walkPhase * 0.25));
                g.setStroke(new BasicStroke(1.3f));
                g.setColor(rgba(p2, (int) (175 * fade)));
                g.draw(new Ellipse2D.Double(cx - baseR, cy - baseR * 0.75, baseR * 2.0, baseR * 1.5));
            }
            case SOLAR_FLARE -> {
                radialGlow(g, cx, cy, baseR * 1.6,
                        rgba(new Color(0xfff0a0), (int) (155 * fade)),
                        rgba(new Color(0xff3814), 0));
                for (int i = 0; i < 4; i++) {
                    double a = i * 1.6 + walkPhase * 3.0;
                    double ex = cx + Math.cos(a) * baseR * (0.5 + walkPhase * 0.6);
                    double ey = cy + Math.sin(a) * baseR * 0.5 - walkPhase * 5.0;
                    g.setColor(rgba(i % 2 == 0 ? new Color(0xffe066) : new Color(0xff5a22), (int) (200 * fade)));
                    g.fill(new Ellipse2D.Double(ex - 1.7, ey - 1.7, 3.4, 3.4));
                }
            }
            case VOID_WALKER -> {
                radialGlow(g, cx, cy, baseR * 1.5, rgba(new Color(0x6e2bff), (int) (120 * fade)), rgba(accent, 0));
                g.setStroke(new BasicStroke(1.5f));
                double ringR = baseR * (0.65 + walkPhase * 0.75);
                g.setColor(rgba(accent, (int) (190 * fade)));
                g.draw(new Ellipse2D.Double(cx - ringR, cy - ringR * 0.6, ringR * 2.0, ringR * 1.2));
            }
            case CELESTIAL -> {
                radialGlow(g, cx, cy, baseR * 1.55, rgba(accent, (int) (135 * fade)), rgba(new Color(0x52c8ff), 0));
                g.setColor(rgba(new Color(0xfff4be), (int) (220 * fade)));
                drawStar(g, cx, cy, baseR * 0.85 * fade + 1.5, baseR * 0.25 * fade + 0.5, 4, millis * 0.005);
            }
            case OMEGA_PHANTOM -> {
                radialGlow(g, cx, cy, baseR * 1.5, rgba(accent, (int) (120 * fade)), rgba(new Color(0xff38b8), 0));
                g.setStroke(new BasicStroke(1.4f));
                double r1 = baseR * (0.7 + walkPhase * 0.7);
                g.setColor(rgba(new Color(0xff38b8), (int) (175 * fade)));
                g.draw(new Ellipse2D.Double(cx - r1, cy - r1 * 0.65, r1 * 2.0, r1 * 1.3));
                g.setColor(rgba(accent, (int) (210 * fade)));
                drawLightning(g, cx - r1 * 0.8, cy, cx + r1 * 0.8, cy - 2, 3.0, 4, millis / 70L);
            }
            default -> {
                int alpha = (int) Math.round(105.0 * fade);
                g.setColor(rgba(accent, alpha));
                int tr = Math.max(3, (int) Math.round(tileSize * 0.16 * (1.0 - walkPhase * 0.4)));
                g.fillOval(cx - tr, cy - tr, tr * 2, tr * 2);
            }
        }
        g.dispose();
    }

    void paint(Graphics2D graphics, int x, int y, int size, long millis,
            int facingX, int facingY, double walkPhase, boolean lowVital) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size / 64.0, size / 64.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double phase = (millis % 3600L) * Math.PI * 2.0 / 3600.0;
        double breathe = Math.sin(millis * 0.0052) * (this == VOID_WALKER || this == CELESTIAL ? 2.1 : 1.1);
        double stride = walkPhase > 0.0 ? Math.sin(walkPhase * Math.PI) : 0.0;
        double bobY = breathe - stride * 2.8;
        double legSwing = walkPhase > 0.0 ? Math.sin(walkPhase * Math.PI * 2.0) * 3.2 : 0.0;
        boolean backView = facingY < 0 && facingX == 0;
        int lookX = Integer.signum(facingX);
        int lookY = Integer.signum(facingY);

        if (tier == Tier.PREMIUM) {
            paintPremiumBackdrop(g, phase, millis, bobY);
        }

        // Ground shadow (custom portal shadow for Void Walker, fiery shadow for Solar Flare)
        paintGroundShadow(g, stride, millis);

        // Jetpack / energy step thrust while moving
        if (walkPhase > 0.05) {
            int flameAlpha = (int) Math.round(195 * stride);
            int fx = 32 - lookX * 14;
            int fy = 41 - lookY * 11;
            Color thrustColor = this == CYBER_PRISM ? prismColor(millis, 0.2) : accent;
            radialGlow(g, fx, fy, 11.0, rgba(thrustColor, flameAlpha), rgba(thrustColor, 0));
            g.setColor(rgba(new Color(255, 244, 200), flameAlpha));
            g.fillOval(fx - 4, fy - 2, 8, 5);
        }

        // Omega Phantom rhythmic quantum phase-shift afterimage clones
        if (this == OMEGA_PHANTOM) {
            double shift = Math.sin(millis * 0.0065) * 4.5;
            if (Math.abs(shift) > 0.7) {
                paintOmegaEcho(g, -shift, bobY, new Color(0xff38b8), 58);
                paintOmegaEcho(g, shift, bobY, accent, 58);
            }
        }

        g.translate(0, bobY);

        switch (this) {
            case PILOT -> paintPilot(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case ENGINEER -> paintEngineer(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case SCOUT -> paintScout(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case WARDEN -> paintWarden(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case POLAR -> paintPolar(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case VANGUARD -> paintVanguard(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case BIOMED -> paintBiomed(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case CYBER_PRISM -> paintCyberPrism(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case SOLAR_FLARE -> paintSolarFlare(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case VOID_WALKER -> paintVoidWalker(g, millis, lookX, lookY, backView, lowVital);
            case CELESTIAL -> paintCelestial(g, millis, lookX, lookY, legSwing, backView, lowVital);
            case OMEGA_PHANTOM -> paintOmegaPhantom(g, millis, lookX, lookY, legSwing, backView, lowVital);
        }

        // Low-vital flashing helmet alert light
        if (lowVital && ((millis / 220L) % 2 == 0)) {
            radialGlow(g, 32, 3, 7.0, rgba(Theme.RED, 220), rgba(Theme.RED, 0));
            g.setColor(new Color(255, 65, 80, 235));
            g.fillOval(29, 1, 6, 4);
        }

        g.translate(0, -bobY);

        if (tier == Tier.PREMIUM) {
            paintPremiumOverlay(g, phase, millis, bobY);
        }
        g.dispose();
    }

    private void paintGroundShadow(Graphics2D g, double stride, long millis) {
        int shadowW = 50 - (int) Math.round(stride * 8.0);
        if (this == VOID_WALKER) {
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.006);
            radialGlow(g, 32, 57, 26.0, rgba(new Color(0x7c34ff), 120 + (int) (45 * pulse)), rgba(accent, 0));
            g.setColor(new Color(14, 6, 30, 210));
            g.fillOval(14, 53, 36, 9);
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(rgba(accent, 140));
            g.drawOval(13, 53, 38, 9);
        } else if (this == SOLAR_FLARE) {
            radialGlow(g, 32, 57, 25.0, rgba(new Color(0xff6b1a), 115), rgba(new Color(0xff2800), 0));
            g.setColor(new Color(30, 8, 4, 155));
            g.fillOval((64 - shadowW) / 2, 54, shadowW, 9);
        } else if (this == CELESTIAL) {
            radialGlow(g, 32, 57, 24.0, rgba(accent, 100), rgba(new Color(0x52c8ff), 0));
            g.setColor(new Color(8, 16, 32, 130));
            g.fillOval((64 - shadowW) / 2, 54, shadowW, 8);
        } else {
            g.setColor(new Color(0, 0, 0, 130));
            g.fillOval((64 - shadowW) / 2, 54, shadowW, 9);
        }
    }

    // =========================================================================
    // NORMAL TIER SKINS (6 DISTINCT SPECIALIST SILHOUETTES)
    // =========================================================================

    private void paintPilot(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Slim EVA pack behind torso
        g.setColor(new Color(38, 52, 72));
        g.fillRoundRect(15 - lookX * 2, 24, 34, 24, 8, 8);
        g.setColor(rgba(accent, 150));
        g.fillRoundRect(12, 27, 5, 14, 3, 3);
        g.fillRoundRect(47, 27, 5, 14, 3, 3);

        paintStandardLegs(g, legSwing, armor, new Color(115, 140, 170), accent);

        // Sleek tapered arms
        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        g.setPaint(new GradientPaint(10, 28, armor, 18, 46, new Color(165, 188, 214)));
        g.fillRoundRect(10, lArm, 9, 16, 5, 5);
        g.fillRoundRect(45, rArm, 9, 16, 5, 5);
        g.setColor(accent);
        g.fillRect(10, lArm + 11, 9, 2);
        g.fillRect(45, rArm + 11, 9, 2);

        // Sleek white-silver EVA torso
        g.setPaint(new GradientPaint(18, 24, Color.WHITE, 46, 50, new Color(172, 194, 218)));
        g.fillRoundRect(16, 25, 32, 23, 12, 12);
        g.setColor(new Color(255, 255, 255, 90));
        g.drawRoundRect(17, 26, 30, 21, 11, 11);

        if (backView) {
            paintEvaThrusterPack(g, millis, new Color(110, 134, 160), accent);
        } else {
            // Flight harness straps + compact telemetry chest box
            g.setColor(new Color(52, 72, 98));
            g.fillRect(20, 26, 3, 21);
            g.fillRect(41, 26, 3, 21);
            g.fillRoundRect(23 + lookX, 31, 18, 12, 4, 4);
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(core);
            g.fillRoundRect(26 + lookX, 34, 8, 4, 2, 2);
            g.setColor(Theme.GOLD);
            g.fillOval(36 + lookX, 34, 3, 3);
        }

        // Classic curved bubble dome helmet
        g.setPaint(new GradientPaint(18, 4, Color.WHITE, 44, 31, new Color(168, 192, 218)));
        g.fillOval(15, 3, 34, 29);
        g.setColor(new Color(255, 255, 255, 130));
        g.setStroke(new BasicStroke(1.3f));
        g.drawArc(19, 6, 25, 14, 28, 118);

        if (backView) {
            g.setColor(new Color(120, 145, 175));
            g.drawLine(32, 5, 32, 29);
            g.setColor(accent);
            g.fillOval(29, 14, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(16, 26, 42));
            g.fillOval(18 + vx, 9 + vy, 28, 19);
            g.setPaint(new GradientPaint(20 + vx, 10 + vy, new Color(0xa8fff6), 42 + vx, 26 + vy, new Color(0x165e73)));
            g.fillOval(20 + vx, 11 + vy, 24, 15);
            paintVisorGleam(g, 21 + vx, 12 + vy, 20, 11, millis);
        }
    }

    private void paintEngineer(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Dual heavy brass pressure tanks sticking out behind shoulders
        g.setPaint(new GradientPaint(7, 22, new Color(0xe09f4e), 19, 46, new Color(0x7c4318)));
        g.fillRoundRect(7, 22, 12, 24, 5, 5);
        g.fillRoundRect(45, 22, 12, 24, 5, 5);
        g.setColor(new Color(40, 26, 16));
        g.fillRect(7, 28, 12, 3);
        g.fillRect(45, 28, 12, 3);
        g.fillRect(7, 38, 12, 3);
        g.fillRect(45, 38, 12, 3);

        paintStandardLegs(g, legSwing, armor.darker(), new Color(56, 42, 32), accent);

        // Bulky industrial arms + oversized plasma wrench/claw on right arm
        int lArm = 29 - (int) Math.round(legSwing * 0.6);
        int rArm = 29 + (int) Math.round(legSwing * 0.6);
        g.setPaint(new GradientPaint(6, 28, armor.brighter(), 16, 46, armor.darker()));
        g.fillRoundRect(6, lArm, 11, 17, 4, 4);
        g.fillRoundRect(47, rArm, 11, 15, 4, 4);
        // Mechanical servo-wrench claw on right hand
        g.setColor(new Color(185, 200, 214));
        g.fillRoundRect(48, rArm + 11, 10, 7, 2, 2);
        g.setColor(new Color(45, 55, 68));
        g.fillRect(51, rArm + 14, 4, 5);
        g.setColor(accent);
        g.fillOval(51, rArm + 12, 4, 2);

        // Heavy boxy industrial rig torso
        g.setPaint(new GradientPaint(14, 24, armor.brighter(), 48, 50, armor.darker()));
        g.fillRoundRect(14, 25, 36, 24, 6, 6);
        // Reinforced shoulder roll-pads with hazard stripes
        g.setColor(new Color(0xffb838));
        g.fillRoundRect(11, 24, 12, 7, 3, 3);
        g.fillRoundRect(41, 24, 12, 7, 3, 3);
        g.setColor(new Color(28, 22, 18));
        g.setStroke(new BasicStroke(1.8f));
        g.drawLine(14, 25, 11, 30);
        g.drawLine(19, 25, 16, 30);
        g.drawLine(45, 25, 42, 30);
        g.drawLine(50, 25, 47, 30);

        if (backView) {
            paintEvaThrusterPack(g, millis, armor.darker().darker(), accent);
        } else {
            // Utility belt + glowing furnace gauge
            g.setColor(new Color(38, 26, 20));
            g.fillRect(15, 43, 34, 4);
            g.setColor(Theme.GOLD);
            g.fillRect(28, 43, 8, 4);
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(new Color(32, 22, 16));
            g.fillRoundRect(22 + lookX, 32, 20, 9, 3, 3);
            g.setColor(core);
            g.fillRect(25 + lookX, 34, 14, 5);
            g.setColor(new Color(32, 22, 16));
            g.drawLine(30 + lookX, 34, 30 + lookX, 39);
            g.drawLine(34 + lookX, 34, 34 + lookX, 39);
        }

        // Boxy chamfered welding helmet + top roll-cage handle
        g.setColor(new Color(80, 92, 108));
        g.setStroke(new BasicStroke(2.2f));
        g.drawRoundRect(23, 1, 18, 6, 3, 3);

        int[] hx = {18, 46, 50, 50, 46, 18, 14, 14};
        int[] hy = {5, 5, 10, 27, 31, 31, 27, 10};
        g.setPaint(new GradientPaint(16, 6, armor.brighter(), 48, 30, armor.darker()));
        g.fillPolygon(hx, hy, 8);
        g.setColor(new Color(255, 235, 200, 90));
        g.setStroke(new BasicStroke(1.2f));
        g.drawPolygon(hx, hy, 8);

        // Side-mounted headlamp + subtle light beam
        int lampX = lookX < 0 ? 11 : 48;
        g.setColor(new Color(70, 80, 95));
        g.fillRoundRect(lampX, 11, 5, 7, 2, 2);
        if (!backView) {
            int beamDir = lookX < 0 ? -1 : 1;
            int bx = lookX < 0 ? 11 : 53;
            g.setColor(rgba(new Color(0xfff2a8), 95));
            g.fillPolygon(new int[] {bx, bx + beamDir * 10, bx + beamDir * 10},
                    new int[] {14, 8, 20}, 3);
            g.setColor(new Color(0xfff7c4));
            g.fillOval(bx - 2, 12, 4, 5);
        }

        if (backView) {
            g.setColor(armor.darker().darker());
            g.fillRect(24, 12, 16, 12);
            g.setColor(accent);
            g.fillRect(27, 16, 10, 3);
        } else {
            // Slotted heavy welding visor
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(24, 18, 16));
            g.fillRoundRect(18 + vx, 13 + vy, 28, 12, 4, 4);
            g.setPaint(new GradientPaint(20 + vx, 15 + vy, new Color(0xffe799), 44 + vx, 23 + vy, new Color(0xc76b14)));
            g.fillRoundRect(20 + vx, 16 + vy, 24, 6, 2, 2);
            // Center vertical grill bar
            g.setColor(new Color(38, 28, 22));
            g.fillRect(31 + vx, 15 + vy, 2, 8);
        }
    }

    private void paintScout(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Tall dual-pronged radar whip antenna with animated ping rings
        int antX = lookX < 0 ? 15 : 49;
        int tipX = lookX < 0 ? 10 : 54;
        g.setColor(new Color(145, 155, 225));
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(antX, 27, tipX, 5);
        double ping = (millis % 1600L) / 1600.0;
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(rgba(accent, (int) (220 * (1.0 - ping))));
        double pr = 3.0 + ping * 9.0;
        g.draw(new Ellipse2D.Double(tipX - pr, 5 - pr, pr * 2.0, pr * 2.0));
        g.setColor(accent);
        g.fillOval(tipX - 3, 2, 6, 6);

        // Agile fluttering stealth scarf trailing behind
        double wave = Math.sin(millis * 0.009) * 2.5;
        int sx = lookX < 0 ? 45 : 19;
        int sDir = lookX < 0 ? 1 : -1;
        Path2D scarf = new Path2D.Double();
        scarf.moveTo(sx, 27);
        scarf.quadTo(sx + sDir * 10, 30 + wave, sx + sDir * 15, 40 + wave * 1.4);
        scarf.lineTo(sx + sDir * 9, 43 + wave);
        scarf.quadTo(sx + sDir * 6, 35, sx - sDir * 2, 32);
        scarf.closePath();
        g.setColor(new Color(0x9a7dff));
        g.fill(scarf);

        // Slim athletic legs
        int lLeg = 44 + (int) Math.round(legSwing);
        int rLeg = 44 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(19, 43, armor, 30, 58, armor.darker().darker()));
        g.fillRoundRect(19, lLeg, 10, 15, 5, 5);
        g.fillRoundRect(35, rLeg, 10, 15, 5, 5);
        g.setColor(Theme.BG);
        g.fillRoundRect(18, lLeg + 10, 12, 5, 3, 3);
        g.fillRoundRect(34, rLeg + 10, 12, 5, 3, 3);
        g.setColor(accent);
        g.drawLine(20, lLeg + 11, 28, lLeg + 11);
        g.drawLine(36, rLeg + 11, 44, rLeg + 11);

        // Lean recon arms
        int lArm = 30 - (int) Math.round(legSwing * 0.8);
        int rArm = 30 + (int) Math.round(legSwing * 0.8);
        g.setPaint(new GradientPaint(10, 29, armor.brighter(), 18, 45, armor.darker()));
        g.fillRoundRect(10, lArm, 8, 16, 4, 4);
        g.fillRoundRect(46, rArm, 8, 16, 4, 4);

        // Tapered stealth torso
        int[] tx = {16, 48, 45, 19};
        int[] ty = {26, 26, 48, 48};
        g.setPaint(new GradientPaint(18, 25, armor.brighter(), 44, 49, armor.darker().darker()));
        g.fillPolygon(tx, ty, 4);
        // Scarf wrap around neck
        g.setColor(new Color(0xa58bff));
        g.fillRoundRect(16, 25, 32, 6, 4, 4);

        if (backView) {
            g.setColor(armor.darker().darker());
            g.fillRoundRect(22, 31, 20, 14, 5, 5);
            g.setColor(accent);
            g.fillOval(29, 36, 6, 4);
        } else {
            // Diagonal stealth chest chevron
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(core);
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[] {24 + lookX, 32 + lookX, 40 + lookX}, new int[] {35, 40, 35}, 3);
        }

        // Sleek aerodynamic tapered helmet (pointed top-crest)
        Path2D helm = new Path2D.Double();
        helm.moveTo(32 - lookX * 3, 2);
        helm.curveTo(48, 5, 49, 22, 44, 29);
        helm.lineTo(20, 29);
        helm.curveTo(15, 22, 16, 5, 32 - lookX * 3, 2);
        helm.closePath();
        g.setPaint(new GradientPaint(18, 4, armor.brighter(), 46, 29, armor.darker()));
        g.fill(helm);

        if (backView) {
            g.setColor(accent);
            g.fillRect(30, 7, 4, 15);
        } else {
            // Dark recessed visor plate + sweeping cyclops mono-eye scanner!
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(14, 14, 28));
            g.fillRoundRect(19 + vx, 12 + vy, 26, 13, 8, 8);
            double scanX = 32 + vx + Math.sin(millis * 0.0045) * 6.5;
            radialGlow(g, scanX, 18.5 + vy, 7.5, rgba(new Color(0x88f5ff), 210), rgba(accent, 0));
            g.setColor(new Color(0xd9fbff));
            g.fill(new Ellipse2D.Double(scanX - 3.2, 15.3 + vy, 6.4, 6.4));
            g.setColor(new Color(0x5238b8));
            g.fill(new Ellipse2D.Double(scanX - 1.3, 17.2 + vy, 2.6, 2.6));
        }
    }

    private void paintWarden(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Heavy armored legs
        int lLeg = 43 + (int) Math.round(legSwing * 0.8);
        int rLeg = 43 - (int) Math.round(legSwing * 0.8);
        g.setPaint(new GradientPaint(16, 43, armor, 30, 58, armor.darker().darker()));
        g.fillRoundRect(16, lLeg, 14, 16, 4, 4);
        g.fillRoundRect(34, rLeg, 14, 16, 4, 4);
        g.setColor(new Color(40, 22, 32));
        g.fillRoundRect(15, lLeg + 11, 16, 5, 2, 2);
        g.fillRoundRect(33, rLeg + 11, 16, 5, 2, 2);
        g.setColor(accent);
        g.fillRect(18, lLeg + 3, 10, 2);
        g.fillRect(36, rLeg + 3, 10, 2);

        // Broad juggernaut torso
        g.setPaint(new GradientPaint(13, 24, armor.brighter(), 51, 50, armor.darker().darker()));
        g.fillRoundRect(13, 24, 38, 25, 7, 7);

        // Heavy arms
        int lArm = 30 - (int) Math.round(legSwing * 0.6);
        int rArm = 30 + (int) Math.round(legSwing * 0.6);
        g.setColor(armor.darker());
        g.fillRoundRect(6, lArm, 10, 17, 4, 4);
        g.fillRoundRect(48, rArm, 10, 17, 4, 4);

        // Massive layered hexagonal fortress pauldrons
        g.setPaint(new GradientPaint(4, 21, armor.brighter(), 18, 35, armor.darker()));
        g.fillPolygon(new int[] {5, 16, 20, 16, 5, 2}, new int[] {23, 21, 28, 34, 34, 28}, 6);
        g.fillPolygon(new int[] {59, 48, 44, 48, 59, 62}, new int[] {23, 21, 28, 34, 34, 28}, 6);
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.3f));
        g.drawLine(6, 25, 16, 23);
        g.drawLine(58, 25, 48, 23);

        // Left-arm energy riot shield buckler
        int[] sx = {1, 9, 12, 9, 1};
        int[] sy = {31, 29, 39, 50, 48};
        g.setColor(new Color(46, 20, 36, 230));
        g.fillPolygon(sx, sy, 5);
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.6f));
        g.drawPolygon(sx, sy, 5);
        g.setColor(rgba(accent, 145));
        g.fillRect(4, 36, 4, 7);

        if (backView) {
            paintEvaThrusterPack(g, millis, armor.darker().darker(), accent);
        } else {
            // Security shield emblem on chest
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(new Color(40, 16, 30));
            g.fillPolygon(new int[] {25, 39, 39, 32, 25}, new int[] {29, 29, 39, 45, 39}, 5);
            g.setColor(core);
            g.fillRect(30, 32, 4, 10);
            g.fillRect(27, 35, 10, 4);
        }

        // Angular Spartan/Fortress helmet with raised central steel crest
        g.setColor(accent);
        g.fillPolygon(new int[] {29, 35, 34, 30}, new int[] {1, 1, 12, 12}, 4);
        g.setPaint(new GradientPaint(16, 5, armor.brighter(), 48, 30, armor.darker()));
        g.fillPolygon(new int[] {20, 44, 49, 46, 32, 18, 15}, new int[] {6, 6, 15, 29, 32, 29, 15}, 7);
        g.setColor(new Color(255, 210, 220, 75));
        g.setStroke(new BasicStroke(1.1f));
        g.drawPolygon(new int[] {20, 44, 49, 46, 32, 18, 15}, new int[] {6, 6, 15, 29, 32, 29, 15}, 7);

        if (backView) {
            g.setColor(armor.darker().darker());
            g.fillRect(28, 10, 8, 18);
        } else {
            // Fierce narrow V-angled tactical visor slit
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(20, 10, 18));
            g.fillPolygon(new int[] {19 + vx, 32 + vx, 45 + vx, 43 + vx, 32 + vx, 21 + vx},
                    new int[] {14 + vy, 17 + vy, 14 + vy, 22 + vy, 24 + vy, 22 + vy}, 6);
            g.setColor(accent);
            g.fillPolygon(new int[] {21 + vx, 32 + vx, 43 + vx, 41 + vx, 32 + vx, 23 + vx},
                    new int[] {16 + vy, 19 + vy, 16 + vy, 20 + vy, 22 + vy, 20 + vy}, 6);
            g.setColor(Color.WHITE);
            g.drawLine(23 + vx, 17 + vy, 30 + vx, 19 + vy);
        }
    }

    private void paintPolar(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Chunky arctic boots with fur cuff & crampons
        int lLeg = 44 + (int) Math.round(legSwing);
        int rLeg = 44 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(17, 43, armor, 30, 58, armor.darker()));
        g.fillRoundRect(17, lLeg, 13, 15, 5, 5);
        g.fillRoundRect(34, rLeg, 13, 15, 5, 5);
        g.setColor(new Color(230, 244, 255));
        g.fillRoundRect(16, lLeg + 8, 15, 4, 3, 3);
        g.fillRoundRect(33, rLeg + 8, 15, 4, 3, 3);
        g.setColor(new Color(24, 42, 64));
        g.fillRoundRect(16, lLeg + 11, 15, 5, 3, 3);
        g.fillRoundRect(33, rLeg + 11, 15, 5, 3, 3);

        // Puffy insulated parka arms
        int lArm = 30 - (int) Math.round(legSwing * 0.65);
        int rArm = 30 + (int) Math.round(legSwing * 0.65);
        g.setPaint(new GradientPaint(7, 28, armor.brighter(), 17, 47, armor.darker()));
        g.fillRoundRect(7, lArm, 11, 17, 6, 6);
        g.fillRoundRect(46, rArm, 11, 17, 6, 6);
        g.setColor(new Color(230, 246, 255));
        g.fillRoundRect(7, lArm + 12, 11, 4, 3, 3);
        g.fillRoundRect(46, rArm + 12, 11, 4, 3, 3);

        // Quilted puffy arctic parka torso with snowy fur bottom hem
        g.setPaint(new GradientPaint(14, 24, armor.brighter(), 50, 50, armor.darker()));
        g.fillRoundRect(14, 24, 36, 25, 11, 11);
        g.setColor(new Color(235, 248, 255));
        g.fillRoundRect(13, 44, 38, 6, 4, 4);
        // Quilted horizontal seams
        g.setColor(rgba(armor.darker().darker(), 120));
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(17, 33, 47, 33);
        g.drawLine(17, 39, 47, 39);

        if (backView) {
            g.setColor(armor.darker());
            g.fillRoundRect(20, 27, 24, 16, 6, 6);
            g.setColor(accent);
            g.fillOval(29, 33, 6, 4);
        } else {
            // Center zipper + cryo-thermostat core
            g.setColor(new Color(210, 236, 255));
            g.fillRect(31, 27, 2, 19);
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(core);
            g.fillOval(28 + lookX, 33, 8, 8);
            g.setColor(Color.WHITE);
            g.fillOval(30 + lookX, 35, 4, 4);
        }

        // Outer parka hood shell
        g.setPaint(new GradientPaint(12, 4, armor.brighter(), 50, 32, armor.darker()));
        g.fillRoundRect(11, 3, 42, 29, 17, 17);

        if (backView) {
            // Fur collar rim around hood back
            g.setColor(new Color(236, 247, 255));
            g.fillRoundRect(13, 25, 38, 7, 5, 5);
        } else {
            // Fluffy white scalloped snow-fur hood ring!
            g.setColor(new Color(238, 248, 255));
            int[] fx = {14, 20, 28, 36, 44, 48, 46, 39, 25, 18, 14};
            int[] fy = {12, 7, 5, 5, 7, 13, 23, 29, 29, 23, 19};
            for (int i = 0; i < fx.length; i++) {
                g.fillOval(fx[i] - 5, fy[i] - 4, 10, 9);
            }
            // Recessed dark face + frost ski-goggles
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(18, 32, 50));
            g.fillOval(19 + vx, 10 + vy, 26, 18);
            // Wide icy ski-goggles
            g.setPaint(new GradientPaint(20 + vx, 12 + vy, new Color(0xc9f4ff), 44 + vx, 22 + vy, new Color(0x1f82bf)));
            g.fillRoundRect(20 + vx, 12 + vy, 24, 10, 6, 6);
            g.setColor(new Color(18, 32, 50));
            g.fillPolygon(new int[] {30 + vx, 34 + vx, 32 + vx}, new int[] {22 + vy, 22 + vy, 19 + vy}, 3);
            paintVisorGleam(g, 22 + vx, 13 + vy, 18, 7, millis);

            // Subtle rising cryo breath vapor
            double breath = (millis % 2200L) / 2200.0;
            int bAlpha = (int) (Math.sin(breath * Math.PI) * 110.0);
            g.setColor(rgba(new Color(210, 244, 255), bAlpha));
            g.fill(new Ellipse2D.Double(33 + vx + breath * 8.0, 23 + vy - breath * 7.0, 5.0 + breath * 4.0, 3.5 + breath * 2.5));
        }
    }

    private void paintVanguard(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Flowing asymmetric commander shoulder cape billowing gently
        double capeWave = Math.sin(millis * 0.0055) * 2.4;
        Path2D cape = new Path2D.Double();
        cape.moveTo(15, 25);
        cape.lineTo(44, 25);
        cape.quadTo(53 + capeWave, 38, 52 + capeWave, 55);
        cape.lineTo(25 + capeWave * 0.5, 53);
        cape.quadTo(12, 42, 13, 28);
        cape.closePath();
        g.setPaint(new GradientPaint(16, 26, new Color(0x284e57), 50, 54, new Color(0x13282e)));
        g.fill(cape);
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(cape);

        paintStandardLegs(g, legSwing, armor, new Color(28, 48, 54), accent);

        // Arms with golden commander pauldron on left shoulder
        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        g.setPaint(new GradientPaint(8, 29, armor.brighter(), 18, 46, armor.darker()));
        g.fillRoundRect(9, lArm, 9, 16, 5, 5);
        g.fillRoundRect(46, rArm, 9, 16, 5, 5);
        g.setPaint(new GradientPaint(7, 23, accent, 20, 32, accent.darker()));
        g.fillRoundRect(7, 23, 13, 9, 5, 5);

        // Tactical commander torso
        g.setPaint(new GradientPaint(16, 24, armor.brighter(), 46, 49, armor.darker()));
        g.fillRoundRect(15, 25, 34, 23, 9, 9);

        if (backView) {
            g.setColor(rgba(accent, 185));
            g.setStroke(new BasicStroke(1.8f));
            g.drawPolyline(new int[] {24, 32, 40}, new int[] {32, 37, 32}, 3);
            g.drawPolyline(new int[] {26, 32, 38}, new int[] {38, 42, 38}, 3);
        } else {
            // Golden diagonal command sash + rank chevrons
            g.setColor(accent.darker());
            g.fillPolygon(new int[] {17, 23, 47, 41}, new int[] {26, 26, 47, 47}, 4);
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            g.setColor(core);
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[] {27 + lookX, 32 + lookX, 37 + lookX}, new int[] {34, 38, 34}, 3);
            g.drawPolyline(new int[] {28 + lookX, 32 + lookX, 36 + lookX}, new int[] {39, 42, 39}, 3);
        }

        // Sharp angular commander helmet with prominent golden V-crest fin
        g.setPaint(new GradientPaint(16, 5, armor.brighter(), 46, 30, armor.darker()));
        g.fillRoundRect(16, 5, 32, 26, 11, 11);
        // Golden V-crest on forehead
        g.setColor(accent);
        g.fillPolygon(new int[] {32, 20, 23, 32, 41, 44}, new int[] {9, 1, 8, 12, 8, 1}, 6);

        if (backView) {
            g.setColor(armor.darker().darker());
            g.drawLine(32, 7, 32, 29);
        } else {
            // Hawk-eye dual-angle tactical visor
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(14, 24, 28));
            g.fillPolygon(new int[] {19 + vx, 32 + vx, 45 + vx, 43 + vx, 32 + vx, 21 + vx},
                    new int[] {14 + vy, 16 + vy, 14 + vy, 24 + vy, 26 + vy, 24 + vy}, 6);
            g.setPaint(new GradientPaint(20 + vx, 15 + vy, new Color(0xfff1a8), 42 + vx, 24 + vy, new Color(0xb58624)));
            g.fillPolygon(new int[] {21 + vx, 32 + vx, 43 + vx, 41 + vx, 32 + vx, 23 + vx},
                    new int[] {16 + vy, 18 + vy, 16 + vy, 22 + vy, 24 + vy, 22 + vy}, 6);
            paintVisorGleam(g, 22 + vx, 16 + vy, 18, 7, millis);
        }
    }

    // =========================================================================
    // PREMIUM / VIP TIER SKINS (6 RADICALLY DISTINCT SILHOUETTES + VIP VFX)
    // =========================================================================

    private void paintBiomed(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Translucent glass bio-containment mutagen tank peeking behind shoulders
        double slosh = Math.sin(millis * 0.006) * 2.0;
        g.setColor(new Color(12, 38, 28, 200));
        g.fillRoundRect(10, 18, 44, 28, 14, 14);
        g.setPaint(new GradientPaint(12, 24, new Color(0x4aff8c, false), 12, 45, new Color(0x0c6b3a)));
        g.fillRoundRect(12, 26 + (int) slosh, 40, 18 - (int) slosh, 10, 10);
        // Rising bubbles inside glass bio-tank
        g.setColor(rgba(new Color(0xccffdc), 185));
        for (int i = 0; i < 4; i++) {
            double bf = ((millis * 0.0012) + i * 0.27) % 1.0;
            double bx = 16 + i * 10 + Math.sin(bf * 6.0) * 1.5;
            double by = 42 - bf * 16.0;
            g.fill(new Ellipse2D.Double(bx, by, 3.0, 3.0));
        }
        g.setColor(rgba(accent, 145));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(10, 18, 44, 28, 14, 14);

        paintStandardLegs(g, legSwing, armor, new Color(16, 44, 34), accent);

        // Hazmat armored arms with glowing emerald wrist cuffs
        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        g.setPaint(new GradientPaint(8, 29, armor.brighter(), 18, 47, armor.darker()));
        g.fillRoundRect(8, lArm, 10, 17, 5, 5);
        g.fillRoundRect(46, rArm, 10, 17, 5, 5);
        g.setColor(accent);
        g.fillRoundRect(8, lArm + 11, 10, 3, 2, 2);
        g.fillRoundRect(46, rArm + 11, 10, 3, 2, 2);

        // Bio-alchemist coat torso
        g.setPaint(new GradientPaint(16, 25, new Color(0x2f7d5b), 46, 50, new Color(0x113626)));
        g.fillPolygon(new int[] {15, 49, 52, 12}, new int[] {26, 26, 49, 49}, 4);
        g.setColor(rgba(accent, 130));
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(32, 27, 32, 48);

        if (backView) {
            // Full view of glowing mutagen canister on back
            g.setColor(new Color(14, 48, 34));
            g.fillRoundRect(19, 25, 26, 22, 8, 8);
            g.setColor(accent);
            g.fillRoundRect(22, 28, 20, 16, 6, 6);
            g.setColor(new Color(0xd8ffe6));
            g.fillOval(26, 33, 4, 4);
            g.fillOval(34, 36, 3, 3);
        } else {
            // Glowing bio-hazard core + pressurized tubes curving from mask to chest
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.008);
            radialGlow(g, 32 + lookX, 37, 9.0, rgba(core, 150 + (int) (80 * pulse)), rgba(core, 0));
            g.setColor(new Color(10, 34, 24));
            g.fillOval(26 + lookX, 31, 12, 12);
            g.setColor(core);
            g.fillOval(29 + lookX, 34, 6, 6);
            // Bio-tubes looping from neck to shoulders
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(rgba(accent, 210));
            Path2D leftTube = new Path2D.Double();
            leftTube.moveTo(22, 25);
            leftTube.quadTo(15, 32, 25 + lookX, 37);
            g.draw(leftTube);
            Path2D rightTube = new Path2D.Double();
            rightTube.moveTo(42, 25);
            rightTube.quadTo(49, 32, 39 + lookX, 37);
            g.draw(rightTube);
        }

        // Pointed Sci-Fi Plague-Doctor Hood + Beak Respirator Mask!
        Path2D hood = new Path2D.Double();
        hood.moveTo(32, 1);
        hood.curveTo(48, 4, 52, 18, 47, 30);
        hood.lineTo(17, 30);
        hood.curveTo(12, 18, 16, 4, 32, 1);
        hood.closePath();
        g.setPaint(new GradientPaint(16, 3, new Color(0x30855f), 48, 30, new Color(0x103324)));
        g.fill(hood);
        g.setColor(rgba(accent, 140));
        g.setStroke(new BasicStroke(1.3f));
        g.draw(hood);

        if (backView) {
            g.setColor(new Color(0x123b28));
            g.drawLine(32, 3, 32, 29);
            g.setColor(accent);
            g.fillOval(29, 13, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            // Dark recessed hood face
            g.setColor(new Color(8, 22, 16));
            g.fillOval(19 + vx, 10 + vy, 26, 18);
            // Twin glowing toxic-emerald alchemist goggle lenses
            radialGlow(g, 26 + vx, 16 + vy, 6.5, rgba(accent, 195), rgba(accent, 0));
            radialGlow(g, 38 + vx, 16 + vy, 6.5, rgba(accent, 195), rgba(accent, 0));
            g.setColor(new Color(0xd6ffe2));
            g.fillOval(23 + vx, 13 + vy, 6, 6);
            g.fillOval(35 + vx, 13 + vy, 6, 6);
            // Curved metallic plague-respirator beak pointing forward-down!
            Path2D beak = new Path2D.Double();
            beak.moveTo(27 + vx, 19 + vy);
            beak.lineTo(37 + vx, 19 + vy);
            beak.lineTo(32 + vx * 2, 31 + vy);
            beak.closePath();
            g.setPaint(new GradientPaint(27 + vx, 19 + vy, new Color(0x52b886), 34 + vx, 31 + vy, new Color(0x16422f)));
            g.fill(beak);
            g.setColor(accent);
            g.setStroke(new BasicStroke(1.1f));
            g.draw(beak);
            g.fillOval(30 + vx + lookX, 23 + vy, 4, 2);
        }
    }

    private void paintCyberPrism(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        Color p1 = prismColor(millis, 0.0);
        Color p2 = prismColor(millis, 0.35);
        Color p3 = prismColor(millis, 0.68);
        double floatShift = Math.sin(millis * 0.007) * 2.2;

        // Detached floating holographic shoulder blades hovering beside body!
        g.setPaint(new GradientPaint(1, 20, p1, 11, 42, p2));
        g.fillPolygon(new int[] {3, 11, 9, 1},
                new int[] {24 + (int) floatShift, 20 + (int) floatShift, 38 + (int) floatShift, 34 + (int) floatShift}, 4);
        g.setPaint(new GradientPaint(53, 20, p2, 63, 42, p3));
        g.fillPolygon(new int[] {61, 53, 55, 63},
                new int[] {24 - (int) floatShift, 20 - (int) floatShift, 38 - (int) floatShift, 34 - (int) floatShift}, 4);

        // Sleek carbon-indigo angular legs with neon prism strips
        int lLeg = 44 + (int) Math.round(legSwing);
        int rLeg = 44 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(19, 43, new Color(0x3a2a70), 30, 58, new Color(0x181038)));
        g.fillPolygon(new int[] {20, 30, 28, 18}, new int[] {lLeg, lLeg, lLeg + 15, lLeg + 15}, 4);
        g.fillPolygon(new int[] {34, 44, 46, 36}, new int[] {rLeg, rLeg, rLeg + 15, rLeg + 15}, 4);
        g.setColor(p1);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(24, lLeg + 2, 23, lLeg + 13);
        g.drawLine(40, rLeg + 2, 41, rLeg + 13);

        // Sleek cyber-ninja arms
        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        g.setColor(new Color(0x281c54));
        g.fillRoundRect(11, lArm, 8, 15, 4, 4);
        g.fillRoundRect(45, rArm, 8, 15, 4, 4);
        g.setColor(p2);
        g.drawLine(14, lArm + 2, 14, lArm + 13);
        g.drawLine(50, rArm + 2, 50, rArm + 13);

        // Sharp faceted diamond-cut cyber torso
        int[] tx = {16, 32, 48, 44, 32, 20};
        int[] ty = {26, 23, 26, 46, 50, 46};
        g.setPaint(new GradientPaint(18, 24, new Color(0x5d3db0), 46, 50, new Color(0x1f1447)));
        g.fillPolygon(tx, ty, 6);
        g.setColor(rgba(p1, 185));
        g.setStroke(new BasicStroke(1.2f));
        g.drawPolygon(tx, ty, 6);

        if (backView) {
            g.setColor(p2);
            drawDiamond(g, 32, 36, 7.0, 9.0);
        } else {
            // Faceted glowing prism crystal core on chest
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : p1;
            radialGlow(g, 32 + lookX, 36, 9.0, rgba(core, 190), rgba(p2, 0));
            g.setColor(core);
            drawDiamond(g, 32 + lookX, 36, 6.0, 8.0);
            g.setColor(Color.WHITE);
            drawDiamond(g, 32 + lookX, 36, 2.5, 4.0);
        }

        // Twin tall cyber-mecha / kitsune ears rising from helmet!
        g.setPaint(new GradientPaint(16, 0, p1, 24, 14, new Color(0x3a2475)));
        g.fillPolygon(new int[] {19, 13, 25}, new int[] {13, -2, 8}, 3);
        g.setPaint(new GradientPaint(48, 0, p2, 40, 14, new Color(0x3a2475)));
        g.fillPolygon(new int[] {45, 51, 39}, new int[] {13, -2, 8}, 3);
        g.setColor(Color.WHITE);
        g.drawLine(14, 0, 21, 10);
        g.drawLine(50, 0, 43, 10);

        // Polygonal faceted crystal cyber helmet
        int[] hx = {32, 46, 49, 43, 32, 21, 15, 18};
        int[] hy = {4, 8, 18, 28, 31, 28, 18, 8};
        g.setPaint(new GradientPaint(18, 5, new Color(0x6e4cc9), 46, 30, new Color(0x21154a)));
        g.fillPolygon(hx, hy, 8);
        g.setColor(rgba(p1, 210));
        g.setStroke(new BasicStroke(1.2f));
        g.drawPolygon(hx, hy, 8);

        if (backView) {
            g.setColor(p1);
            g.drawLine(32, 5, 32, 29);
        } else {
            // Wide neon LED cyber-visor with rainbow spectrum gradient
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            int[] visX = {18 + vx, 32 + vx, 46 + vx, 43 + vx, 32 + vx, 21 + vx};
            int[] visY = {14 + vy, 12 + vy, 14 + vy, 23 + vy, 25 + vy, 23 + vy};
            g.setColor(new Color(10, 12, 26));
            g.fillPolygon(visX, visY, 6);
            g.setPaint(new GradientPaint(20 + vx, 14 + vy, p1, 44 + vx, 22 + vy, p2));
            g.fillPolygon(new int[] {20 + vx, 32 + vx, 44 + vx, 41 + vx, 32 + vx, 23 + vx},
                    new int[] {16 + vy, 14 + vy, 16 + vy, 21 + vy, 23 + vy, 21 + vy}, 6);
            // Scrolling neon scanline pixel glint
            double scan = ((millis % 1500L) / 1500.0);
            int sx = 21 + vx + (int) Math.round(scan * 20.0);
            g.setColor(new Color(255, 255, 255, 230));
            g.fillRect(sx, 15 + vy, 3, 7);
        }
    }

    private void paintSolarFlare(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Living fiery plasma cape billowing behind the Solar Knight
        double flameWave = Math.sin(millis * 0.011) * 3.0;
        Path2D fireCape = new Path2D.Double();
        fireCape.moveTo(13, 25);
        fireCape.lineTo(51, 25);
        fireCape.quadTo(59 + flameWave, 38, 53 - flameWave, 55);
        fireCape.lineTo(42, 48);
        fireCape.lineTo(32 + flameWave * 0.6, 58);
        fireCape.lineTo(22, 48);
        fireCape.lineTo(11 + flameWave, 55);
        fireCape.quadTo(5 - flameWave, 38, 13, 25);
        fireCape.closePath();
        g.setPaint(new GradientPaint(32, 25, new Color(0xffe169, false), 32, 57, new Color(0xc92008)));
        g.fill(fireCape);

        // Volcanic armored greaves
        int lLeg = 43 + (int) Math.round(legSwing);
        int rLeg = 43 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(17, 43, new Color(0x8c2814), 30, 58, new Color(0x360d08)));
        g.fillRoundRect(17, lLeg, 13, 16, 4, 4);
        g.fillRoundRect(34, rLeg, 13, 16, 4, 4);
        g.setColor(new Color(0xffc94d));
        g.fillRect(19, lLeg + 3, 9, 2);
        g.fillRect(36, rLeg + 3, 9, 2);

        // Arms + blazing spiked flame pauldrons
        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        g.setPaint(new GradientPaint(7, 29, new Color(0xa33217), 17, 47, new Color(0x451109)));
        g.fillRoundRect(8, lArm, 10, 16, 4, 4);
        g.fillRoundRect(46, rArm, 10, 16, 4, 4);
        // Spiked flame-winged shoulder plates
        g.setPaint(new GradientPaint(3, 19, new Color(0xffda5c), 18, 33, new Color(0xc73010)));
        g.fillPolygon(new int[] {18, 3, 9, 6, 17}, new int[] {24, 18, 27, 34, 33}, 5);
        g.fillPolygon(new int[] {46, 61, 55, 58, 47}, new int[] {24, 18, 27, 34, 33}, 5);

        // Forged obsidian-crimson chest armor with glowing magma cracks
        g.setPaint(new GradientPaint(16, 24, new Color(0x9c2d14), 48, 49, new Color(0x3a0f08)));
        g.fillRoundRect(15, 25, 34, 24, 8, 8);
        g.setColor(new Color(0xffb833, false));
        g.setStroke(new BasicStroke(1.3f));
        g.drawLine(18, 29, 26, 35);
        g.drawLine(46, 29, 38, 35);
        g.drawLine(20, 44, 27, 39);
        g.drawLine(44, 44, 37, 39);

        if (backView) {
            radialGlow(g, 32, 36, 10.0, new Color(0xfff1a6), rgba(new Color(0xff4e12), 0));
            g.setColor(new Color(0xffe066));
            drawStar(g, 32, 36, 7.0, 2.5, 6, millis * 0.004);
        } else {
            // Blazing solar furnace core in chest
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : new Color(0xfff2a6);
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.009);
            radialGlow(g, 32 + lookX, 36, 10.5 + pulse * 2.5, rgba(core, 235), rgba(new Color(0xff420a), 0));
            g.setColor(Color.WHITE);
            g.fillOval(29 + lookX, 33, 6, 6);
        }

        // Blazing 7-Spike Radiant Sunburst Crown radiating off the helmet!
        double crownPulse = Math.sin(millis * 0.008) * 1.4;
        g.setPaint(new GradientPaint(32, -5, new Color(0xfff6b8), 32, 16, new Color(0xff5a12)));
        for (int i = -3; i <= 3; i++) {
            double ang = -Math.PI * 0.5 + i * 0.34;
            double len = (i == 0 ? 18.0 : (Math.abs(i) == 1 ? 15.5 : 13.0)) + crownPulse;
            double bx = 32 + Math.cos(ang) * 9.0;
            double by = 13 + Math.sin(ang) * 8.0;
            double tx = 32 + Math.cos(ang) * (9.0 + len);
            double ty = 13 + Math.sin(ang) * (8.0 + len);
            double px = -Math.sin(ang) * 2.8;
            double py = Math.cos(ang) * 2.8;
            Path2D spike = new Path2D.Double();
            spike.moveTo(bx + px, by + py);
            spike.lineTo(tx, ty);
            spike.lineTo(bx - px, by - py);
            spike.closePath();
            g.fill(spike);
        }

        // Solar Knight armored helm
        g.setPaint(new GradientPaint(18, 5, new Color(0xc74018), 46, 30, new Color(0x451208)));
        g.fillPolygon(new int[] {20, 44, 48, 44, 32, 20, 16}, new int[] {6, 6, 15, 28, 32, 28, 15}, 7);
        g.setColor(new Color(0xffcc52));
        g.setStroke(new BasicStroke(1.3f));
        g.drawPolygon(new int[] {20, 44, 48, 44, 32, 20, 16}, new int[] {6, 6, 15, 28, 32, 28, 15}, 7);

        if (backView) {
            g.setColor(new Color(0xffc94d));
            g.fillRect(30, 8, 4, 18);
        } else {
            // Molten golden T-visor with incandescent glowing white-hot eyes!
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(28, 8, 4));
            g.fillRect(19 + vx, 14 + vy, 26, 6);
            g.fillRect(29 + vx, 16 + vy, 6, 13);
            g.setColor(new Color(0xffa824));
            g.fillRect(21 + vx, 15 + vy, 22, 4);
            g.fillRect(30 + vx, 17 + vy, 4, 10);
            // Blazing white-hot eyes
            g.setColor(Color.WHITE);
            g.fillOval(23 + vx, 15 + vy, 5, 3);
            g.fillOval(36 + vx, 15 + vy, 5, 3);
        }
    }

    private void paintVoidWalker(Graphics2D g, long millis, int lookX, int lookY,
            boolean backView, boolean lowVital) {
        // NO clunky boots — Levitating Dimensional Shadow Wraith with floating tattered cloak!
        double t = millis * 0.006;
        double w1 = Math.sin(t) * 3.0;
        double w2 = Math.cos(t * 1.3) * 2.5;

        // Flowing shadowy void-cloak tapering into ghostly energy tendrils
        Path2D cloak = new Path2D.Double();
        cloak.moveTo(14, 24);
        cloak.lineTo(50, 24);
        cloak.quadTo(56, 38, 49 + w1, 53);
        cloak.lineTo(42, 46 + w2);
        cloak.lineTo(37 - w2, 56);
        cloak.lineTo(32, 49 + w1 * 0.5);
        cloak.lineTo(26 + w2, 56);
        cloak.lineTo(22, 46 - w2);
        cloak.lineTo(15 - w1, 53);
        cloak.quadTo(8, 38, 14, 24);
        cloak.closePath();
        g.setPaint(new GradientPaint(32, 22, new Color(0x3a2373), 32, 56, new Color(0x0c061f)));
        g.fill(cloak);
        g.setColor(rgba(accent, 170));
        g.setStroke(new BasicStroke(1.3f));
        g.draw(cloak);

        // Spectral floating shadowy sleeves / arms
        Path2D lSleeve = new Path2D.Double();
        lSleeve.moveTo(15, 27);
        lSleeve.lineTo(6, 38 + w1 * 0.5);
        lSleeve.lineTo(13, 44);
        lSleeve.lineTo(19, 34);
        lSleeve.closePath();
        g.setColor(new Color(0x281754));
        g.fill(lSleeve);
        Path2D rSleeve = new Path2D.Double();
        rSleeve.moveTo(49, 27);
        rSleeve.lineTo(58, 38 - w1 * 0.5);
        rSleeve.lineTo(51, 44);
        rSleeve.lineTo(45, 34);
        rSleeve.closePath();
        g.fill(rSleeve);
        // Glowing floating void hands
        radialGlow(g, 8, 40 + w1 * 0.5, 4.5, rgba(accent, 210), rgba(accent, 0));
        radialGlow(g, 56, 40 - w1 * 0.5, 4.5, rgba(accent, 210), rgba(accent, 0));

        if (!backView) {
            // Miniature Black-Hole Singularity Vortex in chest!
            Color rim = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            radialGlow(g, 32 + lookX, 36, 11.0, rgba(rim, 220), rgba(new Color(0x5218cc), 0));
            g.setColor(new Color(5, 2, 12));
            g.fillOval(28 + lookX, 32, 8, 8);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.2f));
            g.drawOval(28 + lookX, 32, 8, 8);
        } else {
            // Glowing void rune on back of cloak
            g.setColor(rgba(accent, 200));
            drawDiamond(g, 32, 36, 5.5, 9.0);
        }

        // Deep sharp-peaked Abyssal Wraith Hood!
        Path2D hood = new Path2D.Double();
        hood.moveTo(32, -1);
        hood.curveTo(49, 6, 53, 21, 48, 31);
        hood.lineTo(32, 29);
        hood.lineTo(16, 31);
        hood.curveTo(11, 21, 15, 6, 32, -1);
        hood.closePath();
        g.setPaint(new GradientPaint(18, 2, new Color(0x492a8f), 46, 31, new Color(0x13092b)));
        g.fill(hood);
        g.setColor(rgba(accent, 200));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(hood);

        if (backView) {
            g.setColor(rgba(accent, 145));
            g.drawLine(32, 1, 32, 28);
        } else {
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            // Pitch-black abyssal face void inside hood
            g.setColor(new Color(5, 2, 14));
            g.fillOval(19 + vx, 9 + vy, 26, 20);
            // Twin piercing glowing amethyst-white phantom eyes + third mystic rune dot!
            radialGlow(g, 26 + vx, 18 + vy, 6.0, rgba(accent, 230), rgba(accent, 0));
            radialGlow(g, 38 + vx, 18 + vy, 6.0, rgba(accent, 230), rgba(accent, 0));
            g.setColor(Color.WHITE);
            g.fillPolygon(new int[] {23 + vx, 29 + vx, 27 + vx, 24 + vx},
                    new int[] {16 + vy, 18 + vy, 20 + vy, 19 + vy}, 4);
            g.fillPolygon(new int[] {41 + vx, 35 + vx, 37 + vx, 40 + vx},
                    new int[] {16 + vy, 18 + vy, 20 + vy, 19 + vy}, 4);
            // Mystic brow diamond rune
            g.setColor(new Color(0xf0c9ff));
            drawDiamond(g, 32 + vx, 12 + vy, 2.2, 3.2);
        }
    }

    private void paintCelestial(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        // Flowing royal starry nebula cape shimmering with twinkling stars
        double capeWave = Math.sin(millis * 0.0045) * 2.0;
        Path2D cape = new Path2D.Double();
        cape.moveTo(15, 25);
        cape.lineTo(49, 25);
        cape.quadTo(56 + capeWave, 41, 52 + capeWave, 56);
        cape.lineTo(12 - capeWave, 56);
        cape.quadTo(8 - capeWave, 41, 15, 25);
        cape.closePath();
        g.setPaint(new GradientPaint(32, 25, new Color(0x16385c), 32, 56, new Color(0x09162e)));
        g.fill(cape);
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(cape);
        // Tiny twinkling stars on cape hem
        g.setColor(new Color(0xfff6c7));
        g.fillOval(18, 49, 2, 2);
        g.fillOval(45, 50, 2, 2);
        g.fillOval(31, 52, 2, 2);

        paintStandardLegs(g, legSwing * 0.7, new Color(0x1f5275), new Color(0x112a42), accent);

        // Regal arms with golden filigree pauldrons
        int lArm = 30 - (int) Math.round(legSwing * 0.6);
        int rArm = 30 + (int) Math.round(legSwing * 0.6);
        g.setPaint(new GradientPaint(8, 29, new Color(0x28678f), 18, 46, new Color(0x112f47)));
        g.fillRoundRect(9, lArm, 9, 16, 5, 5);
        g.fillRoundRect(46, rArm, 9, 16, 5, 5);
        // Ornate gold shoulder wings
        g.setPaint(new GradientPaint(6, 22, new Color(0xfff0a3), 19, 31, new Color(0xc48b20)));
        g.fillPolygon(new int[] {18, 7, 10, 18}, new int[] {24, 21, 31, 31}, 4);
        g.fillPolygon(new int[] {46, 57, 54, 46}, new int[] {24, 21, 31, 31}, 4);

        // Imperial sapphire & gold cuirass
        g.setPaint(new GradientPaint(16, 24, new Color(0x276b94), 48, 49, new Color(0x102d45)));
        g.fillRoundRect(15, 25, 34, 24, 10, 10);
        g.setColor(accent);
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(16, 26, 32, 22, 9, 9);

        if (backView) {
            g.setColor(accent);
            drawStar(g, 32, 36, 7.5, 2.5, 4, 0.0);
        } else {
            // Blazing golden star-heart emblem
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            radialGlow(g, 32 + lookX, 36, 9.5, rgba(core, 210), rgba(new Color(0x52c8ff), 0));
            g.setColor(Color.WHITE);
            drawStar(g, 32 + lookX, 36, 6.5, 2.0, 4, 0.0);
        }

        // Floating Radiant Golden Halo hovering serenely above the head!
        double haloBob = Math.sin(millis * 0.006) * 1.1;
        radialGlow(g, 32, 1 + haloBob, 14.0, rgba(accent, 130), rgba(accent, 0));
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(new Color(0xfff4ad));
        g.draw(new Ellipse2D.Double(19, -2.5 + haloBob, 26, 6.5));
        g.setStroke(new BasicStroke(1.0f));
        g.setColor(Color.WHITE);
        g.draw(new Ellipse2D.Double(21, -1.7 + haloBob, 22, 4.8));

        // Sleek celestial crown-helmet
        g.setPaint(new GradientPaint(18, 5, new Color(0x2b75a1), 46, 30, new Color(0x112d47)));
        g.fillRoundRect(16, 5, 32, 26, 14, 14);
        // Ornate winged golden circlet crown
        g.setPaint(new GradientPaint(20, 3, new Color(0xfff3ab), 44, 13, new Color(0xc78f24)));
        g.fillPolygon(new int[] {16, 22, 26, 32, 38, 42, 48, 45, 32, 19},
                new int[] {13, 4, 9, 1, 9, 4, 13, 15, 11, 15}, 10);

        if (backView) {
            g.setColor(accent);
            g.fillOval(29, 16, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            g.setColor(new Color(10, 22, 38));
            g.fillRoundRect(19 + vx, 13 + vy, 26, 14, 8, 8);
            g.setPaint(new GradientPaint(21 + vx, 14 + vy, new Color(0xfff4b8), 43 + vx, 25 + vy, new Color(0x3ba8db)));
            g.fillRoundRect(21 + vx, 15 + vy, 22, 10, 6, 6);
            // Shimmering 4-point star glimmer right on the visor
            g.setColor(Color.WHITE);
            drawStar(g, 32 + vx, 20 + vy, 4.8, 1.3, 4, millis * 0.0025);
        }
    }

    private void paintOmegaPhantom(Graphics2D g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        Color magenta = new Color(0xff38b8);
        double bladeBob = Math.sin(millis * 0.008) * 2.0;

        // Floating razor-sharp antimatter scythe-fins behind shoulders!
        g.setPaint(new GradientPaint(1, 14, accent, 15, 36, magenta));
        g.fillPolygon(new int[] {16, 0, 7, 1, 16},
                new int[] {24, 12 + (int) bladeBob, 25, 35 + (int) bladeBob, 33}, 5);
        g.fillPolygon(new int[] {48, 64, 57, 63, 48},
                new int[] {24, 12 - (int) bladeBob, 25, 35 - (int) bladeBob, 33}, 5);

        // Obsidian predator legs with glowing mint/magenta energy veins
        int lLeg = 43 + (int) Math.round(legSwing);
        int rLeg = 43 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(18, 43, new Color(0x462366), 30, 58, new Color(0x160a24)));
        g.fillPolygon(new int[] {18, 30, 28, 17}, new int[] {lLeg, lLeg, lLeg + 16, lLeg + 16}, 4);
        g.fillPolygon(new int[] {34, 46, 47, 36}, new int[] {rLeg, rLeg, rLeg + 16, rLeg + 16}, 4);
        g.setColor(accent);
        g.drawLine(23, lLeg + 2, 22, lLeg + 14);
        g.setColor(magenta);
        g.drawLine(41, rLeg + 2, 42, rLeg + 14);

        // Armored cyber-reaper arms with glowing energy claws
        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        g.setPaint(new GradientPaint(8, 28, new Color(0x4f2775), 18, 46, new Color(0x1a0b29)));
        g.fillRoundRect(9, lArm, 9, 16, 4, 4);
        g.fillRoundRect(46, rArm, 9, 16, 4, 4);
        g.setColor(accent);
        g.fillPolygon(new int[] {10, 13, 17}, new int[] {lArm + 15, lArm + 21, lArm + 15}, 3);
        g.fillPolygon(new int[] {47, 51, 54}, new int[] {rArm + 15, rArm + 21, rArm + 15}, 3);

        // Sharp angular obsidian chest armor
        int[] tx = {14, 32, 50, 45, 32, 19};
        int[] ty = {25, 22, 25, 47, 50, 47};
        g.setPaint(new GradientPaint(16, 23, new Color(0x522878), 48, 50, new Color(0x140821)));
        g.fillPolygon(tx, ty, 6);
        g.setColor(rgba(accent, 180));
        g.setStroke(new BasicStroke(1.2f));
        g.drawPolygon(tx, ty, 6);

        if (backView) {
            // Antimatter spine reactor on back
            radialGlow(g, 32, 36, 10.0, rgba(magenta, 195), rgba(accent, 0));
            g.setColor(accent);
            g.fillRect(30, 27, 4, 18);
            g.setColor(Color.WHITE);
            drawDiamond(g, 32, 36, 4.0, 5.5);
        } else {
            // Unstable Dual-Polarity Antimatter Reactor Core
            Color core = lowVital && ((millis / 240L) % 2 == 0) ? Theme.RED : accent;
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.011);
            radialGlow(g, 32 + lookX, 36, 11.0 + pulse * 2.0, rgba(core, 220), rgba(magenta, 0));
            g.setColor(magenta);
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(26 + lookX, 30, 12, 12);
            g.setColor(core);
            drawDiamond(g, 32 + lookX, 36, 5.0, 5.0);
            g.setColor(Color.WHITE);
            g.fillOval(30 + lookX, 34, 4, 4);
        }

        // Swept-back Twin Curved Cyber-Oni / Reaper Horns!
        g.setPaint(new GradientPaint(14, -3, accent, 24, 14, new Color(0x2a1242)));
        g.fillPolygon(new int[] {21, 10, 15, 26}, new int[] {12, -3, 10, 9}, 4);
        g.setPaint(new GradientPaint(50, -3, magenta, 40, 14, new Color(0x2a1242)));
        g.fillPolygon(new int[] {43, 54, 49, 38}, new int[] {12, -3, 10, 9}, 4);

        // Angular obsidian predator helmet
        int[] hx = {32, 45, 49, 44, 32, 20, 15, 19};
        int[] hy = {4, 7, 17, 29, 33, 29, 17, 7};
        g.setPaint(new GradientPaint(18, 5, new Color(0x592c82), 46, 32, new Color(0x160924)));
        g.fillPolygon(hx, hy, 8);
        g.setColor(rgba(accent, 190));
        g.setStroke(new BasicStroke(1.2f));
        g.drawPolygon(hx, hy, 8);

        if (backView) {
            g.setColor(magenta);
            g.fillRect(30, 8, 4, 19);
        } else {
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            // Dark reaper faceplate + fierce glowing neon-mint predator slit eyes + cyber jaw grille
            g.setColor(new Color(8, 4, 14));
            g.fillPolygon(new int[] {18 + vx, 46 + vx, 42 + vx, 32 + vx, 22 + vx},
                    new int[] {14 + vy, 14 + vy, 27 + vy, 30 + vy, 27 + vy}, 5);
            // Fierce glowing neon-mint predator eyes
            radialGlow(g, 25 + vx, 18 + vy, 5.5, rgba(accent, 235), rgba(accent, 0));
            radialGlow(g, 39 + vx, 18 + vy, 5.5, rgba(accent, 235), rgba(accent, 0));
            g.setColor(new Color(0xd9fff8));
            g.fillPolygon(new int[] {21 + vx, 29 + vx, 28 + vx, 22 + vx},
                    new int[] {16 + vy, 19 + vy, 21 + vy, 19 + vy}, 4);
            g.fillPolygon(new int[] {43 + vx, 35 + vx, 36 + vx, 42 + vx},
                    new int[] {16 + vy, 19 + vy, 21 + vy, 19 + vy}, 4);
            // Glowing magenta cyber jaw grille teeth
            g.setColor(rgba(magenta, 210));
            g.fillRect(26 + vx, 24 + vy, 2, 3);
            g.fillRect(31 + vx, 25 + vy, 2, 3);
            g.fillRect(36 + vx, 24 + vy, 2, 3);
        }
    }

    private void paintOmegaEcho(Graphics2D g, double dx, double dy, Color color, int alpha) {
        Graphics2D e = (Graphics2D) g.create();
        e.translate(dx, dy);
        e.setColor(rgba(color, alpha));
        e.fillPolygon(new int[] {14, 32, 50, 45, 32, 19}, new int[] {25, 22, 25, 47, 50, 47}, 6);
        e.fillPolygon(new int[] {32, 45, 49, 44, 32, 20, 15, 19}, new int[] {4, 7, 17, 29, 33, 29, 17, 7}, 8);
        e.fillPolygon(new int[] {21, 10, 15, 26}, new int[] {12, -3, 10, 9}, 4);
        e.fillPolygon(new int[] {43, 54, 49, 38}, new int[] {12, -3, 10, 9}, 4);
        e.dispose();
    }

    // =========================================================================
    // PREMIUM BACKDROP & FOREGROUND VIP VFX (UNIQUE PER PREMIUM SKIN!)
    // =========================================================================

    private void paintPremiumBackdrop(Graphics2D g, double phase, long millis, double bobY) {
        double pulse = 0.5 + 0.5 * Math.sin(phase * 2.0);
        double cy = 32.0 + bobY * 0.4;

        switch (this) {
            case BIOMED -> {
                // Soft emerald bioluminescent radial field
                radialGlow(g, 32, cy, 34.0, rgba(accent, 75 + (int) (40 * pulse)), rgba(accent, 0));
                // Rotating hexagonal bio-containment ring
                Graphics2D hr = (Graphics2D) g.create();
                hr.translate(32, cy);
                hr.rotate(phase * 0.5);
                hr.setStroke(new BasicStroke(1.3f));
                hr.setColor(rgba(accent, 115));
                Path2D hex = new Path2D.Double();
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3.0;
                    double hx = Math.cos(a) * 29.0;
                    double hy = Math.sin(a) * 29.0;
                    if (i == 0) hex.moveTo(hx, hy);
                    else hex.lineTo(hx, hy);
                }
                hex.closePath();
                hr.draw(hex);
                hr.dispose();

                // Rotating Double-Helix DNA energy strands weaving behind the suit
                Path2D strandA = new Path2D.Double();
                Path2D strandB = new Path2D.Double();
                for (int i = 0; i <= 18; i++) {
                    double frac = i / 18.0;
                    double y = 4.0 + frac * 56.0;
                    double ang = frac * Math.PI * 3.0 + phase * 2.0;
                    double xa = 32.0 + Math.sin(ang) * 24.0;
                    double xb = 32.0 - Math.sin(ang) * 24.0;
                    if (i == 0) {
                        strandA.moveTo(xa, y);
                        strandB.moveTo(xb, y);
                    } else {
                        strandA.lineTo(xa, y);
                        strandB.lineTo(xb, y);
                    }
                    if (i % 3 == 0 && i > 0 && i < 18) {
                        g.setStroke(new BasicStroke(1.0f));
                        g.setColor(rgba(new Color(0x9bffc2), 95));
                        g.drawLine((int) xa, (int) y, (int) xb, (int) y);
                    }
                }
                g.setStroke(new BasicStroke(1.6f));
                g.setColor(rgba(accent, 145));
                g.draw(strandA);
                g.setColor(rgba(new Color(0x2bffb8), 125));
                g.draw(strandB);
            }
            case CYBER_PRISM -> {
                Color p1 = prismColor(millis, 0.0);
                Color p2 = prismColor(millis, 0.33);
                Color p3 = prismColor(millis, 0.66);
                radialGlow(g, 32, cy, 35.0, rgba(p1, 75), rgba(p2, 0));

                // Rotating 3D wireframe octahedron / geodesic prism light mesh!
                double[][] verts = new double[6][2];
                for (int i = 0; i < 4; i++) {
                    double a = phase + i * Math.PI * 0.5;
                    verts[i][0] = 32.0 + Math.cos(a) * 31.0;
                    verts[i][1] = cy + Math.sin(a) * 14.0;
                }
                verts[4][0] = 32.0;
                verts[4][1] = cy - 30.0;
                verts[5][0] = 32.0;
                verts[5][1] = cy + 30.0;

                g.setStroke(new BasicStroke(1.25f));
                for (int i = 0; i < 4; i++) {
                    int next = (i + 1) % 4;
                    g.setColor(rgba(i % 2 == 0 ? p1 : p2, 165));
                    g.drawLine((int) verts[i][0], (int) verts[i][1], (int) verts[next][0], (int) verts[next][1]);
                    g.setColor(rgba(p2, 130));
                    g.drawLine((int) verts[i][0], (int) verts[i][1], (int) verts[4][0], (int) verts[4][1]);
                    g.setColor(rgba(p3, 130));
                    g.drawLine((int) verts[i][0], (int) verts[i][1], (int) verts[5][0], (int) verts[5][1]);
                }
                // Flashing diagonal laser refraction beam
                double beam = Math.sin(phase * 3.0);
                if (beam > 0.2) {
                    g.setStroke(new BasicStroke(1.6f));
                    g.setColor(rgba(p1, (int) (130 * beam)));
                    g.drawLine(4, (int) (cy + 16), 60, (int) (cy - 18));
                    g.setColor(rgba(p3, (int) (110 * beam)));
                    g.drawLine(6, (int) (cy - 14), 58, (int) (cy + 18));
                }
            }
            case SOLAR_FLARE -> {
                // Intense blazing multi-stop sun corona!
                radialGlow(g, 32, cy, 36.0 + pulse * 3.0,
                        rgba(new Color(0xfff4a8), 115 + (int) (40 * pulse)),
                        rgba(new Color(0xff2a00), 0));
                radialGlow(g, 32, cy, 26.0,
                        rgba(new Color(0xff9c2b), 120),
                        rgba(new Color(0xff2a00), 0));

                // Undulating solar prominence plasma loops arching off the sun ring
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 5; i++) {
                    double a = phase * 0.7 + i * (Math.PI * 2.0 / 5.0);
                    double sx = 32.0 + Math.cos(a) * 23.0;
                    double sy = cy + Math.sin(a) * 23.0;
                    double ex = 32.0 + Math.cos(a + 0.55) * 23.0;
                    double ey = cy + Math.sin(a + 0.55) * 23.0;
                    double ctrlR = 32.0 + Math.sin(phase * 3.0 + i) * 4.0;
                    double cx2 = 32.0 + Math.cos(a + 0.27) * ctrlR;
                    double cy2 = cy + Math.sin(a + 0.27) * ctrlR;
                    Path2D loop = new Path2D.Double();
                    loop.moveTo(sx, sy);
                    loop.quadTo(cx2, cy2, ex, ey);
                    g.setColor(rgba(i % 2 == 0 ? new Color(0xffd24c) : new Color(0xff591c), 165));
                    g.draw(loop);
                }
                // Back half of tilted solar orbit ring
                drawTiltedRingHalf(g, 32, cy, 31.0, 12.0, -0.32, 0.0, 180.0, rgba(new Color(0xff9a2e), 140), 1.6f);
            }
            case VOID_WALKER -> {
                // Deep abyssal gravity-well aura
                radialGlow(g, 32, cy, 36.0, rgba(new Color(0x6e24e0), 110 + (int) (40 * pulse)), rgba(accent, 0));
                radialGlow(g, 32, cy, 20.0, rgba(new Color(0x160533), 170), rgba(new Color(0x6e24e0), 0));

                // Back halves of TWO interlocking 3D-tilted Dimensional Rift Rings!
                drawTiltedRingHalf(g, 32, cy, 32.0, 11.5, 0.42, 0.0, 180.0, rgba(accent, 195), 2.1f);
                drawTiltedRingHalf(g, 32, cy, 30.0, 10.5, -0.48, 0.0, 180.0, rgba(new Color(0xff52d9), 165), 1.8f);

                // Jagged spatial rift cracks flickering in the background
                g.setStroke(new BasicStroke(1.3f));
                g.setColor(rgba(new Color(0xe0b3ff), 150));
                drawLightning(g, 3, cy - 16, 15, cy - 4, 3.2, 4, millis / 140L);
                drawLightning(g, 61, cy + 12, 49, cy + 2, 3.2, 4, millis / 140L + 11);
            }
            case CELESTIAL -> {
                // Layered cosmic nebula backdrop (indigo + cyan + gold)
                radialGlow(g, 32, cy, 36.0, rgba(accent, 90 + (int) (35 * pulse)), rgba(new Color(0x2f7cff), 0));
                radialGlow(g, 20, cy - 6, 20.0, rgba(new Color(0x52c8ff), 75), rgba(new Color(0x52c8ff), 0));
                radialGlow(g, 44, cy + 4, 20.0, rgba(accent, 75), rgba(accent, 0));

                // Rotating Golden Celestial Astrolabe / Sacred Circle
                Graphics2D astro = (Graphics2D) g.create();
                astro.translate(32, cy - 2);
                astro.rotate(phase * 0.45);
                astro.setStroke(new BasicStroke(1.1f));
                astro.setColor(rgba(accent, 125));
                astro.drawOval(-25, -25, 50, 50);
                astro.drawOval(-21, -21, 42, 42);
                // 6-point sacred star inscribed in circle
                for (int t = 0; t < 2; t++) {
                    Path2D tri = new Path2D.Double();
                    for (int i = 0; i < 3; i++) {
                        double a = t * Math.PI + i * (Math.PI * 2.0 / 3.0);
                        double px = Math.cos(a) * 23.0;
                        double py = Math.sin(a) * 23.0;
                        if (i == 0) tri.moveTo(px, py);
                        else tri.lineTo(px, py);
                    }
                    tri.closePath();
                    astro.draw(tri);
                }
                astro.dispose();

                // MAGNIFICENT 3-TIERED RADIANT SERAPH WINGS (gently flapping!)
                double flap = Math.sin(millis * 0.005) * 3.2;
                paintSeraphWings(g, cy, flap);
            }
            case OMEGA_PHANTOM -> {
                Color magenta = new Color(0xff38b8);
                // Intense dual-polarity antimatter vortex glow
                radialGlow(g, 32, cy, 37.0, rgba(magenta, 95 + (int) (40 * pulse)), rgba(magenta, 0));
                radialGlow(g, 32, cy, 27.0, rgba(accent, 110 + (int) (35 * pulse)), rgba(accent, 0));

                // Expanding periodic antimatter shockwave ripple
                double wave = (millis % 1800L) / 1800.0;
                double wr = 14.0 + wave * 24.0;
                g.setStroke(new BasicStroke(1.5f));
                g.setColor(rgba(accent, (int) (145 * (1.0 - wave))));
                g.draw(new Ellipse2D.Double(32 - wr, cy - wr, wr * 2.0, wr * 2.0));

                // Back halves of Dual Counter-Rotating Antimatter Rings
                drawTiltedRingHalf(g, 32, cy, 33.0, 12.5, 0.36, 0.0, 180.0, rgba(magenta, 210), 2.3f);
                drawTiltedRingHalf(g, 32, cy, 29.0, 11.0, -0.36, 0.0, 180.0, rgba(accent, 220), 2.1f);
            }
            default -> { }
        }
    }

    private void paintSeraphWings(Graphics2D g, double cy, double flap) {
        for (int side = -1; side <= 1; side += 2) {
            // Tier 1: Top wide radiant pinion
            Path2D topWing = new Path2D.Double();
            topWing.moveTo(32 + side * 12, cy - 5);
            topWing.quadTo(32 + side * 26, cy - 22 - flap, 32 + side * 37, cy - 17 - flap * 1.2);
            topWing.quadTo(32 + side * 29, cy - 6 - flap * 0.4, 32 + side * 14, cy + 1);
            topWing.closePath();
            g.setPaint(new GradientPaint(32 + side * 12, (float) (cy - 6), new Color(0xfff7c2, false),
                    32 + side * 36, (float) (cy - 18), new Color(0x52c8ff)));
            g.fill(topWing);
            g.setColor(rgba(Color.WHITE, 195));
            g.setStroke(new BasicStroke(1.1f));
            g.draw(topWing);

            // Tier 2: Middle luminous feather blade
            Path2D midWing = new Path2D.Double();
            midWing.moveTo(32 + side * 13, cy + 1);
            midWing.quadTo(32 + side * 26, cy - 6 - flap * 0.6, 32 + side * 35, cy - 1 - flap * 0.7);
            midWing.quadTo(32 + side * 26, cy + 7, 32 + side * 14, cy + 7);
            midWing.closePath();
            g.setPaint(new GradientPaint(32 + side * 13, (float) cy, new Color(0xffe27a),
                    32 + side * 34, (float) (cy + 2), new Color(0x63d9ff)));
            g.fill(midWing);

            // Tier 3: Lower graceful golden pinion
            Path2D lowWing = new Path2D.Double();
            lowWing.moveTo(32 + side * 13, cy + 7);
            lowWing.quadTo(32 + side * 23, cy + 9, 32 + side * 30, cy + 15 - flap * 0.4);
            lowWing.quadTo(32 + side * 20, cy + 16, 32 + side * 13, cy + 12);
            lowWing.closePath();
            g.setColor(rgba(new Color(0xffe27a), 205));
            g.fill(lowWing);
        }
    }

    private void paintPremiumOverlay(Graphics2D g, double phase, long millis, double bobY) {
        double cy = 32.0 + bobY * 0.4;

        switch (this) {
            case BIOMED -> {
                // Orbiting glowing hexagonal bio-cells + floating rising emerald spores
                for (int i = 0; i < 3; i++) {
                    double a = phase + i * (Math.PI * 2.0 / 3.0);
                    double ox = 32.0 + Math.cos(a) * 29.0;
                    double oy = cy + Math.sin(a) * 23.0;
                    radialGlow(g, ox, oy, 6.0, rgba(accent, 185), rgba(accent, 0));
                    g.setColor(new Color(0xd2ffe0));
                    drawHex(g, ox, oy, 3.6);
                    g.setColor(new Color(0x0c6638));
                    g.fill(new Ellipse2D.Double(ox - 1.2, oy - 1.2, 2.4, 2.4));
                }
                for (int i = 0; i < 5; i++) {
                    double f = ((millis * 0.00085) + i * 0.21) % 1.0;
                    double sx = 12.0 + i * 10.0 + Math.sin(f * 6.0 + i) * 3.0;
                    double sy = 56.0 - f * 52.0;
                    int al = (int) (Math.sin(f * Math.PI) * 195.0);
                    g.setColor(rgba(accent, al));
                    g.fill(new Ellipse2D.Double(sx - 1.6, sy - 1.6, 3.2, 3.2));
                }
            }
            case CYBER_PRISM -> {
                // 4 orbiting razor-sharp rainbow prism shards with tapered neon trails!
                for (int i = 0; i < 4; i++) {
                    double a = phase * 1.25 + i * (Math.PI * 0.5);
                    Color shardCol = prismColor(millis, i * 0.25);
                    // Ribbon trail
                    for (int s = 1; s <= 4; s++) {
                        double ta = a - s * 0.16;
                        double tx = 32.0 + Math.cos(ta) * 30.0;
                        double ty = cy + Math.sin(ta) * 17.0;
                        g.setColor(rgba(shardCol, 150 - s * 32));
                        double sz = 3.2 - s * 0.55;
                        g.fill(new Ellipse2D.Double(tx - sz, ty - sz, sz * 2.0, sz * 2.0));
                    }
                    double ox = 32.0 + Math.cos(a) * 30.0;
                    double oy = cy + Math.sin(a) * 17.0;
                    radialGlow(g, ox, oy, 6.5, rgba(shardCol, 210), rgba(shardCol, 0));
                    g.setColor(shardCol);
                    drawDiamond(g, ox, oy, 3.6, 5.2);
                    g.setColor(Color.WHITE);
                    drawDiamond(g, ox, oy, 1.5, 2.5);
                }
                // Subtle holographic horizontal glitch scanline flash
                double scanY = ((millis % 1700L) / 1700.0) * 58.0 + 3.0;
                g.setColor(rgba(prismColor(millis, 0.5), 110));
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(8, (int) scanY, 56, (int) scanY);
            }
            case SOLAR_FLARE -> {
                // Front half of tilted solar plasma ring
                drawTiltedRingHalf(g, 32, cy, 31.0, 12.0, -0.32, 180.0, 180.0, rgba(new Color(0xffe169), 185), 1.8f);

                // 3 orbiting blazing plasma fireballs with curved fiery comet tails!
                for (int i = 0; i < 3; i++) {
                    double a = phase * 1.35 + i * (Math.PI * 2.0 / 3.0);
                    for (int s = 5; s >= 1; s--) {
                        double ta = a - s * 0.14;
                        Point2D tp = tiltedPoint(32, cy, 30.5, 12.5, -0.32, ta);
                        Color trailCol = blend(new Color(0xfff08a), new Color(0xff2a00), s / 5.0);
                        double r = 3.6 - s * 0.48;
                        g.setColor(rgba(trailCol, 200 - s * 32));
                        g.fill(new Ellipse2D.Double(tp.getX() - r, tp.getY() - r, r * 2.0, r * 2.0));
                    }
                    Point2D p = tiltedPoint(32, cy, 30.5, 12.5, -0.32, a);
                    radialGlow(g, p.getX(), p.getY(), 7.5, new Color(0xfff6b8), rgba(new Color(0xff3800), 0));
                    g.setColor(Color.WHITE);
                    g.fill(new Ellipse2D.Double(p.getX() - 2.3, p.getY() - 2.3, 4.6, 4.6));
                }

                // Rising hot embers
                for (int i = 0; i < 6; i++) {
                    double f = ((millis * 0.0011) + i * 0.17) % 1.0;
                    double ex = 10.0 + i * 9.0 + Math.sin(f * 8.0 + i) * 3.5;
                    double ey = 58.0 - f * 56.0;
                    int al = (int) (Math.sin(f * Math.PI) * 220.0);
                    g.setColor(rgba(i % 2 == 0 ? new Color(0xffe670) : new Color(0xff5214), al));
                    g.fill(new Ellipse2D.Double(ex - 1.3, ey - 1.3, 2.6, 2.6));
                }
            }
            case VOID_WALKER -> {
                // Front halves of BOTH interlocking 3D Dimensional Rift Rings!
                drawTiltedRingHalf(g, 32, cy, 32.0, 11.5, 0.42, 180.0, 180.0, rgba(accent, 235), 2.2f);
                drawTiltedRingHalf(g, 32, cy, 30.0, 10.5, -0.48, 180.0, 180.0, rgba(new Color(0xff66e0), 215), 1.9f);

                // Orbiting rift energy shards along both 3D rings
                for (int i = 0; i < 4; i++) {
                    double tilt = (i % 2 == 0) ? 0.42 : -0.48;
                    double a = (i % 2 == 0 ? phase * 1.4 : -phase * 1.6) + i * Math.PI * 0.5;
                    Point2D p = tiltedPoint(32, cy, 31.0, 11.0, tilt, a);
                    Color col = (i % 2 == 0) ? accent : new Color(0xff6ef0);
                    radialGlow(g, p.getX(), p.getY(), 5.5, rgba(col, 220), rgba(col, 0));
                    g.setColor(Color.WHITE);
                    drawDiamond(g, p.getX(), p.getY(), 2.2, 3.2);
                }
            }
            case CELESTIAL -> {
                // Orbiting glittering 4-point starbursts & golden stardust around wings and halo!
                for (int i = 0; i < 5; i++) {
                    double a = phase * 0.9 + i * (Math.PI * 2.0 / 5.0);
                    double rx = 31.0 + Math.sin(phase * 2.0 + i) * 2.5;
                    double ry = 26.0;
                    double ox = 32.0 + Math.cos(a) * rx;
                    double oy = cy + Math.sin(a) * ry;
                    double twinkle = 0.55 + 0.45 * Math.sin(millis * 0.01 + i * 1.9);
                    Color col = (i % 2 == 0) ? new Color(0xfff4ad) : new Color(0x80e5ff);
                    radialGlow(g, ox, oy, 6.0 * twinkle + 1.5, rgba(col, 210), rgba(col, 0));
                    g.setColor(Color.WHITE);
                    drawStar(g, ox, oy, 4.5 * twinkle + 1.0, 1.2, 4, phase * 0.5);
                }
            }
            case OMEGA_PHANTOM -> {
                Color magenta = new Color(0xff38b8);
                // Front halves of Dual Counter-Rotating Antimatter Rings!
                drawTiltedRingHalf(g, 32, cy, 33.0, 12.5, 0.36, 180.0, 180.0, rgba(magenta, 235), 2.4f);
                drawTiltedRingHalf(g, 32, cy, 29.0, 11.0, -0.36, 180.0, 180.0, rgba(accent, 240), 2.2f);

                // Crackling High-Voltage Jagged Antimatter Lightning Bolts!
                long boltSeed = millis / 85L;
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(rgba(accent, 230));
                Point2D b1 = tiltedPoint(32, cy, 30.0, 11.5, -0.36, phase * 2.0);
                drawLightning(g, 13, 18 + bobY, b1.getX(), b1.getY(), 3.8, 5, boltSeed);
                g.setColor(rgba(magenta, 225));
                Point2D b2 = tiltedPoint(32, cy, 32.0, 12.5, 0.36, -phase * 2.0 + 2.1);
                drawLightning(g, 51, 18 + bobY, b2.getX(), b2.getY(), 3.8, 5, boltSeed + 7);

                // 4 orbiting sharp Omega energy diamonds on dual tracks
                for (int i = 0; i < 4; i++) {
                    boolean inner = i % 2 == 0;
                    double a = (inner ? phase * 1.5 : -phase * 1.35) + i * Math.PI * 0.5;
                    Point2D p = tiltedPoint(32, cy, inner ? 29.0 : 33.0, inner ? 11.0 : 12.5,
                            inner ? -0.36 : 0.36, a);
                    Color col = inner ? accent : magenta;
                    radialGlow(g, p.getX(), p.getY(), 6.5, rgba(col, 235), rgba(col, 0));
                    g.setColor(Color.WHITE);
                    drawDiamond(g, p.getX(), p.getY(), 2.8, 4.2);
                }

                // Radiant floating Golden-Mint Omega Crown Diamond hovering above horns!
                double crownY = -1.5 + bobY + Math.sin(millis * 0.008) * 1.2;
                radialGlow(g, 32, crownY, 9.0, rgba(Theme.GOLD, 220), rgba(accent, 0));
                g.setColor(Theme.GOLD);
                drawDiamond(g, 32, crownY, 4.5, 5.8);
                g.setColor(Color.WHITE);
                drawStar(g, 32, crownY, 5.2, 1.3, 4, phase);
            }
            default -> { }
        }
    }

    // =========================================================================
    // SHARED DRAWING PRIMITIVES & MATH HELPERS
    // =========================================================================

    private static void paintStandardLegs(Graphics2D g, double legSwing, Color legColor, Color bootColor, Color trim) {
        int leftLegY = 43 + (int) Math.round(legSwing);
        int rightLegY = 43 - (int) Math.round(legSwing);
        g.setPaint(new GradientPaint(18, 43, legColor, 30, 58, legColor.darker()));
        g.fillRoundRect(18, leftLegY, 12, 16, 5, 5);
        g.fillRoundRect(34, rightLegY, 12, 16, 5, 5);
        g.setColor(bootColor);
        g.fillRoundRect(17, leftLegY + 11, 14, 5, 3, 3);
        g.fillRoundRect(33, rightLegY + 11, 14, 5, 3, 3);
        g.setColor(trim);
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(19, leftLegY + 12, 29, leftLegY + 12);
        g.drawLine(35, rightLegY + 12, 45, rightLegY + 12);
    }

    private static void paintEvaThrusterPack(Graphics2D g, long millis, Color tankColor, Color glowColor) {
        g.setColor(tankColor);
        g.fillRoundRect(18, 26, 28, 21, 7, 7);
        g.setColor(tankColor.brighter());
        g.fillRoundRect(21, 28, 9, 15, 4, 4);
        g.fillRoundRect(34, 28, 9, 15, 4, 4);
        g.setColor(Theme.BG);
        g.fillRoundRect(22, 42, 7, 4, 2, 2);
        g.fillRoundRect(35, 42, 7, 4, 2, 2);
        int glow = 140 + (int) (85 * Math.abs(Math.sin(millis * 0.01)));
        g.setColor(rgba(glowColor, glow));
        g.fillOval(23, 44, 5, 4);
        g.fillOval(36, 44, 5, 4);
    }

    private static void paintVisorGleam(Graphics2D g, int x, int y, int w, int h, long millis) {
        g.setColor(new Color(255, 255, 255, 195));
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x + 2, y + 2, x + Math.max(4, w / 2), y + 2);
        double sweep = (millis % 2600L) / 2600.0;
        if (sweep < 0.35) {
            int gx = x + 2 + (int) Math.round((sweep / 0.35) * Math.max(4, w - 4));
            g.setColor(new Color(255, 255, 255, 175));
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(gx, y + 1, gx - 3, y + h);
        }
    }

    private static void radialGlow(Graphics2D g, double cx, double cy, double radius, Color inner, Color outer) {
        if (radius <= 0.5) return;
        float r = (float) radius;
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Double(cx, cy), r,
                new float[] {0.0f, 1.0f},
                new Color[] {inner, outer});
        g.setPaint(paint);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2.0, r * 2.0));
    }

    private static void drawTiltedRingHalf(Graphics2D g, double cx, double cy, double rx, double ry,
            double tiltRad, double startDeg, double sweepDeg, Color color, float strokeWidth) {
        Graphics2D rg = (Graphics2D) g.create();
        rg.translate(cx, cy);
        rg.rotate(tiltRad);
        rg.setColor(color);
        rg.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        rg.draw(new Arc2D.Double(-rx, -ry, rx * 2.0, ry * 2.0, startDeg, sweepDeg, Arc2D.OPEN));
        rg.dispose();
    }

    private static Point2D tiltedPoint(double cx, double cy, double rx, double ry, double tiltRad, double angleRad) {
        double lx = Math.cos(angleRad) * rx;
        double ly = Math.sin(angleRad) * ry;
        double cos = Math.cos(tiltRad);
        double sin = Math.sin(tiltRad);
        return new Point2D.Double(cx + lx * cos - ly * sin, cy + lx * sin + ly * cos);
    }

    private static void drawStar(Graphics2D g, double cx, double cy, double outerR, double innerR,
            int points, double rotation) {
        Path2D star = new Path2D.Double();
        int total = points * 2;
        for (int i = 0; i < total; i++) {
            double r = (i % 2 == 0) ? outerR : innerR;
            double a = rotation + i * Math.PI / points;
            double sx = cx + Math.cos(a) * r;
            double sy = cy + Math.sin(a) * r;
            if (i == 0) star.moveTo(sx, sy);
            else star.lineTo(sx, sy);
        }
        star.closePath();
        g.fill(star);
    }

    private static void drawDiamond(Graphics2D g, double cx, double cy, double rx, double ry) {
        Path2D d = new Path2D.Double();
        d.moveTo(cx, cy - ry);
        d.lineTo(cx + rx, cy);
        d.lineTo(cx, cy + ry);
        d.lineTo(cx - rx, cy);
        d.closePath();
        g.fill(d);
    }

    private static void drawHex(Graphics2D g, double cx, double cy, double r) {
        Path2D h = new Path2D.Double();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            double hx = cx + Math.cos(a) * r;
            double hy = cy + Math.sin(a) * r;
            if (i == 0) h.moveTo(hx, hy);
            else h.lineTo(hx, hy);
        }
        h.closePath();
        g.fill(h);
    }

    private static void drawLightning(Graphics2D g, double x1, double y1, double x2, double y2,
            double jitter, int segments, long seed) {
        Path2D bolt = new Path2D.Double();
        bolt.moveTo(x1, y1);
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        double nx = len > 0.001 ? -dy / len : 0.0;
        double ny = len > 0.001 ? dx / len : 0.0;
        for (int i = 1; i < segments; i++) {
            double frac = i / (double) segments;
            long hash = (seed * 1103515245L + i * 12345L) ^ (i * 0x5deece66dL);
            double offset = (((hash & 0xFF) / 127.5) - 1.0) * jitter;
            bolt.lineTo(x1 + dx * frac + nx * offset, y1 + dy * frac + ny * offset);
        }
        bolt.lineTo(x2, y2);
        g.draw(bolt);
    }

    private static Color prismColor(long millis, double offset) {
        float hue = (float) (((millis % 3600L) / 3600.0 + offset) % 1.0);
        return Color.getHSBColor(hue, 0.78f, 1.0f);
    }

    private static Color blend(Color a, Color b, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * clamped);
        int gr = (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * clamped);
        int bl = (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * clamped);
        return new Color(r, gr, bl);
    }

    private static Color rgba(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
