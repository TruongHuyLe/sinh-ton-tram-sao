package tramsao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

final class Sfx {
    static final int MIN_VOLUME = 0;
    static final int MAX_VOLUME = 100;
    static final int DEFAULT_VOLUME = 75;
    static final int VOLUME_STEP = 10;
    private static final float SAMPLE_RATE = 22_050f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    enum Cue {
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

    private final Path configFile;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "tramsao-sfx");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean enabled;
    private volatile int volume = DEFAULT_VOLUME;
    private int lastNonZeroVolume = DEFAULT_VOLUME;
    private volatile boolean closed;

    Sfx(boolean enabled) {
        this(enabled, null);
    }

    Sfx(boolean enabled, Path configFile) {
        this.enabled = enabled;
        this.configFile = configFile;
        if (configFile != null) loadConfig();
    }

    static Sfx local() {
        return new Sfx(true, Path.of(System.getProperty("user.home"), ".sinh-ton-tram-sao", "sfx.txt"));
    }

    boolean isEnabled() {
        return enabled;
    }

    int volume() {
        return volume;
    }

    boolean isAudible() {
        return enabled && volume > 0;
    }

    static int clampVolume(int level) {
        return Math.max(MIN_VOLUME, Math.min(MAX_VOLUME, level));
    }

    void setEnabled(boolean enabled) {
        boolean changed = this.enabled != enabled;
        if (enabled && volume == 0) {
            volume = lastNonZeroVolume > 0 ? lastNonZeroVolume : DEFAULT_VOLUME;
            changed = true;
        }
        if (!changed) return;
        this.enabled = enabled;
        saveConfig();
    }

    void setVolume(int level) {
        int clamped = clampVolume(level);
        if (clamped > 0) lastNonZeroVolume = clamped;
        if (volume == clamped) return;
        volume = clamped;
        saveConfig();
    }

    void adjustVolume(int delta) {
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

    void play(Cue cue) {
        if (closed || cue == null || !isAudible()) return;
        int level = volume;
        short[] samples = CLIPS.get(cue);
        if (samples == null || samples.length == 0) return;
        executor.execute(() -> {
            if (closed || !isAudible()) return;
            playSamples(samples, level);
        });
    }

    void close() {
        closed = true;
        executor.shutdownNow();
    }

    static short[] sampleData(Cue cue) {
        return CLIPS.get(cue);
    }

    private static void playSamples(short[] samples, int volumePercent) {
        double gain = clampVolume(volumePercent) / 100.0;
        byte[] pcm = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            int scaled = (int) Math.round(samples[i] * gain);
            if (scaled > Short.MAX_VALUE) scaled = Short.MAX_VALUE;
            if (scaled < Short.MIN_VALUE) scaled = Short.MIN_VALUE;
            pcm[i * 2] = (byte) (scaled & 0xFF);
            pcm[i * 2 + 1] = (byte) ((scaled >> 8) & 0xFF);
        }
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
        if (!AudioSystem.isLineSupported(info)) return;
        try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
            line.open(FORMAT, Math.min(8192, Math.max(2048, pcm.length)));
            line.start();
            line.write(pcm, 0, pcm.length);
            line.drain();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException ignored) {
            // Audio output unavailable in headless or muted environments.
        }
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
                double angle = 2.0 * Math.PI * freq * (i / SAMPLE_RATE);
                double wave = Math.sin(angle) * 0.75 + Math.sin(angle * 2.0) * 0.18 + Math.sin(angle * 3.0) * 0.07;
                out[n * perNote + i] = (short) Math.round(wave * env * amp * Short.MAX_VALUE);
            }
        }
        return out;
    }

    private void loadConfig() {
        if (configFile == null || !Files.isRegularFile(configFile)) return;
        try {
            for (String rawLine : Files.readAllLines(configFile)) {
                String line = rawLine.strip();
                if (line.startsWith("enabled=")) {
                    enabled = Boolean.parseBoolean(line.substring("enabled=".length()).strip());
                } else if (line.startsWith("volume=")) {
                    int parsed = clampVolume(Integer.parseInt(line.substring("volume=".length()).strip()));
                    volume = parsed;
                    if (parsed > 0) lastNonZeroVolume = parsed;
                }
            }
        } catch (IOException | NumberFormatException ignored) {
            volume = DEFAULT_VOLUME;
            lastNonZeroVolume = DEFAULT_VOLUME;
        }
    }

    private void saveConfig() {
        if (configFile == null) return;
        try {
            Path parent = configFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.write(configFile, List.of("enabled=" + enabled, "volume=" + volume));
        } catch (IOException ignored) {
            // Best-effort local persistence.
        }
    }
}
