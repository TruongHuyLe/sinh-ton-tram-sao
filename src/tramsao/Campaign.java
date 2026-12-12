package tramsao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

final class Campaign {
    static final int GUEST_STAGE_LIMIT = 3;
    static final int EMP_PRICE = 25;
    static final int EMP_MAX_STOCK = 3;
    static final int OXYGEN_BOOST_PRICE = 20;
    static final int OXYGEN_BOOST_MAX_STOCK = 5;

    private final Path profile;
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

    Campaign() {
        this(null);
    }

    private Campaign(Path profile) {
        this.profile = profile;
        if (profile == null) return;
        for (int index = Mission.Scenario.values().length; index > 0; index--) {
            if (Files.isDirectory(profile.resolve("clear-" + index))) {
                cleared = index;
                stageMask = (1 << index) - 1;
                break;
            }
        }
        try {
            Files.createDirectories(profile);
            writable = true;
            Path earned = profile.resolve("achievements.txt");
            if (Files.isRegularFile(earned)) {
                for (String line : Files.readAllLines(earned)) {
                    String entry = line.strip();
                    if (entry.isEmpty()) continue;
                    try {
                        achievements.add(Achievement.valueOf(entry));
                    } catch (IllegalArgumentException ignored) {
                        // Ignore unknown or outdated achievement identifiers.
                    }
                }
            }
            loadStats(profile.resolve("stats.txt"));
            loadWallet(profile.resolve("wallet.txt"));
            loadGear(profile.resolve("gear.txt"));
            Path selection = profile.resolve("skin.txt");
            if (Files.isRegularFile(selection)) {
                try {
                    Skin choice = Skin.valueOf(Files.readString(selection).strip());
                    if (available(choice)) selected = choice;
                } catch (IllegalArgumentException ignored) {
                    // A modified or older selection can fall back to the default outfit.
                }
            }
        } catch (IOException ignored) {
            writable = false;
        }
    }

