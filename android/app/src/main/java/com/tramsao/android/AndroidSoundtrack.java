package com.tramsao.android;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;

public final class AndroidSoundtrack {
    public static final int MIN_VOLUME = 0;
    public static final int MAX_VOLUME = 100;
    public static final int DEFAULT_VOLUME = 70;
    public static final int VOLUME_STEP = 10;
    private static final String PREFS = "tramsao_prefs";

    private final Context appContext;
    private final SharedPreferences prefs;
    private MediaPlayer player;
    private boolean enabled = true;
    private int volume = DEFAULT_VOLUME;
    private int lastNonZeroVolume = DEFAULT_VOLUME;
    private String currentResource;
    private boolean pausedByLifecycle;

    public AndroidSoundtrack(Context context) {
        this.appContext = context != null ? context.getApplicationContext() : null;
        if (this.appContext != null) {
            this.prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            this.enabled = prefs.getBoolean("music_enabled", true);
            this.volume = clampVolume(prefs.getInt("music_volume", DEFAULT_VOLUME));
            if (this.volume > 0) this.lastNonZeroVolume = this.volume;
        } else {
            this.prefs = null;
            this.enabled = false;
        }
    }

    public boolean isEnabled() { return enabled; }
    public int volume() { return volume; }
    public boolean isAudible() { return enabled && volume > 0; }
    public String currentResource() { return currentResource; }

    public static int clampVolume(int level) {
        return Math.max(MIN_VOLUME, Math.min(MAX_VOLUME, level));
    }

    public void play(String resource) {
        if (resource == null || resource.trim().isEmpty()) {
            stop();
            return;
        }
        if (resource.equals(currentResource) && (!enabled || (player != null && player.isPlaying()))) {
            return;
        }
        currentResource = resource;
        if (!enabled || pausedByLifecycle) return;
        start(resource);
    }

    public void setEnabled(boolean enabled) {
        boolean changed = this.enabled != enabled;
        if (enabled && volume == 0) {
            volume = lastNonZeroVolume > 0 ? lastNonZeroVolume : DEFAULT_VOLUME;
            changed = true;
        }
        if (!changed) return;
        this.enabled = enabled;
        if (!enabled) {
            stop();
        } else if (currentResource != null && !pausedByLifecycle) {
            start(currentResource);
        }
        saveConfig();
    }

    public void setVolume(int level) {
        int clamped = clampVolume(level);
        if (clamped > 0) lastNonZeroVolume = clamped;
        if (volume == clamped) return;
        volume = clamped;
        applyVolume();
        saveConfig();
    }

    public void adjustVolume(int delta) {
        if (delta == 0) return;
        if (delta > 0) {
            int target = clampVolume(volume + delta);
            if (target > 0) lastNonZeroVolume = target;
            if (!enabled) {
                volume = target;
                enabled = true;
                if (currentResource != null && !pausedByLifecycle) start(currentResource);
                saveConfig();
            } else {
                setVolume(target);
            }
        } else {
            setVolume(volume + delta);
        }
    }

    public void onAppPause() {
        pausedByLifecycle = true;
        if (player != null) {
            try {
                if (player.isPlaying()) player.pause();
            } catch (IllegalStateException ignored) {
                // Ignore lifecycle race.
            }
        }
    }

    public void onAppResume() {
        pausedByLifecycle = false;
        if (!enabled || currentResource == null) return;
        if (player != null) {
            try {
                applyVolume();
                player.start();
                return;
            } catch (IllegalStateException ignored) {
                // Fall back to clean restart.
            }
        }
        start(currentResource);
    }

    private void applyVolume() {
        if (player == null) return;
        float gain = isAudible() ? (volume / 100f) : 0f;
        try {
            player.setVolume(gain, gain);
        } catch (IllegalStateException ignored) {
            // Ignore closed player.
        }
    }

    private void start(String resource) {
        if (appContext == null) return;
        stop();
        try (AssetFileDescriptor afd = appContext.getAssets().openFd("music/" + resource)) {
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            mp.setLooping(true);
            mp.prepare();
            player = mp;
            applyVolume();
            mp.start();
        } catch (Throwable ignored) {
            // Some emulators or devices may lack MIDI synth; fail silently without crashing gameplay.
            stop();
        }
    }

    public void stop() {
        if (player != null) {
            try {
                if (player.isPlaying()) player.stop();
            } catch (Throwable ignored) {
                // Best-effort cleanup.
            }
            try {
                player.release();
            } catch (Throwable ignored) {
                // Best-effort cleanup.
            }
            player = null;
        }
    }

    public void close() {
        stop();
    }

    private void saveConfig() {
        if (prefs == null) return;
        prefs.edit()
                .putBoolean("music_enabled", enabled)
                .putInt("music_volume", volume)
                .apply();
    }

    public static String title(String resource) {
        if (resource == null) return Lang.t("Không có", "None");
        return switch (resource) {
            case "menu.mid" -> "Stranger Synth Retro (CC0)";
            case "stage01.mid" -> "Derelict (CC0)";
            case "stage02.mid" -> "Sinking Feeling (CC0)";
            case "stage03.mid" -> "SpaceTune Retro (CC0)";
            case "stage04.mid" -> "Crystal Cave (CC0)";
            case "stage05.mid" -> "Fast Space Tune (CC0)";
            case "stage06.mid" -> "Creepy Ambient Loop (CC0)";
            case "stage07.mid" -> "Sawtooth With Drums (CC0)";
            case "stage08.mid" -> "Horde Drone (CC0)";
            case "stage09.mid" -> "Telos Creepy Walk (CC0)";
            case "stage10.mid" -> "Cave Boss Theme (CC0)";
            default -> resource;
        };
    }
}
