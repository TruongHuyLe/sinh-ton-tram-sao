package com.tramsao.android;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

public final class SkinRenderer {
    private static final Paint FILL = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint STROKE = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF TMP_RECT = new RectF();
    private static final Path TMP_PATH = new Path();

    static {
        FILL.setStyle(Paint.Style.FILL);
        STROKE.setStyle(Paint.Style.STROKE);
        STROKE.setStrokeCap(Paint.Cap.ROUND);
        STROKE.setStrokeJoin(Paint.Join.ROUND);
    }

    public static void paint(Skin skin, Canvas canvas, float x, float y, float size, long millis) {
        paint(skin, canvas, x, y, size, millis, 0, 1, 0.0, false);
    }

    public static void paintCardBackdrop(Skin skin, Canvas canvas, int width, int height, long millis) {
        if (width <= 0 || height <= 0) return;
        float cx = width * 0.5f;
        float cy = height * 0.52f;
        float r = Math.max(24f, Math.min(width, height) * 0.66f);
        double pulse = 0.5 + 0.5 * Math.sin(millis * 0.0038);

        if (skin.tier == Skin.Tier.NORMAL) {
            radialGlow(canvas, cx, cy, r * 0.88f, rgba(skin.accent, 32), rgba(skin.accent, 0));
            FILL.setShader(null);
            FILL.setColor(rgba(skin.accent, 34));
            fillOval(canvas, cx - 34f, height - 18f, 68f, 12f);
            return;
        }

        int primary = skin == Skin.CYBER_PRISM ? prismColor(millis, 0.0) : skin.accent;
        int secondary = switch (skin) {
            case BIOMED -> 0xFF00D977;
            case CYBER_PRISM -> prismColor(millis, 0.42);
            case SOLAR_FLARE -> 0xFFFF3B1F;
            case VOID_WALKER -> 0xFF7D3CFF;
            case CELESTIAL -> 0xFF52C8FF;
            case OMEGA_PHANTOM -> 0xFFFF38B8;
            default -> skin.accent;
        };

        radialGlow(canvas, cx, cy, r * 1.15f, rgba(primary, 52 + (int) (24 * pulse)), rgba(secondary, 0));
        radialGlow(canvas, cx, height - 10f, r * 0.72f, rgba(secondary, 44), rgba(secondary, 0));

        float pedW = Math.min(width - 20f, 118f);
        float pedH = 16f;
        float pedX = cx - pedW * 0.5f;
        float pedY = height - 20f;
        FILL.setShader(null);
        FILL.setColor(rgba(primary, 28 + (int) (20 * pulse)));
        fillOval(canvas, pedX, pedY, pedW, pedH);
        STROKE.setStrokeWidth(1.3f);
        STROKE.setColor(rgba(primary, 95 + (int) (45 * pulse)));
        drawOval(canvas, pedX + 6f, pedY + 2f, pedW - 12f, pedH - 4f);
        STROKE.setColor(rgba(secondary, 85));
        drawOval(canvas, pedX - 4f, pedY + 1f, pedW + 8f, pedH - 1f);

        double t = millis * 0.0014;
        for (int i = 0; i < 6; i++) {
            double frac = (t * 0.45 + i / 6.0) % 1.0;
            float sx = (float) (cx + Math.sin(i * 2.1 + t * 0.9) * (pedW * 0.46));
            float sy = (float) ((height - 14.0) - frac * (height - 20.0));
            int alpha = (int) Math.round(Math.sin(frac * Math.PI) * 150.0);
            int spark = (i % 2 == 0) ? primary : secondary;
            FILL.setShader(null);
            FILL.setColor(rgba(spark, alpha));
            if (skin == Skin.CELESTIAL || skin == Skin.CYBER_PRISM || skin == Skin.OMEGA_PHANTOM) {
                drawStar(canvas, sx, sy, 3.2f, 1.1f, 4, t + i);
            } else {
                canvas.drawCircle(sx, sy, 1.7f, FILL);
            }
        }
    }

    public static void paintTrail(Skin skin, Canvas canvas, float cx, float cy, float tileSize,
            double walkPhase, long millis) {
        double fade = Math.max(0.0, 1.0 - walkPhase);
        if (fade <= 0.02) return;
        float baseR = Math.max(3f, tileSize * 0.22f);

        switch (skin) {
            case BIOMED -> {
                radialGlow(canvas, cx, cy, baseR * 1.45f, rgba(skin.accent, (int) (125 * fade)), rgba(skin.accent, 0));
                STROKE.setStrokeWidth(1.3f);
                STROKE.setColor(rgba(0xFF9BFFB8, (int) (185 * fade)));
                for (int i = 0; i < 3; i++) {
                    double a = millis * 0.008 + i * 2.1;
                    float bx = (float) (cx + Math.cos(a) * baseR * 0.7);
                    float by = (float) (cy + Math.sin(a) * baseR * 0.5 - walkPhase * 4.0);
                    canvas.drawCircle(bx, by, 2.0f, STROKE);
                }
            }
            case CYBER_PRISM -> {
                int p1 = prismColor(millis, 0.0);
                int p2 = prismColor(millis, 0.35);
                FILL.setShader(null);
                FILL.setColor(rgba(p1, (int) (165 * fade)));
                drawDiamond(canvas, cx, cy, (float) (baseR * (0.95 - walkPhase * 0.35)),
                        (float) (baseR * (0.75 - walkPhase * 0.25)));
                STROKE.setStrokeWidth(1.3f);
                STROKE.setColor(rgba(p2, (int) (175 * fade)));
                drawOval(canvas, cx - baseR, cy - baseR * 0.75f, baseR * 2f, baseR * 1.5f);
            }
            case SOLAR_FLARE -> {
                radialGlow(canvas, cx, cy, baseR * 1.6f, rgba(0xFFFFF0A0, (int) (155 * fade)), rgba(0xFFFF3814, 0));
                FILL.setShader(null);
                for (int i = 0; i < 4; i++) {
                    double a = i * 1.6 + walkPhase * 3.0;
                    float ex = (float) (cx + Math.cos(a) * baseR * (0.5 + walkPhase * 0.6));
                    float ey = (float) (cy + Math.sin(a) * baseR * 0.5 - walkPhase * 5.0);
                    FILL.setColor(rgba(i % 2 == 0 ? 0xFFFFE066 : 0xFFFF5A22, (int) (200 * fade)));
                    canvas.drawCircle(ex, ey, 1.7f, FILL);
                }
            }
            case VOID_WALKER -> {
                radialGlow(canvas, cx, cy, baseR * 1.5f, rgba(0xFF6E2BFF, (int) (120 * fade)), rgba(skin.accent, 0));
                STROKE.setStrokeWidth(1.5f);
                float ringR = (float) (baseR * (0.65 + walkPhase * 0.75));
                STROKE.setColor(rgba(skin.accent, (int) (190 * fade)));
                drawOval(canvas, cx - ringR, cy - ringR * 0.6f, ringR * 2f, ringR * 1.2f);
            }
            case CELESTIAL -> {
                radialGlow(canvas, cx, cy, baseR * 1.55f, rgba(skin.accent, (int) (135 * fade)), rgba(0xFF52C8FF, 0));
                FILL.setShader(null);
                FILL.setColor(rgba(0xFFFFF4BE, (int) (220 * fade)));
                drawStar(canvas, cx, cy, (float) (baseR * 0.85 * fade + 1.5),
                        (float) (baseR * 0.25 * fade + 0.5), 4, millis * 0.005);
            }
            case OMEGA_PHANTOM -> {
                radialGlow(canvas, cx, cy, baseR * 1.5f, rgba(skin.accent, (int) (120 * fade)), rgba(0xFFFF38B8, 0));
                STROKE.setStrokeWidth(1.4f);
                float r1 = (float) (baseR * (0.7 + walkPhase * 0.7));
                STROKE.setColor(rgba(0xFFFF38B8, (int) (175 * fade)));
                drawOval(canvas, cx - r1, cy - r1 * 0.65f, r1 * 2f, r1 * 1.3f);
                STROKE.setColor(rgba(skin.accent, (int) (210 * fade)));
                drawLightning(canvas, cx - r1 * 0.8f, cy, cx + r1 * 0.8f, cy - 2f, 3f, 4, millis / 70L);
            }
            default -> {
                FILL.setShader(null);
                FILL.setColor(rgba(skin.accent, (int) Math.round(105.0 * fade)));
                float tr = Math.max(3f, (float) (tileSize * 0.16 * (1.0 - walkPhase * 0.4)));
                canvas.drawCircle(cx, cy, tr, FILL);
            }
        }
    }

