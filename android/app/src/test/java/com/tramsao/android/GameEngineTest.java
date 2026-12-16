package com.tramsao.android;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

public final class GameEngineTest {

    @Before
    public void setUp() {
        Lang.resetInMemory();
    }

    @Test
    public void allTenStagesAndThreeDifficultiesInitializeCleanly() {
        assertEquals(10, Mission.Scenario.values().length);
        assertEquals(3, Mission.Difficulty.values().length);
        for (Mission.Scenario stage : Mission.Scenario.values()) {
            for (Mission.Difficulty diff : Mission.Difficulty.values()) {
                Mission m = new Mission(diff, stage, Skin.PILOT, 1, true);
                assertEquals(Mission.Status.RUNNING, m.status);
                assertEquals(1, m.x);
                assertEquals(1, m.y);
                assertTrue(m.columns() >= 15);
                assertTrue(m.rows() >= 9);
                assertEquals(diff == Mission.Difficulty.HARD ? 110 : 125, m.oxygen);
                assertEquals(125, m.maxOxygen());
                assertEquals(1, m.empCharges);
            }
        }
    }

    @Test
    public void fullStageOneGameplayLoopAndCheckpointRestore() {
        Mission m = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE, Skin.PILOT);
        assertEquals(100, m.oxygen);
        assertEquals(100, m.health);

        // Move right to first alloy M at (4, 1)
        m.move(1, 0);
        m.move(1, 0);
        m.move(1, 0);
        assertEquals(4, m.x);
        assertEquals(1, m.y);
        assertEquals('M', m.tile(4, 1));
        m.interact();
        assertEquals(1, m.scrap);

        // Checkpoint & restore roundtrip
        String cp = m.checkpoint();
        Mission restored = Mission.restore(m.id, cp);
        assertEquals(m.x, restored.x);
        assertEquals(m.y, restored.y);
        assertEquals(1, restored.scrap);
        assertEquals(m.oxygen, restored.oxygen);

        // Gather second alloy M at (5, 5): move down/right along open corridor
        restored.move(1, 0); // (5,1)
        restored.move(0, 1); // (5,2)
        restored.move(0, 1); // (5,3)
        restored.move(0, 1); // (5,4)
        restored.move(0, 1); // (5,5)
        assertEquals('M', restored.tile(5, 5));
        restored.interact();
        assertEquals(2, restored.scrap);

        // Craft repair kit
        restored.interact();
        assertEquals(0, restored.scrap);
        assertEquals(1, restored.kits);

        // Travel to Reactor R at (12, 3) via door D at (7, 3)
        restored.move(0, -1); // (5,4)
        restored.move(0, -1); // (5,3)
        restored.move(1, 0);  // (6,3)
        restored.move(1, 0);  // (7,3) door D
        restored.move(1, 0);  // (8,3)
        restored.move(1, 0);  // (9,3)
        restored.move(0, 1);  // (9,4)
        restored.move(0, 1);  // (9,5)
        restored.move(1, 0);  // (10,5)
        restored.move(1, 0);  // (11,5)
        restored.move(1, 0);  // (12,5)
        restored.move(0, -1); // (12,4)
        restored.move(0, -1); // (12,3) Reactor R
        assertEquals('R', restored.tile(12, 3));
        restored.interact();
        assertTrue(restored.repaired);
        assertEquals(0, restored.kits);

