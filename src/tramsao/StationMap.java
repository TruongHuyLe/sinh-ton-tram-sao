package tramsao;

import static tramsao.Theme.*;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.JPanel;

final class StationMap extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color DECK = new Color(20, 34, 51);
    private static final Color DECK_ALT = new Color(24, 39, 58);
    private static final Color BULKHEAD = new Color(49, 64, 85);
    private static final Color LEAK_TILE = new Color(66, 31, 46);
    private static final Color COLD_TILE = new Color(25, 61, 82);
    private static final Color CACHE_TILE = new Color(46, 42, 26);
    private static final Color COIN_TILE = new Color(48, 40, 20);
    private static final Color GAS_TILE = new Color(23, 56, 39);
    private static final Color PORTAL_TILE = new Color(46, 30, 74);
    private static final Color LASER_TILE = new Color(74, 24, 38);
    private static final Color SWITCH_TILE = new Color(24, 52, 66);
    private static final Color MONSTER_COLOR = new Color(255, 118, 168);
    private static final Color BLOOD_DARK = new Color(102, 8, 20);
    private static final Color BLOOD_MID = new Color(172, 16, 34);
    private static final Color BLOOD_BRIGHT = new Color(235, 32, 52);
    private static final Color EMP_CYAN = new Color(115, 232, 255);
    private static final BufferedImage HERO = loadHero();

    record Toast(String title, String subtitle, Color accent, long createdMs) {}

    private final transient Mission mission;
    private final boolean coordinates;
    private final boolean fogOfWar;
    private transient Toast activeToast;

    StationMap(Mission mission, boolean coordinates) {
        this(mission, coordinates, false);
    }

    StationMap(Mission mission, boolean coordinates, boolean fogOfWar) {
        this.mission = mission;
        this.coordinates = coordinates;
        this.fogOfWar = fogOfWar;
        setPreferredSize(new Dimension(620, 400));
        getAccessibleContext().setAccessibleName(mission == null
                ? Lang.t("Hình minh họa trạm vũ trụ", "Space station artwork")
                : Lang.t("Sơ đồ trạm vũ trụ", "Space station deck map"));
    }

    void showToast(String title, String subtitle, Color accent) {
        activeToast = new Toast(title, subtitle, accent == null ? GOLD : accent, System.currentTimeMillis());
        repaint();
    }

    boolean hasActiveToast(long now) {
        return activeToast != null && now - activeToast.createdMs() < 3600L;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, PANEL, getWidth(), getHeight(), BG));
        g.fillRect(0, 0, getWidth(), getHeight());
        if (mission == null && HERO != null) drawHero(g);
        else if (mission == null) drawStation(g);
        else drawDeck(g);
        g.dispose();
    }

    private void drawSpaceBackdrop(Graphics2D g, int left, int top, int deckW, int deckH, long now) {
        // Subtle cosmic nebula wash
        Graphics2D bg = (Graphics2D) g.create();
        int w = getWidth();
        int h = getHeight();
        if (w > 0 && h > 0) {
            float rad = Math.max(120f, Math.max(w, h) * 0.65f);
            Color nebula = mission.repaired ? new Color(36, 98, 120, 42) : new Color(56, 38, 108, 36);
            bg.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.78f, h * 0.24f), rad,
                    new float[] {0f, 1f}, new Color[] {nebula, new Color(7, 11, 19, 0)}));
            bg.fillRect(0, 0, w, h);

            Random rng = new Random(1337L);
            for (int i = 0; i < 72; i++) {
                int sx = rng.nextInt(Math.max(1, w));
                int sy = rng.nextInt(Math.max(1, h));
                double phase = rng.nextDouble() * Math.PI * 2.0;
                double speed = 0.0018 + rng.nextDouble() * 0.0028;
                int alpha = 65 + (int) Math.round(145 * (0.5 + 0.5 * Math.sin(now * speed + phase)));
                Color star = (i % 9 == 0) ? ACCENT : (i % 13 == 0 ? GOLD : TEXT);
                bg.setColor(new Color(star.getRed(), star.getGreen(), star.getBlue(), alpha));
                int r = (i % 11 == 0) ? 2 : 1;
                bg.fillOval(sx, sy, r, r);
            }
        }
        // Outer station hull frame glow
        Color hullGlow = mission.repaired ? new Color(98, 228, 217, 55) : new Color(84, 118, 160, 48);
        bg.setColor(hullGlow);
        bg.setStroke(new BasicStroke(3f));
        bg.drawRoundRect(left - 5, top - 5, deckW + 8, deckH + 8, 12, 12);
        bg.setColor(new Color(10, 18, 30, 175));
        bg.fillRoundRect(left - 3, top - 3, deckW + 4, deckH + 4, 9, 9);
        bg.dispose();
    }

    private void drawDeck(Graphics2D g) {
        int columns = mission.columns();
        int rows = mission.rows();
        int size = Math.min((getWidth() - 44) / columns, (getHeight() - 44) / rows);
        if (size < 8) return;
        long now = System.currentTimeMillis();
        int shakeX = 0;
        int shakeY = 0;
        Mission.HitEvent hit = mission.lastHit;
        if (hit != null && hit.kind() != Mission.HitKind.OXYGEN) {
            long age = now - hit.timeMs();
            if (age >= 0 && age < 280L) {
                double decay = 1.0 - (age / 280.0);
                double amp = (hit.kind() == Mission.HitKind.MONSTER || hit.kind() == Mission.HitKind.TRAP ? 7.0 : 4.5) * decay;
                shakeX = (int) Math.round(Math.sin(age * 0.17 + hit.sequence()) * amp);
                shakeY = (int) Math.round(Math.cos(age * 0.23 + hit.sequence() * 2) * amp);
            }
        }
        int deckW = columns * size;
        int deckH = rows * size;
        int left = (getWidth() - deckW) / 2 + shakeX;
        int top = (getHeight() - deckH) / 2 + shakeY;

        drawSpaceBackdrop(g, left, top, deckW, deckH, now);

        g.setFont(MONO);
        if (coordinates) {
            g.setColor(MUTED);
            for (int x = 0; x < columns; x++) {
                String coordinate = "" + x;
                int textWidth = g.getFontMetrics().stringWidth(coordinate);
                g.drawString(coordinate, left + x * size + (size - textWidth) / 2, top - 8);
            }
            for (int y = 0; y < rows; y++) g.drawString("" + y, left - 16, top + y * size + size / 2 + 4);
        }

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                char tile = mission.tile(x, y);
                int dx = left + x * size;
                int dy = top + y * size;
                Color fill = switch (tile) {
                    case '#' -> BULKHEAD;
                    case 'V', 'H' -> LEAK_TILE;
                    case 'A' -> mission.arcActive() ? LEAK_TILE : DECK;
                    case '^' -> mission.spikeActive() ? LEAK_TILE : DECK;
                    case 'C' -> COLD_TILE;
                    case 'X' -> CACHE_TILE;
                    case '$' -> COIN_TILE;
                    case 'G' -> GAS_TILE;
                    case '1', '2' -> PORTAL_TILE;
                    case 'F' -> LASER_TILE;
                    case 'U' -> SWITCH_TILE;
                    default -> ((x + y) % 2 == 0) ? DECK : DECK_ALT;
                };
                if (tile == '#') {
                    drawBulkhead(g, dx, dy, size, x, y, now);
                    continue;
                }
                g.setPaint(new GradientPaint(dx, dy, fill.brighter(), dx, dy + size - 2, fill.darker()));
                g.fillRoundRect(dx, dy, size - 2, size - 2, 5, 5);
                g.setColor(new Color(255, 255, 255, 20));
                g.drawLine(dx + 3, dy + 2, dx + size - 6, dy + 2);
                if (tile == '.' && size >= 22) {
                    // Subtle metallic deck grate lines
                    g.setColor(new Color(12, 22, 34, 90));
                    int inset = Math.max(4, size / 5);
                    g.drawRoundRect(dx + inset, dy + inset, size - 2 - inset * 2, size - 2 - inset * 2, 3, 3);
                    if ((x * 5 + y * 3) % 7 == 0) {
                        g.drawLine(dx + inset + 2, dy + size / 2, dx + size - inset - 4, dy + size / 2);
                    }
                    continue;
                }
                if (tile == '.') continue;
                boolean hazardActive = switch (tile) {
                    case 'A' -> mission.arcActive();
                    case '^' -> mission.spikeActive();
                    default -> true;
                };
                drawTileAmbient(g, tile, dx, dy, size, hazardActive, now);
                g.setColor(tileColor(tile, hazardActive));
                g.drawRoundRect(dx + 2, dy + 2, size - 6, size - 6, 7, 7);
                drawTileIcon(g, tile, dx, dy, size, hazardActive, now);
            }
        }

        drawBloodMarks(g, left, top, size);

        if (mission.hasDrone()) {
            Graphics2D route = (Graphics2D) g.create();
            route.setColor(mission.isEmpStunned()
                    ? new Color(115, 232, 255, 75)
                    : new Color(255, 141, 141, 80));
            route.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[] {5f, 5f}, (float) ((now / 90.0) % 10.0)));
            int sx = left + mission.droneStartX() * size + size / 2;
            int sy = top + mission.droneStartY() * size + size / 2;
            int ex = left + mission.droneEndX() * size + size / 2;
            int ey = top + mission.droneEndY() * size + size / 2;
            route.drawLine(sx, sy, ex, ey);
            route.fillOval(sx - 3, sy - 3, 6, 6);
            route.fillOval(ex - 3, ey - 3, 6, 6);
            route.dispose();
        }

        // Smooth player interpolation
        double moveProgress = 1.0;
        double walkPhase = 0.0;
        if (mission.lastMoveMs > 0) {
            double age = (now - mission.lastMoveMs) / 145.0;
            if (age >= 0.0 && age < 1.0) {
                moveProgress = 1.0 - Math.pow(1.0 - age, 3.0);
                walkPhase = age;
            }
        }
        double smoothTileX = mission.prevX + (mission.x - mission.prevX) * moveProgress;
        double smoothTileY = mission.prevY + (mission.y - mission.prevY) * moveProgress;
        int px = left + (int) Math.round(smoothTileX * size);
        int py = top + (int) Math.round(smoothTileY * size);

        // Custom per-skin footstep / thruster / VIP energy trail while moving
        if (walkPhase > 0.0 && walkPhase < 0.95) {
            Graphics2D trail = (Graphics2D) g.create();
            int tx = left + mission.prevX * size + size / 2;
            int ty = top + mission.prevY * size + size / 2;
            mission.skin.paintTrail(trail, tx, ty, size, walkPhase, now);
            trail.dispose();
        }

        boolean recentlyHit = hit != null && now - hit.timeMs() >= 0 && now - hit.timeMs() < 260L;
        boolean lowVital = mission.status == Mission.Status.RUNNING
                && (mission.oxygen <= 25 || mission.health <= 30);

        // Soft ambient player halo
        Graphics2D halo = (Graphics2D) g.create();
        Color haloColor = recentlyHit ? BLOOD_BRIGHT : mission.skin.accent;
        int haloAlpha = mission.skin.tier == Skin.Tier.PREMIUM && !recentlyHit ? 56 : 42;
        halo.setColor(new Color(haloColor.getRed(), haloColor.getGreen(), haloColor.getBlue(), haloAlpha));
        halo.fillOval(px - 3, py - 3, size + 4, size + 4);
        halo.dispose();

        if (recentlyHit || mission.skin.tier == Skin.Tier.NORMAL) {
            g.setColor(recentlyHit ? BLOOD_BRIGHT : mission.skin.accent);
            g.setStroke(new BasicStroke(recentlyHit ? 2.6f : 1.9f));
            g.drawRoundRect(px + 1, py + 1, size - 4, size - 4, 8, 8);
        } else {
            g.setColor(new Color(mission.skin.accent.getRed(), mission.skin.accent.getGreen(),
                    mission.skin.accent.getBlue(), 125));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(px + 1, py + 1, size - 4, size - 4, 9, 9);
        }
        mission.skin.paint(g, px + 1, py + 1, size - 4, now,
                mission.facingX, mission.facingY, walkPhase, lowVital);
        if (recentlyHit && hit.kind() != Mission.HitKind.OXYGEN) {
            int flashAlpha = (int) (130 * (1.0 - (now - hit.timeMs()) / 260.0));
            g.setColor(new Color(235, 24, 42, Math.max(0, flashAlpha)));
            g.fillRoundRect(px + 2, py + 2, size - 6, size - 6, 7, 7);
        }

        if (mission.hasDrone()) drawDrone(g, left, top, size, now);
        if (mission.hasMonster()) drawMonster(g, left, top, size, now);
        drawActionFx(g, left, top, size, now);
        drawBloodBurst(g, left, top, size, now);
        drawCoinSparkle(g, left, top, size, now);

        if (fogOfWar) {
            drawFogOfWar(g, left, top, deckW, deckH, size,
                    px + (size - 2) / 2.0, py + (size - 2) / 2.0, now);
        }

        drawDamageVignette(g, now);
        drawToast(g, now);
    }

    private void drawBulkhead(Graphics2D g, int dx, int dy, int size, int col, int row, long now) {
        g.setPaint(new GradientPaint(dx, dy, new Color(62, 79, 104), dx, dy + size - 2, new Color(36, 48, 66)));
        g.fillRoundRect(dx, dy, size - 2, size - 2, 5, 5);
        g.setColor(new Color(92, 114, 145, 130));
        g.drawLine(dx + 3, dy + 2, dx + size - 6, dy + 2);
        g.drawLine(dx + 2, dy + 3, dx + 2, dy + size - 6);
        g.setColor(new Color(20, 28, 42, 190));
        g.drawLine(dx + 3, dy + size - 4, dx + size - 5, dy + size - 4);
        if (size >= 20) {
            // Corner rivets & metallic conduit seam
            g.setColor(new Color(102, 124, 152, 165));
            g.fillRect(dx + 4, dy + 5, 2, 2);
            g.fillRect(dx + size - 8, dy + 5, 2, 2);
            g.fillRect(dx + 4, dy + size - 8, 2, 2);
            g.fillRect(dx + size - 8, dy + size - 8, 2, 2);
            g.setColor(new Color(28, 39, 55, 165));
            g.drawLine(dx + 6, dy + size / 2, dx + size - 8, dy + size / 2);
            if ((col * 7 + row * 13) % 11 == 0) {
                // Blinking corridor wall LED
                boolean pulse = ((now / 900L + col + row) % 3L) == 0L;
                Color led = mission.repaired ? ACCENT : (pulse ? GOLD : RED);
                g.setColor(new Color(led.getRed(), led.getGreen(), led.getBlue(), pulse ? 210 : 85));
                g.fillOval(dx + size / 2 - 2, dy + size / 2 - 2, 4, 4);
            }
        }
    }

    private void drawTileAmbient(Graphics2D g, char tile, int dx, int dy, int size, boolean active, long now) {
        Graphics2D fx = (Graphics2D) g.create();
        int cx = dx + (size - 2) / 2;
        int cy = dy + (size - 2) / 2;
        double pulse = 0.5 + 0.5 * Math.sin(now * 0.0055 + dx * 0.05 + dy * 0.07);
        switch (tile) {
            case 'R' -> {
                Color glow = mission.repaired ? ACCENT : (pulse > 0.5 ? RED : GOLD);
                int alpha = mission.repaired ? (55 + (int) (45 * pulse)) : (35 + (int) (50 * pulse));
                fx.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), alpha));
                fx.fillOval(dx + 2, dy + 2, size - 6, size - 6);
            }
            case 'E' -> {
                boolean ready = mission.repaired && (!mission.needsNavCore() || mission.hasNavCore());
                if (ready) {
                    int alpha = 45 + (int) (60 * pulse);
                    fx.setColor(new Color(98, 228, 217, alpha));
                    fx.fillRoundRect(dx + 2, dy + 2, size - 6, size - 6, 7, 7);
                }
            }
            case 'G' -> {
                // Drifting toxic green vapor clouds
                for (int i = 0; i < 3; i++) {
                    double t = ((now * 0.0012 + i * 0.33 + (dx % 7) * 0.1) % 1.0);
                    int gx = cx + (int) Math.round(Math.sin(t * Math.PI * 2.0 + i * 2.1) * (size * 0.18));
                    int gy = dy + size - 8 - (int) Math.round(t * (size - 12));
                    int r = Math.max(3, size / 7);
                    int a = (int) Math.round(115 * Math.sin(t * Math.PI));
                    fx.setColor(new Color(122, 255, 158, Math.max(0, a)));
                    fx.fillOval(gx - r, gy - r, r * 2, r * 2);
                }
            }
            case 'C' -> {
                // Shimmering frost glint
                int alpha = 30 + (int) (55 * pulse);
                fx.setColor(new Color(170, 232, 255, alpha));
                fx.fillRoundRect(dx + 3, dy + 3, size - 8, size - 8, 5, 5);
            }
            case '1', '2' -> {
                // Swirling violet quantum aura
                int alpha = 45 + (int) (55 * pulse);
                fx.setColor(new Color(201, 140, 255, alpha));
                fx.fillOval(dx + 3, dy + 3, size - 8, size - 8);
            }
            case 'A' -> {
                if (active) {
                    fx.setColor(new Color(255, 118, 128, 55 + (int) (50 * pulse)));
                    fx.fillRoundRect(dx + 2, dy + 2, size - 6, size - 6, 6, 6);
                }
            }
            case 'F' -> {
                fx.setColor(new Color(255, 72, 92, 55 + (int) (45 * pulse)));
                fx.fillRoundRect(dx + 2, dy + 2, size - 6, size - 6, 6, 6);
            }
            case '$' -> {
                fx.setColor(new Color(255, 200, 113, 35 + (int) (45 * pulse)));
                fx.fillOval(cx - size / 4, cy - size / 4, size / 2, size / 2);
            }
            default -> { }
        }
        fx.dispose();
    }

    private void drawActionFx(Graphics2D g, int left, int top, int size, long now) {
        Mission.ActionFx fx = mission.lastActionFx;
        if (fx == null) return;
        long duration = fx.kind() == Mission.ActionKind.EMP ? 760L : 560L;
        long age = now - fx.timeMs();
        if (age < 0 || age >= duration) return;
        double t = age / (double) duration;
        int cx = left + fx.tileX() * size + size / 2;
        int cy = top + fx.tileY() * size + size / 2;
        int alpha = (int) Math.round(235 * (1.0 - t * t));

        Graphics2D p = (Graphics2D) g.create();
        Color base = switch (fx.kind()) {
            case EMP -> EMP_CYAN;
            case WARP -> Skin.VOID_WALKER.accent;
            case REPAIR, CRAFT, CACHE -> GOLD;
            case HEAL -> Skin.BIOMED.accent;
            case LASER_OFF, REFILL, GATHER -> ACCENT;
        };
        if (fx.kind() == Mission.ActionKind.EMP) {
            int r1 = (int) Math.round(size * (0.4 + 3.2 * t));
            int r2 = (int) Math.round(size * (0.2 + 2.2 * t));
            p.setStroke(new BasicStroke(3.2f * (float) (1.0 - t * 0.6)));
            p.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.max(0, alpha)));
            p.drawOval(cx - r1, cy - r1, r1 * 2, r1 * 2);
            p.setStroke(new BasicStroke(1.8f));
            p.setColor(new Color(255, 255, 255, Math.max(0, alpha / 2)));
            p.drawOval(cx - r2, cy - r2, r2 * 2, r2 * 2);
            for (int i = 0; i < 10; i++) {
                double a = i * (Math.PI / 5.0) + t * 1.1;
                int x1 = cx + (int) Math.round(Math.cos(a) * r2);
                int y1 = cy + (int) Math.round(Math.sin(a) * r2);
                int x2 = cx + (int) Math.round(Math.cos(a) * r1);
                int y2 = cy + (int) Math.round(Math.sin(a) * r1);
                p.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.max(0, alpha)));
                p.drawLine(x1, y1, x2, y2);
            }
        } else {
            int r = (int) Math.round(size * (0.28 + 0.85 * t));
            p.setStroke(new BasicStroke(2.2f));
            p.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.max(0, alpha)));
            p.drawOval(cx - r, cy - r, r * 2, r * 2);
            for (int i = 0; i < 6; i++) {
                double a = i * (Math.PI / 3.0) + t * 1.8;
                int sx = cx + (int) Math.round(Math.cos(a) * r);
                int sy = cy + (int) Math.round(Math.sin(a) * r);
                p.fillOval(sx - 2, sy - 2, 4, 4);
            }
        }
        p.dispose();
    }

    private void drawFogOfWar(Graphics2D g, int left, int top, int deckW, int deckH, int size,
            double playerCx, double playerCy, long now) {
        Graphics2D fog = (Graphics2D) g.create();
        float lightRadius = Math.max(size * 3.1f, 95f);
        // Directional flashlight beam shifted ahead of facing direction
        float beamX = (float) (playerCx + mission.facingX * size * 1.15);
        float beamY = (float) (playerCy + mission.facingY * size * 1.15);

        // Soft warm-cyan flashlight cone illumination
        double angle = Math.atan2(mission.facingY, mission.facingX);
        int beamLen = (int) Math.round(size * 4.4);
        double spread = Math.toRadians(31);
        Polygon cone = new Polygon(
                new int[] {
                        (int) Math.round(playerCx),
                        (int) Math.round(playerCx + Math.cos(angle - spread) * beamLen),
                        (int) Math.round(playerCx + Math.cos(angle + spread) * beamLen)
                },
                new int[] {
                        (int) Math.round(playerCy),
                        (int) Math.round(playerCy + Math.sin(angle - spread) * beamLen),
                        (int) Math.round(playerCy + Math.sin(angle + spread) * beamLen)
                }, 3);
        Shape deckBounds = new Rectangle2D.Double(left - 2, top - 2, deckW + 4, deckH + 4);
        fog.setClip(deckBounds);

        RadialGradientPaint darkness = new RadialGradientPaint(
                new Point2D.Float(beamX, beamY),
                lightRadius * 1.38f,
                new float[] {0.0f, 0.55f, 1.0f},
                new Color[] {
                        new Color(5, 9, 16, 12),
                        new Color(5, 9, 16, 165),
                        new Color(4, 7, 14, 228)
                });
        fog.setPaint(darkness);
        fog.fill(deckBounds);

        // Volumetric flashlight beam fading smoothly along facing direction
        fog.setClip(cone);
        fog.setPaint(new RadialGradientPaint(
                new Point2D.Float((float) playerCx, (float) playerCy),
                Math.max(1f, (float) beamLen),
                new float[] {0.0f, 0.55f, 1.0f},
                new Color[] {
                        new Color(165, 245, 250, 62),
                        new Color(135, 226, 240, 26),
                        new Color(120, 215, 235, 0)
                }));
        fog.fill(deckBounds);
        fog.setClip(deckBounds);

        // Faint beacon halos visible through darkness for key station landmarks
        double pulse = 0.5 + 0.5 * Math.sin(now * 0.005);
        for (int row = 0; row < mission.rows(); row++) {
            for (int col = 0; col < mission.columns(); col++) {
                char t = mission.tile(col, row);
                Color beacon = switch (t) {
                    case 'R' -> mission.repaired ? ACCENT : GOLD;
                    case 'E' -> mission.repaired ? ACCENT : null;
                    case '1', '2' -> Skin.VOID_WALKER.accent;
                    case 'F' -> RED;
                    case 'A' -> mission.arcActive() ? RED : null;
                    default -> null;
                };
                if (beacon == null) continue;
                int bx = left + col * size + size / 2;
                int by = top + row * size + size / 2;
                int r = Math.max(5, size / 3);
                fog.setColor(new Color(beacon.getRed(), beacon.getGreen(), beacon.getBlue(),
                        45 + (int) Math.round(45 * pulse)));
                fog.fillOval(bx - r, by - r, r * 2, r * 2);
            }
        }
        fog.dispose();
    }

    private void drawToast(Graphics2D g, long now) {
        Toast toast = activeToast;
        if (toast == null) return;
        long age = now - toast.createdMs();
        if (age < 0 || age >= 3600L) return;

        float alpha = 1.0f;
        int slideY = 0;
        if (age < 160L) {
            double p = age / 160.0;
            alpha = (float) (0.35 + 0.65 * p);
            slideY = (int) Math.round((1.0 - p) * -12.0);
        } else if (age > 3000L) {
            alpha = (float) Math.max(0.0, 1.0 - (age - 3000.0) / 600.0);
        }

        Graphics2D t = (Graphics2D) g.create();
        t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        Font titleFont = BODY.deriveFont(Font.BOLD, 13f);
        Font subFont = BODY.deriveFont(Font.PLAIN, 12f);
        FontMetrics fm1 = t.getFontMetrics(titleFont);
        FontMetrics fm2 = t.getFontMetrics(subFont);
        int textW = Math.max(fm1.stringWidth(toast.title()), fm2.stringWidth(toast.subtitle()));
        int boxW = Math.min(Math.max(210, textW + 34), Math.max(210, getWidth() - 28));
        int boxH = 50;
        int bx = Math.max(14, getWidth() - boxW - 14);
        int by = 14 + slideY;

        t.setColor(new Color(14, 23, 38, 235));
        t.fillRoundRect(bx, by, boxW, boxH, 10, 10);
        t.setColor(toast.accent());
        t.fillRoundRect(bx, by, 5, boxH, 6, 6);
        t.setColor(new Color(toast.accent().getRed(), toast.accent().getGreen(), toast.accent().getBlue(), 160));
        t.setStroke(new BasicStroke(1.3f));
        t.drawRoundRect(bx, by, boxW, boxH, 10, 10);

        t.setFont(titleFont);
        t.setColor(toast.accent());
        t.drawString(toast.title(), bx + 14, by + 20);
        t.setFont(subFont);
        t.setColor(TEXT);
        t.drawString(toast.subtitle(), bx + 14, by + 38);
        t.dispose();
    }

    private void drawBloodMarks(Graphics2D g, int left, int top, int size) {
        if (mission.bloodMarks.isEmpty()) return;
        Graphics2D b = (Graphics2D) g.create();
        for (Mission.BloodMark mark : mission.bloodMarks) {
            int cx = left + mark.tileX() * size + (int) Math.round((0.5 + mark.offsetX()) * size);
            int cy = top + mark.tileY() * size + (int) Math.round((0.5 + mark.offsetY()) * size);
            int r = Math.max(3, (int) Math.round(mark.radius() * size));
            Random rng = new Random(mark.seed());
            b.setColor(new Color(BLOOD_DARK.getRed(), BLOOD_DARK.getGreen(), BLOOD_DARK.getBlue(),
                    mark.heavy() ? 195 : 155));
            b.fillOval(cx - r, cy - (int) (r * 0.78), r * 2, (int) (r * 1.56));
            for (int i = 0; i < 3; i++) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                int lr = Math.max(2, (int) (r * (0.45 + rng.nextDouble() * 0.45)));
                int lx = cx + (int) Math.round(Math.cos(ang) * r * 0.65);
                int ly = cy + (int) Math.round(Math.sin(ang) * r * 0.52);
                b.fillOval(lx - lr, ly - lr, lr * 2, lr * 2);
            }
            b.setColor(new Color(BLOOD_MID.getRed(), BLOOD_MID.getGreen(), BLOOD_MID.getBlue(),
                    mark.heavy() ? 185 : 140));
            int inner = Math.max(2, (int) (r * 0.62));
            b.fillOval(cx - inner, cy - (int) (inner * 0.75), inner * 2, (int) (inner * 1.5));
            for (int i = 0; i < mark.droplets(); i++) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                double dist = r * (1.05 + rng.nextDouble() * 1.35);
                int dx = cx + (int) Math.round(Math.cos(ang) * dist);
                int dy = cy + (int) Math.round(Math.sin(ang) * dist);
                int dot = rng.nextBoolean() ? 2 : 3;
                b.fillOval(dx - 1, dy - 1, dot, dot);
            }
        }
        b.dispose();
    }

    private void drawBloodBurst(Graphics2D g, int left, int top, int size, long now) {
        Mission.HitEvent hit = mission.lastHit;
        if (hit == null) return;
        long age = now - hit.timeMs();
        if (age < 0 || age >= 820L) return;

        int cx = left + hit.tileX() * size + size / 2;
        int cy = top + hit.tileY() * size + size / 2;
        double t = age / 820.0;
        Graphics2D fx = (Graphics2D) g.create();

        if (hit.kind() != Mission.HitKind.OXYGEN) {
            boolean heavy = hit.kind() == Mission.HitKind.MONSTER || hit.kind() == Mission.HitKind.TRAP;
            int count = heavy ? 26 : 16;
            Random rng = new Random(hit.sequence() * 6364136223846793005L + 1442695040888963407L);
            double motion = 1.0 - Math.pow(1.0 - Math.min(1.0, age / 560.0), 2.4);
            int alpha = (int) Math.round(240 * Math.max(0.0, 1.0 - Math.pow(t, 1.6)));

            for (int i = 0; i < count; i++) {
                double angle = rng.nextDouble() * Math.PI * 2.0;
                double speed = size * (0.45 + rng.nextDouble() * (heavy ? 1.35 : 0.95));
                double gravity = size * 0.28 * t * t;
                double px = cx + Math.cos(angle) * speed * motion;
                double py = cy + Math.sin(angle) * speed * motion + gravity;
                double tailFactor = Math.max(0.0, motion - 0.16);
                double tx = cx + Math.cos(angle) * speed * tailFactor;
                double ty = cy + Math.sin(angle) * speed * tailFactor + gravity * 0.6;
                int dropSize = Math.max(2, (int) Math.round((2.2 + rng.nextDouble() * (heavy ? 4.2 : 2.8)) * (1.0 - t * 0.35)));
                Color base = i % 3 == 0 ? BLOOD_BRIGHT : (i % 3 == 1 ? BLOOD_MID : BLOOD_DARK);
                fx.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha));
                if (age < 420L) {
                    fx.setStroke(new BasicStroke(Math.max(1.2f, dropSize * 0.55f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    fx.drawLine((int) Math.round(tx), (int) Math.round(ty), (int) Math.round(px), (int) Math.round(py));
                }
                fx.fillOval((int) Math.round(px - dropSize / 2.0), (int) Math.round(py - dropSize / 2.0), dropSize, dropSize);
            }

            if (age < 340L) {
                int slashAlpha = (int) Math.round(235 * (1.0 - age / 340.0));
                if (hit.kind() == Mission.HitKind.MONSTER) {
                    fx.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int span = Math.max(10, (int) (size * 0.44));
                    for (int s = -1; s <= 1; s++) {
                        int offset = s * Math.max(4, size / 7);
                        fx.setColor(new Color(255, 68, 86, slashAlpha));
                        fx.drawLine(cx - span + offset, cy - span, cx + span + offset, cy + span);
                        fx.setColor(new Color(255, 225, 225, slashAlpha / 2));
                        fx.drawLine(cx - span + offset + 1, cy - span, cx + span + offset + 1, cy + span);
                    }
                } else if (hit.kind() == Mission.HitKind.TRAP) {
                    fx.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    fx.setColor(new Color(255, 85, 85, slashAlpha));
                    int inner = Math.max(4, size / 6);
                    int outer = Math.max(10, (int) (size * 0.58 * (0.5 + 0.5 * (age / 340.0))));
                    for (int k = 0; k < 8; k++) {
                        double a = k * (Math.PI / 4.0) + 0.2;
                        fx.drawLine(cx + (int) (Math.cos(a) * inner), cy + (int) (Math.sin(a) * inner),
                                cx + (int) (Math.cos(a) * outer), cy + (int) (Math.sin(a) * outer));
                    }
                }
            }
        }

        int floatY = cy - size / 2 - (int) Math.round(28.0 * t);
        int textAlpha = (int) Math.round(255 * Math.max(0.0, 1.0 - Math.pow(t, 1.8)));
        String dmg = "-" + hit.amount() + " HP";
        fx.setFont(MONO.deriveFont(Font.BOLD, Math.max(13f, size * 0.36f)));
        int tw = fx.getFontMetrics().stringWidth(dmg);
        fx.setColor(new Color(18, 6, 10, textAlpha));
        fx.drawString(dmg, cx - tw / 2 + 1, floatY + 1);
        fx.setColor(new Color(255, 92, 98, textAlpha));
        fx.drawString(dmg, cx - tw / 2, floatY);
        fx.dispose();
    }

    private void drawCoinSparkle(Graphics2D g, int left, int top, int size, long now) {
        Mission.CoinPickup pickup = mission.lastCoinPickup;
        if (pickup == null) return;
        long age = now - pickup.timeMs();
        if (age < 0 || age >= 700L) return;
        double t = age / 700.0;
        int cx = left + pickup.tileX() * size + size / 2;
        int cy = top + pickup.tileY() * size + size / 2;
        int alpha = (int) Math.round(255 * Math.max(0.0, 1.0 - t * t));

        Graphics2D fx = (Graphics2D) g.create();
        int radius = (int) Math.round(size * (0.25 + 0.65 * t));
        fx.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), alpha));
        for (int i = 0; i < 8; i++) {
            double a = i * (Math.PI / 4.0) + t * 1.4;
            int sx = cx + (int) Math.round(Math.cos(a) * radius);
            int sy = cy + (int) Math.round(Math.sin(a) * radius);
            fx.fillOval(sx - 2, sy - 2, 4, 4);
        }
        String label = "+" + pickup.amount() + " $";
        fx.setFont(MONO.deriveFont(Font.BOLD, Math.max(12f, size * 0.34f)));
        int tw = fx.getFontMetrics().stringWidth(label);
        int floatY = cy - size / 3 - (int) Math.round(24.0 * t);
        fx.setColor(new Color(20, 16, 8, alpha));
        fx.drawString(label, cx - tw / 2 + 1, floatY + 1);
        fx.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), alpha));
        fx.drawString(label, cx - tw / 2, floatY);
        fx.dispose();
    }

    private void drawDamageVignette(Graphics2D g, long now) {
        int hitAlpha = 0;
        Mission.HitEvent hit = mission.lastHit;
        if (hit != null) {
            long age = now - hit.timeMs();
            if (age >= 0 && age < 460L) {
                double fade = 1.0 - (age / 460.0);
                int peak = (hit.kind() == Mission.HitKind.MONSTER || hit.kind() == Mission.HitKind.TRAP) ? 145 : 105;
                hitAlpha = (int) Math.round(peak * fade * fade);
            }
        }
        int lowHpAlpha = 0;
        if (mission.status == Mission.Status.RUNNING && mission.health <= 30) {
            double pulse = 0.5 + 0.5 * Math.sin(now * 0.0085);
            lowHpAlpha = (int) Math.round(35 + 48 * pulse);
        }
        int alpha = Math.max(hitAlpha, lowHpAlpha);
        if (alpha <= 0 || getWidth() <= 0 || getHeight() <= 0) return;

        Graphics2D vig = (Graphics2D) g.create();
        float radius = (float) Math.hypot(getWidth() / 2.0, getHeight() / 2.0);
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Float(getWidth() / 2f, getHeight() / 2f),
                Math.max(1f, radius),
                new float[] {0.52f, 0.82f, 1.0f},
                new Color[] {
                        new Color(165, 10, 24, 0),
                        new Color(165, 10, 24, alpha / 2),
                        new Color(195, 12, 28, Math.min(210, alpha))
                });
        vig.setPaint(paint);
        vig.fillRect(0, 0, getWidth(), getHeight());
        vig.dispose();
    }

    private void drawMonster(Graphics2D g, int left, int top, int size, long now) {
        int mx = mission.monsterX;
        int my = mission.monsterY;
        if (mx < 0 || my < 0) return;

        double interp = 1.0;
        if (mission.lastMonsterMoveMs > 0 && mission.prevMonsterX >= 0) {
            double age = (now - mission.lastMonsterMoveMs) / 340.0;
            if (age >= 0.0 && age < 1.0) interp = 1.0 - Math.pow(1.0 - age, 2.0);
        }
        double fx = mission.prevMonsterX >= 0 ? mission.prevMonsterX + (mx - mission.prevMonsterX) * interp : mx;
        double fy = mission.prevMonsterY >= 0 ? mission.prevMonsterY + (my - mission.prevMonsterY) * interp : my;

        boolean stunned = mission.isEmpStunned();
        boolean sameTile = mx == mission.x && my == mission.y;
        double cx = left + fx * size + size / 2.0;
        double cy = top + fy * size + size / 2.0;
        if (sameTile) {
            cx = left + mx * size + Math.max(8.0, size * 0.25);
            cy = top + my * size + Math.max(8.0, size * 0.25);
        }
        double scale = sameTile ? size / 66.0 : size / 38.0;

        Graphics2D m = (Graphics2D) g.create();
        m.translate(cx, cy);
        double pulse = stunned ? 1.0 : (1.0 + 0.07 * Math.sin(now * 0.011));
        m.scale(scale * pulse, scale * (2.0 - pulse));

        // Alien dark aura
        Color aura = stunned ? EMP_CYAN : MONSTER_COLOR;
        m.setColor(new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 52));
        m.fillOval(-15, -15, 30, 30);

        // 6 animated wriggling tentacles
        m.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        m.setColor(stunned ? EMP_CYAN.darker() : new Color(214, 72, 134));
        for (int i = 0; i < 6; i++) {
            double baseAngle = Math.toRadians(28 + i * 25);
            double wave = stunned ? 0.0 : Math.sin(now * 0.012 + i * 1.3) * 3.0;
            int sx = (int) Math.round(-8 + i * 3.2);
            int sy = 5;
            int ex = (int) Math.round(sx + Math.cos(baseAngle) * 7 + wave);
            int ey = (int) Math.round(sy + 7 + Math.abs(wave) * 0.4);
            m.drawLine(sx, sy, ex, ey);
        }

        // Organic pulsing carapace
        m.setPaint(new GradientPaint(-8, -11,
                stunned ? new Color(130, 210, 235) : new Color(255, 138, 186),
                9, 9,
                stunned ? new Color(46, 98, 135) : new Color(136, 26, 78)));
        m.fillOval(-11, -11, 22, 18);
        m.setColor(new Color(255, 220, 236, 110));
        m.drawArc(-8, -9, 14, 8, 20, 120);

        // Predatory glowing eyes tracking the astronaut
        int eyeLookX = Integer.signum(mission.x - mx);
        int eyeLookY = Integer.signum(mission.y - my);
        m.setColor(Theme.BG);
        m.fillOval(-7, -6, 6, 6);
        m.fillOval(1, -6, 6, 6);
        m.setColor(stunned ? EMP_CYAN : new Color(255, 238, 92));
        m.fillOval(-5 + eyeLookX, -4 + eyeLookY, 3, 3);
        m.fillOval(3 + eyeLookX, -4 + eyeLookY, 3, 3);

        // EMP stun crackle overlay
        if (stunned) {
            m.setColor(EMP_CYAN);
            m.setStroke(new BasicStroke(1.5f));
            double rot = (now % 1000L) * Math.PI * 2.0 / 1000.0;
            m.drawArc(-13, -13, 26, 26, (int) Math.toDegrees(rot), 110);
            m.drawArc(-13, -13, 26, 26, (int) Math.toDegrees(rot) + 180, 110);
        }
        m.dispose();
    }

    private void drawDrone(Graphics2D g, int left, int top, int size, long now) {
        int droneCol = mission.droneX();
        int droneRow = mission.droneY();
        double interp = 1.0;
        if (mission.lastDroneMoveMs > 0 && mission.prevDroneX >= 0) {
            double age = (now - mission.lastDroneMoveMs) / 320.0;
            if (age >= 0.0 && age < 1.0) interp = 1.0 - Math.pow(1.0 - age, 2.0);
        }
        double fx = mission.prevDroneX >= 0 ? mission.prevDroneX + (droneCol - mission.prevDroneX) * interp : droneCol;
        double fy = mission.prevDroneY >= 0 ? mission.prevDroneY + (droneRow - mission.prevDroneY) * interp : droneRow;

        boolean stunned = mission.isEmpStunned();
        boolean sameTile = droneCol == mission.x && droneRow == mission.y;
        double cx = left + fx * size + size / 2.0;
        double cy = top + fy * size + size / 2.0;
        if (sameTile) {
            cx = left + droneCol * size + size - Math.max(8.0, size * 0.25);
            cy = top + droneRow * size + Math.max(8.0, size * 0.25);
        }

        // Sweeping crimson radar cone ahead of patrol direction
        int stepX = Integer.signum(mission.droneNextX() - droneCol);
        int stepY = Integer.signum(mission.droneNextY() - droneRow);
        if (!stunned && !sameTile && (stepX != 0 || stepY != 0)) {
            Graphics2D scan = (Graphics2D) g.create();
            double baseAngle = Math.atan2(stepY, stepX) + Math.sin(now * 0.008) * 0.16;
            double spread = 0.42;
            int len = (int) Math.round(size * 1.15);
            Polygon cone = new Polygon(
                    new int[] {
                            (int) Math.round(cx),
                            (int) Math.round(cx + Math.cos(baseAngle - spread) * len),
                            (int) Math.round(cx + Math.cos(baseAngle + spread) * len)
                    },
                    new int[] {
                            (int) Math.round(cy),
                            (int) Math.round(cy + Math.sin(baseAngle - spread) * len),
                            (int) Math.round(cy + Math.sin(baseAngle + spread) * len)
                    }, 3);
            scan.setColor(new Color(255, 92, 108, 62));
            scan.fillPolygon(cone);
            scan.dispose();
        }

        double hover = stunned ? 0.0 : Math.sin(now * 0.009) * 1.8;
        double scale = sameTile ? size / 66.0 : size / 38.0;
        Graphics2D d = (Graphics2D) g.create();
        d.translate(cx, cy + hover);
        d.scale(scale, scale);

        // Rotating stabilizer ring
        double rot = stunned ? 0.0 : (now * 0.006);
        d.setColor(stunned ? new Color(115, 232, 255, 165) : new Color(255, 141, 141, 145));
        d.setStroke(new BasicStroke(1.8f));
        for (int i = 0; i < 4; i++) {
            double a = rot + i * (Math.PI / 2.0);
            int x1 = (int) Math.round(Math.cos(a) * 6);
            int y1 = (int) Math.round(Math.sin(a) * 6);
            int x2 = (int) Math.round(Math.cos(a) * 13);
            int y2 = (int) Math.round(Math.sin(a) * 13);
            d.drawLine(x1, y1, x2, y2);
            d.fillOval(x2 - 2, y2 - 2, 4, 4);
        }

        // Metallic drone core chassis
        d.setPaint(new GradientPaint(-8, -8, new Color(112, 132, 160), 8, 8, new Color(46, 58, 76)));
        d.fillPolygon(new int[] {0, 10, 0, -10}, new int[] {-10, 0, 10, 0}, 4);
        d.setColor(stunned ? EMP_CYAN : RED);
        d.setStroke(new BasicStroke(1.6f));
        d.drawPolygon(new int[] {0, 10, 0, -10}, new int[] {-10, 0, 10, 0}, 4);

        // Glowing scanner eye
        Color eye = stunned ? EMP_CYAN : ((now / 320L) % 2 == 0 ? new Color(255, 86, 98) : GOLD);
        d.setColor(eye);
        d.fillOval(-4, -4, 8, 8);
        d.setColor(TEXT);
        d.fillOval(-1, -1, 3, 3);
        d.dispose();
    }

    private static Color tileColor(char tile, boolean hazardActive) {
        return switch (tile) {
            case 'O', 'E', 'K', 'B', 'P', 'U' -> ACCENT;
            case 'M', 'R', 'L', 'T', '$' -> GOLD;
            case 'H', 'V', 'Z', 'F' -> RED;
            case 'A', '^' -> hazardActive ? RED : MUTED;
            case 'C' -> Skin.POLAR.accent;
            case 'N' -> Skin.SCOUT.accent;
            case 'X' -> Skin.VANGUARD.accent;
            case 'G' -> Skin.BIOMED.accent;
            case '1', '2' -> Skin.VOID_WALKER.accent;
            case 'W' -> MONSTER_COLOR;
            default -> MUTED;
        };
    }

    static Icon itemIcon(char item) {
        return new Icon() {
            @Override
            public int getIconWidth() { return 48; }

            @Override
            public int getIconHeight() { return 48; }

            @Override
            public void paintIcon(java.awt.Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color color = tileColor(item, true);
                g.setColor(BG);
                g.fillRoundRect(x, y, 48, 48, 12, 12);
                g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 30));
                g.fillRoundRect(x, y, 48, 48, 12, 12);
                g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 125));
                g.drawRoundRect(x, y, 47, 47, 12, 12);
                g.setColor(color);
                drawGlyph(g, item, x + 24, y + 24, 1.35, true, 0L, false);
                g.dispose();
            }
        };
    }

    private void drawTileIcon(Graphics2D graphics, char tile, int x, int y, int size, boolean arcActive, long now) {
        if (size < 25 || tile == 'S' || tile == 'D') {
            int textWidth = graphics.getFontMetrics().charWidth(tile);
            graphics.drawString("" + tile, x + (size - 2 - textWidth) / 2, y + size / 2 + 4);
            return;
        }
        double bob = ("$MOKPNXU".indexOf(tile) >= 0) ? Math.sin(now * 0.005 + x * 0.08 + y * 0.08) * 1.6 : 0.0;
        drawGlyph(graphics, tile, x + size / 2.0, y + size / 2.0 + 2 + bob, size / 38.0, arcActive, now,
                mission != null && mission.repaired);
        if (tile != '$') {
            graphics.setFont(MONO.deriveFont(10f));
            graphics.drawString("" + tile, x + 5, y + 12);
            graphics.setFont(MONO);
        }
    }

    private static void drawGlyph(Graphics2D graphics, char tile, double x, double y, double scale,
            boolean arcActive, long now, boolean repaired) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (tile) {
            case '$' -> {
                double spin = Math.max(0.45, Math.abs(Math.cos(now * 0.0035)));
                int rx = Math.max(4, (int) Math.round(8 * spin));
                g.setColor(new Color(255, 200, 113, 60));
                g.fillOval(-9, -9, 18, 18);
                g.setColor(GOLD);
                g.drawOval(-rx, -8, rx * 2, 16);
                g.fillPolygon(new int[] {0, Math.max(2, rx / 2), 0, -Math.max(2, rx / 2)},
                        new int[] {-4, 0, 4, 0}, 4);
            }
            case 'O', 'B' -> {
                g.drawRoundRect(-6, -9, 12, 18, 5, 5);
                g.drawLine(-3, -12, 3, -12);
                g.drawLine(-3, 1, 3, 1);
                if (tile == 'B') {
                    g.drawLine(-10, 11, 10, 11);
                    g.drawLine(-10, -8, -10, 11);
                }
            }
            case 'M', 'N' -> {
                g.drawPolygon(new int[] {-9, 0, 9, 0}, new int[] {0, -8, 0, 8}, 4);
                g.drawLine(-6, 4, 0, 10);
                g.drawLine(0, 10, 6, 4);
                if (tile == 'N') g.fillOval(-3, -3, 6, 6);
            }
            case 'P' -> {
                g.drawRoundRect(-9, -8, 18, 16, 5, 5);
                g.drawLine(0, -4, 0, 4);
                g.drawLine(-4, 0, 4, 0);
            }
            case 'T' -> {
                g.drawRoundRect(-10, -6, 20, 14, 4, 4);
                g.drawRoundRect(-4, -10, 8, 4, 2, 2);
                g.drawLine(-10, -1, 10, -1);
                g.drawRect(-2, -2, 4, 4);
            }
            case 'K' -> {
                g.drawRoundRect(-10, -6, 20, 12, 4, 4);
                g.fillRect(-6, -2, 4, 4);
                g.drawLine(2, 0, 7, 0);
            }
            case 'A', 'H' -> {
                if (tile == 'H' || arcActive) {
                    int jitter = now == 0L ? 0 : (int) (((now / 70L) % 3L) - 1L) * 2;
                    g.drawPolyline(new int[] {1 + jitter, -5, 2 - jitter, -2}, new int[] {-10, 0, 0, 10}, 4);
                    if (now > 0L) {
                        g.setColor(new Color(220, 245, 255, 190));
                        g.drawLine(-4, -2 + jitter, 4, 2 - jitter);
                    }
                } else {
                    g.drawLine(-6, 0, 6, 0);
                }
            }
            case 'C' -> {
                g.drawLine(0, -8, 0, 8);
                g.drawLine(-7, -4, 7, 4);
                g.drawLine(-7, 4, 7, -4);
            }
            case 'V' -> {
                int shift = now == 0L ? 0 : (int) Math.round(Math.sin(now * 0.008) * 1.5);
                g.drawPolyline(new int[] {-7, 0, 7}, new int[] {-4 + shift, 2 + shift, -4 + shift}, 3);
                g.drawPolyline(new int[] {-7, 0, 7}, new int[] {3 + shift, 9 + shift, 3 + shift}, 3);
            }
            case 'L', 'E' -> {
                g.drawRoundRect(-7, -10, 14, 20, 4, 4);
                g.fillOval(1, -1, 3, 3);
                if (tile == 'E' && repaired && now > 0L) {
                    int r = 5 + (int) ((now / 120L) % 5L);
                    g.setColor(new Color(98, 228, 217, 150));
                    g.drawOval(-r, -r, r * 2, r * 2);
                }
            }
            case 'R' -> {
                Color core = repaired ? ACCENT : GOLD;
                g.setColor(core);
                g.drawOval(-9, -9, 18, 18);
                int deg = now == 0L ? 0 : (int) ((now / 14L) % 360L);
                g.drawArc(-7, -7, 14, 14, deg, 110);
                g.drawArc(-7, -7, 14, 14, deg + 180, 110);
                g.fillOval(-3, -3, 6, 6);
            }
            case 'X' -> {
                g.drawRoundRect(-9, -8, 18, 16, 4, 4);
                g.drawLine(-9, -3, 9, -3);
                g.fillPolygon(new int[] {0, 4, 0, -4}, new int[] {-1, 3, 7, 3}, 4);
            }
            case 'Z' -> {
                g.drawPolygon(new int[] {0, 7, 0, -7}, new int[] {-7, 0, 7, 0}, 4);
                g.drawLine(-9, -9, -4, -4);
                g.drawLine(9, -9, 4, -4);
                g.drawLine(-9, 9, -4, 4);
                g.drawLine(9, 9, 4, 4);
                g.fillOval(-3, -3, 6, 6);
            }
            case '^' -> {
                if (arcActive) {
                    g.fillPolygon(new int[] {-8, -5, -2}, new int[] {7, -6, 7}, 3);
                    g.fillPolygon(new int[] {-3, 0, 3}, new int[] {7, -8, 7}, 3);
                    g.fillPolygon(new int[] {2, 5, 8}, new int[] {7, -6, 7}, 3);
                } else {
                    g.drawLine(-8, 6, 8, 6);
                    g.fillOval(-6, 2, 2, 2);
                    g.fillOval(-1, 2, 2, 2);
                    g.fillOval(4, 2, 2, 2);
                }
            }
            case 'G' -> {
                g.drawOval(-8, -3, 10, 10);
                g.drawOval(-1, -7, 9, 9);
                g.drawOval(1, 0, 7, 7);
                g.fillOval(-4, 1, 2, 2);
                g.fillOval(3, -3, 2, 2);
            }
            case 'F' -> {
                g.fillRect(-8, -10, 16, 3);
                g.fillRect(-8, 7, 16, 3);
                g.drawLine(-5, -7, -5, 7);
                g.drawLine(0, -7, 0, 7);
                g.drawLine(5, -7, 5, 7);
                if (now > 0L) {
                    int beadY = -6 + (int) ((now / 55L) % 12L);
                    g.setColor(new Color(255, 225, 230, 210));
                    g.fillOval(-6, beadY, 3, 3);
                    g.fillOval(4, 6 - (beadY + 6), 3, 3);
                }
            }
            case 'U' -> {
                g.drawRoundRect(-8, -8, 16, 16, 4, 4);
                g.fillOval(-5, -5, 4, 4);
                g.drawLine(0, 4, 5, -4);
                g.fillOval(-1, 2, 3, 3);
            }
            case '1', '2' -> {
                int spin = now == 0L ? (tile == '1' ? 0 : 90) : (int) ((now / 9L) % 360L);
                g.drawOval(-9, -9, 18, 18);
                g.drawArc(-7, -7, 14, 14, spin, 120);
                g.drawArc(-5, -5, 10, 10, -spin, 140);
                g.fillOval(-2, -2, 4, 4);
            }
            case 'W' -> {
                g.drawOval(-7, -7, 14, 12);
                g.drawLine(-9, 0, -5, 3);
                g.drawLine(9, 0, 5, 3);
                g.drawLine(-7, 5, -9, 9);
                g.drawLine(7, 5, 9, 9);
                g.drawLine(-2, 5, -3, 9);
                g.drawLine(2, 5, 3, 9);
                g.fillOval(-4, -3, 3, 3);
                g.fillOval(1, -3, 3, 3);
            }
            case '?' -> {
                g.drawArc(-5, -9, 10, 8, 0, 180);
                g.drawLine(5, -5, 0, 2);
                g.fillOval(-1, 6, 3, 3);
            }
            default -> { }
        }
        g.dispose();
    }

    private static BufferedImage loadHero() {
        try (var resource = StationMap.class.getResourceAsStream("/tramsao/station-hero.png")) {
            return resource == null ? null : ImageIO.read(resource);
        } catch (IOException ignored) {
            return null;
        }
    }

    private void drawHero(Graphics2D g) {
        double scale = Math.max(getWidth() / (double) HERO.getWidth(), getHeight() / (double) HERO.getHeight());
        int width = (int) Math.ceil(HERO.getWidth() * scale);
        int height = (int) Math.ceil(HERO.getHeight() * scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(HERO, getWidth() - width, (getHeight() - height) / 2, width, height, null);
        g.setPaint(new GradientPaint(0, getHeight() / 2f, new Color(7, 11, 19, 0),
                0, getHeight(), new Color(7, 11, 19, 160)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(LINE);
        g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
    }

    private void drawStation(Graphics2D g) {
        Random stars = new Random(41);
        for (int i = 0; i < 160; i++) {
            int x = stars.nextInt(Math.max(1, getWidth()));
            int y = stars.nextInt(Math.max(1, getHeight()));
            g.setColor(i % 11 == 0 ? TEXT : LINE);
            int radius = i % 11 == 0 ? 2 : 1;
            g.fillOval(x, y, radius, radius);
        }
        double scale = Math.min(getWidth() / 520.0, getHeight() / 410.0);
        g.translate(getWidth() / 2.0, getHeight() / 2.0);
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(LINE);
        for (int radius = 78; radius < 190; radius += 32) {
            g.drawOval(-radius, -radius, radius * 2, radius * 2);
        }
        g.drawLine(-222, 0, 222, 0);
        g.drawLine(0, -174, 0, 174);
        g.setColor(ACCENT);
        g.drawArc(-174, -174, 348, 348, 25, 76);
        g.drawArc(-142, -142, 284, 284, 180, 52);
        g.rotate(-0.28);
        g.setColor(PANEL);
        g.fillRoundRect(-182, -19, 364, 38, 14, 14);
        g.setColor(MUTED);
        g.drawRoundRect(-182, -19, 364, 38, 14, 14);
        g.setColor(ACCENT);
        g.setStroke(new BasicStroke(1.8f));
        for (int start : new int[] {-167, 69}) {
            for (int i = 0; i < 4; i++) {
                g.drawRect(start + 25 * i, -55, 22, 37);
                g.drawRect(start + 25 * i, 19, 22, 37);
            }
        }
        g.setColor(BG);
        g.fillRoundRect(-45, -39, 90, 78, 26, 26);
        g.setColor(ACCENT);
        g.drawRoundRect(-45, -39, 90, 78, 26, 26);
        g.drawOval(-19, -19, 38, 38);
        g.setColor(GOLD);
        g.fillOval(-5, -5, 10, 10);
    }
}