    private void loadStats(Path statsFile) throws IOException {
        if (!Files.isRegularFile(statsFile)) return;
        List<String> lines = Files.readAllLines(statsFile);
        if (lines.isEmpty()) return;
        String[] parts = lines.get(0).strip().split(",", -1);
        if (parts.length >= 5) {
            try {
                stageMask |= Integer.parseInt(parts[0]);
                hardStageMask = Integer.parseInt(parts[1]);
                sideStageMask = Integer.parseInt(parts[2]);
                stealthStageMask = Integer.parseInt(parts[3]);
                perfectNexusWithSide = "1".equals(parts[4]);
            } catch (NumberFormatException ignored) {
                // Keep defaults when stats header is malformed.
            }
        }
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty()) continue;
            try {
                countedRuns.add(UUID.fromString(line));
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted UUID entries.
            }
        }
    }

    private void loadWallet(Path walletFile) throws IOException {
        if (!Files.isRegularFile(walletFile)) return;
        List<String> lines = Files.readAllLines(walletFile);
        if (lines.isEmpty()) return;
        try {
            coins = Math.max(0, Integer.parseInt(lines.get(0).strip()));
        } catch (NumberFormatException ignored) {
            coins = 0;
        }
        if (lines.size() >= 2) {
            String skinsLine = lines.get(1).strip();
            if (!skinsLine.isEmpty()) {
                for (String token : skinsLine.split(",")) {
                    String name = token.strip();
                    if (name.isEmpty()) continue;
                    try {
                        purchasedSkins.add(Skin.valueOf(name));
                    } catch (IllegalArgumentException ignored) {
                        // Ignore unknown or outdated skin names.
                    }
                }
            }
        }
        for (int i = 2; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty()) continue;
            try {
                coinRuns.add(UUID.fromString(line));
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted UUID entries.
            }
        }
    }

    private void saveWallet() {
        if (!writable) return;
        try {
            List<String> lines = new ArrayList<>();
            lines.add(Integer.toString(coins));
            lines.add(purchasedSkins.stream().map(Enum::name).collect(Collectors.joining(",")));
            coinRuns.stream().map(UUID::toString).sorted().forEach(lines::add);
            Files.write(profile.resolve("wallet.txt"), lines);
        } catch (IOException ignored) {
            writable = false;
        }
    }

    private void loadGear(Path gearFile) throws IOException {
        if (!Files.isRegularFile(gearFile)) return;
        String raw = Files.readString(gearFile).strip();
        String[] parts = raw.split(",", -1);
        if (parts.length >= 2) {
            try {
                empStock = Math.max(0, Math.min(EMP_MAX_STOCK, Integer.parseInt(parts[0].strip())));
                oxygenBoostStock = Math.max(0, Math.min(OXYGEN_BOOST_MAX_STOCK, Integer.parseInt(parts[1].strip())));
            } catch (NumberFormatException ignored) {
                empStock = 0;
                oxygenBoostStock = 0;
            }
        }
    }

    private void saveGear() {
        if (!writable) return;
        try {
            Files.writeString(profile.resolve("gear.txt"), empStock + "," + oxygenBoostStock);
        } catch (IOException ignored) {
            writable = false;
        }
    }

    private void saveAllLocal() {
        if (!writable) return;
        try {
            if (cleared > 0) Files.createDirectories(profile.resolve("clear-" + cleared));
            Files.write(profile.resolve("achievements.txt"),
                    achievements.stream().map(Enum::name).toList());
            List<String> stats = new ArrayList<>();
            stats.add(stageMask + "," + hardStageMask + "," + sideStageMask + "," + stealthStageMask + ","
                    + (perfectNexusWithSide ? "1" : "0"));
            countedRuns.stream().map(UUID::toString).sorted().forEach(stats::add);
            Files.write(profile.resolve("stats.txt"), stats);
            Files.writeString(profile.resolve("skin.txt"), selected.name());
            saveWallet();
            saveGear();
        } catch (IOException ignored) {
            writable = false;
        }
    }

    static Campaign local(String profile) {
        return local(Path.of(System.getProperty("user.home"), ".sinh-ton-tram-sao", "campaign"), profile);
    }

    static Campaign local(Path directory, String profile) {
        return new Campaign(directory.resolve(profile));
    }

    int cleared() { return cleared; }
    int coins() { return coins; }
    int empStock() { return empStock; }
    int oxygenBoostStock() { return oxygenBoostStock; }
    int wins() { return Math.max(countedRuns.size(), distinctStagesCleared()); }
    int distinctStagesCleared() { return Integer.bitCount(stageMask); }
    int hardStageMask() { return hardStageMask; }
    int sideStageMask() { return sideStageMask; }
    int stealthStageMask() { return stealthStageMask; }
    boolean perfectNexusWithSide() { return perfectNexusWithSide; }
    boolean hasStage(Mission.Scenario stage) { return (stageMask & (1 << stage.ordinal())) != 0; }
    boolean hasHardStage(Mission.Scenario stage) { return (hardStageMask & (1 << stage.ordinal())) != 0; }
    boolean hasSideStage(Mission.Scenario stage) { return (sideStageMask & (1 << stage.ordinal())) != 0; }

    boolean hasAllOtherHidden(Achievement self) {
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

    Skin selected() { return selected; }
    boolean writable() { return writable; }
    boolean complete(Mission.Scenario stage) { return stage.ordinal() < cleared; }
    boolean available(Mission.Scenario stage) { return stage.ordinal() <= cleared; }

    boolean guestLocked(Mission.Scenario stage, boolean signedIn) {
        return !signedIn && stage.ordinal() >= GUEST_STAGE_LIMIT;
    }

    boolean available(Mission.Scenario stage, boolean signedIn) {
        return available(stage) && !guestLocked(stage, signedIn);
    }

    boolean available(Skin skin) {
        if (skin.unlockStage == 0) return true;
        if (purchasedSkins.contains(skin)) return true;
        if (skin.unlockStage > 0 && cleared >= skin.unlockStage) return true;
        if (skin.achievementUnlock && (achievementCount() >= 20 || hasAnyHiddenAchievement())) return true;
        return false;
    }

    boolean canBuy(Skin skin) {
        return !available(skin) && skin.isShopSkin() && coins >= skin.price;
    }

    boolean buy(Skin skin) {
        if (!canBuy(skin)) return false;
        coins -= skin.price;
        purchasedSkins.add(skin);
        saveWallet();
        return true;
    }

    boolean canBuyEmp() {
        return empStock < EMP_MAX_STOCK && coins >= EMP_PRICE;
    }

    boolean buyEmp() {
        if (!canBuyEmp()) return false;
        coins -= EMP_PRICE;
        empStock++;
        saveWallet();
        saveGear();
        return true;
    }

    boolean canBuyOxygenBoost() {
        return oxygenBoostStock < OXYGEN_BOOST_MAX_STOCK && coins >= OXYGEN_BOOST_PRICE;
    }

    boolean buyOxygenBoost() {
        if (!canBuyOxygenBoost()) return false;
        coins -= OXYGEN_BOOST_PRICE;
        oxygenBoostStock++;
        saveWallet();
        saveGear();
        return true;
    }

    boolean consumeEmpForMission() {
        if (empStock <= 0) return false;
        empStock--;
        saveGear();
        return true;
    }

    boolean consumeOxygenBoostForMission() {
        if (oxygenBoostStock <= 0) return false;
        oxygenBoostStock--;
        saveGear();
        return true;
    }

    Database.ProgressSnapshot exportProgress() {
        String skins = purchasedSkins.stream().map(Enum::name).collect(Collectors.joining(","));
        String earned = achievements.stream().map(Enum::name).collect(Collectors.joining(","));
        return new Database.ProgressSnapshot(cleared, stageMask, hardStageMask, sideStageMask,
                stealthStageMask, perfectNexusWithSide, coins, selected.name(), skins, earned,
                empStock, oxygenBoostStock);
    }

    void mergeProgress(Database.ProgressSnapshot remote) {
        if (remote == null) return;
        cleared = Math.max(cleared, Math.min(Mission.Scenario.values().length, Math.max(0, remote.cleared())));
        stageMask |= remote.stageMask();
        hardStageMask |= remote.hardStageMask();
        sideStageMask |= remote.sideStageMask();
        stealthStageMask |= remote.stealthStageMask();
        perfectNexusWithSide |= remote.perfectNexus();
        coins = Math.max(coins, Math.max(0, remote.coins()));
        empStock = Math.max(empStock, Math.max(0, Math.min(EMP_MAX_STOCK, remote.empStock())));
        oxygenBoostStock = Math.max(oxygenBoostStock,
                Math.max(0, Math.min(OXYGEN_BOOST_MAX_STOCK, remote.boostStock())));
        if (remote.purchasedSkins() != null && !remote.purchasedSkins().isBlank()) {
            for (String token : remote.purchasedSkins().split(",")) {
                String name = token.strip();
                if (name.isEmpty()) continue;
                try {
                    purchasedSkins.add(Skin.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                    // Ignore unknown skin names from newer versions.
                }
            }
        }
        if (remote.achievements() != null && !remote.achievements().isBlank()) {
            for (String token : remote.achievements().split(",")) {
                String name = token.strip();
                if (name.isEmpty()) continue;
                try {
                    achievements.add(Achievement.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                    // Ignore unknown achievement names.
                }
            }
        }
        if (remote.selectedSkin() != null && !remote.selectedSkin().isBlank()) {
            try {
                Skin choice = Skin.valueOf(remote.selectedSkin().strip());
                if (available(choice)) selected = choice;
            } catch (IllegalArgumentException ignored) {
                // Keep local skin selection.
            }
        }
        saveAllLocal();
    }

    void addCoins(int amount) {
        if (amount <= 0) return;
        coins += amount;
        saveWallet();
    }

    int bankCoins(Mission run) {
        if (run == null || run.coins <= 0) return 0;
        if (!coinRuns.add(run.id)) return 0;
        coins += run.coins;
        saveWallet();
        return run.coins;
    }

    boolean unlocked(Achievement achievement) { return achievements.contains(achievement); }
    int achievementCount() { return achievements.size(); }

    int unlockedLogCount() {
        int count = 0;
        for (StationLog log : StationLog.values()) {
            if (log.unlocked(this)) count++;
        }
        return count;
    }

    boolean select(Skin skin) {
        if (!available(skin)) return false;
        selected = skin;
        if (writable) {
            try {
                Files.writeString(profile.resolve("skin.txt"), skin.name());
            } catch (IOException ignored) {
                writable = false;
            }
        }
        return true;
    }

    boolean clear(Mission.Scenario stage) {
        int bit = 1 << stage.ordinal();
        boolean addedBit = (stageMask & bit) == 0;
        stageMask |= bit;
        int completed = stage.ordinal() + 1;
        if (completed <= cleared) return addedBit;
        cleared = completed;
        if (writable) {
            try {
                Files.createDirectories(profile.resolve("clear-" + cleared));
            } catch (IOException ignored) {
                writable = false;
            }
        }
        return true;
    }

    List<Achievement> recordWin(Mission run) {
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
                    Files.write(profile.resolve("achievements.txt"),
                            achievements.stream().map(Enum::name).toList());
                }
                List<String> stats = new ArrayList<>();
                stats.add(stageMask + "," + hardStageMask + "," + sideStageMask + "," + stealthStageMask + ","
                        + (perfectNexusWithSide ? "1" : "0"));
                countedRuns.stream().map(UUID::toString).sorted().forEach(stats::add);
                Files.write(profile.resolve("stats.txt"), stats);
            } catch (IOException ignored) {
                writable = false;
            }
        }
        return List.copyOf(newlyUnlocked);
    }

    void mergeWins(List<Database.SavedRun> runs) {
        for (Database.SavedRun run : runs) {
            if (!"WON".equals(run.status())) continue;
            try {
                clear(Mission.checkpointScenario(run.checkpoint()));
            } catch (IllegalArgumentException ignored) {
                // An incompatible record cannot unlock a stage.
            }
        }
        for (Database.SavedRun run : runs) {
            if (!"WON".equals(run.status())) continue;
            try {
                Mission restored = Mission.restore(run.id(), run.checkpoint());
                recordWin(restored);
                bankCoins(restored);
            } catch (IllegalArgumentException ignored) {
                // An incompatible record cannot unlock achievements.
            }
        }
    }
}
