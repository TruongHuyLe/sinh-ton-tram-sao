package tramsao;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequencer;
import javax.sound.midi.Synthesizer;
import javax.sound.midi.SysexMessage;
import javax.sound.midi.Transmitter;

final class Soundtrack {
    static final int MIN_VOLUME = 0;
    static final int MAX_VOLUME = 100;
    static final int DEFAULT_VOLUME = 70;
    static final int VOLUME_STEP = 10;

    private final Path configFile;
    private Sequencer sequencer;
    private Synthesizer synthesizer;
    private Transmitter transmitter;
    private volatile Receiver synthReceiver;
    private boolean enabled;
    private volatile int volume = DEFAULT_VOLUME;
    private int lastNonZeroVolume = DEFAULT_VOLUME;
    private String currentResource;

    Soundtrack(boolean enabled) {
        this(enabled, null);
    }

    Soundtrack(boolean enabled, Path configFile) {
        this.enabled = enabled;
        this.configFile = configFile;
        if (configFile != null) loadConfig();
    }

    static Soundtrack local() {
        return new Soundtrack(true,
                Path.of(System.getProperty("user.home"), ".sinh-ton-tram-sao", "audio.txt"));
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

    String currentResource() {
        return currentResource;
    }

    void play(String resource) {
        if (resource == null || resource.isBlank()) {
            stop();
            return;
        }
        if (resource.equals(currentResource) && (!enabled || (sequencer != null && sequencer.isRunning()))) {
            return;
        }
        currentResource = resource;
        if (!enabled) return;
        start(resource);
    }

    void setEnabled(boolean enabled) {
        boolean changed = this.enabled != enabled;
        if (enabled && volume == 0) {
            volume = lastNonZeroVolume > 0 ? lastNonZeroVolume : DEFAULT_VOLUME;
            changed = true;
        }
        if (!changed) return;
        this.enabled = enabled;
        if (!enabled) {
            stop();
        } else if (currentResource != null) {
            if (sequencer != null && sequencer.isRunning()) {
                applyVolume();
            } else {
                start(currentResource);
            }
        } else {
            applyVolume();
        }
        saveConfig();
    }

    void toggleEnabled() {
        setEnabled(!isAudible());
    }

    void setVolume(int level) {
        int clamped = clampVolume(level);
        if (clamped > 0) lastNonZeroVolume = clamped;
        if (volume == clamped) return;
        volume = clamped;
        applyVolume();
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
                if (currentResource != null) {
                    start(currentResource);
                } else {
                    applyVolume();
                }
                saveConfig();
            } else {
                setVolume(target);
            }
        } else {
            setVolume(volume + delta);
        }
    }

    static int clampVolume(int level) {
        return Math.max(MIN_VOLUME, Math.min(MAX_VOLUME, level));
    }

    static int masterVolumeValue(int percent) {
        return (int) Math.round(clampVolume(percent) * 16383.0 / MAX_VOLUME);
    }

    static SysexMessage masterVolumeMessage(int percent) throws InvalidMidiDataException {
        int scaled = masterVolumeValue(percent);
        byte[] data = new byte[] {
                (byte) 0xF0, 0x7F, 0x7F, 0x04, 0x01,
                (byte) (scaled & 0x7F), (byte) ((scaled >> 7) & 0x7F), (byte) 0xF7
        };
        return new SysexMessage(data, data.length);
    }

    static boolean isMasterVolumeSysex(byte[] data) {
        return data != null && data.length >= 7
                && (data[0] & 0xFF) == 0xF0
                && (data[1] & 0xFF) == 0x7F
                && (data[3] & 0xFF) == 0x04
                && (data[4] & 0xFF) == 0x01;
    }

    Receiver createVolumeFilter(Receiver target) {
        return createVolumeFilter(() -> target);
    }

    private Receiver createVolumeFilter(Supplier<Receiver> targetSupplier) {
        return new Receiver() {
            @Override
            public void send(MidiMessage message, long timeStamp) {
                Receiver target = targetSupplier.get();
                if (target == null || message == null) return;
                try {
                    if (message instanceof SysexMessage) {
                        byte[] data = message.getMessage();
                        if (isMasterVolumeSysex(data)) {
                            target.send(masterVolumeMessage(volume), timeStamp);
                            return;
                        }
                        target.send(message, timeStamp);
                        target.send(masterVolumeMessage(volume), timeStamp);
                        return;
                    }
                    target.send(message, timeStamp);
                } catch (InvalidMidiDataException | IllegalStateException ignored) {
                    // Ignore messages arriving concurrently while audio devices are closing.
                }
            }

            @Override
            public void close() {
                // Target receiver lifecycle is managed by Soundtrack.close().
            }
        };
    }

    private void openAudio() throws MidiUnavailableException {
        if (sequencer != null && synthesizer != null && synthReceiver != null) return;
        close();
        Sequencer seq = null;
        Synthesizer synth = null;
        Receiver rx = null;
        Transmitter tx = null;
        try {
            seq = MidiSystem.getSequencer(false);
            synth = MidiSystem.getSynthesizer();
            synth.open();
            seq.open();
            rx = synth.getReceiver();
            tx = seq.getTransmitter();
            synthReceiver = rx;
            tx.setReceiver(createVolumeFilter(() -> synthReceiver));
            sequencer = seq;
            synthesizer = synth;
            transmitter = tx;
            applyVolume();
        } catch (MidiUnavailableException | RuntimeException error) {
            synthReceiver = null;
            closeQuietly(tx);
            closeQuietly(seq);
            closeQuietly(rx);
            closeQuietly(synth);
            throw error;
        }
    }

    private void applyVolume() {
        Receiver rx = synthReceiver;
        if (rx == null) return;
        try {
            rx.send(masterVolumeMessage(volume), -1);
        } catch (InvalidMidiDataException | IllegalStateException ignored) {
            // Best-effort volume update if synthesizer is unavailable or closing.
        }
    }

    private void start(String resource) {
        try (InputStream raw = Soundtrack.class.getResourceAsStream("/tramsao/music/" + resource)) {
            if (raw == null) return;
            openAudio();
            if (sequencer.isRunning()) sequencer.stop();
            try (var buffered = new BufferedInputStream(raw)) {
                sequencer.setSequence(MidiSystem.getSequence(buffered));
            }
            sequencer.setTickPosition(0);
            applyVolume();
            sequencer.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
            sequencer.start();
        } catch (MidiUnavailableException | InvalidMidiDataException | IOException
                | IllegalStateException | SecurityException ignored) {
            // Audio hardware, MIDI synthesizer, or OS preferences may be unavailable in restricted/sandbox environments.
        }
    }

    private void stop() {
        if (sequencer != null && sequencer.isRunning()) {
            sequencer.stop();
        }
    }

    void close() {
        try {
            if (sequencer != null && sequencer.isRunning()) {
                sequencer.stop();
            }
        } catch (Exception ignored) {
            // Best-effort cleanup on shutdown.
        }
        Receiver rx = synthReceiver;
        synthReceiver = null;
        closeQuietly(transmitter);
        closeQuietly(sequencer);
        closeQuietly(rx);
        closeQuietly(synthesizer);
        transmitter = null;
        sequencer = null;
        synthesizer = null;
    }

    private static void closeQuietly(AutoCloseable resource) {
        if (resource == null) return;
        try {
            resource.close();
        } catch (Exception ignored) {
            // Best-effort cleanup on shutdown.
        }
    }

    private void loadConfig() {
        if (configFile == null || !Files.isRegularFile(configFile)) return;
        try {
            for (String line : Files.readAllLines(configFile)) {
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String key = line.substring(0, eq).strip();
                String value = line.substring(eq + 1).strip();
                if ("enabled".equals(key)) {
                    enabled = Boolean.parseBoolean(value);
                } else if ("volume".equals(key)) {
                    try {
                        int parsed = clampVolume(Integer.parseInt(value));
                        volume = parsed;
                        if (parsed > 0) lastNonZeroVolume = parsed;
                    } catch (NumberFormatException ignored) {
                        // Keep default volume if config entry is malformed.
                    }
                }
            }
        } catch (IOException ignored) {
            // Keep defaults when local audio config cannot be read.
        }
    }

    private void saveConfig() {
        if (configFile == null) return;
        try {
            Path parent = configFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(configFile,
                    "enabled=" + enabled + System.lineSeparator() + "volume=" + volume + System.lineSeparator());
        } catch (IOException ignored) {
            // Best-effort persistence for local audio preferences.
        }
    }

    static String title(String resource) {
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
