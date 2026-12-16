package com.tramsao.android;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AndroidSfx {
    public static final int MIN_VOLUME = 0;
    public static final int MAX_VOLUME = 100;
    public static final int DEFAULT_VOLUME = 75;
    public static final int VOLUME_STEP = 10;
    private static final int SAMPLE_RATE = 22_050;
    private static final String PREFS = "tramsao_prefs";

    public enum Cue {
        STEP,
        COIN,
        PICKUP,
        CRAFT,
        REPAIR,
        WARP,
        EMP,
        HEAL,
        HIT,
        MONSTER,
        UNLOCK,
        WIN,
        LOSE
    }

    private static final Map<Cue, short[]> CLIPS = buildClips();

    private final SharedPreferences prefs;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tramsao-android-sfx");
        t.setDaemon(true);
        return t;
    });
    private volatile boolean enabled = true;
    private volatile int volume = DEFAULT_VOLUME;
    private int lastNonZeroVolume = DEFAULT_VOLUME;
    private volatile boolean closed;

    public AndroidSfx(Context context) {
        if (context != null) {
            this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            this.enabled = prefs.getBoolean("sfx_enabled", true);
            this.volume = clampVolume(prefs.getInt("sfx_volume", DEFAULT_VOLUME));
            if (this.volume > 0) this.lastNonZeroVolume = this.volume;
        } else {
            this.prefs = null;
            this.enabled = false;
        }
    }

    public boolean isEnabled() { return enabled; }
    public int volume() { return volume; }
    public boolean isAudible() { return enabled && volume > 0; }

    public static int clampVolume(int level) {
        return Math.max(MIN_VOLUME, Math.min(MAX_VOLUME, level));
    }

    public void setEnabled(boolean enabled) {
        boolean changed = this.enabled != enabled;
        if (enabled && volume == 0) {
            volume = lastNonZeroVolume > 0 ? lastNonZeroVolume : DEFAULT_VOLUME;
            changed = true;
        }
        if (!changed) return;
        this.enabled = enabled;
        saveConfig();
    }

    public void setVolume(int level) {
        int clamped = clampVolume(level);
        if (clamped > 0) lastNonZeroVolume = clamped;
        if (volume == clamped) return;
        volume = clamped;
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
                saveConfig();
            } else {
                setVolume(target);
            }
        } else {
            setVolume(volume + delta);
        }
    }

    public void play(Cue cue) {
        if (closed || cue == null || !isAudible()) return;
        final int level = volume;
        final short[] samples = CLIPS.get(cue);
        if (samples == null || samples.length == 0) return;
        executor.execute(() -> {
            if (closed || !isAudible()) return;
            playSamples(samples, level);
        });
    }

    public void close() {
        closed = true;
        executor.shutdownNow();
    }

    public static short[] sampleData(Cue cue) {
        return CLIPS.get(cue);
    }

    private static void playSamples(short[] samples, int volumePercent) {
        double gain = clampVolume(volumePercent) / 100.0;
        short[] scaled = new short[samples.length];
        for (int i = 0; i < samples.length; i++) {
            int s = (int) Math.round(samples[i] * gain);
            if (s > Short.MAX_VALUE) s = Short.MAX_VALUE;
            if (s < Short.MIN_VALUE) s = Short.MIN_VALUE;
            scaled[i] = (short) s;
        }
        int minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        int bufBytes = Math.max(minBuf, scaled.length * 2);
        AudioTrack track = null;
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            track.write(scaled, 0, scaled.length);
            track.play();
            long durationMs = Math.max(40L, (scaled.length * 1000L) / SAMPLE_RATE + 25L);
            Thread.sleep(durationMs);
        } catch (Throwable ignored) {
            // Audio hardware unavailable or interrupted.
        } finally {
            if (track != null) {
                try {
                    track.stop();
                } catch (Throwable ignored) {
                    // Best-effort stop.
                }
                try {
                    track.release();
                } catch (Throwable ignored) {
                    // Best-effort release.
                }
            }
        }
    }

    private void saveConfig() {
        if (prefs == null) return;
        prefs.edit()
                .putBoolean("sfx_enabled", enabled)
                .putInt("sfx_volume", volume)
                .apply();
    }

    private static Map<Cue, short[]> buildClips() {
        Map<Cue, short[]> map = new EnumMap<>(Cue.class);
        map.put(Cue.STEP, synthSweep(0.045, 220, 140, 0.16, true));
        map.put(Cue.COIN, synthArpeggio(new double[] {880, 1318.5}, 0.065, 0.28));
        map.put(Cue.PICKUP, synthArpeggio(new double[] {523.25, 659.25, 783.99}, 0.055, 0.25));
        map.put(Cue.CRAFT, synthArpeggio(new double[] {330, 440, 659.25}, 0.075, 0.28));
        map.put(Cue.REPAIR, synthArpeggio(new double[] {261.63, 392.0, 523.25, 783.99}, 0.085, 0.30));
        map.put(Cue.WARP, synthSweep(0.24, 240, 1280, 0.28, false));
        map.put(Cue.EMP, synthSweep(0.32, 920, 85, 0.34, true));
        map.put(Cue.HEAL, synthSweep(0.18, 360, 720, 0.24, false));
        map.put(Cue.HIT, synthSweep(0.14, 260, 75, 0.34, true));
        map.put(Cue.MONSTER, synthSweep(0.20, 175, 58, 0.36, true));
        map.put(Cue.UNLOCK, synthArpeggio(new double[] {587.33, 880.0, 1174.66}, 0.085, 0.30));
        map.put(Cue.WIN, synthArpeggio(new double[] {523.25, 659.25, 783.99, 1046.5}, 0.10, 0.32));
        map.put(Cue.LOSE, synthArpeggio(new double[] {392.0, 329.63, 261.63, 196.0}, 0.12, 0.30));
        return map;
    }

    private static short[] synthSweep(double seconds, double fStart, double fEnd, double amp, boolean grit) {
        int count = Math.max(1, (int) Math.round(seconds * SAMPLE_RATE));
        short[] out = new short[count];
        double phase = 0.0;
        long noise = 0x5DEECE66DL;
        for (int i = 0; i < count; i++) {
            double t = i / (double) count;
            double freq = fStart + (fEnd - fStart) * t;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.sin(Math.min(1.0, t * 14.0) * Math.PI * 0.5) * Math.pow(1.0 - t, 1.35);
            double wave = Math.sin(phase) * 0.8 + Math.sin(phase * 2.0) * 0.2;
            if (grit) {
                noise = (noise * 1664525L + 1013904223L) & 0xFFFFFFFFL;
                double n = ((noise & 0xFFFFL) / 32768.0) - 1.0;
                wave = wave * 0.72 + n * 0.28;
            }
            out[i] = (short) Math.round(wave * env * amp * Short.MAX_VALUE);
        }
        return out;
    }

    private static short[] synthArpeggio(double[] freqs, double noteSeconds, double amp) {
        int perNote = Math.max(1, (int) Math.round(noteSeconds * SAMPLE_RATE));
        short[] out = new short[perNote * freqs.length];
        for (int n = 0; n < freqs.length; n++) {
            double freq = freqs[n];
            for (int i = 0; i < perNote; i++) {
                double t = i / (double) perNote;
                double env = Math.sin(Math.min(1.0, t * 12.0) * Math.PI * 0.5) * Math.pow(1.0 - t, 1.15);
                double angle = 2.0 * Math.PI * freq * (i / (double) SAMPLE_RATE);
                double wave = Math.sin(angle) * 0.75 + Math.sin(angle * 2.0) * 0.18 + Math.sin(angle * 3.0) * 0.07;
                out[n * perNote + i] = (short) Math.round(wave * env * amp * Short.MAX_VALUE);
            }
        }
        return out;
    }
}