    public static void paint(Skin skin, Canvas canvas, float x, float y, float size, long millis,
            int facingX, int facingY, double walkPhase, boolean lowVital) {
        canvas.save();
        canvas.translate(x, y);
        float scale = size / 64f;
        canvas.scale(scale, scale);

        double phase = (millis % 3600L) * Math.PI * 2.0 / 3600.0;
        double breathe = Math.sin(millis * 0.0052)
                * (skin == Skin.VOID_WALKER || skin == Skin.CELESTIAL ? 2.1 : 1.1);
        double stride = walkPhase > 0.0 ? Math.sin(walkPhase * Math.PI) : 0.0;
        float bobY = (float) (breathe - stride * 2.8);
        double legSwing = walkPhase > 0.0 ? Math.sin(walkPhase * Math.PI * 2.0) * 3.2 : 0.0;
        boolean backView = facingY < 0 && facingX == 0;
        int lookX = Integer.signum(facingX);
        int lookY = Integer.signum(facingY);

        if (skin.tier == Skin.Tier.PREMIUM) {
            paintPremiumBackdrop(skin, canvas, phase, millis, bobY);
        }

        paintGroundShadow(skin, canvas, stride, millis);

        if (walkPhase > 0.05) {
            int flameAlpha = (int) Math.round(195 * stride);
            float fx = 32f - lookX * 14f;
            float fy = 41f - lookY * 11f;
            int thrustColor = skin == Skin.CYBER_PRISM ? prismColor(millis, 0.2) : skin.accent;
            radialGlow(canvas, fx, fy, 11f, rgba(thrustColor, flameAlpha), rgba(thrustColor, 0));
            FILL.setShader(null);
            FILL.setColor(Palette.argb(flameAlpha, 255, 244, 200));
            fillOval(canvas, fx - 4f, fy - 2f, 8f, 5f);
        }

        if (skin == Skin.OMEGA_PHANTOM) {
            float shift = (float) (Math.sin(millis * 0.0065) * 4.5);
            if (Math.abs(shift) > 0.7f) {
                paintOmegaEcho(canvas, -shift, bobY, 0xFFFF38B8, 58);
                paintOmegaEcho(canvas, shift, bobY, skin.accent, 58);
            }
        }

        canvas.save();
        canvas.translate(0f, bobY);

        switch (skin) {
            case PILOT -> paintPilot(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case ENGINEER -> paintEngineer(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case SCOUT -> paintScout(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case WARDEN -> paintWarden(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case POLAR -> paintPolar(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case VANGUARD -> paintVanguard(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case BIOMED -> paintBiomed(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case CYBER_PRISM -> paintCyberPrism(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case SOLAR_FLARE -> paintSolarFlare(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case VOID_WALKER -> paintVoidWalker(skin, canvas, millis, lookX, lookY, backView, lowVital);
            case CELESTIAL -> paintCelestial(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
            case OMEGA_PHANTOM -> paintOmegaPhantom(skin, canvas, millis, lookX, lookY, legSwing, backView, lowVital);
        }

        if (lowVital && ((millis / 220L) % 2 == 0)) {
            radialGlow(canvas, 32f, 3f, 7f, rgba(Palette.RED, 220), rgba(Palette.RED, 0));
            FILL.setShader(null);
            FILL.setColor(0xEBFF4150);
            fillOval(canvas, 29f, 1f, 6f, 4f);
        }

        canvas.restore();

        if (skin.tier == Skin.Tier.PREMIUM) {
            paintPremiumOverlay(skin, canvas, phase, millis, bobY);
        }

        canvas.restore();
    }

    private static void paintGroundShadow(Skin skin, Canvas canvas, double stride, long millis) {
        float shadowW = (float) (50.0 - stride * 8.0);
        if (skin == Skin.VOID_WALKER) {
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.006);
            radialGlow(canvas, 32f, 57f, 26f, rgba(0xFF7C34FF, 120 + (int) (45 * pulse)), rgba(skin.accent, 0));
            FILL.setShader(null);
            FILL.setColor(0xD20E061E);
            fillOval(canvas, 14f, 53f, 36f, 9f);
            STROKE.setStrokeWidth(1.2f);
            STROKE.setColor(rgba(skin.accent, 140));
            drawOval(canvas, 13f, 53f, 38f, 9f);
        } else if (skin == Skin.SOLAR_FLARE) {
            radialGlow(canvas, 32f, 57f, 25f, rgba(0xFFFF6B1A, 115), rgba(0xFFFF2800, 0));
            FILL.setShader(null);
            FILL.setColor(0x9B1E0804);
            fillOval(canvas, (64f - shadowW) * 0.5f, 54f, shadowW, 9f);
        } else if (skin == Skin.CELESTIAL) {
            radialGlow(canvas, 32f, 57f, 24f, rgba(skin.accent, 100), rgba(0xFF52C8FF, 0));
            FILL.setShader(null);
            FILL.setColor(0x82081020);
            fillOval(canvas, (64f - shadowW) * 0.5f, 54f, shadowW, 8f);
        } else {
            FILL.setShader(null);
            FILL.setColor(0x82000000);
            fillOval(canvas, (64f - shadowW) * 0.5f, 54f, shadowW, 9f);
        }
    }

    // =========================================================================
    // NORMAL TIER SKINS (6 EXACT PC SILHOUETTES)
    // =========================================================================

    private static void paintPilot(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;

        setColor(0xFF263448);
        fillRoundRect(g, 15 - lookX * 2, 24, 34, 24, 8);
        setColor(rgba(accent, 150));
        fillRoundRect(g, 12, 27, 5, 14, 3);
        fillRoundRect(g, 47, 27, 5, 14, 3);

        paintStandardLegs(g, legSwing, armor, 0xFF738CAA, accent);

        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        setGrad(10, 28, armor, 18, 46, 0xFFA5BCD6);
        fillRoundRect(g, 10, lArm, 9, 16, 5);
        fillRoundRect(g, 45, rArm, 9, 16, 5);
        setColor(accent);
        fillRect(g, 10, lArm + 11, 9, 2);
        fillRect(g, 45, rArm + 11, 9, 2);

        setGrad(18, 24, Color.WHITE, 46, 50, 0xFFACC2DA);
        fillRoundRect(g, 16, 25, 32, 23, 12);
        setStroke(0x5AFFFFFF, 1.1f);
        drawRoundRect(g, 17, 26, 30, 21, 11);

        if (backView) {
            paintEvaThrusterPack(g, millis, 0xFF6E86A0, accent);
        } else {
            setColor(0xFF344862);
            fillRect(g, 20, 26, 3, 21);
            fillRect(g, 41, 26, 3, 21);
            fillRoundRect(g, 23 + lookX, 31, 18, 12, 4);
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            setColor(core);
            fillRoundRect(g, 26 + lookX, 34, 8, 4, 2);
            setColor(Palette.GOLD);
            fillOval(g, 36 + lookX, 34, 3, 3);
        }

        setGrad(18, 4, Color.WHITE, 44, 31, 0xFFA8C0DA);
        fillOval(g, 15, 3, 34, 29);
        setStroke(0x82FFFFFF, 1.3f);
        drawJavaArc(g, 19, 6, 25, 14, 28, 118);

        if (backView) {
            setStroke(0xFF7891AF, 1.2f);
            g.drawLine(32, 5, 32, 29, STROKE);
            setColor(accent);
            fillOval(g, 29, 14, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF101A2A);
            fillOval(g, 18 + vx, 9 + vy, 28, 19);
            setGrad(20 + vx, 10 + vy, 0xFFA8FFF6, 42 + vx, 26 + vy, 0xFF165E73);
            fillOval(g, 20 + vx, 11 + vy, 24, 15);
            paintVisorGleam(g, 21 + vx, 12 + vy, 20, 11, millis);
        }
    }

    private static void paintEngineer(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;
        int armorBr = Palette.brighter(armor);
        int armorDk = Palette.darker(armor);
        int armorDk2 = Palette.darker(armorDk);

        setGrad(7, 22, 0xFFE09F4E, 19, 46, 0xFF7C4318);
        fillRoundRect(g, 7, 22, 12, 24, 5);
        fillRoundRect(g, 45, 22, 12, 24, 5);
        setColor(0xFF281A10);
        fillRect(g, 7, 28, 12, 3);
        fillRect(g, 45, 28, 12, 3);
        fillRect(g, 7, 38, 12, 3);
        fillRect(g, 45, 38, 12, 3);

        paintStandardLegs(g, legSwing, armorDk, 0xFF382A20, accent);

        int lArm = 29 - (int) Math.round(legSwing * 0.6);
        int rArm = 29 + (int) Math.round(legSwing * 0.6);
        setGrad(6, 28, armorBr, 16, 46, armorDk);
        fillRoundRect(g, 6, lArm, 11, 17, 4);
        fillRoundRect(g, 47, rArm, 11, 15, 4);
        // Mechanical servo-wrench claw on right hand
        setColor(0xFFB9C8D6);
        fillRoundRect(g, 48, rArm + 11, 10, 7, 2);
        setColor(0xFF2D3744);
        fillRect(g, 51, rArm + 14, 4, 5);
        setColor(accent);
        fillOval(g, 51, rArm + 12, 4, 2);

        setGrad(14, 24, armorBr, 48, 50, armorDk);
        fillRoundRect(g, 14, 25, 36, 24, 6);
        setColor(0xFFFFB838);
        fillRoundRect(g, 11, 24, 12, 7, 3);
        fillRoundRect(g, 41, 24, 12, 7, 3);
        setStroke(0xFF1C1612, 1.8f);
        g.drawLine(14, 25, 11, 30, STROKE);
        g.drawLine(19, 25, 16, 30, STROKE);
        g.drawLine(45, 25, 42, 30, STROKE);
        g.drawLine(50, 25, 47, 30, STROKE);

        if (backView) {
            paintEvaThrusterPack(g, millis, armorDk2, accent);
        } else {
            setColor(0xFF261A14);
            fillRect(g, 15, 43, 34, 4);
            setColor(Palette.GOLD);
            fillRect(g, 28, 43, 8, 4);
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            setColor(0xFF201610);
            fillRoundRect(g, 22 + lookX, 32, 20, 9, 3);
            setColor(core);
            fillRect(g, 25 + lookX, 34, 14, 5);
            setStroke(0xFF201610, 1.2f);
            g.drawLine(30 + lookX, 34, 30 + lookX, 39, STROKE);
            g.drawLine(34 + lookX, 34, 34 + lookX, 39, STROKE);
        }

        setStroke(0xFF505C6C, 2.2f);
        drawRoundRect(g, 23, 1, 18, 6, 3);

        float[] hx = {18, 46, 50, 50, 46, 18, 14, 14};
        float[] hy = {5, 5, 10, 27, 31, 31, 27, 10};
        setGrad(16, 6, armorBr, 48, 30, armorDk);
        fillPolygon(g, hx, hy);
        setStroke(0x5AFFEBC8, 1.2f);
        drawPolygon(g, hx, hy);

        int lampX = lookX < 0 ? 11 : 48;
        setColor(0xFF46505F);
        fillRoundRect(g, lampX, 11, 5, 7, 2);
        if (!backView) {
            int beamDir = lookX < 0 ? -1 : 1;
            int bx = lookX < 0 ? 11 : 53;
            setColor(rgba(0xFFFFF2A8, 95));
            fillPolygon(g, new float[] {bx, bx + beamDir * 10, bx + beamDir * 10}, new float[] {14, 8, 20});
            setColor(0xFFFFF7C4);
            fillOval(g, bx - 2, 12, 4, 5);
        }

        if (backView) {
            setColor(armorDk2);
            fillRect(g, 24, 12, 16, 12);
            setColor(accent);
            fillRect(g, 27, 16, 10, 3);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF181210);
            fillRoundRect(g, 18 + vx, 13 + vy, 28, 12, 4);
            setGrad(20 + vx, 15 + vy, 0xFFFFE799, 44 + vx, 23 + vy, 0xFFC76B14);
            fillRoundRect(g, 20 + vx, 16 + vy, 24, 6, 2);
            setColor(0xFF261C16);
            fillRect(g, 31 + vx, 15 + vy, 2, 8);
        }
    }

    private static void paintScout(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;
        int armorBr = Palette.brighter(armor);
        int armorDk = Palette.darker(armor);
        int armorDk2 = Palette.darker(armorDk);

        int antX = lookX < 0 ? 15 : 49;
        int tipX = lookX < 0 ? 10 : 54;
        setStroke(0xFF919BE1, 2.0f);
        g.drawLine(antX, 27, tipX, 5, STROKE);
        double ping = (millis % 1600L) / 1600.0;
        setStroke(rgba(accent, (int) (220 * (1.0 - ping))), 1.2f);
        float pr = (float) (3.0 + ping * 9.0);
        g.drawCircle(tipX, 5f, pr, STROKE);
        setColor(accent);
        fillOval(g, tipX - 3, 2, 6, 6);

        float wave = (float) (Math.sin(millis * 0.009) * 2.5);
        float sx = lookX < 0 ? 45f : 19f;
        float sDir = lookX < 0 ? 1f : -1f;
        TMP_PATH.reset();
        TMP_PATH.moveTo(sx, 27f);
        TMP_PATH.quadTo(sx + sDir * 10f, 30f + wave, sx + sDir * 15f, 40f + wave * 1.4f);
        TMP_PATH.lineTo(sx + sDir * 9f, 43f + wave);
        TMP_PATH.quadTo(sx + sDir * 6f, 35f, sx - sDir * 2f, 32f);
        TMP_PATH.close();
        setColor(0xFF9A7DFF);
        g.drawPath(TMP_PATH, FILL);

        int lLeg = 44 + (int) Math.round(legSwing);
        int rLeg = 44 - (int) Math.round(legSwing);
        setGrad(19, 43, armor, 30, 58, armorDk2);
        fillRoundRect(g, 19, lLeg, 10, 15, 5);
        fillRoundRect(g, 35, rLeg, 10, 15, 5);
        setColor(Palette.BG);
        fillRoundRect(g, 18, lLeg + 10, 12, 5, 3);
        fillRoundRect(g, 34, rLeg + 10, 12, 5, 3);
        setStroke(accent, 1.2f);
        g.drawLine(20, lLeg + 11, 28, lLeg + 11, STROKE);
        g.drawLine(36, rLeg + 11, 44, rLeg + 11, STROKE);

        int lArm = 30 - (int) Math.round(legSwing * 0.8);
        int rArm = 30 + (int) Math.round(legSwing * 0.8);
        setGrad(10, 29, armorBr, 18, 45, armorDk);
        fillRoundRect(g, 10, lArm, 8, 16, 4);
        fillRoundRect(g, 46, rArm, 8, 16, 4);

        setGrad(18, 25, armorBr, 44, 49, armorDk2);
        fillPolygon(g, new float[] {16, 48, 45, 19}, new float[] {26, 26, 48, 48});
        setColor(0xFFA58BFF);
        fillRoundRect(g, 16, 25, 32, 6, 4);

        if (backView) {
            setColor(armorDk2);
            fillRoundRect(g, 22, 31, 20, 14, 5);
            setColor(accent);
            fillOval(g, 29, 36, 6, 4);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            setStroke(core, 2.0f);
            drawPolyline(g, new float[] {24 + lookX, 32 + lookX, 40 + lookX}, new float[] {35, 40, 35});
        }

        TMP_PATH.reset();
        TMP_PATH.moveTo(32 - lookX * 3f, 2f);
        TMP_PATH.cubicTo(48f, 5f, 49f, 22f, 44f, 29f);
        TMP_PATH.lineTo(20f, 29f);
        TMP_PATH.cubicTo(15f, 22f, 16f, 5f, 32 - lookX * 3f, 2f);
        TMP_PATH.close();
        setGrad(18, 4, armorBr, 46, 29, armorDk);
        g.drawPath(TMP_PATH, FILL);

        if (backView) {
            setColor(accent);
            fillRect(g, 30, 7, 4, 15);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF0E0E1C);
            fillRoundRect(g, 19 + vx, 12 + vy, 26, 13, 8);
            float scanX = (float) (32 + vx + Math.sin(millis * 0.0045) * 6.5);
            radialGlow(g, scanX, 18.5f + vy, 7.5f, rgba(0xFF88F5FF, 210), rgba(accent, 0));
            setColor(0xFFD9FBFF);
            g.drawCircle(scanX, 18.5f + vy, 3.2f, FILL);
            setColor(0xFF5238B8);
            g.drawCircle(scanX, 18.5f + vy, 1.3f, FILL);
        }
    }

    private static void paintWarden(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;
        int armorBr = Palette.brighter(armor);
        int armorDk = Palette.darker(armor);
        int armorDk2 = Palette.darker(armorDk);

        int lLeg = 43 + (int) Math.round(legSwing * 0.8);
        int rLeg = 43 - (int) Math.round(legSwing * 0.8);
        setGrad(16, 43, armor, 30, 58, armorDk2);
        fillRoundRect(g, 16, lLeg, 14, 16, 4);
        fillRoundRect(g, 34, rLeg, 14, 16, 4);
        setColor(0xFF281620);
        fillRoundRect(g, 15, lLeg + 11, 16, 5, 2);
        fillRoundRect(g, 33, rLeg + 11, 16, 5, 2);
        setColor(accent);
        fillRect(g, 18, lLeg + 3, 10, 2);
        fillRect(g, 36, rLeg + 3, 10, 2);

        setGrad(13, 24, armorBr, 51, 50, armorDk2);
        fillRoundRect(g, 13, 24, 38, 25, 7);

        int lArm = 30 - (int) Math.round(legSwing * 0.6);
        int rArm = 30 + (int) Math.round(legSwing * 0.6);
        setColor(armorDk);
        fillRoundRect(g, 6, lArm, 10, 17, 4);
        fillRoundRect(g, 48, rArm, 10, 17, 4);

        setGrad(4, 21, armorBr, 18, 35, armorDk);
        fillPolygon(g, new float[] {5, 16, 20, 16, 5, 2}, new float[] {23, 21, 28, 34, 34, 28});
        fillPolygon(g, new float[] {59, 48, 44, 48, 59, 62}, new float[] {23, 21, 28, 34, 34, 28});
        setStroke(accent, 1.3f);
        g.drawLine(6, 25, 16, 23, STROKE);
        g.drawLine(58, 25, 48, 23, STROKE);

        // Energy riot shield buckler
        float[] sx = {1, 9, 12, 9, 1};
        float[] sy = {31, 29, 39, 50, 48};
        setColor(0xE62E1424);
        fillPolygon(g, sx, sy);
        setStroke(accent, 1.6f);
        drawPolygon(g, sx, sy);
        setColor(rgba(accent, 145));
        fillRect(g, 4, 36, 4, 7);

        if (backView) {
            paintEvaThrusterPack(g, millis, armorDk2, accent);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            setColor(0xFF28101E);
            fillPolygon(g, new float[] {25, 39, 39, 32, 25}, new float[] {29, 29, 39, 45, 39});
            setColor(core);
            fillRect(g, 30, 32, 4, 10);
            fillRect(g, 27, 35, 10, 4);
        }

        setColor(accent);
        fillPolygon(g, new float[] {29, 35, 34, 30}, new float[] {1, 1, 12, 12});
        float[] hx = {20, 44, 49, 46, 32, 18, 15};
        float[] hy = {6, 6, 15, 29, 32, 29, 15};
        setGrad(16, 5, armorBr, 48, 30, armorDk);
        fillPolygon(g, hx, hy);
        setStroke(0x4BFFD2DC, 1.1f);
        drawPolygon(g, hx, hy);

        if (backView) {
            setColor(armorDk2);
            fillRect(g, 28, 10, 8, 18);
        } else {
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF140A12);
            fillPolygon(g, new float[] {19 + vx, 32 + vx, 45 + vx, 43 + vx, 32 + vx, 21 + vx},
                    new float[] {14 + vy, 17 + vy, 14 + vy, 22 + vy, 24 + vy, 22 + vy});
            setColor(accent);
            fillPolygon(g, new float[] {21 + vx, 32 + vx, 43 + vx, 41 + vx, 32 + vx, 23 + vx},
                    new float[] {16 + vy, 19 + vy, 16 + vy, 20 + vy, 22 + vy, 20 + vy});
            setStroke(Color.WHITE, 1.1f);
            g.drawLine(23 + vx, 17 + vy, 30 + vx, 19 + vy, STROKE);
        }
    }

    private static void paintPolar(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;
        int armorBr = Palette.brighter(armor);
        int armorDk = Palette.darker(armor);
        int armorDk2 = Palette.darker(armorDk);

        int lLeg = 44 + (int) Math.round(legSwing);
        int rLeg = 44 - (int) Math.round(legSwing);
        setGrad(17, 43, armor, 30, 58, armorDk);
        fillRoundRect(g, 17, lLeg, 13, 15, 5);
        fillRoundRect(g, 34, rLeg, 13, 15, 5);
        setColor(0xFFE6F4FF);
        fillRoundRect(g, 16, lLeg + 8, 15, 4, 3);
        fillRoundRect(g, 33, rLeg + 8, 15, 4, 3);
        setColor(0xFF182A40);
        fillRoundRect(g, 16, lLeg + 11, 15, 5, 3);
        fillRoundRect(g, 33, rLeg + 11, 15, 5, 3);

        int lArm = 30 - (int) Math.round(legSwing * 0.65);
        int rArm = 30 + (int) Math.round(legSwing * 0.65);
        setGrad(7, 28, armorBr, 17, 47, armorDk);
        fillRoundRect(g, 7, lArm, 11, 17, 6);
        fillRoundRect(g, 46, rArm, 11, 17, 6);
        setColor(0xFFE6F6FF);
        fillRoundRect(g, 7, lArm + 12, 11, 4, 3);
        fillRoundRect(g, 46, rArm + 12, 11, 4, 3);

        setGrad(14, 24, armorBr, 50, 50, armorDk);
        fillRoundRect(g, 14, 24, 36, 25, 11);
        setColor(0xFFEBF8FF);
        fillRoundRect(g, 13, 44, 38, 6, 4);
        setStroke(rgba(armorDk2, 120), 1.2f);
        g.drawLine(17, 33, 47, 33, STROKE);
        g.drawLine(17, 39, 47, 39, STROKE);

        if (backView) {
            setColor(armorDk);
            fillRoundRect(g, 20, 27, 24, 16, 6);
            setColor(accent);
            fillOval(g, 29, 33, 6, 4);
        } else {
            setColor(0xFFD2ECFF);
            fillRect(g, 31, 27, 2, 19);
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            setColor(core);
            fillOval(g, 28 + lookX, 33, 8, 8);
            setColor(Color.WHITE);
            fillOval(g, 30 + lookX, 35, 4, 4);
        }

        setGrad(12, 4, armorBr, 50, 32, armorDk);
        fillRoundRect(g, 11, 3, 42, 29, 17);

        if (backView) {
            setColor(0xFFECF7FF);
            fillRoundRect(g, 13, 25, 38, 7, 5);
        } else {
            setColor(0xFFEEF8FF);
            int[] fx = {14, 20, 28, 36, 44, 48, 46, 39, 25, 18, 14};
            int[] fy = {12, 7, 5, 5, 7, 13, 23, 29, 29, 23, 19};
            for (int i = 0; i < fx.length; i++) {
                fillOval(g, fx[i] - 5, fy[i] - 4, 10, 9);
            }
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF122032);
            fillOval(g, 19 + vx, 10 + vy, 26, 18);
            setGrad(20 + vx, 12 + vy, 0xFFC9F4FF, 44 + vx, 22 + vy, 0xFF1F82BF);
            fillRoundRect(g, 20 + vx, 12 + vy, 24, 10, 6);
            setColor(0xFF122032);
            fillPolygon(g, new float[] {30 + vx, 34 + vx, 32 + vx}, new float[] {22 + vy, 22 + vy, 19 + vy});
            paintVisorGleam(g, 22 + vx, 13 + vy, 18, 7, millis);

            double breath = (millis % 2200L) / 2200.0;
            int bAlpha = (int) (Math.sin(breath * Math.PI) * 110.0);
            setColor(Palette.argb(bAlpha, 210, 244, 255));
            fillOval(g, (float) (33 + vx + breath * 8.0), (float) (23 + vy - breath * 7.0),
                    (float) (5.0 + breath * 4.0), (float) (3.5 + breath * 2.5));
        }
    }

    private static void paintVanguard(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;
        int armorBr = Palette.brighter(armor);
        int armorDk = Palette.darker(armor);
        int armorDk2 = Palette.darker(armorDk);

        float capeWave = (float) (Math.sin(millis * 0.0055) * 2.4);
        TMP_PATH.reset();
        TMP_PATH.moveTo(15f, 25f);
        TMP_PATH.lineTo(44f, 25f);
        TMP_PATH.quadTo(53f + capeWave, 38f, 52f + capeWave, 55f);
        TMP_PATH.lineTo(25f + capeWave * 0.5f, 53f);
        TMP_PATH.quadTo(12f, 42f, 13f, 28f);
        TMP_PATH.close();
        setGrad(16, 26, 0xFF284E57, 50, 54, 0xFF13282E);
        g.drawPath(TMP_PATH, FILL);
        setStroke(accent, 1.3f);
        g.drawPath(TMP_PATH, STROKE);

        paintStandardLegs(g, legSwing, armor, 0xFF1C3036, accent);

        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        setGrad(8, 29, armorBr, 18, 46, armorDk);
        fillRoundRect(g, 9, lArm, 9, 16, 5);
        fillRoundRect(g, 46, rArm, 9, 16, 5);
        setGrad(7, 23, accent, 20, 32, Palette.darker(accent));
        fillRoundRect(g, 7, 23, 13, 9, 5);

        setGrad(16, 24, armorBr, 46, 49, armorDk);
        fillRoundRect(g, 15, 25, 34, 23, 9);

        if (backView) {
            setStroke(rgba(accent, 185), 1.8f);
            drawPolyline(g, new float[] {24, 32, 40}, new float[] {32, 37, 32});
            drawPolyline(g, new float[] {26, 32, 38}, new float[] {38, 42, 38});
        } else {
            setColor(Palette.darker(accent));
            fillPolygon(g, new float[] {17, 23, 47, 41}, new float[] {26, 26, 47, 47});
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            setStroke(core, 2.0f);
            drawPolyline(g, new float[] {27 + lookX, 32 + lookX, 37 + lookX}, new float[] {34, 38, 34});
            drawPolyline(g, new float[] {28 + lookX, 32 + lookX, 36 + lookX}, new float[] {39, 42, 39});
        }

        setGrad(16, 5, armorBr, 46, 30, armorDk);
        fillRoundRect(g, 16, 5, 32, 26, 11);
        setColor(accent);
        fillPolygon(g, new float[] {32, 20, 23, 32, 41, 44}, new float[] {9, 1, 8, 12, 8, 1});

        if (backView) {
            setStroke(armorDk2, 1.2f);
            g.drawLine(32, 7, 32, 29, STROKE);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF0E181C);
            fillPolygon(g, new float[] {19 + vx, 32 + vx, 45 + vx, 43 + vx, 32 + vx, 21 + vx},
                    new float[] {14 + vy, 16 + vy, 14 + vy, 24 + vy, 26 + vy, 24 + vy});
            setGrad(20 + vx, 15 + vy, 0xFFFFF1A8, 42 + vx, 24 + vy, 0xFFB58624);
            fillPolygon(g, new float[] {21 + vx, 32 + vx, 43 + vx, 41 + vx, 32 + vx, 23 + vx},
                    new float[] {16 + vy, 18 + vy, 16 + vy, 22 + vy, 24 + vy, 22 + vy});
            paintVisorGleam(g, 22 + vx, 16 + vy, 18, 7, millis);
        }
    }

    // =========================================================================
    // PREMIUM / VIP TIER SKINS (6 EXACT PC SILHOUETTES + FULL VIP VFX)
    // =========================================================================

    private static void paintBiomed(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int armor = skin.armor;
        int armorBr = Palette.brighter(armor);
        int armorDk = Palette.darker(armor);

        float slosh = (float) (Math.sin(millis * 0.006) * 2.0);
        setColor(0xC80C261C);
        fillRoundRect(g, 10, 18, 44, 28, 14);
        setGrad(12, 24, 0xFF4AFF8C, 12, 45, 0xFF0C6B3A);
        fillRoundRect(g, 12, 26 + slosh, 40, 18 - slosh, 10);
        setColor(rgba(0xFFCCFFDC, 185));
        for (int i = 0; i < 4; i++) {
            double bf = ((millis * 0.0012) + i * 0.27) % 1.0;
            float bx = (float) (16 + i * 10 + Math.sin(bf * 6.0) * 1.5);
            float by = (float) (42 - bf * 16.0);
            fillOval(g, bx, by, 3f, 3f);
        }
        setStroke(rgba(accent, 145), 1.3f);
        drawRoundRect(g, 10, 18, 44, 28, 14);

        paintStandardLegs(g, legSwing, armor, 0xFF102C22, accent);

        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        setGrad(8, 29, armorBr, 18, 47, armorDk);
        fillRoundRect(g, 8, lArm, 10, 17, 5);
        fillRoundRect(g, 46, rArm, 10, 17, 5);
        setColor(accent);
        fillRoundRect(g, 8, lArm + 11, 10, 3, 2);
        fillRoundRect(g, 46, rArm + 11, 10, 3, 2);

        setGrad(16, 25, 0xFF2F7D5B, 46, 50, 0xFF113626);
        fillPolygon(g, new float[] {15, 49, 52, 12}, new float[] {26, 26, 49, 49});
        setStroke(rgba(accent, 130), 1.2f);
        g.drawLine(32, 27, 32, 48, STROKE);

        if (backView) {
            setColor(0xFF0E3022);
            fillRoundRect(g, 19, 25, 26, 22, 8);
            setColor(accent);
            fillRoundRect(g, 22, 28, 20, 16, 6);
            setColor(0xFFD8FFE6);
            fillOval(g, 26, 33, 4, 4);
            fillOval(g, 34, 36, 3, 3);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.008);
            radialGlow(g, 32 + lookX, 37, 9f, rgba(core, 150 + (int) (80 * pulse)), rgba(core, 0));
            setColor(0xFF0A2218);
            fillOval(g, 26 + lookX, 31, 12, 12);
            setColor(core);
            fillOval(g, 29 + lookX, 34, 6, 6);

            setStroke(rgba(accent, 210), 2.2f);
            TMP_PATH.reset();
            TMP_PATH.moveTo(22, 25);
            TMP_PATH.quadTo(15, 32, 25 + lookX, 37);
            g.drawPath(TMP_PATH, STROKE);
            TMP_PATH.reset();
            TMP_PATH.moveTo(42, 25);
            TMP_PATH.quadTo(49, 32, 39 + lookX, 37);
            g.drawPath(TMP_PATH, STROKE);
        }

        // Plague-Doctor Hood + Beak Respirator Mask
        TMP_PATH.reset();
        TMP_PATH.moveTo(32, 1);
        TMP_PATH.cubicTo(48, 4, 52, 18, 47, 30);
        TMP_PATH.lineTo(17, 30);
        TMP_PATH.cubicTo(12, 18, 16, 4, 32, 1);
        TMP_PATH.close();
        setGrad(16, 3, 0xFF30855F, 48, 30, 0xFF103324);
        g.drawPath(TMP_PATH, FILL);
        setStroke(rgba(accent, 140), 1.3f);
        g.drawPath(TMP_PATH, STROKE);

        if (backView) {
            setStroke(0xFF123B28, 1.2f);
            g.drawLine(32, 3, 32, 29, STROKE);
            setColor(accent);
            fillOval(g, 29, 13, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF081610);
            fillOval(g, 19 + vx, 10 + vy, 26, 18);
            radialGlow(g, 26 + vx, 16 + vy, 6.5f, rgba(accent, 195), rgba(accent, 0));
            radialGlow(g, 38 + vx, 16 + vy, 6.5f, rgba(accent, 195), rgba(accent, 0));
            setColor(0xFFD6FFE2);
            fillOval(g, 23 + vx, 13 + vy, 6, 6);
            fillOval(g, 35 + vx, 13 + vy, 6, 6);

            TMP_PATH.reset();
            TMP_PATH.moveTo(27 + vx, 19 + vy);
            TMP_PATH.lineTo(37 + vx, 19 + vy);
            TMP_PATH.lineTo(32 + vx * 2, 31 + vy);
            TMP_PATH.close();
            setGrad(27 + vx, 19 + vy, 0xFF52B886, 34 + vx, 31 + vy, 0xFF16422F);
            g.drawPath(TMP_PATH, FILL);
            setStroke(accent, 1.1f);
            g.drawPath(TMP_PATH, STROKE);
            setColor(accent);
            fillOval(g, 30 + vx + lookX, 23 + vy, 4, 2);
        }
    }

    private static void paintCyberPrism(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int p1 = prismColor(millis, 0.0);
        int p2 = prismColor(millis, 0.35);
        int p3 = prismColor(millis, 0.68);
        float floatShift = (float) (Math.sin(millis * 0.007) * 2.2);

        setGrad(1, 20, p1, 11, 42, p2);
        fillPolygon(g, new float[] {3, 11, 9, 1},
                new float[] {24 + floatShift, 20 + floatShift, 38 + floatShift, 34 + floatShift});
        setGrad(53, 20, p2, 63, 42, p3);
        fillPolygon(g, new float[] {61, 53, 55, 63},
                new float[] {24 - floatShift, 20 - floatShift, 38 - floatShift, 34 - floatShift});

        int lLeg = 44 + (int) Math.round(legSwing);
        int rLeg = 44 - (int) Math.round(legSwing);
        setGrad(19, 43, 0xFF3A2A70, 30, 58, 0xFF181038);
        fillPolygon(g, new float[] {20, 30, 28, 18}, new float[] {lLeg, lLeg, lLeg + 15, lLeg + 15});
        fillPolygon(g, new float[] {34, 44, 46, 36}, new float[] {rLeg, rLeg, rLeg + 15, rLeg + 15});
        setStroke(p1, 1.5f);
        g.drawLine(24, lLeg + 2, 23, lLeg + 13, STROKE);
        g.drawLine(40, rLeg + 2, 41, rLeg + 13, STROKE);

        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        setColor(0xFF281C54);
        fillRoundRect(g, 11, lArm, 8, 15, 4);
        fillRoundRect(g, 45, rArm, 8, 15, 4);
        setStroke(p2, 1.4f);
        g.drawLine(14, lArm + 2, 14, lArm + 13, STROKE);
        g.drawLine(50, rArm + 2, 50, rArm + 13, STROKE);

        float[] tx = {16, 32, 48, 44, 32, 20};
        float[] ty = {26, 23, 26, 46, 50, 46};
        setGrad(18, 24, 0xFF5D3DB0, 46, 50, 0xFF1F1447);
        fillPolygon(g, tx, ty);
        setStroke(rgba(p1, 185), 1.2f);
        drawPolygon(g, tx, ty);

        if (backView) {
            setColor(p2);
            drawDiamond(g, 32, 36, 7f, 9f);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : p1;
            radialGlow(g, 32 + lookX, 36, 9f, rgba(core, 190), rgba(p2, 0));
            setColor(core);
            drawDiamond(g, 32 + lookX, 36, 6f, 8f);
            setColor(Color.WHITE);
            drawDiamond(g, 32 + lookX, 36, 2.5f, 4f);
        }

        // Twin tall cyber-mecha / kitsune ears
        setGrad(16, 0, p1, 24, 14, 0xFF3A2475);
        fillPolygon(g, new float[] {19, 13, 25}, new float[] {13, -2, 8});
        setGrad(48, 0, p2, 40, 14, 0xFF3A2475);
        fillPolygon(g, new float[] {45, 51, 39}, new float[] {13, -2, 8});
        setStroke(Color.WHITE, 1.1f);
        g.drawLine(14, 0, 21, 10, STROKE);
        g.drawLine(50, 0, 43, 10, STROKE);

        float[] hx = {32, 46, 49, 43, 32, 21, 15, 18};
        float[] hy = {4, 8, 18, 28, 31, 28, 18, 8};
        setGrad(18, 5, 0xFF6E4CC9, 46, 30, 0xFF21154A);
        fillPolygon(g, hx, hy);
        setStroke(rgba(p1, 210), 1.2f);
        drawPolygon(g, hx, hy);

        if (backView) {
            setStroke(p1, 1.2f);
            g.drawLine(32, 5, 32, 29, STROKE);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF0A0C1A);
            fillPolygon(g, new float[] {18 + vx, 32 + vx, 46 + vx, 43 + vx, 32 + vx, 21 + vx},
                    new float[] {14 + vy, 12 + vy, 14 + vy, 23 + vy, 25 + vy, 23 + vy});
            setGrad(20 + vx, 14 + vy, p1, 44 + vx, 22 + vy, p2);
            fillPolygon(g, new float[] {20 + vx, 32 + vx, 44 + vx, 41 + vx, 32 + vx, 23 + vx},
                    new float[] {16 + vy, 14 + vy, 16 + vy, 21 + vy, 23 + vy, 21 + vy});
            double scan = ((millis % 1500L) / 1500.0);
            float sx = 21 + vx + (float) (scan * 20.0);
            setColor(0xE6FFFFFF);
            fillRect(g, sx, 15 + vy, 3, 7);
        }
    }

    private static void paintSolarFlare(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        float flameWave = (float) (Math.sin(millis * 0.011) * 3.0);
        TMP_PATH.reset();
        TMP_PATH.moveTo(13, 25);
        TMP_PATH.lineTo(51, 25);
        TMP_PATH.quadTo(59 + flameWave, 38, 53 - flameWave, 55);
        TMP_PATH.lineTo(42, 48);
        TMP_PATH.lineTo(32 + flameWave * 0.6f, 58);
        TMP_PATH.lineTo(22, 48);
        TMP_PATH.lineTo(11 + flameWave, 55);
        TMP_PATH.quadTo(5 - flameWave, 38, 13, 25);
        TMP_PATH.close();
        setGrad(32, 25, 0xFFFFE169, 32, 57, 0xFFC92008);
        g.drawPath(TMP_PATH, FILL);

        int lLeg = 43 + (int) Math.round(legSwing);
        int rLeg = 43 - (int) Math.round(legSwing);
        setGrad(17, 43, 0xFF8C2814, 30, 58, 0xFF360D08);
        fillRoundRect(g, 17, lLeg, 13, 16, 4);
        fillRoundRect(g, 34, rLeg, 13, 16, 4);
        setColor(0xFFFFC94D);
        fillRect(g, 19, lLeg + 3, 9, 2);
        fillRect(g, 36, rLeg + 3, 9, 2);

        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        setGrad(7, 29, 0xFFA33217, 17, 47, 0xFF451109);
        fillRoundRect(g, 8, lArm, 10, 16, 4);
        fillRoundRect(g, 46, rArm, 10, 16, 4);

        setGrad(3, 19, 0xFFFFDA5C, 18, 33, 0xFFC73010);
        fillPolygon(g, new float[] {18, 3, 9, 6, 17}, new float[] {24, 18, 27, 34, 33});
        fillPolygon(g, new float[] {46, 61, 55, 58, 47}, new float[] {24, 18, 27, 34, 33});

        setGrad(16, 24, 0xFF9C2D14, 48, 49, 0xFF3A0F08);
        fillRoundRect(g, 15, 25, 34, 24, 8);
        setStroke(0xFFFFB833, 1.3f);
        g.drawLine(18, 29, 26, 35, STROKE);
        g.drawLine(46, 29, 38, 35, STROKE);
        g.drawLine(20, 44, 27, 39, STROKE);
        g.drawLine(44, 44, 37, 39, STROKE);

        if (backView) {
            radialGlow(g, 32, 36, 10f, 0xFFFFF1A6, rgba(0xFFFF4E12, 0));
            setColor(0xFFFFE066);
            drawStar(g, 32, 36, 7f, 2.5f, 6, millis * 0.004);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : 0xFFFFF2A6;
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.009);
            radialGlow(g, 32 + lookX, 36, (float) (10.5 + pulse * 2.5), rgba(core, 235), rgba(0xFFFF420A, 0));
            setColor(Color.WHITE);
            fillOval(g, 29 + lookX, 33, 6, 6);
        }

        // Blazing 7-spike Sunburst Crown
        double crownPulse = Math.sin(millis * 0.008) * 1.4;
        setGrad(32, -5, 0xFFFFF6B8, 32, 16, 0xFFFF5A12);
        for (int i = -3; i <= 3; i++) {
            double ang = -Math.PI * 0.5 + i * 0.34;
            double len = (i == 0 ? 18.0 : (Math.abs(i) == 1 ? 15.5 : 13.0)) + crownPulse;
            float bx = (float) (32 + Math.cos(ang) * 9.0);
            float by = (float) (13 + Math.sin(ang) * 8.0);
            float tx = (float) (32 + Math.cos(ang) * (9.0 + len));
            float ty = (float) (13 + Math.sin(ang) * (8.0 + len));
            float px = (float) (-Math.sin(ang) * 2.8);
            float py = (float) (Math.cos(ang) * 2.8);
            TMP_PATH.reset();
            TMP_PATH.moveTo(bx + px, by + py);
            TMP_PATH.lineTo(tx, ty);
            TMP_PATH.lineTo(bx - px, by - py);
            TMP_PATH.close();
            g.drawPath(TMP_PATH, FILL);
        }

        float[] hx = {20, 44, 48, 44, 32, 20, 16};
        float[] hy = {6, 6, 15, 28, 32, 28, 15};
        setGrad(18, 5, 0xFFC74018, 46, 30, 0xFF451208);
        fillPolygon(g, hx, hy);
        setStroke(0xFFFFCC52, 1.3f);
        drawPolygon(g, hx, hy);

        if (backView) {
            setColor(0xFFFFC94D);
            fillRect(g, 30, 8, 4, 18);
        } else {
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF1C0804);
            fillRect(g, 19 + vx, 14 + vy, 26, 6);
            fillRect(g, 29 + vx, 16 + vy, 6, 13);
            setColor(0xFFFFA824);
            fillRect(g, 21 + vx, 15 + vy, 22, 4);
            fillRect(g, 30 + vx, 17 + vy, 4, 10);
            setColor(Color.WHITE);
            fillOval(g, 23 + vx, 15 + vy, 5, 3);
            fillOval(g, 36 + vx, 15 + vy, 5, 3);
        }
    }

