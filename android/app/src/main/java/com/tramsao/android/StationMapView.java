package com.tramsao.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.io.IOException;
import java.io.InputStream;
import java.util.Random;

public final class StationMapView extends View {
    public interface GestureListener {
        void onSwipeMove(int dx, int dy);
        void onTapInteract();
    }

    private static final class ToastBanner {
        final String title;
        final String subtitle;
        final int accent;
        final long createdMs;

        ToastBanner(String title, String subtitle, int accent, long createdMs) {
            this.title = title;
            this.subtitle = subtitle;
            this.accent = accent;
            this.createdMs = createdMs;
        }
    }

    private static Bitmap cachedHero;
    private static boolean heroLoaded;

    private Mission mission;
    private boolean coordinates;
    private boolean fogOfWar;
    private ToastBanner activeToast;
    private GestureListener gestureListener;
    private float touchStartX;
    private float touchStartY;
    private boolean swipeConsumed;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectF = new RectF();
    private final Path path = new Path();
    private final float density;

    public StationMapView(Context context) {
        super(context);
        this.density = context.getResources().getDisplayMetrics().density;
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setFakeBoldText(true);
        routePaint.setStyle(Paint.Style.STROKE);
        routePaint.setStrokeCap(Paint.Cap.ROUND);
        ensureHeroLoaded(context);
    }

    private static void ensureHeroLoaded(Context context) {
        if (heroLoaded) return;
        heroLoaded = true;
        try (InputStream is = context.getAssets().open("station-hero.png")) {
            cachedHero = BitmapFactory.decodeStream(is);
        } catch (IOException ignored) {
            cachedHero = null;
        }
    }

    public void setMission(Mission mission, boolean coordinates, boolean fogOfWar) {
        this.mission = mission;
        this.coordinates = coordinates;
        this.fogOfWar = fogOfWar;
        invalidate();
    }

    public void setFogOfWar(boolean fogOfWar) {
        this.fogOfWar = fogOfWar;
        invalidate();
    }

    public void setCoordinates(boolean coordinates) {
        this.coordinates = coordinates;
        invalidate();
    }

    public void setGestureListener(GestureListener listener) {
        this.gestureListener = listener;
    }