        // Travel to Escape Pod E at (12, 7)
        restored.move(0, 1);  // (12,4)
        restored.move(0, 1);  // (12,5)
        restored.move(1, 0);  // (13,5)
        restored.move(0, 1);  // (13,6)
        restored.move(0, 1);  // (13,7)
        restored.move(-1, 0); // (12,7) Escape Pod E
        assertEquals('E', restored.tile(12, 7));
        restored.interact();
        assertEquals(Mission.Status.WON, restored.status);
        assertTrue(restored.score() > 2000);
    }

    @Test
    public void empStunsDroneAndMonsterAndTacticalGearWorks() {
        Mission m = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BIOLAB, Skin.BIOMED, 2, false);
        assertTrue(m.hasDrone());
        assertTrue(m.hasMonster());
        int startDroneX = m.droneX();
        int startDroneY = m.droneY();

        m.useEmp();
        assertEquals(1, m.empCharges);
        assertTrue(m.isEmpStunned());
        assertEquals(Mission.EMP_STUN_DURATION, m.empStunTicks);

        // Drone stays frozen during EMP tick
        m.tick();
        assertEquals(startDroneX, m.droneX());
        assertEquals(startDroneY, m.droneY());
        assertEquals(Mission.EMP_STUN_DURATION - 1, m.empStunTicks);

        // Checkpoint v8 preserves EMP & pause ticks
        String cp = m.checkpoint();
        Mission restored = Mission.restore(m.id, cp);
        assertEquals(m.empCharges, restored.empCharges);
        assertEquals(m.empStunTicks, restored.empStunTicks);
        assertEquals(startDroneX, restored.droneX());
    }

    @Test
    public void oxygenDepletionLeadsToLoss() {
        Mission m = new Mission(Mission.Difficulty.HARD, Mission.Scenario.RESCUE, Skin.PILOT);
        int ticks = 0;
        while (m.status == Mission.Status.RUNNING && ticks < 200) {
            m.tick();
            ticks++;
        }
        assertEquals(Mission.Status.LOST, m.status);
        assertEquals(0, m.health);
        assertEquals(0, m.score());
    }

    @Test
    public void campaignShopPersistenceAchievementsAndLogs() throws Exception {
        File tmpDir = Files.createTempDirectory("tramsao-android-test").toFile();
        Campaign c = Campaign.local(tmpDir, "tester");
        assertTrue(c.writable());
        assertEquals(0, c.cleared());
        assertEquals(Skin.PILOT, c.selected());

        // Guest limit check
        assertTrue(c.available(Mission.Scenario.RESCUE, false));
        assertTrue(c.guestLocked(Mission.Scenario.FROST, false));
        assertFalse(c.guestLocked(Mission.Scenario.FROST, true));

        // Add coins, buy gear & skin
        c.addCoins(200);
        assertTrue(c.buyEmp());
        assertTrue(c.buyOxygenBoost());
        assertEquals(1, c.empStock());
        assertEquals(1, c.oxygenBoostStock());
        assertTrue(c.buy(Skin.SCOUT));
        assertTrue(c.select(Skin.SCOUT));

        // Clear stage 1 and unlock Engineer + achievements + logs
        Mission win = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE, Skin.SCOUT);
        win.status = Mission.Status.WON;
        assertTrue(c.clear(Mission.Scenario.RESCUE));
        List<Achievement> unlocked = c.recordWin(win);
        assertTrue(unlocked.contains(Achievement.FIRST_ESCAPE));
        assertTrue(c.available(Skin.ENGINEER));
        assertTrue(StationLog.INCIDENT.unlocked(c));
        assertTrue(StationLog.REACTOR.unlocked(c));
        assertEquals(46, Achievement.values().length);
        assertEquals(12, Skin.values().length);
        assertEquals(12, StationLog.values().length);

        // Reload from disk verifies persistence
        Campaign reloaded = Campaign.local(tmpDir, "tester");
        assertEquals(1, reloaded.cleared());
        assertEquals(Skin.SCOUT, reloaded.selected());
        assertEquals(1, reloaded.empStock());
        assertEquals(1, reloaded.oxygenBoostStock());
        assertTrue(reloaded.unlocked(Achievement.FIRST_ESCAPE));
    }

    @Test
    public void bilingualAndSfxSynthesizerSanity() {
        Lang.setForTest(Lang.Language.VI);
        assertEquals("Tín hiệu cuối", Mission.Scenario.RESCUE.label());
        Lang.setForTest(Lang.Language.EN);
        assertEquals("Last Signal", Mission.Scenario.RESCUE.label());

        for (AndroidSfx.Cue cue : AndroidSfx.Cue.values()) {
            short[] pcm = AndroidSfx.sampleData(cue);
            assertNotNull("Missing PCM for " + cue, pcm);
            assertTrue("Empty PCM for " + cue, pcm.length > 100);
        }
    }

    @Test
    public void sideQuestKeycardLaserAndPortalMechanicsWork() {
        // Side quest X on Stage 1 at (1, 7)
        Mission s1 = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.RESCUE, Skin.PILOT);
        assertTrue(s1.hasSideQuest());
        assertFalse(s1.sideQuestDone());
        assertEquals('X', s1.tile(1, 7));

        // Keycard K unlocks door L on Stage 2
        Mission s2 = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.BLACKOUT, Skin.PILOT);
        assertEquals('L', s2.tile(8, 3));
        assertFalse(s2.hasKeycard());
        // Walk to K at (4, 9)
        s2.x = 4;
        s2.y = 9;
        assertEquals('K', s2.tile(4, 9));
        s2.interact();
        assertTrue(s2.hasKeycard());
        assertEquals('D', s2.tile(8, 3));

        // Laser switch U disables F on Stage 7
        Mission s7 = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.LASER_MAZE, Skin.CYBER_PRISM);
        assertTrue(s7.hasLaserSwitch());
        assertFalse(s7.lasersOff());
        assertEquals('F', s7.tile(13, 3));
        s7.x = 11;
        s7.y = 1;
        assertEquals('U', s7.tile(11, 1));
        s7.interact();
        assertTrue(s7.lasersOff());
        assertEquals('.', s7.tile(13, 3));

        // Quantum portals 1 <-> 2 on Stage 9
        Mission s9 = new Mission(Mission.Difficulty.NORMAL, Mission.Scenario.QUANTUM_VAULT, Skin.VOID_WALKER);
        assertTrue(s9.hasPortals());
        s9.x = 6;
        s9.y = 9;
        assertEquals('1', s9.tile(6, 9));
        s9.interact();
        assertEquals(1, s9.teleports);
        assertEquals('2', s9.tile(s9.x, s9.y));
        s9.interact();
        assertEquals(2, s9.teleports);
        assertEquals(6, s9.x);
        assertEquals(9, s9.y);
    }

    @Test
    public void tankPatchRefillAndCheckpointValidation() {
        Mission m = new Mission(Mission.Difficulty.EASY, Mission.Scenario.RESCUE, Skin.PILOT);
        // Entrance on Easy has refill station B at (2, 1)
        assertEquals('B', m.tile(2, 1));
        m.oxygen = 50;
        m.move(1, 0);
        m.interact();
        assertEquals(100, m.oxygen);
        assertTrue(m.usedRefill());

        // Use tank and patch
        m.tanks = 1;
        m.patches = 1;
        m.oxygen = 40;
        m.health = 50;
        m.useTank();
        m.usePatch();
        assertEquals(90, m.oxygen);
        assertEquals(85, m.health);
        assertEquals(0, m.tanks);
        assertEquals(0, m.patches);

        // Tampered checkpoint must be rejected
        try {
            Mission.restore(m.id, "99,NORMAL,1,1,100,100,0,0,0,0,0,0");
            fail("Expected IllegalArgumentException for invalid checkpoint");
        } catch (IllegalArgumentException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    @Test
    public void soundtrackTitlesExistForAllTracks() {
        assertFalse(AndroidSoundtrack.title("menu.mid").isEmpty());
        for (Mission.Scenario s : Mission.Scenario.values()) {
            assertFalse("Missing title for " + s.music, AndroidSoundtrack.title(s.music).isEmpty());
        }
    }
}
