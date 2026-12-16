package com.tramsao.android;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class Campaign {
    public static final int GUEST_STAGE_LIMIT = 3;
    public static final int EMP_PRICE = 25;
    public static final int EMP_MAX_STOCK = 3;
    public static final int OXYGEN_BOOST_PRICE = 20;
    public static final int OXYGEN_BOOST_MAX_STOCK = 5;

    private final File profileDir;
    private boolean writable;
    private int cleared;
    private int stageMask;
    private int hardStageMask;
    private int sideStageMask;
    private int stealthStageMask;
    private boolean perfectNexusWithSide;
    private int coins;
    private int empStock;
    private int oxygenBoostStock;
    private final Set<UUID> countedRuns = new HashSet<>();
    private final Set<UUID> coinRuns = new HashSet<>();
    private final EnumSet<Skin> purchasedSkins = EnumSet.noneOf(Skin.class);
    private Skin selected = Skin.PILOT;
    private final EnumSet<Achievement> achievements = EnumSet.noneOf(Achievement.class);

    public Campaign() {
        this(null);
    }

    public Campaign(File profileDir) {
        this.profileDir = profileDir;
        if (profileDir == null) return;
        for (int index = Mission.Scenario.values().length; index > 0; index--) {
            if (new File(profileDir, "clear-" + index).isDirectory()) {
                cleared = index;
                stageMask = (1 << index) - 1;
                break;
            }
        }
        try {
            if (!profileDir.exists() && !profileDir.mkdirs()) {
                writable = false;
                return;
            }
            writable = true;
            File earned = new File(profileDir, "achievements.txt");
            if (earned.isFile()) {
                for (String line : readLines(earned)) {
                    String entry = line.trim();
                    if (entry.isEmpty()) continue;
                    try {
                        achievements.add(Achievement.valueOf(entry));
                    } catch (IllegalArgumentException ignored) {
                        // Ignore unknown achievement identifiers.
                    }
                }
            }
            loadStats(new File(profileDir, "stats.txt"));
            loadWallet(new File(profileDir, "wallet.txt"));
            loadGear(new File(profileDir, "gear.txt"));
            File selection = new File(profileDir, "skin.txt");
            if (selection.isFile()) {
                try {
                    String raw = readString(selection).trim();
                    if (!raw.isEmpty()) {
                        Skin choice = Skin.valueOf(raw);
                        if (available(choice)) selected = choice;
                    }
                } catch (IllegalArgumentException ignored) {
                    // Fallback to PILOT.
                }
            }
        } catch (IOException ignored) {
            writable = false;
        }
    }

    public static Campaign local(File baseDir, String profile) {
        return new Campaign(new File(new File(baseDir, "campaign"), profile));
    }

    private void loadStats(File statsFile) throws IOException {
        if (!statsFile.isFile()) return;
        List<String> lines = readLines(statsFile);
        if (lines.isEmpty()) return;
        String[] parts = lines.get(0).trim().split(",", -1);
        if (parts.length >= 5) {
            try {
                stageMask |= Integer.parseInt(parts[0]);
                hardStageMask = Integer.parseInt(parts[1]);
                sideStageMask = Integer.parseInt(parts[2]);
                stealthStageMask = Integer.parseInt(parts[3]);
                perfectNexusWithSide = "1".equals(parts[4]);
            } catch (NumberFormatException ignored) {
                // Keep defaults.
            }
        }
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            try {
                countedRuns.add(UUID.fromString(line));
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted entries.
            }
        }
    }

    private void loadWallet(File walletFile) throws IOException {
        if (!walletFile.isFile()) return;
        List<String> lines = readLines(walletFile);
        if (lines.isEmpty()) return;
        try {
            coins = Math.max(0, Integer.parseInt(lines.get(0).trim()));
        } catch (NumberFormatException ignored) {
            coins = 0;
        }
        if (lines.size() >= 2) {
            String skinsLine = lines.get(1).trim();
            if (!skinsLine.isEmpty()) {
                for (String token : skinsLine.split(",")) {
                    String name = token.trim();
                    if (name.isEmpty()) continue;
                    try {
                        purchasedSkins.add(Skin.valueOf(name));
                    } catch (IllegalArgumentException ignored) {
                        // Ignore unknown skins.
                    }
                }
            }
        }
        for (int i = 2; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            try {
                coinRuns.add(UUID.fromString(line));
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted UUIDs.
            }
        }
    }

    private void saveWallet() {
        if (!writable) return;
        try {
            List<String> lines = new ArrayList<>();
            lines.add(Integer.toString(coins));
            lines.add(joinEnums(purchasedSkins));
            List<String> sortedRuns = new ArrayList<>();
            for (UUID id : coinRuns) sortedRuns.add(id.toString());
            Collections.sort(sortedRuns);
            lines.addAll(sortedRuns);
            writeLines(new File(profileDir, "wallet.txt"), lines);
        } catch (IOException ignored) {
            writable = false;
        }
    }

    private void loadGear(File gearFile) throws IOException {
        if (!gearFile.isFile()) return;
        String raw = readString(gearFile).trim();
        String[] parts = raw.split(",", -1);
        if (parts.length >= 2) {
            try {
                empStock = Math.max(0, Math.min(EMP_MAX_STOCK, Integer.parseInt(parts[0].trim())));
                oxygenBoostStock = Math.max(0, Math.min(OXYGEN_BOOST_MAX_STOCK, Integer.parseInt(parts[1].trim())));
            } catch (NumberFormatException ignored) {
                empStock = 0;
                oxygenBoostStock = 0;
            }
        }
    }

    private void saveGear() {
        if (!writable) return;
        try {
            writeString(new File(profileDir, "gear.txt"), empStock + "," + oxygenBoostStock);
        } catch (IOException ignored) {
            writable = false;
        }
    }

    private void saveAllLocal() {
        if (!writable) return;
        try {
            if (cleared > 0) new File(profileDir, "clear-" + cleared).mkdirs();
            List<String> achNames = new ArrayList<>();
            for (Achievement a : achievements) achNames.add(a.name());
            writeLines(new File(profileDir, "achievements.txt"), achNames);
            List<String> stats = new ArrayList<>();
            stats.add(stageMask + "," + hardStageMask + "," + sideStageMask + "," + stealthStageMask + ","
                    + (perfectNexusWithSide ? "1" : "0"));
            List<String> sortedRuns = new ArrayList<>();
            for (UUID id : countedRuns) sortedRuns.add(id.toString());
            Collections.sort(sortedRuns);
            stats.addAll(sortedRuns);
            writeLines(new File(profileDir, "stats.txt"), stats);
            writeString(new File(profileDir, "skin.txt"), selected.name());
            saveWallet();
            saveGear();
        } catch (IOException ignored) {
            writable = false;
        }
    }

    public int cleared() { return cleared; }
    public int coins() { return coins; }
    public int empStock() { return empStock; }
    public int oxygenBoostStock() { return oxygenBoostStock; }
    public int wins() { return Math.max(countedRuns.size(), distinctStagesCleared()); }
    public int distinctStagesCleared() { return Integer.bitCount(stageMask); }
    public int hardStageMask() { return hardStageMask; }
    public int sideStageMask() { return sideStageMask; }
    public int stealthStageMask() { return stealthStageMask; }
    public boolean perfectNexusWithSide() { return perfectNexusWithSide; }
    public boolean hasStage(Mission.Scenario stage) { return (stageMask & (1 << stage.ordinal())) != 0; }
    public boolean hasHardStage(Mission.Scenario stage) { return (hardStageMask & (1 << stage.ordinal())) != 0; }
    public boolean hasSideStage(Mission.Scenario stage) { return (sideStageMask & (1 << stage.ordinal())) != 0; }

    public boolean hasAllOtherHidden(Achievement self) {
        for (Achievement achievement : Achievement.values()) {
            if (achievement.tier == Achievement.Tier.HIDDEN && achievement != self && !unlocked(achievement)) {
                return false;
            }
        }
        return true;
    }

    private boolean hasAnyHiddenAchievement() {
        for (Achievement achievement : achievements) {
            if (achievement.tier == Achievement.Tier.HIDDEN) return true;
        }
        return false;
    }

    public Skin selected() { return selected; }
    public boolean writable() { return writable; }
    public boolean complete(Mission.Scenario stage) { return stage.ordinal() < cleared; }
    public boolean available(Mission.Scenario stage) { return stage.ordinal() <= cleared; }

    public boolean guestLocked(Mission.Scenario stage, boolean signedIn) {
        return !signedIn && stage.ordinal() >= GUEST_STAGE_LIMIT;
    }

    public boolean available(Mission.Scenario stage, boolean signedIn) {
        return available(stage) && !guestLocked(stage, signedIn);
    }

    public boolean available(Skin skin) {
        if (skin.unlockStage == 0) return true;
        if (purchasedSkins.contains(skin)) return true;
        if (skin.unlockStage > 0 && cleared >= skin.unlockStage) return true;
        if (skin.achievementUnlock && (achievementCount() >= 20 || hasAnyHiddenAchievement())) return true;
        return false;
    }

    public boolean canBuy(Skin skin) {
        return !available(skin) && skin.isShopSkin() && coins >= skin.price;
    }

    public boolean buy(Skin skin) {
        if (!canBuy(skin)) return false;
        coins -= skin.price;
        purchasedSkins.add(skin);
        saveWallet();
        return true;
    }

    public boolean canBuyEmp() {
        return empStock < EMP_MAX_STOCK && coins >= EMP_PRICE;
    }

    public boolean buyEmp() {
        if (!canBuyEmp()) return false;
        coins -= EMP_PRICE;
        empStock++;
        saveWallet();
        saveGear();
        return true;
    }

    public boolean canBuyOxygenBoost() {
        return oxygenBoostStock < OXYGEN_BOOST_MAX_STOCK && coins >= OXYGEN_BOOST_PRICE;
    }

    public boolean buyOxygenBoost() {
        if (!canBuyOxygenBoost()) return false;
        coins -= OXYGEN_BOOST_PRICE;
        oxygenBoostStock++;
        saveWallet();
        saveGear();
        return true;
    }

    public boolean consumeEmpForMission() {
        if (empStock <= 0) return false;
        empStock--;
        saveGear();
        return true;
    }

    public boolean consumeOxygenBoostForMission() {
        if (oxygenBoostStock <= 0) return false;
        oxygenBoostStock--;
        saveGear();
        return true;
    }

    public LocalDatabase.ProgressSnapshot exportProgress() {
        return new LocalDatabase.ProgressSnapshot(cleared, stageMask, hardStageMask, sideStageMask,
                stealthStageMask, perfectNexusWithSide, coins, selected.name(),
                joinEnums(purchasedSkins), joinEnums(achievements), empStock, oxygenBoostStock);
    }

    public void mergeProgress(LocalDatabase.ProgressSnapshot remote) {
        if (remote == null) return;
        cleared = Math.max(cleared, Math.min(Mission.Scenario.values().length, Math.max(0, remote.cleared)));
        stageMask |= remote.stageMask;
        hardStageMask |= remote.hardStageMask;
        sideStageMask |= remote.sideStageMask;
        stealthStageMask |= remote.stealthStageMask;
        perfectNexusWithSide |= remote.perfectNexus;
        coins = Math.max(coins, Math.max(0, remote.coins));
        empStock = Math.max(empStock, Math.max(0, Math.min(EMP_MAX_STOCK, remote.empStock)));
        oxygenBoostStock = Math.max(oxygenBoostStock,
                Math.max(0, Math.min(OXYGEN_BOOST_MAX_STOCK, remote.boostStock)));
        if (remote.purchasedSkins != null && !remote.purchasedSkins.trim().isEmpty()) {
            for (String token : remote.purchasedSkins.split(",")) {
                String name = token.trim();
                if (name.isEmpty()) continue;
                try {
                    purchasedSkins.add(Skin.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                    // Ignore unknown skin names.
                }
            }
        }
        if (remote.achievements != null && !remote.achievements.trim().isEmpty()) {
            for (String token : remote.achievements.split(",")) {
                String name = token.trim();
                if (name.isEmpty()) continue;
                try {
                    achievements.add(Achievement.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                    // Ignore unknown achievement names.
                }
            }
        }
        if (remote.selectedSkin != null && !remote.selectedSkin.trim().isEmpty()) {
            try {
                Skin choice = Skin.valueOf(remote.selectedSkin.trim());
                if (available(choice)) selected = choice;
            } catch (IllegalArgumentException ignored) {
                // Keep local skin selection.
            }
        }
        saveAllLocal();
    }

    public void addCoins(int amount) {
        if (amount <= 0) return;
        coins += amount;
        saveWallet();
    }

    public int bankCoins(Mission run) {
        if (run == null || run.coins <= 0) return 0;
        if (!coinRuns.add(run.id)) return 0;
        coins += run.coins;
        saveWallet();
        return run.coins;
    }

    public boolean unlocked(Achievement achievement) { return achievements.contains(achievement); }
    public int achievementCount() { return achievements.size(); }

    public int unlockedLogCount() {
        int count = 0;
        for (StationLog log : StationLog.values()) {
            if (log.unlocked(this)) count++;
        }
        return count;
    }

    public boolean select(Skin skin) {
        if (!available(skin)) return false;
        selected = skin;
        if (writable) {
            try {
                writeString(new File(profileDir, "skin.txt"), skin.name());
            } catch (IOException ignored) {
                writable = false;
            }
        }
        return true;
    }

    public boolean clear(Mission.Scenario stage) {
        int bit = 1 << stage.ordinal();
        boolean addedBit = (stageMask & bit) == 0;
        stageMask |= bit;
        int completed = stage.ordinal() + 1;
        if (completed <= cleared) return addedBit;
        cleared = completed;
        if (writable) {
            new File(profileDir, "clear-" + cleared).mkdirs();
        }
        return true;
    }

    public List<Achievement> recordWin(Mission run) {
        int bit = 1 << run.scenario.ordinal();
        countedRuns.add(run.id);
        stageMask |= bit;
        if (run.difficulty == Mission.Difficulty.HARD) hardStageMask |= bit;
        if (run.sideQuestDone()) sideStageMask |= bit;
        if ((run.hasDrone() || run.hasMonster()) && run.health == 100
                && run.droneHits == 0 && run.monsterHits == 0 && run.trapHits == 0) {
            stealthStageMask |= bit;
        }
        if (run.scenario == Mission.Scenario.NEXUS && run.sideQuestDone()
                && run.droneHits == 0 && run.monsterHits == 0 && run.trapHits == 0) {
            perfectNexusWithSide = true;
        }

        List<Achievement> newlyUnlocked = new ArrayList<>();
        boolean added;
        do {
            added = false;
            for (Achievement achievement : Achievement.values()) {
                if (!achievements.contains(achievement) && achievement.earnedBy(run, this)) {
                    achievements.add(achievement);
                    newlyUnlocked.add(achievement);
                    added = true;
                }
            }
        } while (added);

        if (writable) {
            try {
                if (!newlyUnlocked.isEmpty()) {
                    List<String> achNames = new ArrayList<>();
                    for (Achievement a : achievements) achNames.add(a.name());
                    writeLines(new File(profileDir, "achievements.txt"), achNames);
                }
                List<String> stats = new ArrayList<>();
                stats.add(stageMask + "," + hardStageMask + "," + sideStageMask + "," + stealthStageMask + ","
                        + (perfectNexusWithSide ? "1" : "0"));
                List<String> sortedRuns = new ArrayList<>();
                for (UUID id : countedRuns) sortedRuns.add(id.toString());
                Collections.sort(sortedRuns);
                stats.addAll(sortedRuns);
                writeLines(new File(profileDir, "stats.txt"), stats);
            } catch (IOException ignored) {
                writable = false;
            }
        }
        return Collections.unmodifiableList(newlyUnlocked);
    }

    public void mergeWins(List<LocalDatabase.SavedRun> runs) {
        for (LocalDatabase.SavedRun run : runs) {
            if (!"WON".equals(run.status)) continue;
            try {
                clear(Mission.checkpointScenario(run.checkpoint));
            } catch (IllegalArgumentException ignored) {
                // Skip incompatible records.
            }
        }
        for (LocalDatabase.SavedRun run : runs) {
            if (!"WON".equals(run.status)) continue;
            try {
                Mission restored = Mission.restore(run.id, run.checkpoint);
                recordWin(restored);
                bankCoins(restored);
            } catch (IllegalArgumentException ignored) {
                // Skip incompatible records.
            }
        }
    }

    private static <E extends Enum<E>> String joinEnums(Set<E> set) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (E item : set) {
            if (!first) sb.append(',');
            sb.append(item.name());
            first = false;
        }
        return sb.toString();
    }

    private static List<String> readLines(File file) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                out.add(line);
            }
        }
        return out;
    }

    private static String readString(File file) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static void writeLines(File file, List<String> lines) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    private static void writeString(File file, String content) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write(content);
        }
    }
}