    public void showToast(String title, String subtitle, int accent) {
        activeToast = new ToastBanner(title, subtitle, accent == 0 ? Palette.GOLD : accent,
                System.currentTimeMillis());
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (gestureListener == null || mission == null) return super.onTouchEvent(event);
        float threshold = 24f * density;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                touchStartX = event.getX();
                touchStartY = event.getY();
                swipeConsumed = false;
                return true;
            }
            case MotionEvent.ACTION_MOVE -> {
                if (!swipeConsumed) {
                    float dx = event.getX() - touchStartX;
                    float dy = event.getY() - touchStartY;
                    if (Math.hypot(dx, dy) >= threshold) {
                        swipeConsumed = true;
                        if (Math.abs(dx) >= Math.abs(dy)) {
                            gestureListener.onSwipeMove(dx > 0 ? 1 : -1, 0);
                        } else {
                            gestureListener.onSwipeMove(0, dy > 0 ? 1 : -1);
                        }
                        // Allow chaining continuous swipes without lifting finger
                        touchStartX = event.getX();
                        touchStartY = event.getY();
                        swipeConsumed = false;
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP -> {
                float dx = event.getX() - touchStartX;
                float dy = event.getY() - touchStartY;
                if (!swipeConsumed && Math.hypot(dx, dy) < 12f * density) {
                    gestureListener.onTapInteract();
                }
                return true;
            }
            default -> {
                return super.onTouchEvent(event);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        fillPaint.setShader(new LinearGradient(0, 0, w, h, Palette.PANEL, Palette.BG, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setShader(null);

        if (mission == null) {
            if (cachedHero != null) drawHero(canvas, w, h);
            else drawStationFallback(canvas, w, h);
            return;
        }
        drawDeck(canvas, w, h);
    }

    private void drawSpaceBackdrop(Canvas canvas, int w, int h, float left, float top,
            float deckW, float deckH, long now) {
        float rad = Math.max(120f, Math.max(w, h) * 0.65f);
        int nebula = mission.repaired ? Palette.argb(45, 36, 98, 120) : Palette.argb(40, 56, 38, 108);
        fillPaint.setShader(new RadialGradient(w * 0.78f, h * 0.24f, rad,
                nebula, 0x00070B13, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setShader(null);

        Random rng = new Random(1337L);
        for (int i = 0; i < 64; i++) {
            float sx = rng.nextInt(Math.max(1, w));
            float sy = rng.nextInt(Math.max(1, h));
            double phase = rng.nextDouble() * Math.PI * 2.0;
            double speed = 0.0018 + rng.nextDouble() * 0.0028;
            int alpha = 65 + (int) Math.round(145 * (0.5 + 0.5 * Math.sin(now * speed + phase)));
            int star = (i % 9 == 0) ? Palette.ACCENT : (i % 13 == 0 ? Palette.GOLD : Palette.TEXT);
            fillPaint.setColor(Palette.withAlpha(star, alpha));
            float r = (i % 11 == 0) ? 1.5f * density : 0.9f * density;
            canvas.drawCircle(sx, sy, r, fillPaint);
        }

        int hullGlow = mission.repaired ? Palette.argb(65, 98, 228, 217) : Palette.argb(55, 84, 118, 160);
        strokePaint.setColor(hullGlow);
        strokePaint.setStrokeWidth(2.2f * density);
        rectF.set(left - 4f, top - 4f, left + deckW + 4f, top + deckH + 4f);
        canvas.drawRoundRect(rectF, 10f, 10f, strokePaint);

        fillPaint.setColor(Palette.argb(180, 10, 18, 30));
        rectF.set(left - 2f, top - 2f, left + deckW + 2f, top + deckH + 2f);
        canvas.drawRoundRect(rectF, 8f, 8f, fillPaint);
    }

    private void drawDeck(Canvas canvas, int w, int h) {
        int columns = mission.columns();
        int rows = mission.rows();
        float pad = coordinates ? 26f * density : 10f * density;
        float size = Math.min((w - pad * 2f) / columns, (h - pad * 2f) / rows);
        if (size < 6f) return;

        long now = System.currentTimeMillis();
        float shakeX = 0f;
        float shakeY = 0f;
        Mission.HitEvent hit = mission.lastHit;
        if (hit != null && hit.kind != Mission.HitKind.OXYGEN) {
            long age = now - hit.timeMs;
            if (age >= 0 && age < 280L) {
                double decay = 1.0 - (age / 280.0);
                double amp = ((hit.kind == Mission.HitKind.MONSTER || hit.kind == Mission.HitKind.TRAP) ? 6.5 : 4.2)
                        * decay * density;
                shakeX = (float) (Math.sin(age * 0.17 + hit.sequence) * amp);
                shakeY = (float) (Math.cos(age * 0.23 + hit.sequence * 2) * amp);
            }
        }

        float deckW = columns * size;
        float deckH = rows * size;
        float left = (w - deckW) * 0.5f + shakeX;
        float top = (h - deckH) * 0.5f + shakeY;

        drawSpaceBackdrop(canvas, w, h, left, top, deckW, deckH, now);

        if (coordinates) {
            textPaint.setColor(Palette.MUTED);
            textPaint.setTextSize(Math.max(8f * density, size * 0.34f));
            textPaint.setTextAlign(Paint.Align.CENTER);
            for (int col = 0; col < columns; col++) {
                canvas.drawText(Integer.toString(col), left + col * size + size * 0.5f, top - 5f * density, textPaint);
            }
            textPaint.setTextAlign(Paint.Align.RIGHT);
            for (int row = 0; row < rows; row++) {
                canvas.drawText(Integer.toString(row), left - 5f * density,
                        top + row * size + size * 0.62f, textPaint);
            }
            textPaint.setTextAlign(Paint.Align.LEFT);
        }

        float gap = Math.max(1f, size * 0.05f);
        float tileW = size - gap;
        float corner = Math.max(3f, size * 0.14f);

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                char tile = mission.tile(col, row);
                float dx = left + col * size;
                float dy = top + row * size;

                if (tile == '#') {
                    drawBulkhead(canvas, dx, dy, tileW, col, row, now);
                    continue;
                }

                int fill = switch (tile) {
                    case 'V', 'H' -> Palette.LEAK_TILE;
                    case 'A' -> mission.arcActive() ? Palette.LEAK_TILE : Palette.DECK;
                    case '^' -> mission.spikeActive() ? Palette.LEAK_TILE : Palette.DECK;
                    case 'C' -> Palette.COLD_TILE;
                    case 'X' -> Palette.CACHE_TILE;
                    case '$' -> Palette.COIN_TILE;
                    case 'G' -> Palette.GAS_TILE;
                    case '1', '2' -> Palette.PORTAL_TILE;
                    case 'F' -> Palette.LASER_TILE;
                    case 'U' -> Palette.SWITCH_TILE;
                    default -> ((col + row) % 2 == 0) ? Palette.DECK : Palette.DECK_ALT;
                };

                fillPaint.setShader(new LinearGradient(dx, dy, dx, dy + tileW,
                        Palette.brighter(fill), Palette.darker(fill), Shader.TileMode.CLAMP));
                rectF.set(dx, dy, dx + tileW, dy + tileW);
                canvas.drawRoundRect(rectF, corner, corner, fillPaint);
                fillPaint.setShader(null);

                strokePaint.setColor(0x16FFFFFF);
                strokePaint.setStrokeWidth(1f);
                canvas.drawLine(dx + 2f, dy + 1.5f, dx + tileW - 2f, dy + 1.5f, strokePaint);

                if (tile == '.') {
                    if (size >= 16f) {
                        strokePaint.setColor(0x5A0C1622);
                        strokePaint.setStrokeWidth(1f);
                        float inset = Math.max(3f, tileW * 0.2f);
                        rectF.set(dx + inset, dy + inset, dx + tileW - inset, dy + tileW - inset);
                        canvas.drawRoundRect(rectF, 2f, 2f, strokePaint);
                    }
                    continue;
                }

                boolean hazardActive = switch (tile) {
                    case 'A' -> mission.arcActive();
                    case '^' -> mission.spikeActive();
                    default -> true;
                };
                drawTileAmbient(canvas, tile, dx, dy, tileW, hazardActive, now);
                int tColor = tileColor(tile, hazardActive);
                strokePaint.setColor(tColor);
                strokePaint.setStrokeWidth(Math.max(1f, size * 0.045f));
                rectF.set(dx + 1.5f, dy + 1.5f, dx + tileW - 1.5f, dy + tileW - 1.5f);
                canvas.drawRoundRect(rectF, corner, corner, strokePaint);
                drawTileIcon(canvas, tile, dx, dy, tileW, tColor, hazardActive, now);
            }
        }

        drawBloodMarks(canvas, left, top, size);

        // Drone patrol dashed route
        if (mission.hasDrone()) {
            routePaint.setColor(mission.isEmpStunned()
                    ? Palette.argb(95, 115, 232, 255)
                    : Palette.argb(95, 255, 141, 141));
            routePaint.setStrokeWidth(1.5f * density);
            float dash = 5f * density;
            routePaint.setPathEffect(new DashPathEffect(new float[] {dash, dash},
                    (float) ((now / 90.0) % (dash * 2.0))));
            float sx = left + mission.droneStartX() * size + size * 0.5f;
            float sy = top + mission.droneStartY() * size + size * 0.5f;
            float ex = left + mission.droneEndX() * size + size * 0.5f;
            float ey = top + mission.droneEndY() * size + size * 0.5f;
            canvas.drawLine(sx, sy, ex, ey, routePaint);
            fillPaint.setColor(routePaint.getColor());
            canvas.drawCircle(sx, sy, 2.5f * density, fillPaint);
            canvas.drawCircle(ex, ey, 2.5f * density, fillPaint);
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
        float smoothX = (float) (mission.prevX + (mission.x - mission.prevX) * moveProgress);
        float smoothY = (float) (mission.prevY + (mission.y - mission.prevY) * moveProgress);
        float px = left + smoothX * size;
        float py = top + smoothY * size;

        if (walkPhase > 0.0 && walkPhase < 0.95) {
            float tx = left + mission.prevX * size + size * 0.5f;
            float ty = top + mission.prevY * size + size * 0.5f;
            SkinRenderer.paintTrail(mission.skin, canvas, tx, ty, size, walkPhase, now);
        }

        boolean recentlyHit = hit != null && now - hit.timeMs >= 0 && now - hit.timeMs < 260L;
        boolean lowVital = mission.status == Mission.Status.RUNNING
                && (mission.oxygen <= 25 || mission.health <= 30);

        int haloColor = recentlyHit ? Palette.BLOOD_BRIGHT : mission.skin.accent;
        int haloAlpha = (mission.skin.tier == Skin.Tier.PREMIUM && !recentlyHit) ? 58 : 42;
        fillPaint.setColor(Palette.withAlpha(haloColor, haloAlpha));
        canvas.drawCircle(px + tileW * 0.5f, py + tileW * 0.5f, size * 0.56f, fillPaint);

        strokePaint.setColor(recentlyHit ? Palette.BLOOD_BRIGHT
                : (mission.skin.tier == Skin.Tier.NORMAL ? mission.skin.accent : Palette.withAlpha(mission.skin.accent, 140)));
        strokePaint.setStrokeWidth((recentlyHit ? 2.4f : 1.7f) * (size / 36f));
        rectF.set(px + 1f, py + 1f, px + tileW - 1f, py + tileW - 1f);
        canvas.drawRoundRect(rectF, corner + 2f, corner + 2f, strokePaint);

        SkinRenderer.paint(mission.skin, canvas, px + 1f, py + 1f, tileW - 2f, now,
                mission.facingX, mission.facingY, walkPhase, lowVital);

        if (recentlyHit && hit.kind != Mission.HitKind.OXYGEN) {
            int flashAlpha = (int) (130 * (1.0 - (now - hit.timeMs) / 260.0));
            fillPaint.setColor(Palette.argb(Math.max(0, flashAlpha), 235, 24, 42));
            rectF.set(px + 1.5f, py + 1.5f, px + tileW - 1.5f, py + tileW - 1.5f);
            canvas.drawRoundRect(rectF, corner, corner, fillPaint);
        }

        if (mission.hasDrone()) drawDrone(canvas, left, top, size, now);
        if (mission.hasMonster()) drawMonster(canvas, left, top, size, now);
        drawActionFx(canvas, left, top, size, now);
        drawBloodBurst(canvas, left, top, size, now);
        drawCoinSparkle(canvas, left, top, size, now);

        if (fogOfWar) {
            drawFogOfWar(canvas, left, top, deckW, deckH, size,
                    px + tileW * 0.5f, py + tileW * 0.5f, now);
        }

        drawDamageVignette(canvas, w, h, now);
        drawToast(canvas, w, now);
    }

    private void drawBulkhead(Canvas canvas, float dx, float dy, float tileW, int col, int row, long now) {
        fillPaint.setShader(new LinearGradient(dx, dy, dx, dy + tileW,
                0xFF3E4F68, 0xFF243042, Shader.TileMode.CLAMP));
        float r = Math.max(3f, tileW * 0.14f);
        rectF.set(dx, dy, dx + tileW, dy + tileW);
        canvas.drawRoundRect(rectF, r, r, fillPaint);
        fillPaint.setShader(null);

        strokePaint.setStrokeWidth(1f);
        strokePaint.setColor(0x825C7291);
        canvas.drawLine(dx + 2f, dy + 1.5f, dx + tileW - 2f, dy + 1.5f, strokePaint);
        strokePaint.setColor(0xBE141C2A);
        canvas.drawLine(dx + 2f, dy + tileW - 1.5f, dx + tileW - 2f, dy + tileW - 1.5f, strokePaint);

        if (tileW >= 16f) {
            fillPaint.setColor(0xA5667C98);
            float rv = Math.max(1.5f, tileW * 0.07f);
            canvas.drawRect(dx + 3f, dy + 3f, dx + 3f + rv, dy + 3f + rv, fillPaint);
            canvas.drawRect(dx + tileW - 3f - rv, dy + 3f, dx + tileW - 3f, dy + 3f + rv, fillPaint);
            canvas.drawRect(dx + 3f, dy + tileW - 3f - rv, dx + 3f + rv, dy + tileW - 3f, fillPaint);
            canvas.drawRect(dx + tileW - 3f - rv, dy + tileW - 3f - rv, dx + tileW - 3f, dy + tileW - 3f, fillPaint);
            strokePaint.setColor(0xA51C2737);
            canvas.drawLine(dx + 4f, dy + tileW * 0.5f, dx + tileW - 4f, dy + tileW * 0.5f, strokePaint);

            if ((col * 7 + row * 13) % 11 == 0) {
                boolean pulse = ((now / 900L + col + row) % 3L) == 0L;
                int led = mission.repaired ? Palette.ACCENT : (pulse ? Palette.GOLD : Palette.RED);
                fillPaint.setColor(Palette.withAlpha(led, pulse ? 215 : 85));
                canvas.drawCircle(dx + tileW * 0.5f, dy + tileW * 0.5f, Math.max(1.5f, tileW * 0.08f), fillPaint);
            }
        }
    }

    private void drawTileAmbient(Canvas canvas, char tile, float dx, float dy, float tileW,
            boolean active, long now) {
        float cx = dx + tileW * 0.5f;
        float cy = dy + tileW * 0.5f;
        double pulse = 0.5 + 0.5 * Math.sin(now * 0.0055 + dx * 0.05 + dy * 0.07);
        switch (tile) {
            case 'R' -> {
                int glow = mission.repaired ? Palette.ACCENT : (pulse > 0.5 ? Palette.RED : Palette.GOLD);
                int alpha = mission.repaired ? (55 + (int) (45 * pulse)) : (35 + (int) (50 * pulse));
                fillPaint.setColor(Palette.withAlpha(glow, alpha));
                canvas.drawCircle(cx, cy, tileW * 0.44f, fillPaint);
            }
            case 'E' -> {
                boolean ready = mission.repaired && (!mission.needsNavCore() || mission.hasNavCore());
                if (ready) {
                    fillPaint.setColor(Palette.argb(45 + (int) (60 * pulse), 98, 228, 217));
                    rectF.set(dx + 2f, dy + 2f, dx + tileW - 2f, dy + tileW - 2f);
                    canvas.drawRoundRect(rectF, 6f, 6f, fillPaint);
                }
            }
            case 'G' -> {
                for (int i = 0; i < 3; i++) {
                    double t = ((now * 0.0012 + i * 0.33 + (dx % 7) * 0.1) % 1.0);
                    float gx = cx + (float) (Math.sin(t * Math.PI * 2.0 + i * 2.1) * (tileW * 0.18));
                    float gy = dy + tileW - 4f - (float) (t * (tileW - 8f));
                    float r = Math.max(2f, tileW * 0.15f);
                    int a = (int) Math.round(115 * Math.sin(t * Math.PI));
                    fillPaint.setColor(Palette.argb(Math.max(0, a), 122, 255, 158));
                    canvas.drawCircle(gx, gy, r, fillPaint);
                }
            }
            case 'C' -> {
                fillPaint.setColor(Palette.argb(30 + (int) (55 * pulse), 170, 232, 255));
                rectF.set(dx + 2f, dy + 2f, dx + tileW - 2f, dy + tileW - 2f);
                canvas.drawRoundRect(rectF, 4f, 4f, fillPaint);
            }
            case '1', '2' -> {
                fillPaint.setColor(Palette.argb(45 + (int) (55 * pulse), 201, 140, 255));
                canvas.drawCircle(cx, cy, tileW * 0.42f, fillPaint);
            }
            case 'A' -> {
                if (active) {
                    fillPaint.setColor(Palette.argb(55 + (int) (50 * pulse), 255, 118, 128));
                    rectF.set(dx + 2f, dy + 2f, dx + tileW - 2f, dy + tileW - 2f);
                    canvas.drawRoundRect(rectF, 5f, 5f, fillPaint);
                }
            }
            case 'F' -> {
                fillPaint.setColor(Palette.argb(55 + (int) (45 * pulse), 255, 72, 92));
                rectF.set(dx + 2f, dy + 2f, dx + tileW - 2f, dy + tileW - 2f);
                canvas.drawRoundRect(rectF, 5f, 5f, fillPaint);
            }
            case '$' -> {
                fillPaint.setColor(Palette.argb(35 + (int) (45 * pulse), 255, 200, 113));
                canvas.drawCircle(cx, cy, tileW * 0.28f, fillPaint);
            }
            default -> { }
        }
    }

    private void drawActionFx(Canvas canvas, float left, float top, float size, long now) {
        Mission.ActionFx fx = mission.lastActionFx;
        if (fx == null) return;
        long duration = fx.kind == Mission.ActionKind.EMP ? 760L : 560L;
        long age = now - fx.timeMs;
        if (age < 0 || age >= duration) return;
        double t = age / (double) duration;
        float cx = left + fx.tileX * size + size * 0.5f;
        float cy = top + fx.tileY * size + size * 0.5f;
        int alpha = (int) Math.round(235 * (1.0 - t * t));

        int base = switch (fx.kind) {
            case EMP -> Palette.EMP_CYAN;
            case WARP -> Skin.VOID_WALKER.accent;
            case REPAIR, CRAFT, CACHE -> Palette.GOLD;
            case HEAL -> Skin.BIOMED.accent;
            case LASER_OFF, REFILL, GATHER -> Palette.ACCENT;
        };
        if (fx.kind == Mission.ActionKind.EMP) {
            float r1 = (float) (size * (0.4 + 3.2 * t));
            float r2 = (float) (size * (0.2 + 2.2 * t));
            strokePaint.setStrokeWidth((float) (3.0 * density * (1.0 - t * 0.6)));
            strokePaint.setColor(Palette.withAlpha(base, alpha));
            canvas.drawCircle(cx, cy, r1, strokePaint);
            strokePaint.setStrokeWidth(1.5f * density);
            strokePaint.setColor(Palette.withAlpha(Color.WHITE, alpha / 2));
            canvas.drawCircle(cx, cy, r2, strokePaint);
            strokePaint.setColor(Palette.withAlpha(base, alpha));
            for (int i = 0; i < 10; i++) {
                double a = i * (Math.PI / 5.0) + t * 1.1;
                canvas.drawLine(cx + (float) (Math.cos(a) * r2), cy + (float) (Math.sin(a) * r2),
                        cx + (float) (Math.cos(a) * r1), cy + (float) (Math.sin(a) * r1), strokePaint);
            }
        } else {
            float r = (float) (size * (0.28 + 0.85 * t));
            strokePaint.setStrokeWidth(2.0f * density);
            strokePaint.setColor(Palette.withAlpha(base, alpha));
            canvas.drawCircle(cx, cy, r, strokePaint);
            fillPaint.setColor(Palette.withAlpha(base, alpha));
            for (int i = 0; i < 6; i++) {
                double a = i * (Math.PI / 3.0) + t * 1.8;
                canvas.drawCircle(cx + (float) (Math.cos(a) * r), cy + (float) (Math.sin(a) * r),
                        2.0f * density, fillPaint);
            }
        }
    }

    private void drawFogOfWar(Canvas canvas, float left, float top, float deckW, float deckH,
            float size, float playerCx, float playerCy, long now) {
        canvas.save();
        canvas.clipRect(left - 2f, top - 2f, left + deckW + 2f, top + deckH + 2f);

        float lightRadius = Math.max(size * 3.1f, 80f * density);
        float beamX = playerCx + mission.facingX * size * 1.15f;
        float beamY = playerCy + mission.facingY * size * 1.15f;

        fillPaint.setShader(new RadialGradient(beamX, beamY, lightRadius * 1.38f,
                new int[] {0x0C050910, 0xA5050910, 0xE604070E},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(left - 2f, top - 2f, left + deckW + 2f, top + deckH + 2f, fillPaint);

        // Flashlight beam cone
        double angle = Math.atan2(mission.facingY, mission.facingX);
        float beamLen = size * 4.4f;
        double spread = Math.toRadians(31);
        path.reset();
        path.moveTo(playerCx, playerCy);
        path.lineTo(playerCx + (float) (Math.cos(angle - spread) * beamLen),
                playerCy + (float) (Math.sin(angle - spread) * beamLen));
        path.lineTo(playerCx + (float) (Math.cos(angle + spread) * beamLen),
                playerCy + (float) (Math.sin(angle + spread) * beamLen));
        path.close();
        fillPaint.setShader(new RadialGradient(playerCx, playerCy, Math.max(1f, beamLen),
                new int[] {0x42A5F5FA, 0x1A87E2F0, 0x0078D7EB},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(path, fillPaint);
        fillPaint.setShader(null);

        // Faint beacon halos for key landmarks
        double pulse = 0.5 + 0.5 * Math.sin(now * 0.005);
        for (int row = 0; row < mission.rows(); row++) {
            for (int col = 0; col < mission.columns(); col++) {
                char t = mission.tile(col, row);
                int beacon = switch (t) {
                    case 'R' -> mission.repaired ? Palette.ACCENT : Palette.GOLD;
                    case 'E' -> mission.repaired ? Palette.ACCENT : 0;
                    case '1', '2' -> Skin.VOID_WALKER.accent;
                    case 'F' -> Palette.RED;
                    case 'A' -> mission.arcActive() ? Palette.RED : 0;
                    default -> 0;
                };
                if (beacon == 0) continue;
                float bx = left + col * size + size * 0.5f;
                float by = top + row * size + size * 0.5f;
                float r = Math.max(4f, size * 0.34f);
                fillPaint.setColor(Palette.withAlpha(beacon, 45 + (int) Math.round(45 * pulse)));
                canvas.drawCircle(bx, by, r, fillPaint);
            }
        }
        canvas.restore();
    }

    private void drawBloodMarks(Canvas canvas, float left, float top, float size) {
        if (mission.bloodMarks.isEmpty()) return;
        for (Mission.BloodMark mark : mission.bloodMarks) {
            float cx = left + mark.tileX * size + (float) ((0.5 + mark.offsetX) * size);
            float cy = top + mark.tileY * size + (float) ((0.5 + mark.offsetY) * size);
            float r = Math.max(2.5f, (float) (mark.radius * size));
            Random rng = new Random(mark.seed);
            fillPaint.setColor(Palette.withAlpha(Palette.BLOOD_DARK, mark.heavy ? 195 : 155));
            rectF.set(cx - r, cy - r * 0.78f, cx + r, cy + r * 0.78f);
            canvas.drawOval(rectF, fillPaint);
            for (int i = 0; i < 3; i++) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                float lr = Math.max(1.5f, (float) (r * (0.45 + rng.nextDouble() * 0.45)));
                float lx = cx + (float) (Math.cos(ang) * r * 0.65);
                float ly = cy + (float) (Math.sin(ang) * r * 0.52);
                canvas.drawCircle(lx, ly, lr, fillPaint);
            }
            fillPaint.setColor(Palette.withAlpha(Palette.BLOOD_MID, mark.heavy ? 185 : 140));
            float inner = Math.max(1.5f, r * 0.62f);
            rectF.set(cx - inner, cy - inner * 0.75f, cx + inner, cy + inner * 0.75f);
            canvas.drawOval(rectF, fillPaint);
            for (int i = 0; i < mark.droplets; i++) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                double dist = r * (1.05 + rng.nextDouble() * 1.35);
                float dx = cx + (float) (Math.cos(ang) * dist);
                float dy = cy + (float) (Math.sin(ang) * dist);
                canvas.drawCircle(dx, dy, rng.nextBoolean() ? 1.5f : 2.2f, fillPaint);
            }
        }
    }

    private void drawBloodBurst(Canvas canvas, float left, float top, float size, long now) {
        Mission.HitEvent hit = mission.lastHit;
        if (hit == null) return;
        long age = now - hit.timeMs;
        if (age < 0 || age >= 820L) return;

        float cx = left + hit.tileX * size + size * 0.5f;
        float cy = top + hit.tileY * size + size * 0.5f;
        double t = age / 820.0;

        if (hit.kind != Mission.HitKind.OXYGEN) {
            boolean heavy = hit.kind == Mission.HitKind.MONSTER || hit.kind == Mission.HitKind.TRAP;
            int count = heavy ? 24 : 14;
            Random rng = new Random(hit.sequence * 6364136223846793005L + 1442695040888963407L);
            double motion = 1.0 - Math.pow(1.0 - Math.min(1.0, age / 560.0), 2.4);
            int alpha = (int) Math.round(240 * Math.max(0.0, 1.0 - Math.pow(t, 1.6)));

            for (int i = 0; i < count; i++) {
                double angle = rng.nextDouble() * Math.PI * 2.0;
                double speed = size * (0.45 + rng.nextDouble() * (heavy ? 1.35 : 0.95));
                double gravity = size * 0.28 * t * t;
                float px = cx + (float) (Math.cos(angle) * speed * motion);
                float py = cy + (float) (Math.sin(angle) * speed * motion + gravity);
                double tailFactor = Math.max(0.0, motion - 0.16);
                float tx = cx + (float) (Math.cos(angle) * speed * tailFactor);
                float ty = cy + (float) (Math.sin(angle) * speed * tailFactor + gravity * 0.6);
                float dropR = Math.max(1.5f, (float) ((1.2 + rng.nextDouble() * (heavy ? 2.2 : 1.5)) * (1.0 - t * 0.35)));
                int base = i % 3 == 0 ? Palette.BLOOD_BRIGHT : (i % 3 == 1 ? Palette.BLOOD_MID : Palette.BLOOD_DARK);
                if (age < 420L) {
                    strokePaint.setColor(Palette.withAlpha(base, alpha));
                    strokePaint.setStrokeWidth(Math.max(1.2f, dropR));
                    canvas.drawLine(tx, ty, px, py, strokePaint);
                }
                fillPaint.setColor(Palette.withAlpha(base, alpha));
                canvas.drawCircle(px, py, dropR, fillPaint);
            }

            if (age < 340L) {
                int slashAlpha = (int) Math.round(235 * (1.0 - age / 340.0));
                if (hit.kind == Mission.HitKind.MONSTER) {
                    strokePaint.setStrokeWidth(2.4f * density);
                    float span = Math.max(8f, size * 0.44f);
                    for (int s = -1; s <= 1; s++) {
                        float offset = s * Math.max(3f, size / 7f);
                        strokePaint.setColor(Palette.argb(slashAlpha, 255, 68, 86));
                        canvas.drawLine(cx - span + offset, cy - span, cx + span + offset, cy + span, strokePaint);
                    }
                } else if (hit.kind == Mission.HitKind.TRAP) {
                    strokePaint.setStrokeWidth(2.0f * density);
                    strokePaint.setColor(Palette.argb(slashAlpha, 255, 85, 85));
                    float inner = Math.max(4f, size / 6f);
                    float outer = Math.max(10f, (float) (size * 0.58 * (0.5 + 0.5 * (age / 340.0))));
                    for (int k = 0; k < 8; k++) {
                        double a = k * (Math.PI / 4.0) + 0.2;
                        canvas.drawLine(cx + (float) (Math.cos(a) * inner), cy + (float) (Math.sin(a) * inner),
                                cx + (float) (Math.cos(a) * outer), cy + (float) (Math.sin(a) * outer), strokePaint);
                    }
                }
            }
        }

        float floatY = cy - size * 0.5f - (float) (24.0 * density * t);
        int textAlpha = (int) Math.round(255 * Math.max(0.0, 1.0 - Math.pow(t, 1.8)));
        String dmg = "-" + hit.amount + " HP";
        textPaint.setTextSize(Math.max(11f * density, size * 0.42f));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(Palette.argb(textAlpha, 18, 6, 10));
        canvas.drawText(dmg, cx + 1f, floatY + 1f, textPaint);
        textPaint.setColor(Palette.argb(textAlpha, 255, 92, 98));
        canvas.drawText(dmg, cx, floatY, textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawCoinSparkle(Canvas canvas, float left, float top, float size, long now) {
        Mission.CoinPickup pickup = mission.lastCoinPickup;
        if (pickup == null) return;
        long age = now - pickup.timeMs;
        if (age < 0 || age >= 700L) return;
        double t = age / 700.0;
        float cx = left + pickup.tileX * size + size * 0.5f;
        float cy = top + pickup.tileY * size + size * 0.5f;
        int alpha = (int) Math.round(255 * Math.max(0.0, 1.0 - t * t));

        float radius = (float) (size * (0.25 + 0.65 * t));
        fillPaint.setColor(Palette.withAlpha(Palette.GOLD, alpha));
        for (int i = 0; i < 8; i++) {
            double a = i * (Math.PI / 4.0) + t * 1.4;
            canvas.drawCircle(cx + (float) (Math.cos(a) * radius), cy + (float) (Math.sin(a) * radius),
                    2f * density, fillPaint);
        }
        String label = "+" + pickup.amount + " $";
        textPaint.setTextSize(Math.max(11f * density, size * 0.38f));
        textPaint.setTextAlign(Paint.Align.CENTER);
        float floatY = cy - size * 0.33f - (float) (20.0 * density * t);
        textPaint.setColor(Palette.argb(alpha, 20, 16, 8));
        canvas.drawText(label, cx + 1f, floatY + 1f, textPaint);
        textPaint.setColor(Palette.withAlpha(Palette.GOLD, alpha));
        canvas.drawText(label, cx, floatY, textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawDamageVignette(Canvas canvas, int w, int h, long now) {
        int hitAlpha = 0;
        Mission.HitEvent hit = mission.lastHit;
        if (hit != null) {
            long age = now - hit.timeMs;
            if (age >= 0 && age < 460L) {
                double fade = 1.0 - (age / 460.0);
                int peak = (hit.kind == Mission.HitKind.MONSTER || hit.kind == Mission.HitKind.TRAP) ? 145 : 105;
                hitAlpha = (int) Math.round(peak * fade * fade);
            }
        }
        int lowHpAlpha = 0;
        if (mission.status == Mission.Status.RUNNING && mission.health <= 30) {
            double pulse = 0.5 + 0.5 * Math.sin(now * 0.0085);
            lowHpAlpha = (int) Math.round(35 + 48 * pulse);
        }
        int alpha = Math.max(hitAlpha, lowHpAlpha);
        if (alpha <= 0) return;

        float radius = (float) Math.hypot(w * 0.5, h * 0.5);
        fillPaint.setShader(new RadialGradient(w * 0.5f, h * 0.5f, Math.max(1f, radius),
                new int[] {0x00A50A18, Palette.argb(alpha / 2, 165, 10, 24),
                        Palette.argb(Math.min(210, alpha), 195, 12, 28)},
                new float[] {0.52f, 0.82f, 1.0f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setShader(null);
    }

    private void drawToast(Canvas canvas, int w, long now) {
        ToastBanner toast = activeToast;
        if (toast == null) return;
        long age = now - toast.createdMs;
        if (age < 0 || age >= 3600L) return;

        float alpha = 1.0f;
        float slideY = 0f;
        if (age < 160L) {
            double p = age / 160.0;
            alpha = (float) (0.35 + 0.65 * p);
            slideY = (float) ((1.0 - p) * -12.0 * density);
        } else if (age > 3000L) {
            alpha = (float) Math.max(0.0, 1.0 - (age - 3000.0) / 600.0);
        }
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));

        textPaint.setTypeface(Typeface.SANS_SERIF);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(12.5f * density);
        float w1 = textPaint.measureText(toast.title);
        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(11.5f * density);
        float w2 = textPaint.measureText(toast.subtitle);

        float boxW = Math.min(Math.max(190f * density, Math.max(w1, w2) + 28f * density), w - 20f * density);
        float boxH = 46f * density;
        float bx = (w - boxW) * 0.5f;
        float by = 8f * density + slideY;

        fillPaint.setColor(Palette.argb((int) (235 * alpha), 14, 23, 38));
        rectF.set(bx, by, bx + boxW, by + boxH);
        canvas.drawRoundRect(rectF, 9f * density, 9f * density, fillPaint);

        fillPaint.setColor(Palette.withAlpha(toast.accent, a));
        rectF.set(bx, by, bx + 4f * density, by + boxH);
        canvas.drawRoundRect(rectF, 4f * density, 4f * density, fillPaint);

        strokePaint.setColor(Palette.withAlpha(toast.accent, (int) (160 * alpha)));
        strokePaint.setStrokeWidth(1.2f * density);
        rectF.set(bx, by, bx + boxW, by + boxH);
        canvas.drawRoundRect(rectF, 9f * density, 9f * density, strokePaint);

        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(12.5f * density);
        textPaint.setColor(Palette.withAlpha(toast.accent, a));
        canvas.drawText(toast.title, bx + 12f * density, by + 18f * density, textPaint);

        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(11.5f * density);
        textPaint.setColor(Palette.withAlpha(Palette.TEXT, a));
        canvas.drawText(toast.subtitle, bx + 12f * density, by + 36f * density, textPaint);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setFakeBoldText(true);
    }

    private void drawMonster(Canvas canvas, float left, float top, float size, long now) {
        int mx = mission.monsterX;
        int my = mission.monsterY;
        if (mx < 0 || my < 0) return;

        double interp = 1.0;
        if (mission.lastMonsterMoveMs > 0 && mission.prevMonsterX >= 0) {
            double age = (now - mission.lastMonsterMoveMs) / 340.0;
            if (age >= 0.0 && age < 1.0) interp = 1.0 - Math.pow(1.0 - age, 2.0);
        }
        float fx = mission.prevMonsterX >= 0 ? (float) (mission.prevMonsterX + (mx - mission.prevMonsterX) * interp) : mx;
        float fy = mission.prevMonsterY >= 0 ? (float) (mission.prevMonsterY + (my - mission.prevMonsterY) * interp) : my;

        boolean stunned = mission.isEmpStunned();
        boolean sameTile = mx == mission.x && my == mission.y;
        float cx = left + fx * size + size * 0.5f;
        float cy = top + fy * size + size * 0.5f;
        if (sameTile) {
            cx = left + mx * size + Math.max(6f, size * 0.25f);
            cy = top + my * size + Math.max(6f, size * 0.25f);
        }
        float scale = sameTile ? size / 66f : size / 38f;
        double pulse = stunned ? 1.0 : (1.0 + 0.07 * Math.sin(now * 0.011));

        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale((float) (scale * pulse), (float) (scale * (2.0 - pulse)));

        int aura = stunned ? Palette.EMP_CYAN : Palette.MONSTER_COLOR;
        fillPaint.setColor(Palette.withAlpha(aura, 56));
        canvas.drawCircle(0f, 0f, 15f, fillPaint);

        strokePaint.setStrokeWidth(2.2f);
        strokePaint.setColor(stunned ? Palette.darker(Palette.EMP_CYAN) : 0xFFD64886);
        for (int i = 0; i < 6; i++) {
            double baseAngle = Math.toRadians(28 + i * 25);
            double wave = stunned ? 0.0 : Math.sin(now * 0.012 + i * 1.3) * 3.0;
            float sx = -8f + i * 3.2f;
            float sy = 5f;
            float ex = sx + (float) (Math.cos(baseAngle) * 7.0 + wave);
            float ey = sy + (float) (7.0 + Math.abs(wave) * 0.4);
            canvas.drawLine(sx, sy, ex, ey, strokePaint);
        }

        fillPaint.setShader(new LinearGradient(-8f, -11f, 9f, 9f,
                stunned ? 0xFF82D2EB : 0xFFFF8ABA,
                stunned ? 0xFF2E6287 : 0xFF881A4E, Shader.TileMode.CLAMP));
        rectF.set(-11f, -11f, 11f, 7f);
        canvas.drawOval(rectF, fillPaint);
        fillPaint.setShader(null);

        int eyeLookX = Integer.signum(mission.x - mx);
        int eyeLookY = Integer.signum(mission.y - my);
        fillPaint.setColor(Palette.BG);
        canvas.drawCircle(-4f, -3f, 3f, fillPaint);
        canvas.drawCircle(4f, -3f, 3f, fillPaint);
        fillPaint.setColor(stunned ? Palette.EMP_CYAN : 0xFFFFEE5C);
        canvas.drawCircle(-4f + eyeLookX, -3f + eyeLookY, 1.5f, fillPaint);
        canvas.drawCircle(4f + eyeLookX, -3f + eyeLookY, 1.5f, fillPaint);

        if (stunned) {
            strokePaint.setColor(Palette.EMP_CYAN);
            strokePaint.setStrokeWidth(1.5f);
            float rot = (float) ((now % 1000L) * 360.0 / 1000.0);
            rectF.set(-13f, -13f, 13f, 13f);
            canvas.drawArc(rectF, rot, 110f, false, strokePaint);
            canvas.drawArc(rectF, rot + 180f, 110f, false, strokePaint);
        }
        canvas.restore();
    }

    private void drawDrone(Canvas canvas, float left, float top, float size, long now) {
        int droneCol = mission.droneX();
        int droneRow = mission.droneY();
        double interp = 1.0;
        if (mission.lastDroneMoveMs > 0 && mission.prevDroneX >= 0) {
            double age = (now - mission.lastDroneMoveMs) / 320.0;
            if (age >= 0.0 && age < 1.0) interp = 1.0 - Math.pow(1.0 - age, 2.0);
        }
        float fx = mission.prevDroneX >= 0 ? (float) (mission.prevDroneX + (droneCol - mission.prevDroneX) * interp) : droneCol;
        float fy = mission.prevDroneY >= 0 ? (float) (mission.prevDroneY + (droneRow - mission.prevDroneY) * interp) : droneRow;

        boolean stunned = mission.isEmpStunned();
        boolean sameTile = droneCol == mission.x && droneRow == mission.y;
        float cx = left + fx * size + size * 0.5f;
        float cy = top + fy * size + size * 0.5f;
        if (sameTile) {
            cx = left + droneCol * size + size - Math.max(6f, size * 0.25f);
            cy = top + droneRow * size + Math.max(6f, size * 0.25f);
        }

        int stepX = Integer.signum(mission.droneNextX() - droneCol);
        int stepY = Integer.signum(mission.droneNextY() - droneRow);
        if (!stunned && !sameTile && (stepX != 0 || stepY != 0)) {
            double baseAngle = Math.atan2(stepY, stepX) + Math.sin(now * 0.008) * 0.16;
            double spread = 0.42;
            float len = size * 1.15f;
            path.reset();
            path.moveTo(cx, cy);
            path.lineTo(cx + (float) (Math.cos(baseAngle - spread) * len),
                    cy + (float) (Math.sin(baseAngle - spread) * len));
            path.lineTo(cx + (float) (Math.cos(baseAngle + spread) * len),
                    cy + (float) (Math.sin(baseAngle + spread) * len));
            path.close();
            fillPaint.setColor(0x3EFF5C6C);
            canvas.drawPath(path, fillPaint);
        }

        float hover = stunned ? 0f : (float) (Math.sin(now * 0.009) * 1.8);
        float scale = sameTile ? size / 66f : size / 38f;
        canvas.save();
        canvas.translate(cx, cy + hover);
        canvas.scale(scale, scale);

        double rot = stunned ? 0.0 : (now * 0.006);
        int ringColor = stunned ? 0xA573E8FF : 0x91FF8D8D;
        strokePaint.setColor(ringColor);
        strokePaint.setStrokeWidth(1.8f);
        fillPaint.setColor(ringColor);
        for (int i = 0; i < 4; i++) {
            double a = rot + i * (Math.PI / 2.0);
            float x1 = (float) (Math.cos(a) * 6.0);
            float y1 = (float) (Math.sin(a) * 6.0);
            float x2 = (float) (Math.cos(a) * 13.0);
            float y2 = (float) (Math.sin(a) * 13.0);
            canvas.drawLine(x1, y1, x2, y2, strokePaint);
            canvas.drawCircle(x2, y2, 2f, fillPaint);
        }

        path.reset();
        path.moveTo(0f, -10f);
        path.lineTo(10f, 0f);
        path.lineTo(0f, 10f);
        path.lineTo(-10f, 0f);
        path.close();
        fillPaint.setShader(new LinearGradient(-8f, -8f, 8f, 8f, 0xFF7084A0, 0xFF2E3A4C, Shader.TileMode.CLAMP));
        canvas.drawPath(path, fillPaint);
        fillPaint.setShader(null);
        strokePaint.setColor(stunned ? Palette.EMP_CYAN : Palette.RED);
        strokePaint.setStrokeWidth(1.6f);
        canvas.drawPath(path, strokePaint);

        int eye = stunned ? Palette.EMP_CYAN : (((now / 320L) % 2 == 0) ? 0xFFFF5662 : Palette.GOLD);
        fillPaint.setColor(eye);
        canvas.drawCircle(0f, 0f, 4f, fillPaint);
        fillPaint.setColor(Palette.TEXT);
        canvas.drawCircle(0.5f, 0.5f, 1.5f, fillPaint);
        canvas.restore();
    }

    public static int tileColor(char tile, boolean hazardActive) {
        return switch (tile) {
            case 'O', 'E', 'K', 'B', 'P', 'U' -> Palette.ACCENT;
            case 'M', 'R', 'L', 'T', '$' -> Palette.GOLD;
            case 'H', 'V', 'Z', 'F' -> Palette.RED;
            case 'A', '^' -> hazardActive ? Palette.RED : Palette.MUTED;
            case 'C' -> Skin.POLAR.accent;
            case 'N' -> Skin.SCOUT.accent;
            case 'X' -> Skin.VANGUARD.accent;
            case 'G' -> Skin.BIOMED.accent;
            case '1', '2' -> Skin.VOID_WALKER.accent;
            case 'W' -> Palette.MONSTER_COLOR;
            default -> Palette.MUTED;
        };
    }

    private void drawTileIcon(Canvas canvas, char tile, float x, float y, float tileW, int color,
            boolean active, long now) {
        if (tileW < 18f || tile == 'S' || tile == 'D') {
            textPaint.setColor(color);
            textPaint.setTextSize(tileW * 0.55f);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(String.valueOf(tile), x + tileW * 0.5f, y + tileW * 0.70f, textPaint);
            textPaint.setTextAlign(Paint.Align.LEFT);
            return;
        }
        float bob = ("$MOKPNXU".indexOf(tile) >= 0)
                ? (float) (Math.sin(now * 0.005 + x * 0.08 + y * 0.08) * 1.4) : 0f;
        drawGlyph(canvas, tile, x + tileW * 0.5f, y + tileW * 0.52f + bob, tileW / 36f,
                color, active, now, mission != null && mission.repaired, fillPaint, strokePaint, rectF, path);
        if (tile != '$') {
            textPaint.setColor(color);
            textPaint.setTextSize(Math.max(7f, tileW * 0.26f));
            canvas.drawText(String.valueOf(tile), x + tileW * 0.14f, y + tileW * 0.32f, textPaint);
        }
    }

    public static void drawGlyph(Canvas canvas, char tile, float x, float y, float scale, int color,
            boolean active, long now, boolean repaired, Paint fill, Paint stroke, RectF rf, Path p) {
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(scale, scale);
        stroke.setColor(color);
        stroke.setStrokeWidth(1.7f);
        fill.setColor(color);
        fill.setShader(null);
        switch (tile) {
            case '$' -> {
                float spin = Math.max(0.45f, (float) Math.abs(Math.cos(now * 0.0035)));
                float rx = Math.max(4f, 8f * spin);
                fill.setColor(0x3CFFC871);
                canvas.drawCircle(0f, 0f, 9f, fill);
                stroke.setColor(Palette.GOLD);
                rf.set(-rx, -8f, rx, 8f);
                canvas.drawOval(rf, stroke);
                fill.setColor(Palette.GOLD);
                float half = Math.max(2f, rx * 0.5f);
                p.reset();
                p.moveTo(0f, -4f);
                p.lineTo(half, 0f);
                p.lineTo(0f, 4f);
                p.lineTo(-half, 0f);
                p.close();
                canvas.drawPath(p, fill);
            }
            case 'O', 'B' -> {
                rf.set(-6f, -9f, 6f, 9f);
                canvas.drawRoundRect(rf, 4f, 4f, stroke);
                canvas.drawLine(-3f, -12f, 3f, -12f, stroke);
                canvas.drawLine(-3f, 1f, 3f, 1f, stroke);
                if (tile == 'B') {
                    canvas.drawLine(-10f, 11f, 10f, 11f, stroke);
                    canvas.drawLine(-10f, -8f, -10f, 11f, stroke);
                }
            }
            case 'M', 'N' -> {
                p.reset();
                p.moveTo(-9f, 0f);
                p.lineTo(0f, -8f);
                p.lineTo(9f, 0f);
                p.lineTo(0f, 8f);
                p.close();
                canvas.drawPath(p, stroke);
                canvas.drawLine(-6f, 4f, 0f, 10f, stroke);
                canvas.drawLine(0f, 10f, 6f, 4f, stroke);
                if (tile == 'N') canvas.drawCircle(0f, 0f, 3f, fill);
            }
            case 'P' -> {
                rf.set(-9f, -8f, 9f, 8f);
                canvas.drawRoundRect(rf, 4f, 4f, stroke);
                canvas.drawLine(0f, -4f, 0f, 4f, stroke);
                canvas.drawLine(-4f, 0f, 4f, 0f, stroke);
            }
            case 'T' -> {
                rf.set(-10f, -6f, 10f, 8f);
                canvas.drawRoundRect(rf, 3f, 3f, stroke);
                rf.set(-4f, -10f, 4f, -6f);
                canvas.drawRoundRect(rf, 2f, 2f, stroke);
                canvas.drawLine(-10f, -1f, 10f, -1f, stroke);
                canvas.drawRect(-2f, -2f, 2f, 2f, stroke);
            }
            case 'K' -> {
                rf.set(-10f, -6f, 10f, 6f);
                canvas.drawRoundRect(rf, 3f, 3f, stroke);
                canvas.drawRect(-6f, -2f, -2f, 2f, fill);
                canvas.drawLine(2f, 0f, 7f, 0f, stroke);
            }
            case 'A', 'H' -> {
                if (tile == 'H' || active) {
                    float jitter = now == 0L ? 0f : (((now / 70L) % 3L) - 1L) * 2f;
                    p.reset();
                    p.moveTo(1f + jitter, -10f);
                    p.lineTo(-5f, 0f);
                    p.lineTo(2f - jitter, 0f);
                    p.lineTo(-2f, 10f);
                    canvas.drawPath(p, stroke);
                    if (now > 0L) {
                        stroke.setColor(0xBEDCF5FF);
                        canvas.drawLine(-4f, -2f + jitter, 4f, 2f - jitter, stroke);
                    }
                } else {
                    canvas.drawLine(-6f, 0f, 6f, 0f, stroke);
                }
            }
            case 'C' -> {
                canvas.drawLine(0f, -8f, 0f, 8f, stroke);
                canvas.drawLine(-7f, -4f, 7f, 4f, stroke);
                canvas.drawLine(-7f, 4f, 7f, -4f, stroke);
            }
            case 'V' -> {
                float shift = now == 0L ? 0f : (float) (Math.sin(now * 0.008) * 1.5);
                p.reset();
                p.moveTo(-7f, -4f + shift);
                p.lineTo(0f, 2f + shift);
                p.lineTo(7f, -4f + shift);
                canvas.drawPath(p, stroke);
                p.reset();
                p.moveTo(-7f, 3f + shift);
                p.lineTo(0f, 9f + shift);
                p.lineTo(7f, 3f + shift);
                canvas.drawPath(p, stroke);
            }
            case 'L', 'E' -> {
                rf.set(-7f, -10f, 7f, 10f);
                canvas.drawRoundRect(rf, 3f, 3f, stroke);
                canvas.drawCircle(2.5f, 0.5f, 1.5f, fill);
                if (tile == 'E' && repaired && now > 0L) {
                    float r = 5f + (float) ((now / 120L) % 5L);
                    stroke.setColor(0x9662E4D9);
                    canvas.drawCircle(0f, 0f, r, stroke);
                }
            }
            case 'R' -> {
                int core = repaired ? Palette.ACCENT : Palette.GOLD;
                stroke.setColor(core);
                fill.setColor(core);
                canvas.drawCircle(0f, 0f, 9f, stroke);
                float deg = now == 0L ? 0f : (float) ((now / 14L) % 360L);
                rf.set(-7f, -7f, 7f, 7f);
                canvas.drawArc(rf, deg, 110f, false, stroke);
                canvas.drawArc(rf, deg + 180f, 110f, false, stroke);
                canvas.drawCircle(0f, 0f, 3f, fill);
            }
            case 'X' -> {
                rf.set(-9f, -8f, 9f, 8f);
                canvas.drawRoundRect(rf, 3f, 3f, stroke);
                canvas.drawLine(-9f, -3f, 9f, -3f, stroke);
                p.reset();
                p.moveTo(0f, -1f);
                p.lineTo(4f, 3f);
                p.lineTo(0f, 7f);
                p.lineTo(-4f, 3f);
                p.close();
                canvas.drawPath(p, fill);
            }
            case 'Z' -> {
                p.reset();
                p.moveTo(0f, -7f);
                p.lineTo(7f, 0f);
                p.lineTo(0f, 7f);
                p.lineTo(-7f, 0f);
                p.close();
                canvas.drawPath(p, stroke);
                canvas.drawLine(-9f, -9f, -4f, -4f, stroke);
                canvas.drawLine(9f, -9f, 4f, -4f, stroke);
                canvas.drawLine(-9f, 9f, -4f, 4f, stroke);
                canvas.drawLine(9f, 9f, 4f, 4f, stroke);
                canvas.drawCircle(0f, 0f, 3f, fill);
            }
            case '^' -> {
                if (active) {
                    p.reset();
                    p.moveTo(-8f, 7f); p.lineTo(-5f, -6f); p.lineTo(-2f, 7f); p.close();
                    canvas.drawPath(p, fill);
                    p.reset();
                    p.moveTo(-3f, 7f); p.lineTo(0f, -8f); p.lineTo(3f, 7f); p.close();
                    canvas.drawPath(p, fill);
                    p.reset();
                    p.moveTo(2f, 7f); p.lineTo(5f, -6f); p.lineTo(8f, 7f); p.close();
                    canvas.drawPath(p, fill);
                } else {
                    canvas.drawLine(-8f, 6f, 8f, 6f, stroke);
                    canvas.drawCircle(-5f, 3f, 1.2f, fill);
                    canvas.drawCircle(0f, 3f, 1.2f, fill);
                    canvas.drawCircle(5f, 3f, 1.2f, fill);
                }
            }
            case 'G' -> {
                canvas.drawCircle(-3f, 2f, 5f, stroke);
                canvas.drawCircle(3.5f, -2.5f, 4.5f, stroke);
                canvas.drawCircle(4.5f, 3.5f, 3.5f, stroke);
                canvas.drawCircle(-3f, 2f, 1.2f, fill);
                canvas.drawCircle(4f, -2f, 1.2f, fill);
            }
            case 'F' -> {
                canvas.drawRect(-8f, -10f, 8f, -7f, fill);
                canvas.drawRect(-8f, 7f, 8f, 10f, fill);
                canvas.drawLine(-5f, -7f, -5f, 7f, stroke);
                canvas.drawLine(0f, -7f, 0f, 7f, stroke);
                canvas.drawLine(5f, -7f, 5f, 7f, stroke);
                if (now > 0L) {
                    float beadY = -6f + (float) ((now / 55L) % 12L);
                    fill.setColor(0xD2FFE1E6);
                    canvas.drawCircle(-5f, beadY, 1.5f, fill);
                    canvas.drawCircle(5f, -beadY, 1.5f, fill);
                }
            }
            case 'U' -> {
                rf.set(-8f, -8f, 8f, 8f);
                canvas.drawRoundRect(rf, 3f, 3f, stroke);
                canvas.drawCircle(-3f, -3f, 2f, fill);
                canvas.drawLine(0f, 4f, 5f, -4f, stroke);
                canvas.drawCircle(0.5f, 3.5f, 1.5f, fill);
            }
            case '1', '2' -> {
                float spin = now == 0L ? (tile == '1' ? 0f : 90f) : (float) ((now / 9L) % 360L);
                canvas.drawCircle(0f, 0f, 9f, stroke);
                rf.set(-7f, -7f, 7f, 7f);
                canvas.drawArc(rf, spin, 120f, false, stroke);
                rf.set(-5f, -5f, 5f, 5f);
                canvas.drawArc(rf, -spin, 140f, false, stroke);
                canvas.drawCircle(0f, 0f, 2f, fill);
            }
            case 'W' -> {
                rf.set(-7f, -7f, 7f, 5f);
                canvas.drawOval(rf, stroke);
                canvas.drawLine(-9f, 0f, -5f, 3f, stroke);
                canvas.drawLine(9f, 0f, 5f, 3f, stroke);
                canvas.drawLine(-7f, 5f, -9f, 9f, stroke);
                canvas.drawLine(7f, 5f, 9f, 9f, stroke);
                canvas.drawLine(-2f, 5f, -3f, 9f, stroke);
                canvas.drawLine(2f, 5f, 3f, 9f, stroke);
                canvas.drawCircle(-2.5f, -1.5f, 1.5f, fill);
                canvas.drawCircle(2.5f, -1.5f, 1.5f, fill);
            }
            case '?' -> {
                rf.set(-5f, -9f, 5f, -1f);
                canvas.drawArc(rf, 180f, 180f, false, stroke);
                canvas.drawLine(5f, -5f, 0f, 2f, stroke);
                canvas.drawCircle(0.5f, 7.5f, 1.5f, fill);
            }
            default -> { }
        }
        canvas.restore();
    }

    private void drawHero(Canvas canvas, int w, int h) {
        double scale = Math.max(w / (double) cachedHero.getWidth(), h / (double) cachedHero.getHeight());
        int dw = (int) Math.ceil(cachedHero.getWidth() * scale);
        int dh = (int) Math.ceil(cachedHero.getHeight() * scale);
        Rect dst = new Rect(w - dw, (h - dh) / 2, w, (h + dh) / 2);
        canvas.drawBitmap(cachedHero, null, dst, fillPaint);
        fillPaint.setShader(new LinearGradient(0, h * 0.35f, 0, h, 0x00070B13, 0xC80A101B, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setShader(null);
    }

    private void drawStationFallback(Canvas canvas, int w, int h) {
        Random stars = new Random(41);
        for (int i = 0; i < 120; i++) {
            float x = stars.nextInt(Math.max(1, w));
            float y = stars.nextInt(Math.max(1, h));
            fillPaint.setColor(i % 11 == 0 ? Palette.TEXT : Palette.LINE);
            canvas.drawCircle(x, y, i % 11 == 0 ? 1.8f : 1f, fillPaint);
        }
        canvas.save();
        float scale = Math.min(w / 520f, h / 410f);
        canvas.translate(w * 0.5f, h * 0.5f);
        canvas.scale(scale, scale);
        strokePaint.setStrokeWidth(1.4f);
        strokePaint.setColor(Palette.LINE);
        for (int r = 78; r < 190; r += 32) {
            canvas.drawCircle(0f, 0f, r, strokePaint);
        }
        strokePaint.setColor(Palette.ACCENT);
        canvas.drawCircle(0f, 0f, 19f, strokePaint);
        fillPaint.setColor(Palette.GOLD);
        canvas.drawCircle(0f, 0f, 5f, fillPaint);
        canvas.restore();
    }
}
