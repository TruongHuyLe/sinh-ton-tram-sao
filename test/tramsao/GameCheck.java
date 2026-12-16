package tramsao;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.SwingUtilities;

final class GameCheck {
    public static void main(String[] args) throws Exception {
        Mission run = new Mission(Mission.Difficulty.NORMAL);
        run.move(-1, 0);
        require(run.x == 1, "Walls block movement");
        move(run, 1, 0, 3);
        run.interact();
        run.interact();
        require(run.scrap == 1, "Resources can only be gathered once");
        move(run, 1, 0, 2);
        move(run, 0, 1, 4);
        run.move(-1, 0);
        run.interact();
        run.tick();
        Mission restored = Mission.restore(run.id, run.checkpoint());
        require(restored.id.equals(run.id) && restored.checkpoint().equals(run.checkpoint())
                && restored.scrap == 2 && restored.tile(4, 1) == '.', "Checkpoint restores the complete run");
        restored.craft();
        restored.move(1, 0);
        move(restored, 0, -1, 2);
        move(restored, 1, 0, 3);
        move(restored, 0, 1, 2);
        move(restored, 1, 0, 3);
        move(restored, 0, -1, 2);
        restored.interact();
        require(restored.repaired && restored.kits == 0, "Reactor consumes the kit");
        restored = Mission.restore(restored.id, restored.checkpoint());
        move(restored, 0, 1, 4);
        restored.interact();
        require(restored.status == Mission.Status.WON && restored.score() > 0, "Escape completes the mission");

        var depleted = new Mission(Mission.Difficulty.HARD);
        for (int i = 0; i < 45; i++) depleted.tick();
        require(depleted.status == Mission.Status.LOST && depleted.health == 0, "Oxygen depletion can end the mission");

        var oxygenRun = new Mission(Mission.Difficulty.EASY);
        rejectCheckpoint(oxygenRun, 7, "1", "Checkpoint cannot add a tank from an uncollected tile");
        rejectCheckpoint(oxygenRun, 11, "2", "Checkpoint repair flag must be 0 or 1");
        rejectCheckpoint(oxygenRun, 11, "1", "Checkpoint cannot repair the reactor without collected alloy");
        move(oxygenRun, 0, 1, 2);
        move(oxygenRun, 1, 0, 3);
        oxygenRun.interact();
        oxygenRun.useTank();
        require(oxygenRun.oxygen == 100 && oxygenRun.tanks == 1, "A full suit keeps its spare tank");
        oxygenRun.tick();
        oxygenRun.useTank();
        var refilled = Mission.restore(oxygenRun.id, oxygenRun.checkpoint());
        require(refilled.oxygen == 100 && refilled.tanks == 0 && refilled.tile(4, 3) == '.',
                "Checkpoint preserves a consumed tank and the empty tile");
        Mission legacy = Mission.restore(oxygenRun.id, "1,EASY,4,3,100,100,0,0,0,1,4,0");
        require(legacy.checkpoint().startsWith("1,") && legacy.tile(4, 3) == '.' && legacy.tile(2, 1) == '.',
                "Version 1 checkpoints keep the original layout and resource mask");
        checkBlackout();
        checkCampaign();
        checkDifficulty();
        checkDronesAndSideQuests();
        checkMazeStages();
        checkAchievementsAndLogs();
        checkMusicResources();
        checkSoundtrackVolume();
        checkCoinsSkinShopBloodAndLang();
        checkSfxEngine();
        checkEmpBoostAndV8Checkpoint();
        checkGearShopAndProgressSync();
        checkAnimatedMapAndCharacterPaint();
        require(Mission.Scenario.values().length == 10, "Campaign has 10 stages");
        require(Skin.values().length == 12, "Armory has 12 normal and premium skins");
        require(GameApp.Screen.values().length == 20, "The dashboard keeps the core flow, achievements and station logs");
        System.out.println("Gameplay checks passed: 10 missions, animated visuals, Fog of War, SFX, EMP/O2 gear, SQL sync, v8 checkpoints, coins, skin shop, blood FX, VI/EN language, 46 achievements, 12 skins, 12 logs and CC0 MIDI music.");

        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Swing check skipped: no display.");
            return;
        }
        Path output = Path.of(args[0]);
        SwingUtilities.invokeAndWait(() -> checkWindow(output));
        System.out.println("Swing checks passed: compact dashboard, settings hub, VI/EN switch, coin skin shop, blood FX, guest limit, context action and victory reward.");
    }

    private static void checkMusicResources() throws Exception {
        Set<String> tracks = new HashSet<>();
        tracks.add("menu.mid");
        for (Mission.Scenario stage : Mission.Scenario.values()) {
            tracks.add(stage.music);
        }
        require(tracks.size() == 11, "Menu and all 10 stages each have a distinct MIDI track");
        for (String track : tracks) {
            try (var raw = GameCheck.class.getResourceAsStream("/tramsao/music/" + track)) {
                require(raw != null, "Missing MIDI resource: " + track);
                var sequence = MidiSystem.getSequence(new BufferedInputStream(raw));
                require(sequence.getMicrosecondLength() > 0, "Empty MIDI sequence: " + track);
            }
        }
    }

    private static void checkSoundtrackVolume() throws Exception {
        Soundtrack track = new Soundtrack(false);
        require(!track.isEnabled() && track.volume() == Soundtrack.DEFAULT_VOLUME && !track.isAudible(),
                "Soundtrack defaults to 70% volume");

        track.adjustVolume(-Soundtrack.VOLUME_STEP);
        require(!track.isEnabled() && track.volume() == 60,
                "Lowering volume while muted adjusts level without unmuting");

        track.adjustVolume(Soundtrack.VOLUME_STEP);
        require(track.isEnabled() && track.volume() == 70 && track.isAudible(),
                "Increasing volume unmutes soundtrack");

        track.setVolume(250);
        require(track.volume() == Soundtrack.MAX_VOLUME, "Volume clamps at 100%");
        track.setVolume(-25);
        require(track.volume() == Soundtrack.MIN_VOLUME && !track.isAudible(),
                "Volume clamps at 0% and reports inaudible");

        track.toggleEnabled();
        require(track.isEnabled() && track.volume() == Soundtrack.MAX_VOLUME && track.isAudible(),
                "Toggling music back on from 0% restores last non-zero volume");
        track.toggleEnabled();
        require(!track.isEnabled() && track.volume() == Soundtrack.MAX_VOLUME,
                "Toggling music off preserves volume level");

        require(Soundtrack.masterVolumeValue(0) == 0 && Soundtrack.masterVolumeValue(100) == 16383,
                "Master Volume scales 0..100% to 0..16383");
        SysexMessage halfMsg = Soundtrack.masterVolumeMessage(50);
        byte[] halfBytes = halfMsg.getMessage();
        int expectedHalf = Soundtrack.masterVolumeValue(50);
        require(halfBytes.length == 8 && (halfBytes[0] & 0xFF) == 0xF0 && (halfBytes[1] & 0xFF) == 0x7F
                && (halfBytes[2] & 0xFF) == 0x7F && halfBytes[3] == 0x04 && halfBytes[4] == 0x01
                && (halfBytes[5] & 0x7F) == (expectedHalf & 0x7F)
                && (halfBytes[6] & 0x7F) == ((expectedHalf >> 7) & 0x7F)
                && (halfBytes[7] & 0xFF) == 0xF7,
                "Master Volume SysEx uses valid 14-bit LSB/MSB encoding");

        List<byte[]> captured = new ArrayList<>();
        Receiver fakeReceiver = new Receiver() {
            @Override
            public void send(MidiMessage message, long timeStamp) {
                captured.add(message.getMessage());
            }

            @Override
            public void close() {}
        };
        track.setVolume(40);
        Receiver filter = track.createVolumeFilter(fakeReceiver);
        byte[] gmOn = new byte[] { (byte) 0xF0, 0x7E, 0x7F, 0x09, 0x01, (byte) 0xF7 };
        filter.send(new SysexMessage(gmOn, gmOn.length), 100L);
        require(captured.size() == 2 && java.util.Arrays.equals(captured.get(0), gmOn)
                && java.util.Arrays.equals(captured.get(1), Soundtrack.masterVolumeMessage(40).getMessage()),
                "GM System On SysEx is followed immediately by user Master Volume SysEx");

        captured.clear();
        byte[] trackMaster = new byte[] { (byte) 0xF0, 0x7F, 0x7F, 0x04, 0x01, 0x7F, 0x7F, (byte) 0xF7 };
        filter.send(new SysexMessage(trackMaster, trackMaster.length), 200L);
        require(captured.size() == 1
                && java.util.Arrays.equals(captured.get(0), Soundtrack.masterVolumeMessage(40).getMessage()),
                "Track Master Volume SysEx is replaced with user volume");

        captured.clear();
        ShortMessage noteOn = new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100);
        filter.send(noteOn, 300L);
        require(captured.size() == 1 && java.util.Arrays.equals(captured.get(0), noteOn.getMessage()),
                "Note messages pass through volume filter untouched");

        Path tempDir = Files.createTempDirectory("tramsao-audio-");
        try {
            Path audioFile = tempDir.resolve("audio.txt");
            Soundtrack saved = new Soundtrack(true, audioFile);
            saved.setVolume(40);
            saved.setEnabled(false);

            Soundtrack reloaded = new Soundtrack(true, audioFile);
            require(reloaded.volume() == 40 && !reloaded.isEnabled(),
                    "Audio volume and enabled state persist locally across restarts");

            Files.writeString(audioFile, "enabled=false\nvolume=not-a-number\n");
            Soundtrack malformed = new Soundtrack(true, audioFile);
            require(malformed.volume() == Soundtrack.DEFAULT_VOLUME && !malformed.isEnabled(),
                    "Malformed audio config falls back cleanly to default volume");
        } finally {
            try (var walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                        // Best-effort cleanup of temp directory.
                    }
                });
            }
        }
    }

    private static void checkDronesAndSideQuests() {
        for (Mission.Scenario stage : Mission.Scenario.values()) {
            var run = new Mission(Mission.Difficulty.NORMAL, stage);
            require(countTile(run, 'X') == 1 && run.hasSideQuest() && !run.sideQuestDone(),
                    "Every mission has one uncollected side supply cache in " + stage);
            if (stage == Mission.Scenario.DOCK) collect(run, 2, 9);
            if (stage == Mission.Scenario.QUANTUM_VAULT || stage == Mission.Scenario.NEXUS) collect(run, 6, 9);
            goTo(run, stage.cacheX, stage.cacheY);
            require("Mở két tiếp tế".equals(run.interaction()), "Context action detects side cache in " + stage);
            int tanksBefore = run.tanks;
            int patchesBefore = run.patches;
            run.interact();
            require(run.sideQuestDone() && run.tanks == tanksBefore + 1 && run.patches == patchesBefore + 1
                    && run.tile(stage.cacheX, stage.cacheY) == '.',
                    "Side cache grants 1 tank and 1 patch in " + stage);
            run.interact();
            require(run.tanks == tanksBefore + 1 && run.patches == patchesBefore + 1,
                    "Side cache cannot be collected twice in " + stage);
            Mission restored = Mission.restore(run.id, run.checkpoint());
            require(restored.sideQuestDone() && restored.tanks == run.tanks && restored.patches == run.patches,
                    "Checkpoint v6 preserves side quest rewards in " + stage);
            rejectCheckpoint(run, 7, Integer.toString(run.tanks + 1), "Checkpoint rejects extra oxygen tanks");
            rejectCheckpoint(run, 14, Integer.toString(run.patches + 1), "Checkpoint rejects extra patches");
            rejectCheckpoint(run, 15, "-1", "Checkpoint rejects negative drone hits");
            rejectCheckpoint(run, 18, "-1", "Checkpoint rejects negative monster hits");
            rejectCheckpoint(run, 19, "-1", "Checkpoint rejects negative trap hits");
            rejectCheckpoint(run, 20, "-1", "Checkpoint rejects negative teleports");
            rejectCheckpoint(run, 21, Integer.toString(run.coins + 10), "Checkpoint rejects extra coins");
        }

        var rescue = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE);
        require(!rescue.hasDrone() && !rescue.hasMonster(), "Stage 1 does not spawn drone or monster");
        rejectCheckpoint(rescue, 15, "1", "Stage without drone rejects non-zero drone hits");
        rejectCheckpoint(rescue, 18, "1", "Stage without monster rejects non-zero monster hits");

        var grid = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.GRID);
        require(grid.hasDrone(), "Later stages spawn patrol drones");
        int[] expectedGridX = {9, 10, 11, 12, 13, 14, 13, 12, 11, 10, 9, 10, 11};
        for (int second = 0; second < expectedGridX.length; second++) {
            require(grid.droneX() == expectedGridX[second] && grid.droneY() == 9,
                    "Drone follows deterministic ping-pong patrol at tick " + second);
            int nextX = grid.droneNextX();
            grid.tick();
            if (second + 1 < expectedGridX.length) {
                require(nextX == expectedGridX[second + 1], "droneNextX predicts the next drone step");
            }
        }

        for (Mission.Scenario stage : Mission.Scenario.values()) {
            var run = new Mission(Mission.Difficulty.NORMAL, stage);
            if (!run.hasDrone()) continue;
            for (int tick = 0; tick < 20; tick++) {
                require(run.tile(run.droneX(), run.droneY()) != '#',
                        "Drone stays off bulkhead walls in " + stage);
                run.tick();
            }
        }

        int[] expectedDamage = {15, 20, 25};
        Mission.Difficulty[] difficulties = Mission.Difficulty.values();
        for (int i = 0; i < difficulties.length; i++) {
            var moveHit = new Mission(difficulties[i], Mission.Scenario.FROST);
            int startHealth = moveHit.health;
            move(moveHit, 1, 0, 13);
            require(moveHit.droneHits == 0 && moveHit.health == startHealth, "Adjacent to drone is safe");
            moveHit.move(1, 0);
            require(moveHit.droneHits == 1 && moveHit.health == startHealth - expectedDamage[i],
                    "Stepping onto patrol drone damages suit in " + difficulties[i]);
            Mission restored = Mission.restore(moveHit.id, moveHit.checkpoint());
            require(restored.droneHits == 1 && restored.droneX() == 15 && restored.droneY() == 1,
                    "Checkpoint preserves drone hits and position");

            var tickHit = new Mission(difficulties[i], Mission.Scenario.FROST);
            move(tickHit, 1, 0, 13);
            tickHit.tick();
            require(tickHit.droneHits == 1 && tickHit.health == startHealth - expectedDamage[i],
                    "Drone stepping onto player during tick damages suit in " + difficulties[i]);
        }

        Mission legacyV4 = Mission.restore(UUID.randomUUID(), "4,EASY,1,1,100,100,0,0,0,1,0,0,BLACKOUT,PILOT,0");
        require(legacyV4.tile(2, 1) == 'B' && !legacyV4.hasSideQuest() && !legacyV4.hasDrone() && !legacyV4.hasMonster(),
                "Version 4 checkpoints retain legacy layout without v5/v6 additions");
        Mission legacyV5 = Mission.restore(UUID.randomUUID(), "5,EASY,1,1,100,100,0,0,0,1,0,0,BIOLAB,PILOT,0,0");
        require(!legacyV5.hasMonster() && legacyV5.hasSideQuest(),
                "Version 5 checkpoints retain v5 layout without v6 monsters");
    }

    private static void checkMazeStages() {
        // Guest limit: first 3 stages only
        var guestCampaign = new Campaign();
        guestCampaign.clear(Mission.Scenario.RESCUE);
        guestCampaign.clear(Mission.Scenario.BLACKOUT);
        guestCampaign.clear(Mission.Scenario.GRID);
        require(Campaign.GUEST_STAGE_LIMIT == 3
                && guestCampaign.available(Mission.Scenario.GRID, false)
                && guestCampaign.guestLocked(Mission.Scenario.FROST, false)
                && !guestCampaign.available(Mission.Scenario.FROST, false)
                && guestCampaign.available(Mission.Scenario.FROST, true),
                "Guest mode limits progression to the first 3 stages");

        // Stage 6: BIOLAB (toxic gas G + monster W)
        var biolab = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BIOLAB);
        require(biolab.hasMonster() && biolab.monsterX == 12 && biolab.monsterY == 5, "Stage 6 spawns maze monster");
        collect(biolab, 4, 1);
        collect(biolab, 9, 3);
        biolab.craft();
        collect(biolab, 14, 3);
        collect(biolab, 16, 9);
        require(biolab.status == Mission.Status.WON, "Stage 6 Biolab is completable");

        var gasTest = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BIOLAB);
        goTo(gasTest, 5, 5);
        goTo(gasTest, 9, 5); // steps onto 'G'
        require(gasTest.trapHits == 1 && gasTest.health == 90 && gasTest.oxygen == 90,
                "Toxic gas G drains suit and oxygen on entry");
        gasTest.tick();
        require(gasTest.trapHits == 2 && gasTest.health == 85 && gasTest.oxygen == 83,
                "Toxic gas G continues corroding each second");

        // Stage 7: LASER_MAZE (switch U disables laser F + spike trap ^)
        var laser = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.LASER_MAZE);
        require(laser.spikeActive(), "Spike trap starts active at t=0");
        goTo(laser, 12, 3);
        int hpBeforeLaser = laser.health;
        laser.move(1, 0); // hits F at (13, 3)
        require(laser.x == 12 && laser.trapHits == 1 && laser.health == hpBeforeLaser - 15,
                "Active laser F blocks passage and damages suit");
        collect(laser, 11, 1); // switch U
        require(laser.lasersOff() && laser.tile(13, 3) == '.', "Switch U disables all F lasers");
        collect(laser, 5, 1);
        collect(laser, 10, 3);
        laser.craft();
        collect(laser, 16, 3);
        collect(laser, 16, 9);
        require(laser.status == Mission.Status.WON, "Stage 7 Laser Maze is completable");

        // Stage 8: PLASMA_CORE
        var plasma = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.PLASMA_CORE);
        plasma.tick();
        plasma.tick(); // turn off arcs A at t=2
        collect(plasma, 4, 1);
        collect(plasma, 10, 3);
        plasma.craft();
        collect(plasma, 15, 3);
        collect(plasma, 16, 9);
        require(plasma.status == Mission.Status.WON, "Stage 8 Plasma Core is completable");

        // Stage 9: QUANTUM_VAULT (portals 1 <-> 2 + laser switch U)
        var quantum = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.QUANTUM_VAULT);
        collect(quantum, 4, 1);
        collect(quantum, 6, 9); // portal 1 -> teleports to (17, 1)
        require(quantum.teleports == 1 && quantum.x == 17 && quantum.y == 1,
                "Quantum portal 1 teleports player to portal 2");
        collect(quantum, 13, 1);
        quantum.craft();
        collect(quantum, 14, 3);
        collect(quantum, 10, 9); // switch U
        collect(quantum, 16, 9);
        require(quantum.status == Mission.Status.WON, "Stage 9 Quantum Vault is completable");

        // Stage 10: NEXUS (K -> L, 1 -> 2, U -> F, N -> E, side X)
        var nexus = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.NEXUS);
        collect(nexus, 4, 1);
        collect(nexus, 1, 9); // K unlocks L
        collect(nexus, 6, 9); // 1 -> 2 (8, 1)
        collect(nexus, 8, 7); // U turns off F
        collect(nexus, 8, 9); // side quest X
        collect(nexus, 14, 3);
        nexus.craft();
        collect(nexus, 16, 3);
        collect(nexus, 17, 1); // nav core N
        collect(nexus, 17, 9); // E
        require(nexus.status == Mission.Status.WON && nexus.sideQuestDone(),
                "Stage 10 Nexus is completable with side quest");

        // Monster pursuit & v6 checkpoint
        var stalker = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.LASER_MAZE);
        goTo(stalker, 12, 5); // within Manhattan distance 4 of monster at (12, 9)
        int initialMy = stalker.monsterY;
        stalker.tick();
        require(stalker.monsterY < initialMy, "Monster chases player within range");
        goTo(stalker, stalker.monsterX, stalker.monsterY);
        require(stalker.monsterHits >= 1 && stalker.health < 100 && stalker.oxygen < 100,
                "Monster collision damages suit and drains oxygen");
        Mission restoredStalker = Mission.restore(stalker.id, stalker.checkpoint());
        require(restoredStalker.monsterX == stalker.monsterX && restoredStalker.monsterY == stalker.monsterY
                && restoredStalker.monsterHits == stalker.monsterHits
                && restoredStalker.trapHits == stalker.trapHits
                && restoredStalker.teleports == stalker.teleports,
                "Checkpoint v6 preserves monster position, hits, trap hits and teleports");
    }

    private static void checkAchievementsAndLogs() throws IOException {
        int[] counts = new int[Achievement.Tier.values().length];
        for (Achievement achievement : Achievement.values()) counts[achievement.tier.ordinal()]++;
        require(counts[Achievement.Tier.EASY.ordinal()] == 10
                && counts[Achievement.Tier.MEDIUM.ordinal()] == 20
                && counts[Achievement.Tier.HARD.ordinal()] == 10
                && counts[Achievement.Tier.HIDDEN.ordinal()] == 6
                && Achievement.values().length == 46,
                "Achievement catalog has 10 Easy, 20 Medium, 10 Hard and 6 Hidden achievements");
        require(StationLog.values().length == 12, "Station logs cover intro, all 10 sectors and side cache");

        Path tempDir = Files.createTempDirectory("tramsao-check-");
        try {
            Campaign campaign = Campaign.local(tempDir, "hero");
            require(campaign.achievementCount() == 0 && campaign.unlockedLogCount() == 1
                    && StationLog.INCIDENT.unlocked(campaign) && !StationLog.REACTOR.unlocked(campaign)
                    && !StationLog.SUPPLY_CACHE.unlocked(campaign),
                    "New profile starts with 0 achievements and only LOG-00 unlocked");

            Mission baseRun = winRescue(false);
            Mission sideRun = winRescue(true);
            require(sideRun.sideQuestDone() && sideRun.score() == baseRun.score() + 200,
                    "Completing side quest adds 200 bonus score");

            campaign.clear(Mission.Scenario.RESCUE);
            campaign.recordWin(sideRun);
            require(campaign.unlocked(Achievement.FIRST_ESCAPE)
                    && campaign.unlocked(Achievement.UNSCATHED)
                    && campaign.unlocked(Achievement.SPEEDRUNNER)
                    && campaign.unlocked(Achievement.OXYGEN_MASTER)
                    && campaign.unlocked(Achievement.SIDE_CONTRACT)
                    && campaign.unlocked(Achievement.NO_REFILL_NEEDED)
                    && !campaign.unlocked(Achievement.HARD_SURVIVOR)
                    && !campaign.unlocked(Achievement.CAMPAIGN_MASTER)
                    && !campaign.unlocked(Achievement.DRONE_EVADER),
                    "Fast undamaged stage-1 win with side quest unlocks expected achievements");
            require(StationLog.REACTOR.unlocked(campaign) && StationLog.SUPPLY_CACHE.unlocked(campaign)
                    && campaign.unlockedLogCount() == 3,
                    "Clearing stage 1 and side quest unlocks LOG-01 and LOG-11");

            int savedCount = campaign.achievementCount();
            Campaign reloaded = Campaign.local(tempDir, "hero");
            require(reloaded.achievementCount() == savedCount && reloaded.unlocked(Achievement.SIDE_CONTRACT)
                    && reloaded.unlockedLogCount() == 3,
                    "Achievements persist locally across campaign reloads");

            // Unlock all remaining stages, hard chain, stealth chain, side chain -> trigger all 6 hidden + OMEGA_PHANTOM
            Mission.Scenario[] allStages = Mission.Scenario.values();
            for (Mission.Scenario stage : allStages) {
                var win = new Mission(Mission.Difficulty.HARD, stage, Skin.PILOT);
                win.status = Mission.Status.WON;
                win.seconds = 20;
                win.oxygen = 80;
                win.health = 100;
                win.tanks = 2;
                win.patches = 1;
                if (stage == Mission.Scenario.QUANTUM_VAULT || stage == Mission.Scenario.NEXUS) win.teleports = 2;
                // Collect keycard/navcore/switch/side cache flags cleanly via real interactions
                collectFlagsForFullClear(win);
                campaign.clear(stage);
                campaign.recordWin(win);
            }
            require(campaign.unlocked(Achievement.CAMPAIGN_MASTER)
                    && campaign.unlocked(Achievement.HARD_ALL_TEN)
                    && campaign.unlocked(Achievement.SIDE_ALL_TEN)
                    && campaign.unlocked(Achievement.HIDDEN_SHADOW_CHAIN)
                    && campaign.unlocked(Achievement.HIDDEN_DARK_PROTOCOL)
                    && campaign.unlocked(Achievement.HIDDEN_IRON_CHAIN)
                    && campaign.unlocked(Achievement.HIDDEN_SUPPLY_CONSPIRACY)
                    && campaign.unlocked(Achievement.HIDDEN_PERFECT_NEXUS)
                    && campaign.unlocked(Achievement.HIDDEN_OMEGA_PROTOCOL)
                    && campaign.available(Skin.OMEGA_PHANTOM)
                    && campaign.unlockedLogCount() == StationLog.values().length,
                    "Full clear unlocks all hidden quest chains, Omega skin and all 12 station logs");

            Campaign synced = new Campaign();
            var winEntry = new Database.SavedRun(sideRun.id, sideRun.difficulty.name(),
                    sideRun.status.name(), sideRun.score(), sideRun.checkpoint(), "2026-11-24");
            synced.mergeWins(java.util.List.of(winEntry, winEntry));
            require(synced.cleared() == 1 && synced.wins() == 1 && synced.unlocked(Achievement.SIDE_CONTRACT)
                    && synced.unlockedLogCount() == 3,
                    "mergeWins restores stage clears, achievements and deduplicates run wins");
        } finally {
            try (var walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                        // Best-effort cleanup of temp directory.
                    }
                });
            }
        }
    }

    private static void collectFlagsForFullClear(Mission run) {
        int mask = 0;
        for (int y = 0; y < run.rows(); y++) {
            for (int x = 0; x < run.columns(); x++) {
                char tile = run.tile(x, y);
                if (tile == 'X' || tile == 'K' || tile == 'N' || tile == 'U') {
                    int savedX = run.x;
                    int savedY = run.y;
                    run.x = x;
                    run.y = y;
                    run.gather();
                    run.x = savedX;
                    run.y = savedY;
                    mask++;
                }
            }
        }
        require(mask >= 1, "Stage has collectible objectives");
    }

    private static Mission winRescue(boolean collectSideQuest) {
        var run = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE);
        collect(run, 4, 1);
        collect(run, 5, 5);
        if (collectSideQuest) collect(run, Mission.Scenario.RESCUE.cacheX, Mission.Scenario.RESCUE.cacheY);
        run.craft();
        collect(run, 12, 3);
        collect(run, 12, 7);
        require(run.status == Mission.Status.WON, "Rescue run must complete");
        return run;
    }

    private static void checkDifficulty() {
        for (Mission.Scenario stage : Mission.Scenario.values()) {
            var easy = new Mission(Mission.Difficulty.EASY, stage);
            var standard = new Mission(Mission.Difficulty.NORMAL, stage);
            var hard = new Mission(Mission.Difficulty.HARD, stage);
            require(easy.tile(2, 1) == 'B' && standard.tile(2, 1) == '.' && hard.tile(2, 1) == 'V',
                    "The entrance changes for each difficulty in " + stage);
            require(countTile(easy, 'B') == countTile(standard, 'B') + 1 && countTile(hard, 'B') == 0
                    && countTile(hard, 'O') == Math.max(1, countTile(standard, 'O') - 1),
                    "Difficulty changes oxygen supplies in " + stage);
            require(hard.oxygen == 85 && hard.health == 80, "Hard mode starts with fewer reserves");
            easy.tick();
            standard.tick();
            hard.tick();
            require(!easy.arcActive() && standard.arcActive() && hard.arcActive(), "An easy arc shuts down first");
            standard.tick();
            hard.tick();
            require(!standard.arcActive() && hard.arcActive(), "A hard arc stays active longer");
            hard.move(1, 0);
            require(hard.oxygen == 67 && Mission.restore(hard.id, hard.checkpoint()).tile(2, 1) == 'V',
                    "A saved hard run preserves its hazard and oxygen");
        }
        var easy = new Mission(Mission.Difficulty.EASY, Mission.Scenario.RESCUE);
        easy.tick();
        easy.move(1, 0);
        require("Nạp đầy oxy".equals(easy.interaction()), "The context button detects the refill");
        easy.interact();
        require(easy.oxygen == 100 && Mission.restore(easy.id, easy.checkpoint()).tile(2, 1) == '.',
                "The extra oxygen station cannot be collected twice");

        var oldBlackout = Mission.restore(easy.id, "2,HARD,1,1,100,100,0,0,0,2,0,0,BLACKOUT");
        var oldFrost = Mission.restore(easy.id, "3,EASY,1,1,100,100,0,0,0,1,0,0,FROST,WARDEN,0");
        require(oldBlackout.tile(2, 1) == '.' && !oldBlackout.arcActive()
                && oldFrost.tile(2, 1) == '.' && oldFrost.skin == Skin.WARDEN && oldFrost.arcActive(),
                "Older checkpoints resume with their original layout and arc timing");
    }

    private static int countTile(Mission run, char tile) {
        int count = 0;
        for (int y = 0; y < run.rows(); y++) {
            for (int x = 0; x < run.columns(); x++) {
                if (run.tile(x, y) == tile) count++;
            }
        }
        return count;
    }

    private static void checkCampaign() {
        var campaign = new Campaign();
        require(campaign.available(Mission.Scenario.RESCUE) && !campaign.available(Mission.Scenario.BLACKOUT),
                "A new campaign has only the first stage available");
        require(!campaign.select(Skin.ENGINEER), "Locked skins cannot be equipped");
        require(campaign.clear(Mission.Scenario.RESCUE) && !campaign.clear(Mission.Scenario.RESCUE),
                "Completing the same stage twice does not duplicate rewards");
        require(campaign.available(Mission.Scenario.BLACKOUT) && campaign.select(Skin.ENGINEER),
                "Clearing the first stage unlocks the next stage and skin");

        var grid = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.GRID, Skin.ENGINEER);
        collect(grid, 5, 1);
        collect(grid, 5, 3);
        grid.craft();
        goTo(grid, 6, 5);
        require(grid.health == 82, "A live arc damages the suit");
        grid.tick();
        grid.tick();
        goTo(grid, 14, 3);
        grid.interact();
        require(grid.repaired && grid.health == 82, "Crossing inactive arcs preserves the suit");
        collect(grid, 15, 9);
        require(grid.status == Mission.Status.WON, "The power station has a complete escape route");

        var frost = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.FROST, Skin.WARDEN);
        collect(frost, 3, 1);
        collect(frost, 5, 4);
        collect(frost, 3, 7);
        frost.usePatch();
        require(frost.patches == 1, "An undamaged suit keeps its patch");
        goTo(frost, 5, 5);
        frost.tick();
        frost.tick();
        require(frost.health == 88, "Cold damages the suit every second");
        Mission restored = Mission.restore(frost.id, frost.checkpoint());
        require(restored.skin == Skin.WARDEN && restored.patches == 1 && restored.scenario == frost.scenario,
                "A checkpoint restores the stage, outfit and patch");
        restored.usePatch();
        require(restored.health == 100 && restored.patches == 0, "A patch can restore suit integrity");
        collect(restored, 12, 7);
        require(restored.oxygen == 100 && restored.tile(12, 7) == '.', "The oxygen station refills once");
        restored.craft();
        collect(restored, 15, 3);
        collect(restored, 1, 9);
        require(restored.status == Mission.Status.WON, "The freezer has a complete escape route");

        var dock = new Mission(Mission.Difficulty.EASY, Mission.Scenario.DOCK);
        collect(dock, 6, 1);
        collect(dock, 4, 7);
        collect(dock, 2, 9);
        dock.craft();
        dock.tick();
        dock.tick();
        collect(dock, 15, 3);
        collect(dock, 17, 9);
        require(dock.status == Mission.Status.RUNNING, "A powered escape pod still needs the navigation core");
        collect(dock, 17, 1);
        collect(dock, 17, 9);
        require(dock.status == Mission.Status.WON && dock.hasNavCore(), "The navigation core unlocks the final escape");
        campaign.mergeWins(java.util.List.of(new Database.SavedRun(dock.id, dock.difficulty.name(),
                dock.status.name(), dock.score(), dock.checkpoint(), "2026-11-15")));
        require(campaign.cleared() == 5 && campaign.select(Skin.VANGUARD),
                "A persisted campaign win can restore final stage rewards");
    }

    private static void collect(Mission run, int column, int row) {
        goTo(run, column, row);
        run.interact();
    }

    private static void goTo(Mission run, int column, int row) {
        Point start = new Point(run.x, run.y);
        Point end = new Point(column, row);
        var queue = new ArrayDeque<Point>();
        var previous = new HashMap<Point, Point>();
        queue.add(start);
        previous.put(start, null);
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty() && !previous.containsKey(end)) {
            Point cell = queue.removeFirst();
            for (int[] direction : directions) {
                Point next = new Point(cell.x + direction[0], cell.y + direction[1]);
                char tile = run.tile(next.x, next.y);
                if (tile == '#' || tile == 'L' || previous.containsKey(next)) continue;
                previous.put(next, cell);
                queue.add(next);
            }
        }
        require(previous.containsKey(end), "Unreachable in " + run.scenario + ": " + end);
        var path = new ArrayList<Point>();
        for (Point next = end; !next.equals(start); next = previous.get(next)) path.add(next);
        for (int index = path.size() - 1; index >= 0; index--) {
            Point next = path.get(index);
            run.move(next.x - run.x, next.y - run.y);
        }
        require(run.x == column && run.y == row && run.status == Mission.Status.RUNNING,
                "The player can traverse the route in " + run.scenario);
    }

    private static void checkBlackout() {
        var safe = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BLACKOUT);
        move(safe, 1, 0, 2);
        safe.interact();
        move(safe, -1, 0, 2);
        move(safe, 0, 1, 2);
        safe.move(1, 0);
        safe.interact();
        safe.craft();
        move(safe, 1, 0, 5);
        safe.move(1, 0);
        require(safe.x == 7 && safe.tile(8, 3) == 'L', "A locked door requires a keycard");

        Mission shortcut = Mission.restore(safe.id, safe.checkpoint());
        move(shortcut, 0, 1, 4);
        move(shortcut, 1, 0, 2);
        shortcut.tick();
        require(shortcut.x == 9 && shortcut.oxygen == 58, "The shortcut drains oxygen on entry and while inside");
        move(shortcut, 0, -1, 4);
        move(shortcut, 1, 0, 5);
        escapeBlackout(shortcut);

        move(safe, -1, 0, 6);
        move(safe, 0, 1, 6);
        move(safe, 1, 0, 3);
        safe.interact();
        safe = Mission.restore(safe.id, safe.checkpoint());
        require(safe.scenario == Mission.Scenario.BLACKOUT && safe.hasKeycard() && safe.tile(8, 3) == 'D',
                "The saved scenario retains the collected key and open door");
        move(safe, -1, 0, 3);
        move(safe, 0, -1, 6);
        move(safe, 1, 0, 13);
        require(safe.oxygen == 100, "The door route avoids the pressure leak");
        escapeBlackout(safe);
    }

    private static void escapeBlackout(Mission run) {
        run.interact();
        require(run.repaired, "Either route leads to the reactor");
        run.move(1, 0);
        move(run, 0, 1, 6);
        run.move(-1, 0);
        run.interact();
        require(run.status == Mission.Status.WON, "Either route allows escape");
    }

    private static void checkCoinsSkinShopBloodAndLang() throws IOException {
        // 1. Coins on every stage & auto-pickup + v7 checkpoint validation
        for (Mission.Scenario stage : Mission.Scenario.values()) {
            var run = new Mission(Mission.Difficulty.NORMAL, stage);
            int coinTiles = countTile(run, '$');
            require(coinTiles >= 4 && coinTiles == run.totalCoinTiles(),
                    "Every stage spawns collectible coin tiles ($) in " + stage);
        }
        var coinRun = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE);
        int cx = -1, cy = -1;
        outer:
        for (int y = 1; y < coinRun.rows() - 1; y++) {
            for (int x = 1; x < coinRun.columns() - 1; x++) {
                if (coinRun.tile(x, y) == '$') {
                    cx = x;
                    cy = y;
                    break outer;
                }
            }
        }
        require(cx > 0 && cy > 0, "Stage 1 contains a reachable coin tile");
        goTo(coinRun, cx, cy);
        require(coinRun.coins >= Mission.COIN_VALUE && coinRun.tile(cx, cy) == '.'
                && coinRun.lastCoinPickup != null,
                "Walking onto a $ tile auto-collects coins and triggers pickup FX");
        Mission restoredCoins = Mission.restore(coinRun.id, coinRun.checkpoint());
        require(restoredCoins.coins == coinRun.coins && restoredCoins.tile(cx, cy) == '.',
                "Checkpoint v7 preserves collected coins");

        // 2. Selective stage skins vs Coin shop skins + wallet persistence
        Path tempDir = Files.createTempDirectory("tramsao-shop-");
        try {
            Campaign shop = Campaign.local(tempDir, "buyer");
            require(shop.available(Skin.PILOT) && !shop.available(Skin.ENGINEER) && !shop.available(Skin.SCOUT),
                    "Starter profile owns only Pilot");
            shop.clear(Mission.Scenario.RESCUE);
            shop.clear(Mission.Scenario.BLACKOUT);
            require(shop.available(Skin.ENGINEER) && !shop.available(Skin.SCOUT) && !shop.available(Skin.WARDEN),
                    "Stage 1 unlocks Engineer; Stage 2 does not unlock Scout (coin shop skin)");
            shop.clear(Mission.Scenario.GRID);
            require(shop.available(Skin.WARDEN) && !shop.available(Skin.POLAR),
                    "Stage 3 unlocks Warden; Polar remains a coin shop skin");
            require(!shop.buy(Skin.SCOUT), "Cannot buy Scout with 0 coins");

            int banked = shop.bankCoins(coinRun);
            require(banked == coinRun.coins && shop.coins() == banked, "Banking run coins updates wallet");
            require(shop.bankCoins(coinRun) == 0, "Banking the same run UUID twice does not duplicate coins");

            shop.addCoins(Skin.SCOUT.price);
            int beforeBuy = shop.coins();
            require(shop.canBuy(Skin.SCOUT) && shop.buy(Skin.SCOUT), "Can buy Scout when holding enough coins");
            require(shop.available(Skin.SCOUT) && shop.coins() == beforeBuy - Skin.SCOUT.price,
                    "Buying Scout deducts coins and unlocks the skin");
            require(shop.select(Skin.SCOUT), "Purchased skin can be equipped");

            Campaign reloaded = Campaign.local(tempDir, "buyer");
            require(reloaded.coins() == shop.coins() && reloaded.available(Skin.SCOUT)
                    && reloaded.selected() == Skin.SCOUT,
                    "Coin balance and purchased skins persist across reloads");

            // 3. Language persistence & bilingual switching
            Path langFile = tempDir.resolve("lang.txt");
            Lang.init(langFile);
            Lang.set(Lang.Language.EN);
            require(Lang.isEn() && "Pilot".equals(Skin.PILOT.label())
                    && "Star Station Survival".equals(GameApp.Screen.MENU.title()),
                    "English language switches labels cleanly");
            Lang.resetInMemory();
            Lang.init(langFile);
            require(Lang.current() == Lang.Language.EN, "Language preference persists locally");
            Lang.set(Lang.Language.VI);
            require(!Lang.isEn() && "Phi công".equals(Skin.PILOT.label()),
                    "Switching back to Vietnamese restores Vietnamese labels");
            Lang.resetInMemory();
        } finally {
            try (var walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                        // Best-effort cleanup of temp directory.
                    }
                });
            }
        }

        // 4. Realistic blood splatter & hit effects on monster attack and spike trap
        var trapRun = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.LASER_MAZE);
        require(trapRun.bloodMarks.isEmpty() && trapRun.lastHit == null, "Fresh mission has no blood marks");
        goTo(trapRun, 3, 3); // Active spike trap '^' at t=0
        require(trapRun.lastHit != null && trapRun.lastHit.kind() == Mission.HitKind.TRAP
                && !trapRun.bloodMarks.isEmpty() && trapRun.bloodMarks.get(0).heavy(),
                "Stepping on an active spike trap triggers heavy blood splatter");

        var monsterRun = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BIOLAB);
        goTo(monsterRun, monsterRun.monsterX, monsterRun.monsterY);
        require(monsterRun.lastHit != null && monsterRun.lastHit.kind() == Mission.HitKind.MONSTER
                && !monsterRun.bloodMarks.isEmpty() && monsterRun.bloodMarks.get(0).heavy()
                && monsterRun.hasActiveFx(System.currentTimeMillis()),
                "Monster attack triggers heavy blood splatter and active hit FX");
    }

    private static void checkSfxEngine() throws Exception {
        for (Sfx.Cue cue : Sfx.Cue.values()) {
            short[] pcm = Sfx.sampleData(cue);
            require(pcm != null && pcm.length > 100, "Synthesized SFX clip generated for cue " + cue);
        }
        Sfx sfx = new Sfx(false);
        try {
            require(!sfx.isEnabled() && sfx.volume() == Sfx.DEFAULT_VOLUME && !sfx.isAudible(),
                    "SFX defaults to 75% volume");
            sfx.adjustVolume(-Sfx.VOLUME_STEP);
            require(!sfx.isEnabled() && sfx.volume() == 65,
                    "Lowering SFX volume while muted keeps it muted");
            sfx.adjustVolume(Sfx.VOLUME_STEP);
            require(sfx.isEnabled() && sfx.volume() == 75 && sfx.isAudible(),
                    "Raising SFX volume unmutes SFX");
            sfx.setVolume(200);
            require(sfx.volume() == Sfx.MAX_VOLUME, "SFX volume clamps at 100%");
            sfx.setVolume(-10);
            require(sfx.volume() == Sfx.MIN_VOLUME && !sfx.isAudible(), "SFX volume clamps at 0%");
            sfx.setEnabled(true);
            require(sfx.isEnabled() && sfx.volume() == Sfx.MAX_VOLUME,
                    "Re-enabling SFX from 0% restores last non-zero volume");
        } finally {
            sfx.close();
        }

        Path tempDir = Files.createTempDirectory("tramsao-sfx-");
        try {
            Path file = tempDir.resolve("sfx.txt");
            Sfx writer = new Sfx(true, file);
            try {
                writer.setVolume(55);
                writer.setEnabled(false);
            } finally {
                writer.close();
            }
            Sfx reader = new Sfx(true, file);
            try {
                require(reader.volume() == 55 && !reader.isEnabled(),
                        "SFX volume and enabled state persist locally");
            } finally {
                reader.close();
            }
        } finally {
            try (var walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException ignored) { }
                });
            }
        }
    }

    private static void checkEmpBoostAndV8Checkpoint() {
        // Facing direction & smooth movement tracking
        var moveRun = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE);
        require(moveRun.facingX == 1 && moveRun.facingY == 0 && moveRun.stepSequence == 0,
                "Mission starts facing right with zero steps");
        moveRun.move(0, -1); // wall bump still updates facing
        require(moveRun.facingX == 0 && moveRun.facingY == -1 && moveRun.stepSequence == 0,
                "Bumping a wall updates astronaut facing without stepping");
        moveRun.move(1, 0);
        require(moveRun.x == 2 && moveRun.prevX == 1 && moveRun.facingX == 1 && moveRun.stepSequence == 1
                && moveRun.lastMoveMs > 0, "Valid step updates previous tile, facing, and move timestamp");

        // Oxygen booster raises starting & max oxygen to 125% (110% on Hard)
        var boostNormal = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE, Skin.PILOT, 1, true);
        require(boostNormal.oxygen == 125 && boostNormal.maxOxygen() == 125 && boostNormal.empCharges == 1,
                "Oxygen booster sets Normal starting/max oxygen to 125% and grants EMP charge");
        var boostHard = new Mission(Mission.Difficulty.HARD, Mission.Scenario.RESCUE, Skin.PILOT, 0, true);
        require(boostHard.oxygen == 110 && boostHard.maxOxygen() == 125,
                "Oxygen booster adds +25% oxygen on Hard difficulty");

        // EMP pulse freezes patrol drone and parasite monster for 4 ticks and prevents collision damage
        var empRun = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BIOLAB, Skin.OMEGA_PHANTOM, 1, true);
        int droneXBefore = empRun.droneX();
        int droneYBefore = empRun.droneY();
        int monsterXBefore = empRun.monsterX;
        int monsterYBefore = empRun.monsterY;
        empRun.useEmp();
        require(empRun.empCharges == 0 && empRun.empStunTicks == Mission.EMP_STUN_DURATION && empRun.isEmpStunned()
                && empRun.lastActionFx != null && empRun.lastActionFx.kind() == Mission.ActionKind.EMP,
                "Using EMP consumes 1 charge, stuns enemies for 4 ticks, and triggers EMP ActionFx");
        for (int i = 0; i < 2; i++) empRun.tick();
        require(empRun.droneX() == droneXBefore && empRun.droneY() == droneYBefore
                && empRun.monsterX == monsterXBefore && empRun.monsterY == monsterYBefore
                && empRun.empStunTicks == 2,
                "EMP stun freezes both drone patrol and parasite movement");

        // Walking onto stunned monster tile deals no damage
        int hpBeforeWalk = empRun.health;
        goTo(empRun, empRun.monsterX, empRun.monsterY);
        require(empRun.health == hpBeforeWalk && empRun.monsterHits == 0,
                "Astronaut can safely cross stunned parasite tile while EMP is active");

        // v8 checkpoint roundtrip and anti-tamper validation
        String cp = empRun.checkpoint();
        require(cp.startsWith("8,"), "Gear-equipped mission serializes as v8 checkpoint");
        Mission restored = Mission.restore(empRun.id, cp);
        require(restored.checkpoint().equals(cp) && restored.oxygenBoost && restored.maxOxygen() == 125
                && restored.empStunTicks == empRun.empStunTicks && restored.droneX() == droneXBefore,
                "v8 checkpoint preserves EMP stun, drone freeze offset, and oxygen boost");
        rejectCheckpoint(empRun, 22, "4", "v8 checkpoint rejects EMP charges above max (3)");
        rejectCheckpoint(empRun, 23, "9", "v8 checkpoint rejects invalid EMP stun ticks");
        rejectCheckpoint(empRun, 24, "2", "v8 checkpoint rejects invalid oxygen boost flag");
        rejectCheckpoint(empRun, 25, Integer.toString(empRun.seconds + 5),
                "v8 checkpoint rejects drone pause ticks exceeding elapsed seconds");
    }

    private static void checkGearShopAndProgressSync() throws Exception {
        Path tempDir = Files.createTempDirectory("tramsao-gear-sync-");
        try {
            Campaign local = Campaign.local(tempDir, "hero");
            local.addCoins(100);
            require(local.canBuyEmp() && local.buyEmp() && local.empStock() == 1 && local.coins() == 75,
                    "Buying EMP pulse deducts 25 coins and adds 1 stock");
            require(local.canBuyOxygenBoost() && local.buyOxygenBoost()
                    && local.oxygenBoostStock() == 1 && local.coins() == 55,
                    "Buying Oxygen Booster deducts 20 coins and adds 1 stock");

            // Reload from disk verifies gear.txt persistence
            Campaign reloaded = Campaign.local(tempDir, "hero");
            require(reloaded.empStock() == 1 && reloaded.oxygenBoostStock() == 1 && reloaded.coins() == 55,
                    "Tactical gear stock persists locally across restarts");
            require(reloaded.consumeEmpForMission() && reloaded.empStock() == 0
                    && reloaded.consumeOxygenBoostForMission() && reloaded.oxygenBoostStock() == 0,
                    "Consuming mission gear decrements stock cleanly");

            // Cloud SQL ProgressSnapshot export & merge roundtrip
            local.clear(Mission.Scenario.RESCUE);
            local.clear(Mission.Scenario.BLACKOUT);
            local.addCoins(100);
            require(local.buy(Skin.SCOUT), "Bought Scout skin before exporting progress");
            local.select(Skin.SCOUT);
            Database.ProgressSnapshot exported = local.exportProgress();

            Campaign freshMachine = Campaign.local(tempDir, "hero-sync");
            freshMachine.mergeProgress(exported);
            require(freshMachine.cleared() == 2 && freshMachine.coins() == local.coins()
                    && freshMachine.available(Skin.SCOUT) && freshMachine.selected() == Skin.SCOUT
                    && freshMachine.empStock() == local.empStock()
                    && freshMachine.oxygenBoostStock() == local.oxygenBoostStock(),
                    "Merging SQL ProgressSnapshot restores stages, coins, skins, and gear on a new machine");
        } finally {
            try (var walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException ignored) { }
                });
            }
        }
    }

    private static void checkAnimatedMapAndCharacterPaint() {
        var nexus = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.NEXUS, Skin.OMEGA_PHANTOM, 1, true);
        nexus.useEmp();
        StationMap normalMap = new StationMap(nexus, true, false);
        StationMap fogMap = new StationMap(nexus, false, true);
        normalMap.showToast("Xung EMP kích hoạt", "Drone & Quái vật bị choáng 4 giây", Theme.ACCENT);
        require(normalMap.hasActiveToast(System.currentTimeMillis()), "StationMap tracks active Toast overlay");
        for (StationMap canvas : List.of(normalMap, fogMap)) {
            canvas.setSize(760, 520);
            BufferedImage img = new BufferedImage(760, 520, BufferedImage.TYPE_INT_RGB);
            var g = img.createGraphics();
            canvas.paint(g);
            g.dispose();
        }
        // Paint all 12 skins across all 4 facing directions + walking + lowVital without errors
        BufferedImage spriteSheet = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        var sg = spriteSheet.createGraphics();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (Skin skin : Skin.values()) {
            for (int[] dir : dirs) {
                skin.paint(sg, 16, 16, 64, 123456L, dir[0], dir[1], 0.45, true);
            }
        }
        sg.dispose();
    }

    private static void checkWindow(Path output) {
        GameApp app = new GameApp();
        try {
            app.open(GameApp.Screen.MENU);
            JFrame menu = visibleFrame();
            require(button(menu, "Nhạc: Tắt") == null && button(menu, "−") == null && button(menu, "+") == null,
                    "Dashboard header no longer shows volume controls");
            require(button(menu, "Hướng dẫn chơi") == null && button(menu, "Nhật ký trạm") == null
                    && button(menu, "Bảng xếp hạng") == null,
                    "Compact dashboard moves Guide, Logs, and Leaderboard into Settings");

            capture(menu, output.resolve("menu.png"));
            button(menu, "Cài đặt").doClick();
            JFrame settings = visibleFrame();
            require(button(settings, "Giảm âm (−)") != null && button(settings, "Tăng âm (+)") != null
                    && labelContaining(settings, "Âm lượng nhạc nền: 70%") != null,
                    "Settings screen exposes dedicated volume down/up buttons and percentage");
            button(settings, "Tăng âm (+)").doClick();
            require(labelContaining(settings, "Âm lượng nhạc nền: 80%") != null,
                    "Clicking Tăng âm (+) updates volume percentage in Settings");
            button(settings, "Giảm âm (−)").doClick();
            require(labelContaining(settings, "Âm lượng nhạc nền: 70%") != null,
                    "Clicking Giảm âm (−) updates volume percentage in Settings");
            require(button(settings, "Giảm SFX") != null && button(settings, "Tăng SFX") != null
                    && labelContaining(settings, "Âm lượng hiệu ứng (SFX): 75%") != null,
                    "Settings exposes SFX volume controls");
            button(settings, "Tăng SFX").doClick();
            require(labelContaining(settings, "Âm lượng hiệu ứng (SFX): 85%") != null,
                    "Clicking Tăng SFX updates SFX volume percentage");
            button(settings, "Giảm SFX").doClick();
            require(checkBoxContaining(settings, "Fog of War") != null,
                    "Settings exposes Flashlight / Fog of War display toggle");
            require(button(settings, "Tiếng Việt") != null && button(settings, "English") != null,
                    "Settings exposes Vietnamese and English language options");
            capture(settings, output.resolve("settings.png"));

            // Test Leaderboard filter controls from Settings
            button(settings, "Bảng xếp hạng").doClick();
            JFrame rank = visibleFrame();
            require(rank.getTitle().contains("Bảng xếp hạng")
                    && button(rank, "Lọc bảng xếp hạng") != null
                    && countComboBoxes(rank) == 2,
                    "Leaderboard exposes stage and difficulty filter dropdowns");
            capture(rank, output.resolve("leaderboard.png"));
            button(rank, "Quay lại").doClick();
            settings = visibleFrame();
            require(settings.getTitle().contains("Cài đặt"), "Back from Leaderboard returns to Settings");

            // Test Guide, Logs, Leaderboard from Settings and verify Back returns to Settings
            button(settings, "Hướng dẫn chơi").doClick();
            JFrame guide = visibleFrame();
            require(guide.getTitle().contains("Hướng dẫn chơi"), "Guide is accessible from Settings");
            capture(guide, output.resolve("guide.png"));
            button(guide, "Quay lại").doClick();
            settings = visibleFrame();
            require(settings.getTitle().contains("Cài đặt"), "Back from Guide returns to Settings");

            button(settings, "Nhật ký trạm").doClick();
            JFrame logs = visibleFrame();
            require(logs.getTitle().contains("Nhật ký trạm")
                    && labelContaining(logs, "Đã giải mã 1/" + StationLog.values().length) != null,
                    "Station logs screen is accessible from Settings and starts with 1 log");
            capture(logs, output.resolve("logs.png"));
            button(logs, "Quay lại").doClick();
            settings = visibleFrame();
            require(settings.getTitle().contains("Cài đặt"), "Back from Logs returns to Settings");

            // Test live English language switch and switch back to Vietnamese
            button(settings, "English").doClick();
            settings = visibleFrame();
            require(settings.getTitle().contains("Settings") && button(settings, "How to Play") != null
                    && button(settings, "Back") != null,
                    "Switching to English updates Settings UI immediately");
            button(settings, "Back").doClick();
            menu = visibleFrame();
            require(menu.getTitle().contains("Star Station Survival") && button(menu, "Start Mission") != null
                    && button(menu, "Armory & Shop") != null,
                    "Dashboard updates cleanly to English");
            button(menu, "Settings").doClick();
            settings = visibleFrame();
            button(settings, "Tiếng Việt").doClick();
            settings = visibleFrame();
            require(settings.getTitle().contains("Cài đặt") && button(settings, "Quay lại") != null,
                    "Switching back to Vietnamese restores Vietnamese UI");
            button(settings, "Quay lại").doClick();
            menu = visibleFrame();

            button(menu, "Kho trang phục").doClick();
            JFrame armory = visibleFrame();
            require(button(armory, "Đang mặc") != null && button(armory, "Mua · 40 Coin") != null
                    && !button(armory, "Mua · 40 Coin").isEnabled()
                    && !button(armory, "Đang khóa").isEnabled()
                    && buttonContaining(armory, "Mua Xung EMP") != null
                    && buttonContaining(armory, "Mua Pin Oxy +25%") != null,
                    "Armory shows equipped, stage-locked, coin-shop skins, and tactical gear shop");
            button(armory, "Cao cấp (6)").doClick();
            armory = visibleFrame();
            require(button(armory, "Mua · 120 Coin") != null,
                    "Premium skin filter displays coin-purchasable premium skins");
            button(armory, "Tất cả (12)").doClick();
            armory = visibleFrame();
            capture(armory, output.resolve("armory.png"));
            button(armory, "Quay lại").doClick();
            menu = visibleFrame();

            button(menu, "Thành tích").doClick();
            JFrame achievements = visibleFrame();
            require(achievements.getTitle().contains("Thành tích")
                    && labelByAccessibleName(achievements, "Tín hiệu đầu tiên · Chưa đạt") != null
                    && labelByAccessibleName(achievements, "Thành tựu ẩn · Chưa đạt") != null,
                    "Achievements screen is accessible from menu and masks hidden achievements");
            button(achievements, "Ẩn (6)").doClick();
            achievements = visibleFrame();
            require(labelByAccessibleName(achievements, "Thành tựu ẩn · Chưa đạt") != null,
                    "Hidden tier filter displays hidden quests");
            button(achievements, "Tất cả (46)").doClick();
            achievements = visibleFrame();
            capture(achievements, output.resolve("achievements.png"));
            button(achievements, "Quay lại").doClick();
            menu = visibleFrame();

            button(menu, "Bắt đầu nhiệm vụ").doClick();
            JFrame campaign = visibleFrame();
            stagePicker(campaign).setSelectedIndex(3);
            boolean sqlConfigured = new Database().configured();
            require(!button(campaign, "Thường  ·  -2%").isEnabled()
                    && button(campaign, "Đăng nhập để mở màn 4–10").isVisible() == sqlConfigured,
                    "Stage 4 is locked until cleared (and gated behind sign-in only when SQL Server is configured)");
            stagePicker(campaign).setSelectedIndex(0);
            capture(campaign, output.resolve("campaign.png"));
            button(visibleFrame(), "Thường  ·  -2%").doClick();
            JFrame play = visibleFrame();
            require(labelContaining(play, "Coin: 0") != null
                    && buttonContaining(play, "Xung EMP (0)") != null,
                    "Gameplay HUD displays run coin counter and EMP pulse button");
            capture(play, output.resolve("gameplay.png"));
            // Also export showcase renders of Nexus (monster + drone + EMP + Toast) & Fog of War
            var showcaseMission = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.NEXUS,
                    Skin.OMEGA_PHANTOM, 1, true);
            showcaseMission.useEmp();
            StationMap nexusCanvas = new StationMap(showcaseMission, true, false);
            nexusCanvas.showToast("Xung EMP kích hoạt", "Drone & Quái vật bị vô hiệu hóa 4 giây", Theme.ACCENT);
            renderComponentPng(nexusCanvas, 820, 560, output.resolve("gameplay-nexus.png"));
            StationMap fogCanvas = new StationMap(showcaseMission, false, true);
            renderComponentPng(fogCanvas, 820, 560, output.resolve("gameplay-fog.png"));
            JComponent board = (JComponent) play.getContentPane().getComponent(1);
            fire(board, "D");
            fire(board, "RIGHT");
            fire(board, "D");
            var gather = button(play, "Nhặt hợp kim  [E]");
            require(gather != null && gather.isEnabled(), "The dashboard shows only the current action");
            gather.doClick();
            fire(board, "I");
            JFrame inventory = visibleFrame();
            require(inventory.getTitle().contains("Túi đồ"), "Inventory opens in its own JFrame");
            require(itemLabel(inventory, "Hợp kim, số lượng 1") != null &&
                    itemLabel(inventory, "Bình oxy, số lượng 0") == null,
                    "Inventory shows an icon with the collected item count");
            button(inventory, "Quay lại").doClick();
            button(visibleFrame(), "Tạm dừng  [Esc]").doClick();
            button(visibleFrame(), "Bản đồ").doClick();
            button(visibleFrame(), "Quay lại").doClick();
            require(button(visibleFrame(), "Tiếp tục") != null, "Tools opened while paused return to Pause");
            button(visibleFrame(), "Tiếp tục").doClick();
            button(visibleFrame(), "Tạm dừng  [Esc]").doClick();
            button(visibleFrame(), "Về menu chính").doClick();
            button(visibleFrame(), "Tiếp tục nhiệm vụ").doClick();
            playKeys("DDSSSSAE");
            var craft = button(visibleFrame(), "Chế tạo bộ sửa chữa  [E]");
            require(craft != null && craft.isEnabled(), "Crafting is available directly on the map");
            craft.doClick();
            playKeys("DWWDDDSSDDDWWESSSSE");
            JFrame result = visibleFrame();
            require(button(result, "Chọn màn tiếp theo") != null, "A real win grants a campaign reward");
            button(result, "Quay lại").doClick();
            button(visibleFrame(), "Thành tích").doClick();
            achievements = visibleFrame();
            require(labelByAccessibleName(achievements, "Tín hiệu đầu tiên · Đã mở khóa") != null,
                    "Winning updates achievements screen");
            capture(achievements, output.resolve("achievements.png"));
            button(achievements, "Quay lại").doClick();
            button(visibleFrame(), "Cài đặt").doClick();
            button(visibleFrame(), "Nhật ký trạm").doClick();
            logs = visibleFrame();
            require(labelContaining(logs, "Đã giải mã 2/" + StationLog.values().length) != null,
                    "Winning stage 1 unlocks the next station log");
            capture(logs, output.resolve("logs.png"));
            button(logs, "Quay lại").doClick();
            button(visibleFrame(), "Quay lại").doClick();
            button(visibleFrame(), "Kho trang phục").doClick();
            JButton equip = button(visibleFrame(), "Trang bị");
            require(equip != null && equip.isEnabled(), "The unlocked outfit (Engineer) is available to equip");
            equip.doClick();
            capture(visibleFrame(), output.resolve("armory.png"));
            button(visibleFrame(), "Quay lại").doClick();
            button(visibleFrame(), "Bắt đầu nhiệm vụ").doClick();
            require(stagePicker(visibleFrame()).getSelectedIndex() == 1, "The next stage is preselected after a win");
            capture(visibleFrame(), output.resolve("campaign.png"));
            button(visibleFrame(), "Khó  ·  -3%").doClick();
            capture(visibleFrame(), output.resolve("gameplay.png"));
            playKeys("SSSSSSDEASSDDDEI");
            inventory = visibleFrame();
            require(itemLabel(inventory, "Bình oxy, số lượng 1") != null &&
                    itemLabel(inventory, "Thẻ mở cửa, số lượng 1") != null,
                    "Different collected items have separate icons");
            capture(inventory, output.resolve("inventory.png"));
            button(inventory, "Dùng bình oxy").doClick();
            require(itemLabel(inventory, "Bình oxy, số lượng 1") == null &&
                    itemLabel(inventory, "Thẻ mở cửa, số lượng 1") != null,
                    "Using the last tank removes only its inventory icon");
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        } finally {
            app.closeAudio();
            for (var window : JFrame.getWindows()) window.dispose();
        }
    }

    private static void playKeys(String keys) {
        JComponent board = (JComponent) visibleFrame().getContentPane().getComponent(1);
        for (int i = 0; i < keys.length(); i++) fire(board, String.valueOf(keys.charAt(i)));
    }

    private static void fire(JComponent target, String key) {
        var action = target.getActionMap().get(key);
        require(action != null, "Missing binding: " + key);
        action.actionPerformed(new ActionEvent(target, ActionEvent.ACTION_PERFORMED, key));
    }

    private static void capture(JFrame frame, Path path) throws java.io.IOException {
        var panel = frame.getContentPane();
        var image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        panel.printAll(graphics);
        graphics.dispose();
        ImageIO.write(image, "png", path.toFile());
    }

    private static JFrame visibleFrame() {
        for (var window : JFrame.getWindows()) {
            if (window instanceof JFrame frame && frame.isShowing()) return frame;
        }
        throw new AssertionError("No visible game frame");
    }

    private static JButton button(Container parent, String caption) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton button && caption.equals(button.getText())) return button;
            if (child instanceof Container container) {
                JButton found = button(container, caption);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JButton buttonContaining(Container parent, String fragment) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton button && button.getText() != null
                    && button.getText().contains(fragment)) return button;
            if (child instanceof Container container) {
                JButton found = buttonContaining(container, fragment);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JCheckBox checkBoxContaining(Container parent, String fragment) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JCheckBox box && box.getText() != null
                    && box.getText().contains(fragment)) return box;
            if (child instanceof Container container) {
                JCheckBox found = checkBoxContaining(container, fragment);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countComboBoxes(Container parent) {
        int count = 0;
        for (Component child : parent.getComponents()) {
            if (child instanceof JComboBox<?>) count++;
            if (child instanceof Container container) count += countComboBoxes(container);
        }
        return count;
    }

    private static void renderComponentPng(JComponent component, int width, int height, Path path)
            throws IOException {
        component.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        component.paint(g);
        g.dispose();
        ImageIO.write(image, "png", path.toFile());
    }

    private static JLabel itemLabel(Container parent, String accessibleName) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel label && label.getIcon() != null &&
                    accessibleName.equals(label.getAccessibleContext().getAccessibleName())) return label;
            if (child instanceof Container container) {
                JLabel found = itemLabel(container, accessibleName);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JLabel labelByAccessibleName(Container parent, String accessibleName) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel label &&
                    accessibleName.equals(label.getAccessibleContext().getAccessibleName())) return label;
            if (child instanceof Container container) {
                JLabel found = labelByAccessibleName(container, accessibleName);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JLabel labelContaining(Container parent, String fragment) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel label && label.getText() != null && label.getText().contains(fragment)) {
                return label;
            }
            if (child instanceof Container container) {
                JLabel found = labelContaining(container, fragment);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JList<?> stagePicker(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JList<?> list) return list;
            if (child instanceof Container container) {
                JList<?> found = stagePicker(container);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void move(Mission run, int dx, int dy, int steps) {
        for (int i = 0; i < steps; i++) run.move(dx, dy);
    }

    private static void rejectCheckpoint(Mission run, int field, String value, String message) {
        String[] fields = run.checkpoint().split(",");
        fields[field] = value;
        try {
            Mission.restore(run.id, String.join(",", fields));
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(message);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
