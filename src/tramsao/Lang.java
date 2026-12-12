package tramsao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class Lang {
    enum Language {
        VI("Tiếng Việt"),
        EN("English");

        final String label;

        Language(String label) {
            this.label = label;
        }
    }

    private static Language current = Language.VI;
    private static Path configFile;

    static Language current() {
        return current;
    }

    static boolean isEn() {
        return current == Language.EN;
    }

    static String t(String vi, String en) {
        return current == Language.EN ? en : vi;
    }

    static void set(Language language) {
        if (language == null) return;
        current = language;
        save();
    }

    static void setForTest(Language language) {
        if (language != null) current = language;
    }

    static void initLocal() {
        init(Path.of(System.getProperty("user.home"), ".sinh-ton-tram-sao", "lang.txt"));
    }

    static void init(Path file) {
        configFile = file;
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            String value = Files.readString(file).strip();
            if (!value.isEmpty()) current = Language.valueOf(value);
        } catch (IOException | IllegalArgumentException ignored) {
            // Keep default language when local config is missing or malformed.
        }
    }

    static void resetInMemory() {
        configFile = null;
        current = Language.VI;
    }

    private static void save() {
        if (configFile == null) return;
        try {
            Path parent = configFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(configFile, current.name() + System.lineSeparator());
        } catch (IOException ignored) {
            // Best-effort persistence for local language preference.
        }
    }

    private Lang() {}
}
