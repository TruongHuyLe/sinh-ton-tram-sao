package com.tramsao.android;

import android.graphics.Color;

public final class Palette {
    public static final int BG = 0xFF0A101B;
    public static final int PANEL = 0xFF111C2C;
    public static final int PANEL_ALT = 0xFF162438;
    public static final int LINE = 0xFF31445B;
    public static final int TEXT = 0xFFEEF6FF;
    public static final int MUTED = 0xFFA8BED3;
    public static final int ACCENT = 0xFF62E4D9;
    public static final int GOLD = 0xFFFFC871;
    public static final int RED = 0xFFFF8D8D;

    public static final int DECK = 0xFF142233;
    public static final int DECK_ALT = 0xFF18273A;
    public static final int BULKHEAD = 0xFF314055;
    public static final int LEAK_TILE = 0xFF421F2E;
    public static final int COLD_TILE = 0xFF193D52;
    public static final int CACHE_TILE = 0xFF2E2A1A;
    public static final int COIN_TILE = 0xFF302814;
    public static final int GAS_TILE = 0xFF173827;
    public static final int PORTAL_TILE = 0xFF2E1E4A;
    public static final int LASER_TILE = 0xFF4A1826;
    public static final int SWITCH_TILE = 0xFF183442;
    public static final int MONSTER_COLOR = 0xFFFF76A8;
    public static final int BLOOD_DARK = 0xFF660814;
    public static final int BLOOD_MID = 0xFFAC1022;
    public static final int BLOOD_BRIGHT = 0xFFEB2034;
    public static final int EMP_CYAN = 0xFF73E8FF;

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int rgb(int r, int g, int b) {
        return argb(255, r, g, b);
    }

    public static int argb(int a, int r, int g, int b) {
        return ((Math.max(0, Math.min(255, a)) & 0xFF) << 24)
                | ((Math.max(0, Math.min(255, r)) & 0xFF) << 16)
                | ((Math.max(0, Math.min(255, g)) & 0xFF) << 8)
                | (Math.max(0, Math.min(255, b)) & 0xFF);
    }

    public static int brighter(int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        int i = 3;
        if (r == 0 && g == 0 && b == 0) return argb(a, i, i, i);
        if (r > 0 && r < i) r = i;
        if (g > 0 && g < i) g = i;
        if (b > 0 && b < i) b = i;
        return argb(a, Math.min((int) (r / 0.7), 255),
                Math.min((int) (g / 0.7), 255),
                Math.min((int) (b / 0.7), 255));
    }

    public static int darker(int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        return argb(a, Math.max((int) (r * 0.7), 0),
                Math.max((int) (g * 0.7), 0),
                Math.max((int) (b * 0.7), 0));
    }

    public static int hsv(float hue, float sat, float val) {
        return Color.HSVToColor(new float[] {(hue % 1f + 1f) % 1f * 360f, sat, val});
    }

    private Palette() {}
}
