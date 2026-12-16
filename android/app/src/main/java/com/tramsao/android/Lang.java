package com.tramsao.android;

import android.content.Context;
import android.content.SharedPreferences;

public final class Lang {
    public enum Language {
        VI("Tiếng Việt"),
        EN("English");

        public final String label;

        Language(String label) {
            this.label = label;
        }
    }

    private static final String PREFS_NAME = "tramsao_prefs";
    private static final String KEY_LANG = "language";

    private static Language current = Language.VI;
    private static SharedPreferences prefs;

    public static Language current() {
        return current;
    }

    public static boolean isEn() {
        return current == Language.EN;
    }

    public static String t(String vi, String en) {
        return current == Language.EN ? en : vi;
    }

    public static void init(Context context) {
        if (context == null) return;
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_LANG, null);
        if (saved != null && !saved.isEmpty()) {
            try {
                current = Language.valueOf(saved);
            } catch (IllegalArgumentException ignored) {
                current = Language.VI;
            }
        }
    }

    public static void set(Language language) {
        if (language == null) return;
        current = language;
        if (prefs != null) {
            prefs.edit().putString(KEY_LANG, current.name()).apply();
        }
    }

    public static void setForTest(Language language) {
        if (language != null) current = language;
    }

    public static void resetInMemory() {
        prefs = null;
        current = Language.VI;
    }

    private Lang() {}
}