    private static void paintVoidWalker(Skin skin, Canvas g, long millis, int lookX, int lookY,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        double t = millis * 0.006;
        float w1 = (float) (Math.sin(t) * 3.0);
        float w2 = (float) (Math.cos(t * 1.3) * 2.5);

        TMP_PATH.reset();
        TMP_PATH.moveTo(14, 24);
        TMP_PATH.lineTo(50, 24);
        TMP_PATH.quadTo(56, 38, 49 + w1, 53);
        TMP_PATH.lineTo(42, 46 + w2);
        TMP_PATH.lineTo(37 - w2, 56);
        TMP_PATH.lineTo(32, 49 + w1 * 0.5f);
        TMP_PATH.lineTo(26 + w2, 56);
        TMP_PATH.lineTo(22, 46 - w2);
        TMP_PATH.lineTo(15 - w1, 53);
        TMP_PATH.quadTo(8, 38, 14, 24);
        TMP_PATH.close();
        setGrad(32, 22, 0xFF3A2373, 32, 56, 0xFF0C061F);
        g.drawPath(TMP_PATH, FILL);
        setStroke(rgba(accent, 170), 1.3f);
        g.drawPath(TMP_PATH, STROKE);

        setColor(0xFF281754);
        fillPolygon(g, new float[] {15, 6, 13, 19}, new float[] {27, 38 + w1 * 0.5f, 44, 34});
        fillPolygon(g, new float[] {49, 58, 51, 45}, new float[] {27, 38 - w1 * 0.5f, 44, 34});
        radialGlow(g, 8, 40 + w1 * 0.5f, 4.5f, rgba(accent, 210), rgba(accent, 0));
        radialGlow(g, 56, 40 - w1 * 0.5f, 4.5f, rgba(accent, 210), rgba(accent, 0));

        if (!backView) {
            int rim = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            radialGlow(g, 32 + lookX, 36, 11f, rgba(rim, 220), rgba(0xFF5218CC, 0));
            setColor(0xFF05020C);
            fillOval(g, 28 + lookX, 32, 8, 8);
            setStroke(Color.WHITE, 1.2f);
            drawOval(g, 28 + lookX, 32, 8, 8);
        } else {
            setColor(rgba(accent, 200));
            drawDiamond(g, 32, 36, 5.5f, 9f);
        }

        TMP_PATH.reset();
        TMP_PATH.moveTo(32, -1);
        TMP_PATH.cubicTo(49, 6, 53, 21, 48, 31);
        TMP_PATH.lineTo(32, 29);
        TMP_PATH.lineTo(16, 31);
        TMP_PATH.cubicTo(11, 21, 15, 6, 32, -1);
        TMP_PATH.close();
        setGrad(18, 2, 0xFF492A8F, 46, 31, 0xFF13092B);
        g.drawPath(TMP_PATH, FILL);
        setStroke(rgba(accent, 200), 1.4f);
        g.drawPath(TMP_PATH, STROKE);

        if (backView) {
            setStroke(rgba(accent, 145), 1.2f);
            g.drawLine(32, 1, 32, 28, STROKE);
        } else {
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF05020E);
            fillOval(g, 19 + vx, 9 + vy, 26, 20);
            radialGlow(g, 26 + vx, 18 + vy, 6f, rgba(accent, 230), rgba(accent, 0));
            radialGlow(g, 38 + vx, 18 + vy, 6f, rgba(accent, 230), rgba(accent, 0));
            setColor(Color.WHITE);
            fillPolygon(g, new float[] {23 + vx, 29 + vx, 27 + vx, 24 + vx},
                    new float[] {16 + vy, 18 + vy, 20 + vy, 19 + vy});
            fillPolygon(g, new float[] {41 + vx, 35 + vx, 37 + vx, 40 + vx},
                    new float[] {16 + vy, 18 + vy, 20 + vy, 19 + vy});
            setColor(0xFFF0C9FF);
            drawDiamond(g, 32 + vx, 12 + vy, 2.2f, 3.2f);
        }
    }

    private static void paintCelestial(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        float capeWave = (float) (Math.sin(millis * 0.0045) * 2.0);
        TMP_PATH.reset();
        TMP_PATH.moveTo(15, 25);
        TMP_PATH.lineTo(49, 25);
        TMP_PATH.quadTo(56 + capeWave, 41, 52 + capeWave, 56);
        TMP_PATH.lineTo(12 - capeWave, 56);
        TMP_PATH.quadTo(8 - capeWave, 41, 15, 25);
        TMP_PATH.close();
        setGrad(32, 25, 0xFF16385C, 32, 56, 0xFF09162E);
        g.drawPath(TMP_PATH, FILL);
        setStroke(accent, 1.3f);
        g.drawPath(TMP_PATH, STROKE);
        setColor(0xFFFFF6C7);
        fillOval(g, 18, 49, 2, 2);
        fillOval(g, 45, 50, 2, 2);
        fillOval(g, 31, 52, 2, 2);

        paintStandardLegs(g, legSwing * 0.7, 0xFF1F5275, 0xFF112A42, accent);

        int lArm = 30 - (int) Math.round(legSwing * 0.6);
        int rArm = 30 + (int) Math.round(legSwing * 0.6);
        setGrad(8, 29, 0xFF28678F, 18, 46, 0xFF112F47);
        fillRoundRect(g, 9, lArm, 9, 16, 5);
        fillRoundRect(g, 46, rArm, 9, 16, 5);
        setGrad(6, 22, 0xFFFFF0A3, 19, 31, 0xFFC48B20);
        fillPolygon(g, new float[] {18, 7, 10, 18}, new float[] {24, 21, 31, 31});
        fillPolygon(g, new float[] {46, 57, 54, 46}, new float[] {24, 21, 31, 31});

        setGrad(16, 24, 0xFF276B94, 48, 49, 0xFF102D45);
        fillRoundRect(g, 15, 25, 34, 24, 10);
        setStroke(accent, 1.3f);
        drawRoundRect(g, 16, 26, 32, 22, 9);

        if (backView) {
            setColor(accent);
            drawStar(g, 32, 36, 7.5f, 2.5f, 4, 0.0);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            radialGlow(g, 32 + lookX, 36, 9.5f, rgba(core, 210), rgba(0xFF52C8FF, 0));
            setColor(Color.WHITE);
            drawStar(g, 32 + lookX, 36, 6.5f, 2f, 4, 0.0);
        }

        // Floating Radiant Golden Halo
        float haloBob = (float) (Math.sin(millis * 0.006) * 1.1);
        radialGlow(g, 32, 1 + haloBob, 14f, rgba(accent, 130), rgba(accent, 0));
        setStroke(0xFFFFF4AD, 2.2f);
        drawOval(g, 19, -2.5f + haloBob, 26, 6.5f);
        setStroke(Color.WHITE, 1.0f);
        drawOval(g, 21, -1.7f + haloBob, 22, 4.8f);

        setGrad(18, 5, 0xFF2B75A1, 46, 30, 0xFF112D47);
        fillRoundRect(g, 16, 5, 32, 26, 14);
        setGrad(20, 3, 0xFFFFF3AB, 44, 13, 0xFFC78F24);
        fillPolygon(g, new float[] {16, 22, 26, 32, 38, 42, 48, 45, 32, 19},
                new float[] {13, 4, 9, 1, 9, 4, 13, 15, 11, 15});

        if (backView) {
            setColor(accent);
            fillOval(g, 29, 16, 6, 4);
        } else {
            int vx = lookX * 3;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF0A1626);
            fillRoundRect(g, 19 + vx, 13 + vy, 26, 14, 8);
            setGrad(21 + vx, 14 + vy, 0xFFFFF4B8, 43 + vx, 25 + vy, 0xFF3BA8DB);
            fillRoundRect(g, 21 + vx, 15 + vy, 22, 10, 6);
            setColor(Color.WHITE);
            drawStar(g, 32 + vx, 20 + vy, 4.8f, 1.3f, 4, millis * 0.0025);
        }
    }

    private static void paintOmegaPhantom(Skin skin, Canvas g, long millis, int lookX, int lookY, double legSwing,
            boolean backView, boolean lowVital) {
        int accent = skin.accent;
        int magenta = 0xFFFF38B8;
        float bladeBob = (float) (Math.sin(millis * 0.008) * 2.0);

        setGrad(1, 14, accent, 15, 36, magenta);
        fillPolygon(g, new float[] {16, 0, 7, 1, 16},
                new float[] {24, 12 + bladeBob, 25, 35 + bladeBob, 33});
        fillPolygon(g, new float[] {48, 64, 57, 63, 48},
                new float[] {24, 12 - bladeBob, 25, 35 - bladeBob, 33});

        int lLeg = 43 + (int) Math.round(legSwing);
        int rLeg = 43 - (int) Math.round(legSwing);
        setGrad(18, 43, 0xFF462366, 30, 58, 0xFF160A24);
        fillPolygon(g, new float[] {18, 30, 28, 17}, new float[] {lLeg, lLeg, lLeg + 16, lLeg + 16});
        fillPolygon(g, new float[] {34, 46, 47, 36}, new float[] {rLeg, rLeg, rLeg + 16, rLeg + 16});
        setStroke(accent, 1.3f);
        g.drawLine(23, lLeg + 2, 22, lLeg + 14, STROKE);
        setStroke(magenta, 1.3f);
        g.drawLine(41, rLeg + 2, 42, rLeg + 14, STROKE);

        int lArm = 30 - (int) Math.round(legSwing * 0.7);
        int rArm = 30 + (int) Math.round(legSwing * 0.7);
        setGrad(8, 28, 0xFF4F2775, 18, 46, 0xFF1A0B29);
        fillRoundRect(g, 9, lArm, 9, 16, 4);
        fillRoundRect(g, 46, rArm, 9, 16, 4);
        setColor(accent);
        fillPolygon(g, new float[] {10, 13, 17}, new float[] {lArm + 15, lArm + 21, lArm + 15});
        fillPolygon(g, new float[] {47, 51, 54}, new float[] {rArm + 15, rArm + 21, rArm + 15});

        float[] tx = {14, 32, 50, 45, 32, 19};
        float[] ty = {25, 22, 25, 47, 50, 47};
        setGrad(16, 23, 0xFF522878, 48, 50, 0xFF140821);
        fillPolygon(g, tx, ty);
        setStroke(rgba(accent, 180), 1.2f);
        drawPolygon(g, tx, ty);

        if (backView) {
            radialGlow(g, 32, 36, 10f, rgba(magenta, 195), rgba(accent, 0));
            setColor(accent);
            fillRect(g, 30, 27, 4, 18);
            setColor(Color.WHITE);
            drawDiamond(g, 32, 36, 4f, 5.5f);
        } else {
            int core = lowVital && ((millis / 240L) % 2 == 0) ? Palette.RED : accent;
            double pulse = 0.5 + 0.5 * Math.sin(millis * 0.011);
            radialGlow(g, 32 + lookX, 36, (float) (11.0 + pulse * 2.0), rgba(core, 220), rgba(magenta, 0));
            setStroke(magenta, 1.5f);
            drawOval(g, 26 + lookX, 30, 12, 12);
            setColor(core);
            drawDiamond(g, 32 + lookX, 36, 5f, 5f);
            setColor(Color.WHITE);
            fillOval(g, 30 + lookX, 34, 4, 4);
        }

        // Swept-back twin curved Cyber-Oni / Reaper Horns
        setGrad(14, -3, accent, 24, 14, 0xFF2A1242);
        fillPolygon(g, new float[] {21, 10, 15, 26}, new float[] {12, -3, 10, 9});
        setGrad(50, -3, magenta, 40, 14, 0xFF2A1242);
        fillPolygon(g, new float[] {43, 54, 49, 38}, new float[] {12, -3, 10, 9});

        float[] hx = {32, 45, 49, 44, 32, 20, 15, 19};
        float[] hy = {4, 7, 17, 29, 33, 29, 17, 7};
        setGrad(18, 5, 0xFF592C82, 46, 32, 0xFF160924);
        fillPolygon(g, hx, hy);
        setStroke(rgba(accent, 190), 1.2f);
        drawPolygon(g, hx, hy);

        if (backView) {
            setColor(magenta);
            fillRect(g, 30, 8, 4, 19);
        } else {
            int vx = lookX * 2;
            int vy = lookY > 0 ? 1 : 0;
            setColor(0xFF08040E);
            fillPolygon(g, new float[] {18 + vx, 46 + vx, 42 + vx, 32 + vx, 22 + vx},
                    new float[] {14 + vy, 14 + vy, 27 + vy, 30 + vy, 27 + vy});
            radialGlow(g, 25 + vx, 18 + vy, 5.5f, rgba(accent, 235), rgba(accent, 0));
            radialGlow(g, 39 + vx, 18 + vy, 5.5f, rgba(accent, 235), rgba(accent, 0));
            setColor(0xFFD9FFF8);
            fillPolygon(g, new float[] {21 + vx, 29 + vx, 28 + vx, 22 + vx},
                    new float[] {16 + vy, 19 + vy, 21 + vy, 19 + vy});
            fillPolygon(g, new float[] {43 + vx, 35 + vx, 36 + vx, 42 + vx},
                    new float[] {16 + vy, 19 + vy, 21 + vy, 19 + vy});
            setColor(rgba(magenta, 210));
            fillRect(g, 26 + vx, 24 + vy, 2, 3);
            fillRect(g, 31 + vx, 25 + vy, 2, 3);
            fillRect(g, 36 + vx, 24 + vy, 2, 3);
        }
    }

    private static void paintOmegaEcho(Canvas g, float dx, float dy, int color, int alpha) {
        g.save();
        g.translate(dx, dy);
        setColor(rgba(color, alpha));
        fillPolygon(g, new float[] {14, 32, 50, 45, 32, 19}, new float[] {25, 22, 25, 47, 50, 47});
        fillPolygon(g, new float[] {32, 45, 49, 44, 32, 20, 15, 19}, new float[] {4, 7, 17, 29, 33, 29, 17, 7});
        fillPolygon(g, new float[] {21, 10, 15, 26}, new float[] {12, -3, 10, 9});
        fillPolygon(g, new float[] {43, 54, 49, 38}, new float[] {12, -3, 10, 9});
        g.restore();
    }

    // =========================================================================
    // PREMIUM BACKDROP & FOREGROUND VIP VFX (EXACT PC PARITY)
    // =========================================================================

    private static void paintPremiumBackdrop(Skin skin, Canvas g, double phase, long millis, float bobY) {
        int accent = skin.accent;
        double pulse = 0.5 + 0.5 * Math.sin(phase * 2.0);
        float cy = 32f + bobY * 0.4f;

        switch (skin) {
            case BIOMED -> {
                radialGlow(g, 32f, cy, 34f, rgba(accent, 75 + (int) (40 * pulse)), rgba(accent, 0));
                g.save();
                g.translate(32f, cy);
                g.rotate((float) Math.toDegrees(phase * 0.5));
                setStroke(rgba(accent, 115), 1.3f);
                TMP_PATH.reset();
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3.0;
                    float hx = (float) (Math.cos(a) * 29.0);
                    float hy = (float) (Math.sin(a) * 29.0);
                    if (i == 0) TMP_PATH.moveTo(hx, hy);
                    else TMP_PATH.lineTo(hx, hy);
                }
                TMP_PATH.close();
                g.drawPath(TMP_PATH, STROKE);
                g.restore();

                Path strandA = new Path();
                Path strandB = new Path();
                for (int i = 0; i <= 18; i++) {
                    double frac = i / 18.0;
                    float yy = (float) (4.0 + frac * 56.0);
                    double ang = frac * Math.PI * 3.0 + phase * 2.0;
                    float xa = (float) (32.0 + Math.sin(ang) * 24.0);
                    float xb = (float) (32.0 - Math.sin(ang) * 24.0);
                    if (i == 0) {
                        strandA.moveTo(xa, yy);
                        strandB.moveTo(xb, yy);
                    } else {
                        strandA.lineTo(xa, yy);
                        strandB.lineTo(xb, yy);
                    }
                    if (i % 3 == 0 && i > 0 && i < 18) {
                        setStroke(rgba(0xFF9BFFC2, 95), 1.0f);
                        g.drawLine(xa, yy, xb, yy, STROKE);
                    }
                }
                setStroke(rgba(accent, 145), 1.6f);
                g.drawPath(strandA, STROKE);
                setStroke(rgba(0xFF2BFFB8, 125), 1.6f);
                g.drawPath(strandB, STROKE);
            }
            case CYBER_PRISM -> {
                int p1 = prismColor(millis, 0.0);
                int p2 = prismColor(millis, 0.33);
                int p3 = prismColor(millis, 0.66);
                radialGlow(g, 32f, cy, 35f, rgba(p1, 75), rgba(p2, 0));

                float[][] verts = new float[6][2];
                for (int i = 0; i < 4; i++) {
                    double a = phase + i * Math.PI * 0.5;
                    verts[i][0] = (float) (32.0 + Math.cos(a) * 31.0);
                    verts[i][1] = (float) (cy + Math.sin(a) * 14.0);
                }
                verts[4][0] = 32f; verts[4][1] = cy - 30f;
                verts[5][0] = 32f; verts[5][1] = cy + 30f;

                for (int i = 0; i < 4; i++) {
                    int next = (i + 1) % 4;
                    setStroke(rgba(i % 2 == 0 ? p1 : p2, 165), 1.25f);
                    g.drawLine(verts[i][0], verts[i][1], verts[next][0], verts[next][1], STROKE);
                    setStroke(rgba(p2, 130), 1.25f);
                    g.drawLine(verts[i][0], verts[i][1], verts[4][0], verts[4][1], STROKE);
                    setStroke(rgba(p3, 130), 1.25f);
                    g.drawLine(verts[i][0], verts[i][1], verts[5][0], verts[5][1], STROKE);
                }
                double beam = Math.sin(phase * 3.0);
                if (beam > 0.2) {
                    setStroke(rgba(p1, (int) (130 * beam)), 1.6f);
                    g.drawLine(4, cy + 16, 60, cy - 18, STROKE);
                    setStroke(rgba(p3, (int) (110 * beam)), 1.6f);
                    g.drawLine(6, cy - 14, 58, cy + 18, STROKE);
                }
            }
            case SOLAR_FLARE -> {
                radialGlow(g, 32f, cy, (float) (36.0 + pulse * 3.0),
                        rgba(0xFFFFF4A8, 115 + (int) (40 * pulse)), rgba(0xFFFF2A00, 0));
                radialGlow(g, 32f, cy, 26f, rgba(0xFFFF9C2B, 120), rgba(0xFFFF2A00, 0));

                for (int i = 0; i < 5; i++) {
                    double a = phase * 0.7 + i * (Math.PI * 2.0 / 5.0);
                    float sx = (float) (32.0 + Math.cos(a) * 23.0);
                    float sy = (float) (cy + Math.sin(a) * 23.0);
                    float ex = (float) (32.0 + Math.cos(a + 0.55) * 23.0);
                    float ey = (float) (cy + Math.sin(a + 0.55) * 23.0);
                    double ctrlR = 32.0 + Math.sin(phase * 3.0 + i) * 4.0;
                    float cx2 = (float) (32.0 + Math.cos(a + 0.27) * ctrlR);
                    float cy2 = (float) (cy + Math.sin(a + 0.27) * ctrlR);
                    TMP_PATH.reset();
                    TMP_PATH.moveTo(sx, sy);
                    TMP_PATH.quadTo(cx2, cy2, ex, ey);
                    setStroke(rgba(i % 2 == 0 ? 0xFFFFD24C : 0xFFFF591C, 165), 2.2f);
                    g.drawPath(TMP_PATH, STROKE);
                }
                drawTiltedRingHalf(g, 32f, cy, 31f, 12f, -0.32, true, rgba(0xFFFF9A2E, 140), 1.6f);
            }
            case VOID_WALKER -> {
                radialGlow(g, 32f, cy, 36f, rgba(0xFF6E24E0, 110 + (int) (40 * pulse)), rgba(accent, 0));
                radialGlow(g, 32f, cy, 20f, rgba(0xFF160533, 170), rgba(0xFF6E24E0, 0));

                drawTiltedRingHalf(g, 32f, cy, 32f, 11.5f, 0.42, true, rgba(accent, 195), 2.1f);
                drawTiltedRingHalf(g, 32f, cy, 30f, 10.5f, -0.48, true, rgba(0xFFFF52D9, 165), 1.8f);

                setStroke(rgba(0xFFE0B3FF, 150), 1.3f);
                drawLightning(g, 3, cy - 16, 15, cy - 4, 3.2f, 4, millis / 140L);
                drawLightning(g, 61, cy + 12, 49, cy + 2, 3.2f, 4, millis / 140L + 11);
            }
            case CELESTIAL -> {
                radialGlow(g, 32f, cy, 36f, rgba(accent, 90 + (int) (35 * pulse)), rgba(0xFF2F7CFF, 0));
                radialGlow(g, 20f, cy - 6f, 20f, rgba(0xFF52C8FF, 75), rgba(0xFF52C8FF, 0));
                radialGlow(g, 44f, cy + 4f, 20f, rgba(accent, 75), rgba(accent, 0));

                g.save();
                g.translate(32f, cy - 2f);
                g.rotate((float) Math.toDegrees(phase * 0.45));
                setStroke(rgba(accent, 125), 1.1f);
                g.drawCircle(0f, 0f, 25f, STROKE);
                g.drawCircle(0f, 0f, 21f, STROKE);
                for (int t = 0; t < 2; t++) {
                    TMP_PATH.reset();
                    for (int i = 0; i < 3; i++) {
                        double a = t * Math.PI + i * (Math.PI * 2.0 / 3.0);
                        float px = (float) (Math.cos(a) * 23.0);
                        float py = (float) (Math.sin(a) * 23.0);
                        if (i == 0) TMP_PATH.moveTo(px, py);
                        else TMP_PATH.lineTo(px, py);
                    }
                    TMP_PATH.close();
                    g.drawPath(TMP_PATH, STROKE);
                }
                g.restore();

                float flap = (float) (Math.sin(millis * 0.005) * 3.2);
                paintSeraphWings(g, cy, flap);
            }
            case OMEGA_PHANTOM -> {
                int magenta = 0xFFFF38B8;
                radialGlow(g, 32f, cy, 37f, rgba(magenta, 95 + (int) (40 * pulse)), rgba(magenta, 0));
                radialGlow(g, 32f, cy, 27f, rgba(accent, 110 + (int) (35 * pulse)), rgba(accent, 0));

                double wave = (millis % 1800L) / 1800.0;
                float wr = (float) (14.0 + wave * 24.0);
                setStroke(rgba(accent, (int) (145 * (1.0 - wave))), 1.5f);
                g.drawCircle(32f, cy, wr, STROKE);

                drawTiltedRingHalf(g, 32f, cy, 33f, 12.5f, 0.36, true, rgba(magenta, 210), 2.3f);
                drawTiltedRingHalf(g, 32f, cy, 29f, 11.0f, -0.36, true, rgba(accent, 220), 2.1f);
            }
            default -> { }
        }
    }

    private static void paintSeraphWings(Canvas g, float cy, float flap) {
        for (int side = -1; side <= 1; side += 2) {
            TMP_PATH.reset();
            TMP_PATH.moveTo(32 + side * 12, cy - 5);
            TMP_PATH.quadTo(32 + side * 26, cy - 22 - flap, 32 + side * 37, cy - 17 - flap * 1.2f);
            TMP_PATH.quadTo(32 + side * 29, cy - 6 - flap * 0.4f, 32 + side * 14, cy + 1);
            TMP_PATH.close();
            setGrad(32 + side * 12, cy - 6, 0xFFFFF7C2, 32 + side * 36, cy - 18, 0xFF52C8FF);
            g.drawPath(TMP_PATH, FILL);
            setStroke(rgba(Color.WHITE, 195), 1.1f);
            g.drawPath(TMP_PATH, STROKE);

            TMP_PATH.reset();
            TMP_PATH.moveTo(32 + side * 13, cy + 1);
            TMP_PATH.quadTo(32 + side * 26, cy - 6 - flap * 0.6f, 32 + side * 35, cy - 1 - flap * 0.7f);
            TMP_PATH.quadTo(32 + side * 26, cy + 7, 32 + side * 14, cy + 7);
            TMP_PATH.close();
            setGrad(32 + side * 13, cy, 0xFFFFE27A, 32 + side * 34, cy + 2, 0xFF63D9FF);
            g.drawPath(TMP_PATH, FILL);

            TMP_PATH.reset();
            TMP_PATH.moveTo(32 + side * 13, cy + 7);
            TMP_PATH.quadTo(32 + side * 23, cy + 9, 32 + side * 30, cy + 15 - flap * 0.4f);
            TMP_PATH.quadTo(32 + side * 20, cy + 16, 32 + side * 13, cy + 12);
            TMP_PATH.close();
            setColor(rgba(0xFFFFE27A, 205));
            g.drawPath(TMP_PATH, FILL);
        }
    }

    private static void paintPremiumOverlay(Skin skin, Canvas g, double phase, long millis, float bobY) {
        int accent = skin.accent;
        float cy = 32f + bobY * 0.4f;

        switch (skin) {
            case BIOMED -> {
                for (int i = 0; i < 3; i++) {
                    double a = phase + i * (Math.PI * 2.0 / 3.0);
                    float ox = (float) (32.0 + Math.cos(a) * 29.0);
                    float oy = (float) (cy + Math.sin(a) * 23.0);
                    radialGlow(g, ox, oy, 6f, rgba(accent, 185), rgba(accent, 0));
                    setColor(0xFFD2FFE0);
                    drawHex(g, ox, oy, 3.6f);
                    setColor(0xFF0C6638);
                    g.drawCircle(ox, oy, 1.2f, FILL);
                }
                for (int i = 0; i < 5; i++) {
                    double f = ((millis * 0.00085) + i * 0.21) % 1.0;
                    float sx = (float) (12.0 + i * 10.0 + Math.sin(f * 6.0 + i) * 3.0);
                    float sy = (float) (56.0 - f * 52.0);
                    int al = (int) (Math.sin(f * Math.PI) * 195.0);
                    setColor(rgba(accent, al));
                    g.drawCircle(sx, sy, 1.6f, FILL);
                }
            }
            case CYBER_PRISM -> {
                for (int i = 0; i < 4; i++) {
                    double a = phase * 1.25 + i * (Math.PI * 0.5);
                    int shardCol = prismColor(millis, i * 0.25);
                    for (int s = 1; s <= 4; s++) {
                        double ta = a - s * 0.16;
                        float tx = (float) (32.0 + Math.cos(ta) * 30.0);
                        float ty = (float) (cy + Math.sin(ta) * 17.0);
                        setColor(rgba(shardCol, 150 - s * 32));
                        float sz = 3.2f - s * 0.55f;
                        g.drawCircle(tx, ty, sz, FILL);
                    }
                    float ox = (float) (32.0 + Math.cos(a) * 30.0);
                    float oy = (float) (cy + Math.sin(a) * 17.0);
                    radialGlow(g, ox, oy, 6.5f, rgba(shardCol, 210), rgba(shardCol, 0));
                    setColor(shardCol);
                    drawDiamond(g, ox, oy, 3.6f, 5.2f);
                    setColor(Color.WHITE);
                    drawDiamond(g, ox, oy, 1.5f, 2.5f);
                }
                float scanY = (float) (((millis % 1700L) / 1700.0) * 58.0 + 3.0);
                setStroke(rgba(prismColor(millis, 0.5), 110), 1.2f);
                g.drawLine(8, scanY, 56, scanY, STROKE);
            }
            case SOLAR_FLARE -> {
                drawTiltedRingHalf(g, 32f, cy, 31f, 12f, -0.32, false, rgba(0xFFFFE169, 185), 1.8f);
                for (int i = 0; i < 3; i++) {
                    double a = phase * 1.35 + i * (Math.PI * 2.0 / 3.0);
                    for (int s = 5; s >= 1; s--) {
                        double ta = a - s * 0.14;
                        float[] tp = tiltedPoint(32, cy, 30.5, 12.5, -0.32, ta);
                        int trailCol = blend(0xFFFFF08A, 0xFFFF2A00, s / 5.0);
                        float r = 3.6f - s * 0.48f;
                        setColor(rgba(trailCol, 200 - s * 32));
                        g.drawCircle(tp[0], tp[1], r, FILL);
                    }
                    float[] p = tiltedPoint(32, cy, 30.5, 12.5, -0.32, a);
                    radialGlow(g, p[0], p[1], 7.5f, 0xFFFFF6B8, rgba(0xFFFF3800, 0));
                    setColor(Color.WHITE);
                    g.drawCircle(p[0], p[1], 2.3f, FILL);
                }
                for (int i = 0; i < 6; i++) {
                    double f = ((millis * 0.0011) + i * 0.17) % 1.0;
                    float ex = (float) (10.0 + i * 9.0 + Math.sin(f * 8.0 + i) * 3.5);
                    float ey = (float) (58.0 - f * 56.0);
                    int al = (int) (Math.sin(f * Math.PI) * 220.0);
                    setColor(rgba(i % 2 == 0 ? 0xFFFFE670 : 0xFFFF5214, al));
                    g.drawCircle(ex, ey, 1.3f, FILL);
                }
            }
            case VOID_WALKER -> {
                drawTiltedRingHalf(g, 32f, cy, 32f, 11.5f, 0.42, false, rgba(accent, 235), 2.2f);
                drawTiltedRingHalf(g, 32f, cy, 30f, 10.5f, -0.48, false, rgba(0xFFFF66E0, 215), 1.9f);
                for (int i = 0; i < 4; i++) {
                    double tilt = (i % 2 == 0) ? 0.42 : -0.48;
                    double a = (i % 2 == 0 ? phase * 1.4 : -phase * 1.6) + i * Math.PI * 0.5;
                    float[] p = tiltedPoint(32, cy, 31.0, 11.0, tilt, a);
                    int col = (i % 2 == 0) ? accent : 0xFFFF6EF0;
                    radialGlow(g, p[0], p[1], 5.5f, rgba(col, 220), rgba(col, 0));
                    setColor(Color.WHITE);
                    drawDiamond(g, p[0], p[1], 2.2f, 3.2f);
                }
            }
            case CELESTIAL -> {
                for (int i = 0; i < 5; i++) {
                    double a = phase * 0.9 + i * (Math.PI * 2.0 / 5.0);
                    double rx = 31.0 + Math.sin(phase * 2.0 + i) * 2.5;
                    double ry = 26.0;
                    float ox = (float) (32.0 + Math.cos(a) * rx);
                    float oy = (float) (cy + Math.sin(a) * ry);
                    float twinkle = (float) (0.55 + 0.45 * Math.sin(millis * 0.01 + i * 1.9));
                    int col = (i % 2 == 0) ? 0xFFFFF4AD : 0xFF80E5FF;
                    radialGlow(g, ox, oy, 6f * twinkle + 1.5f, rgba(col, 210), rgba(col, 0));
                    setColor(Color.WHITE);
                    drawStar(g, ox, oy, 4.5f * twinkle + 1.0f, 1.2f, 4, phase * 0.5);
                }
            }
            case OMEGA_PHANTOM -> {
                int magenta = 0xFFFF38B8;
                drawTiltedRingHalf(g, 32f, cy, 33f, 12.5f, 0.36, false, rgba(magenta, 235), 2.4f);
                drawTiltedRingHalf(g, 32f, cy, 29f, 11.0f, -0.36, false, rgba(accent, 240), 2.2f);

                long boltSeed = millis / 85L;
                setStroke(rgba(accent, 230), 1.5f);
                float[] b1 = tiltedPoint(32, cy, 30.0, 11.5, -0.36, phase * 2.0);
                drawLightning(g, 13, 18 + bobY, b1[0], b1[1], 3.8f, 5, boltSeed);
                setStroke(rgba(magenta, 225), 1.5f);
                float[] b2 = tiltedPoint(32, cy, 32.0, 12.5, 0.36, -phase * 2.0 + 2.1);
                drawLightning(g, 51, 18 + bobY, b2[0], b2[1], 3.8f, 5, boltSeed + 7);

                for (int i = 0; i < 4; i++) {
                    boolean inner = i % 2 == 0;
                    double a = (inner ? phase * 1.5 : -phase * 1.35) + i * Math.PI * 0.5;
                    float[] p = tiltedPoint(32, cy, inner ? 29.0 : 33.0, inner ? 11.0 : 12.5,
                            inner ? -0.36 : 0.36, a);
                    int col = inner ? accent : magenta;
                    radialGlow(g, p[0], p[1], 6.5f, rgba(col, 235), rgba(col, 0));
                    setColor(Color.WHITE);
                    drawDiamond(g, p[0], p[1], 2.8f, 4.2f);
                }

                float crownY = (float) (-1.5 + bobY + Math.sin(millis * 0.008) * 1.2);
                radialGlow(g, 32f, crownY, 9f, rgba(Palette.GOLD, 220), rgba(accent, 0));
                setColor(Palette.GOLD);
                drawDiamond(g, 32f, crownY, 4.5f, 5.8f);
                setColor(Color.WHITE);
                drawStar(g, 32f, crownY, 5.2f, 1.3f, 4, phase);
            }
            default -> { }
        }
    }

    // =========================================================================
    // SHARED DRAWING PRIMITIVES & MATH HELPERS (1-TO-1 WITH DESKTOP Skin.java)
    // =========================================================================

    private static void paintStandardLegs(Canvas g, double legSwing, int legColor, int bootColor, int trim) {
        int leftLegY = 43 + (int) Math.round(legSwing);
        int rightLegY = 43 - (int) Math.round(legSwing);
        setGrad(18, 43, legColor, 30, 58, Palette.darker(legColor));
        fillRoundRect(g, 18, leftLegY, 12, 16, 5);
        fillRoundRect(g, 34, rightLegY, 12, 16, 5);
        setColor(bootColor);
        fillRoundRect(g, 17, leftLegY + 11, 14, 5, 3);
        fillRoundRect(g, 33, rightLegY + 11, 14, 5, 3);
        setStroke(trim, 1.2f);
        g.drawLine(19, leftLegY + 12, 29, leftLegY + 12, STROKE);
        g.drawLine(35, rightLegY + 12, 45, rightLegY + 12, STROKE);
    }

    private static void paintEvaThrusterPack(Canvas g, long millis, int tankColor, int glowColor) {
        setColor(tankColor);
        fillRoundRect(g, 18, 26, 28, 21, 7);
        setColor(Palette.brighter(tankColor));
        fillRoundRect(g, 21, 28, 9, 15, 4);
        fillRoundRect(g, 34, 28, 9, 15, 4);
        setColor(Palette.BG);
        fillRoundRect(g, 22, 42, 7, 4, 2);
        fillRoundRect(g, 35, 42, 7, 4, 2);
        int glow = 140 + (int) (85 * Math.abs(Math.sin(millis * 0.01)));
        setColor(rgba(glowColor, glow));
        fillOval(g, 23, 44, 5, 4);
        fillOval(g, 36, 44, 5, 4);
    }

    private static void paintVisorGleam(Canvas g, int x, int y, int w, int h, long millis) {
        setStroke(0xC3FFFFFF, 1.3f);
        g.drawLine(x + 2, y + 2, x + Math.max(4, w / 2), y + 2, STROKE);
        double sweep = (millis % 2600L) / 2600.0;
        if (sweep < 0.35) {
            float gx = x + 2 + (float) ((sweep / 0.35) * Math.max(4, w - 4));
            setStroke(0xAFFFFFFF, 1.8f);
            g.drawLine(gx, y + 1, gx - 3, y + h, STROKE);
        }
    }

    private static void radialGlow(Canvas g, float cx, float cy, float radius, int inner, int outer) {
        if (radius <= 0.5f) return;
        FILL.setShader(new RadialGradient(cx, cy, radius, inner, outer, Shader.TileMode.CLAMP));
        g.drawCircle(cx, cy, radius, FILL);
        FILL.setShader(null);
    }

    private static void drawTiltedRingHalf(Canvas g, float cx, float cy, float rx, float ry,
            double tiltRad, boolean backHalf, int color, float strokeWidth) {
        g.save();
        g.translate(cx, cy);
        g.rotate((float) Math.toDegrees(tiltRad));
        setStroke(color, strokeWidth);
        TMP_RECT.set(-rx, -ry, rx, ry);
        // Android Canvas angles go clockwise: 180..360 is top/back half, 0..180 is bottom/front half.
        g.drawArc(TMP_RECT, backHalf ? 180f : 0f, 180f, false, STROKE);
        g.restore();
    }

    private static float[] tiltedPoint(double cx, double cy, double rx, double ry, double tiltRad, double angleRad) {
        double lx = Math.cos(angleRad) * rx;
        double ly = Math.sin(angleRad) * ry;
        double cos = Math.cos(tiltRad);
        double sin = Math.sin(tiltRad);
        return new float[] {(float) (cx + lx * cos - ly * sin), (float) (cy + lx * sin + ly * cos)};
    }

    private static void drawStar(Canvas g, float cx, float cy, float outerR, float innerR,
            int points, double rotation) {
        TMP_PATH.reset();
        int total = points * 2;
        for (int i = 0; i < total; i++) {
            double r = (i % 2 == 0) ? outerR : innerR;
            double a = rotation + i * Math.PI / points;
            float sx = (float) (cx + Math.cos(a) * r);
            float sy = (float) (cy + Math.sin(a) * r);
            if (i == 0) TMP_PATH.moveTo(sx, sy);
            else TMP_PATH.lineTo(sx, sy);
        }
        TMP_PATH.close();
        g.drawPath(TMP_PATH, FILL);
    }

    private static void drawDiamond(Canvas g, float cx, float cy, float rx, float ry) {
        TMP_PATH.reset();
        TMP_PATH.moveTo(cx, cy - ry);
        TMP_PATH.lineTo(cx + rx, cy);
        TMP_PATH.lineTo(cx, cy + ry);
        TMP_PATH.lineTo(cx - rx, cy);
        TMP_PATH.close();
        g.drawPath(TMP_PATH, FILL);
    }

    private static void drawHex(Canvas g, float cx, float cy, float r) {
        TMP_PATH.reset();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            float hx = (float) (cx + Math.cos(a) * r);
            float hy = (float) (cy + Math.sin(a) * r);
            if (i == 0) TMP_PATH.moveTo(hx, hy);
            else TMP_PATH.lineTo(hx, hy);
        }
        TMP_PATH.close();
        g.drawPath(TMP_PATH, FILL);
    }

    private static void drawLightning(Canvas g, float x1, float y1, float x2, float y2,
            float jitter, int segments, long seed) {
        TMP_PATH.reset();
        TMP_PATH.moveTo(x1, y1);
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        double nx = len > 0.001 ? -dy / len : 0.0;
        double ny = len > 0.001 ? dx / len : 0.0;
        for (int i = 1; i < segments; i++) {
            double frac = i / (double) segments;
            long hash = (seed * 1103515245L + i * 12345L) ^ (i * 0x5DEECE66DL);
            double offset = (((hash & 0xFF) / 127.5) - 1.0) * jitter;
            TMP_PATH.lineTo((float) (x1 + dx * frac + nx * offset), (float) (y1 + dy * frac + ny * offset));
        }
        TMP_PATH.lineTo(x2, y2);
        g.drawPath(TMP_PATH, STROKE);
    }

    private static void setColor(int color) {
        FILL.setShader(null);
        FILL.setColor(color);
    }

    private static void setGrad(float x1, float y1, int c1, float x2, float y2, int c2) {
        FILL.setShader(new LinearGradient(x1, y1, x2, y2, c1, c2, Shader.TileMode.CLAMP));
    }

    private static void setStroke(int color, float width) {
        STROKE.setColor(color);
        STROKE.setStrokeWidth(width);
    }

    private static void fillRect(Canvas g, float x, float y, float w, float h) {
        g.drawRect(x, y, x + w, y + h, FILL);
    }

    private static void fillRoundRect(Canvas g, float x, float y, float w, float h, float r) {
        TMP_RECT.set(x, y, x + w, y + h);
        g.drawRoundRect(TMP_RECT, r * 0.5f, r * 0.5f, FILL);
    }

    private static void drawRoundRect(Canvas g, float x, float y, float w, float h, float r) {
        TMP_RECT.set(x, y, x + w, y + h);
        g.drawRoundRect(TMP_RECT, r * 0.5f, r * 0.5f, STROKE);
    }

    private static void fillOval(Canvas g, float x, float y, float w, float h) {
        TMP_RECT.set(x, y, x + w, y + h);
        g.drawOval(TMP_RECT, FILL);
    }

    private static void drawOval(Canvas g, float x, float y, float w, float h) {
        TMP_RECT.set(x, y, x + w, y + h);
        g.drawOval(TMP_RECT, STROKE);
    }

    private static void drawJavaArc(Canvas g, float x, float y, float w, float h, float javaStart, float javaSweep) {
        TMP_RECT.set(x, y, x + w, y + h);
        g.drawArc(TMP_RECT, -javaStart, -javaSweep, false, STROKE);
    }

    private static void fillPolygon(Canvas g, float[] xs, float[] ys) {
        TMP_PATH.reset();
        TMP_PATH.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) TMP_PATH.lineTo(xs[i], ys[i]);
        TMP_PATH.close();
        g.drawPath(TMP_PATH, FILL);
    }

    private static void drawPolygon(Canvas g, float[] xs, float[] ys) {
        TMP_PATH.reset();
        TMP_PATH.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) TMP_PATH.lineTo(xs[i], ys[i]);
        TMP_PATH.close();
        g.drawPath(TMP_PATH, STROKE);
    }

    private static void drawPolyline(Canvas g, float[] xs, float[] ys) {
        TMP_PATH.reset();
        TMP_PATH.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) TMP_PATH.lineTo(xs[i], ys[i]);
        g.drawPath(TMP_PATH, STROKE);
    }

    private static int prismColor(long millis, double offset) {
        float hue = (float) (((millis % 3600L) / 3600.0 + offset) % 1.0);
        return Palette.hsv(hue, 0.78f, 1.0f);
    }

    private static int blend(int a, int b, double t) {
        double c = Math.max(0.0, Math.min(1.0, t));
        int ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
        return Palette.rgb(
                (int) Math.round(ar + (br - ar) * c),
                (int) Math.round(ag + (bg - ag) * c),
                (int) Math.round(ab + (bb - ab) * c));
    }

    private static int rgba(int color, int alpha) {
        return Palette.withAlpha(color, alpha);
    }

    private SkinRenderer() {}
}
