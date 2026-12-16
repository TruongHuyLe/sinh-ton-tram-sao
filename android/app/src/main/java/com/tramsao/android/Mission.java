package com.tramsao.android;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Mission {
    public static final int COIN_VALUE = 10;
    public static final int SIDE_COIN_BONUS = 20;
    public static final int EMP_STUN_DURATION = 4;
    public static final int OXYGEN_BOOST_BONUS = 25;
    private static final int MAX_BLOOD_MARKS = 64;

    public enum HitKind { NONE, MONSTER, TRAP, DRONE, HAZARD, OXYGEN }

    public enum ActionKind { GATHER, CRAFT, REPAIR, WARP, EMP, HEAL, REFILL, LASER_OFF, CACHE }

    public static final class BloodMark {
        public final int tileX;
        public final int tileY;
        public final double offsetX;
        public final double offsetY;
        public final double radius;
        public final int droplets;
        public final long seed;
        public final boolean heavy;

        public BloodMark(int tileX, int tileY, double offsetX, double offsetY, double radius,
                int droplets, long seed, boolean heavy) {
            this.tileX = tileX;
            this.tileY = tileY;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.radius = radius;
            this.droplets = droplets;
            this.seed = seed;
            this.heavy = heavy;
        }
    }

    public static final class HitEvent {
        public final int sequence;
        public final int tileX;
        public final int tileY;
        public final int amount;
        public final HitKind kind;
        public final long timeMs;

        public HitEvent(int sequence, int tileX, int tileY, int amount, HitKind kind, long timeMs) {
            this.sequence = sequence;
            this.tileX = tileX;
            this.tileY = tileY;
            this.amount = amount;
            this.kind = kind;
            this.timeMs = timeMs;
        }
    }

    public static final class CoinPickup {
        public final int sequence;
        public final int tileX;
        public final int tileY;
        public final int amount;
        public final long timeMs;

        public CoinPickup(int sequence, int tileX, int tileY, int amount, long timeMs) {
            this.sequence = sequence;
            this.tileX = tileX;
            this.tileY = tileY;
            this.amount = amount;
            this.timeMs = timeMs;
        }
    }

    public static final class ActionFx {
        public final int sequence;
        public final int tileX;
        public final int tileY;
        public final ActionKind kind;
        public final long timeMs;

        public ActionFx(int sequence, int tileX, int tileY, ActionKind kind, long timeMs) {
            this.sequence = sequence;
            this.tileX = tileX;
            this.tileY = tileY;
            this.kind = kind;
            this.timeMs = timeMs;
        }
    }

    public enum Difficulty {
        EASY("Dễ", "Easy", 1,
                "Có trạm oxy ở lối vào. Hư hại nhẹ, hồ quang ngắn và quái chậm hơn.",
                "Adds an oxygen station at the entrance. Lighter damage, shorter arcs, slower monsters."),
        NORMAL("Thường", "Normal", 2,
                "Đầy oxy và độ bền. Dùng vật tư và lối đi tiêu chuẩn.",
                "Full oxygen and suit integrity. Standard supplies and sector layout."),
        HARD("Khó", "Hard", 3,
                "85% oxy và 80% độ bền. Thêm ô rò khí, ít vật tư oxy và bẫy gắt hơn.",
                "85% oxygen & 80% suit. Extra leaks, fewer oxygen tanks, and harsher traps.");

        private final String labelVi;
        private final String labelEn;
        public final int drain;
        private final String descVi;
        private final String descEn;

        Difficulty(String labelVi, String labelEn, int drain, String descVi, String descEn) {
            this.labelVi = labelVi;
            this.labelEn = labelEn;
            this.drain = drain;
            this.descVi = descVi;
            this.descEn = descEn;
        }

        public String label() { return Lang.t(labelVi, labelEn); }
        public String description() { return Lang.t(descVi, descEn); }
    }

    public enum Status { RUNNING, WON, LOST }

    public enum Scenario {
        RESCUE("Tín hiệu cuối", "Last Signal",
            "Thu hợp kim, sửa lò phản ứng và tìm đường đến khoang thoát hiểm.",
            "Collect alloys, repair the reactor, and reach the escape pod.",
            0,
            "Thu hồi hộp tiếp tế khoang dưới", "Recover lower-bay supply cache",
            1, 7, -1, -1, -1, -1, -1, -1, "stage01.mid",
            new String[] {
                "###############",
                "#S..M..#..O...#",
                "#.###..#..#...#",
                "#...O..D..#.R.#",
                "#.#....#H.#...#",
                "#.###M.#......#",
                "#..O...#.###..#",
                "#......#....E.#",
                "###############"
            }),
        BLACKOUT("Vùng mất áp suất", "Decompression Zone",
            "Tìm thẻ mở cửa an toàn, hoặc băng qua vùng mất áp suất để đến lò phản ứng.",
            "Find the security keycard, or cross the vacuum zone to reach the reactor.",
            250,
            "Kiểm kê tủ cứu hộ khu đông", "Inspect eastern emergency locker",
            9, 1, 15, 1, 15, 8, -1, -1, "stage02.mid",
            new String[] {
                "#################",
                "#S.M....#...O...#",
                "#.###.#.#.###.#.#",
                "#.M.....L.....R.#",
                "#.#####.#.###.#.#",
                "#.....#.#.H...#.#",
                "#.###.#.#.###.#.#",
                "#.O...#VVV...#..#",
                "#.###...#.##.#..#",
                "#...K...#...O.E.#",
                "#################"
            }),
        GRID("Lưới điện quá tải", "Overloaded Grid",
            "Canh lúc hồ quang tắt để vượt hành lang. Dùng miếng vá P hoặc trạm oxy B nếu cần.",
            "Time the electric arcs to cross the corridor. Use patch P or station B if needed.",
            500,
            "Tái kích hoạt két dự phòng", "Reactivate backup supply safe",
            1, 9, 9, 9, 14, 9, -1, -1, "stage03.mid",
            new String[] {
                "#################",
                "#S...M..#.......#",
                "#.####..#.#####.#",
                "#....M..#...#.R.#",
                "#.####..#.#.#.#.#",
                "#.....AAAAA.....#",
                "#.#.###.#.#.#.#.#",
                "#.P.....#..O#...#",
                "#.####..#.###B#.#",
                "#.......#......E#",
                "#################"
            }),
        FROST("Kho đông lạnh", "Cryo Vault",
            "Rời ô lạnh C trước khi bộ đồ hỏng. Tìm vật tư ở các nhánh đường.",
            "Leave cryo tiles (C) before your suit fractures. Search side wings for gear.",
            750,
            "Thu hồi hộp giữ nhiệt", "Recover thermal reserve case",
            12, 3, 15, 1, 10, 1, -1, -1, "stage04.mid",
            new String[] {
                "#################",
                "#S.M............#",
                "#.###.####.####.#",
                "#...#....#...#.R#",
                "#.#.#M##.#.#.##.#",
                "#.#..CC#CCC#CC..#",
                "#.#.##.#.###.##.#",
                "#..P...#....B#..#",
                "#.####.#.###.#..#",
                "#E....O.........#",
                "#################"
            }),
        DOCK("Cửa thoát cuối", "Final Airlock",
            "Lấy lõi dẫn đường N, cấp lại điện và mở đường đến khoang sơ tán.",
            "Grab navigation core N, restore power, and reach the evacuation pod.",
            1000,
            "Mở khoang tiếp vận cuối", "Open final logistics vault",
            10, 9, 17, 7, 13, 7, -1, -1, "stage05.mid",
            new String[] {
                "###################",
                "#S....M..#.......N#",
                "#.####.#.#.###.#..#",
                "#....#...#...#.R..#",
                "#.##.#.#.#.#.#.##.#",
                "#....#.VVLAA.#CH..#",
                "#.##.#.#.#.#.#.##.#",
                "#...M.P..#..B.....#",
                "#.####.#.#####.#..#",
                "#.K.....O#.......E#",
                "###################"
            }),
        BIOLAB("Khoang cách ly sinh học", "Bio-Quarantine Bay",
            "Tránh sinh vật ký sinh và khí độc G. Thu thập hợp kim để sửa lò phản ứng.",
            "Evade the parasite and toxic gas G. Gather alloys to repair the reactor.",
            1250,
            "Thu mẫu huyết thanh khẩn cấp", "Collect emergency serum sample",
            1, 9, 14, 7, 17, 7, 12, 5, "stage06.mid",
            new String[] {
                "###################",
                "#S..M..#O....#....#",
                "#.###.##.###.#.##.#",
                "#..G.....M...#R...#",
                "#.###.#.###.##.##.#",
                "#...P....G........#",
                "#.###.#####.###.#.#",
                "#..O..#..B..#.....#",
                "#.###.#.###.#.###.#",
                "#........#......E.#",
                "###################"
            }),
        LASER_MAZE("Mê cung laser", "Laser Maze",
            "Tìm công tắc U để ngắt lưới laser F, tránh bẫy gai ^ và sinh vật tuần tra.",
            "Find switch U to shut down lasers F, and dodge spike traps ^ and patrols.",
            1500,
            "Vô hiệu hóa két bảo mật laser", "Bypass laser security safe",
            14, 1, 14, 7, 17, 7, 12, 9, "stage07.mid",
            new String[] {
                "###################",
                "#S...M....#U#.....#",
                "#.####.##.#.#.###.#",
                "#..^......M..F..R.#",
                "#.####.#.###.#.##.#",
                "#.P..#...^...F....#",
                "#.##.#.#####.#.##.#",
                "#..O...#..B..#....#",
                "#.####.#.###.#.##.#",
                "#....O.#.....F..E.#",
                "###################"
            }),
        PLASMA_CORE("Lõi plasma hỗn loạn", "Chaotic Plasma Core",
            "Vượt hành lang hồ quang A, bẫy gai ^ và khí độc G để khôi phục lõi.",
            "Survive arcs A, spike traps ^, and toxic gas G to restore the plasma core.",
            1750,
            "Ổn định tụ năng lượng phụ", "Stabilize auxiliary capacitor",
            1, 9, 14, 7, 17, 7, 12, 9, "stage08.mid",
            new String[] {
                "###################",
                "#S..M..#O....#....#",
                "#.####.#.###.#.##.#",
                "#..^...#..M..#.R..#",
                "#.####.###.#.#.##.#",
                "#.P..AAA...G......#",
                "#.##.###.###.#.##.#",
                "#..O...#..B..#....#",
                "#.####.#.###.#.##.#",
                "#..H...#........E.#",
                "###################"
            }),
        QUANTUM_VAULT("Hầm dịch chuyển lượng tử", "Quantum Vault",
            "Dùng cổng lượng tử 1-2, ngắt laser F bằng U và vượt sàn lạnh C.",
            "Warp through portals 1–2, disable lasers F with U, and cross cryo floor C.",
            2000,
            "Giải mã hộp đen lượng tử", "Decrypt quantum black box",
            8, 1, 14, 7, 17, 7, 12, 5, "stage09.mid",
            new String[] {
                "###################",
                "#S..M..#..#..M...2#",
                "#.###.##.##.##.##.#",
                "#..^...#.O#..#R...#",
                "#.###.##.##.##.##.#",
                "#.P..#CC........#.#",
                "#.##.#.###.###.##.#",
                "#..O.#..B..#......#",
                "#.##.#.###.#.######",
                "#.....1#..U..F..E.#",
                "###################"
            }),
        NEXUS("Tâm điểm trạm sao", "Star Station Nexus",
            "Mở khóa an ninh K-L, ngắt laser U-F, lấy lõi N và thoát khỏi mê cung.",
            "Unlock door K-L, kill lasers U-F, grab core N, and escape the final maze.",
            2500,
            "Thu hồi lõi dữ liệu tối mật", "Retrieve classified data core",
            8, 9, 14, 7, 17, 7, 12, 5, "stage10.mid",
            new String[] {
                "###################",
                "#S..M..#2..#..G..N#",
                "#.###.##.#.#.##.#.#",
                "#..^...#...#..M.R.#",
                "#.###.##.###.##.#.#",
                "#.P...AA...L......#",
                "#.##.###.###.###.##",
                "#..O...#UB.#......#",
                "#.####.#.#.#.######",
                "#K....1#...#F.O..E#",
                "###################"
            });

        private final String labelVi;
        private final String labelEn;
        private final String briefingVi;
        private final String briefingEn;
        public final int bonus;
        private final String sideQuestVi;
        private final String sideQuestEn;
        public final int cacheX;
        public final int cacheY;
        public final int droneStartX;
        public final int droneStartY;
        public final int droneEndX;
        public final int droneEndY;
        public final int monsterStartX;
        public final int monsterStartY;
        public final String music;
        final Layout standard;

        Scenario(String labelVi, String labelEn, String briefingVi, String briefingEn, int bonus,
                String sideQuestVi, String sideQuestEn, int cacheX, int cacheY,
                int droneStartX, int droneStartY, int droneEndX, int droneEndY,
                int monsterStartX, int monsterStartY, String music, String[] deck) {
            this.labelVi = labelVi;
            this.labelEn = labelEn;
            this.briefingVi = briefingVi;
            this.briefingEn = briefingEn;
            this.bonus = bonus;
            this.sideQuestVi = sideQuestVi;
            this.sideQuestEn = sideQuestEn;
            this.cacheX = cacheX;
            this.cacheY = cacheY;
            this.droneStartX = droneStartX;
            this.droneStartY = droneStartY;
            this.droneEndX = droneEndX;
            this.droneEndY = droneEndY;
            this.monsterStartX = monsterStartX;
            this.monsterStartY = monsterStartY;
            this.music = music;
            this.standard = new Layout(deck);
        }

        public String label() { return Lang.t(labelVi, labelEn); }
        public String briefing() { return Lang.t(briefingVi, briefingEn); }
        public String sideQuest() { return Lang.t(sideQuestVi, sideQuestEn); }

        Layout layout(Difficulty difficulty, int version) {
            return standard.variant(difficulty, version, cacheX, cacheY, droneStartX, droneStartY,
                    monsterStartX, monsterStartY);
        }

        @Override
        public String toString() {
            return label();
        }
    }

    private static final class Layout {
        final String[] deck;
        final int[][] resources;
        final int alloyMask;
        final int tankMask;
        final int keyMask;
        final int patchMask;
        final int refillMask;
        final int coreMask;
        final int cacheMask;
        final int switchMask;
        final int coinMask;
        final int portal1X;
        final int portal1Y;
        final int portal2X;
        final int portal2Y;

        Layout(String[] deck) {
            this.deck = deck;
            resources = new int[deck.length][deck[0].length()];
            int alloys = 0;
            int tanks = 0;
            int keys = 0;
            int patches = 0;
            int refills = 0;
            int cores = 0;
            int caches = 0;
            int switches = 0;
            int coins = 0;
            int p1x = -1, p1y = -1, p2x = -1, p2y = -1;
            int index = 0;
            for (int y = 0; y < deck.length; y++) {
                for (int x = 0; x < deck[y].length(); x++) {
                    char tile = deck[y].charAt(x);
                    if (tile == '1') {
                        p1x = x;
                        p1y = y;
                    } else if (tile == '2') {
                        p2x = x;
                        p2y = y;
                    }
                    if ("MOKPBNXU$".indexOf(tile) < 0) continue;
                    int bit = 1 << index++;
                    resources[y][x] = bit;
                    switch (tile) {
                        case 'M' -> alloys |= bit;
                        case 'O' -> tanks |= bit;
                        case 'K' -> keys |= bit;
                        case 'P' -> patches |= bit;
                        case 'B' -> refills |= bit;
                        case 'N' -> cores |= bit;
                        case 'X' -> caches |= bit;
                        case 'U' -> switches |= bit;
                        case '$' -> coins |= bit;
                        default -> throw new IllegalStateException();
                    }
                }
            }
            alloyMask = alloys;
            tankMask = tanks;
            keyMask = keys;
            patchMask = patches;
            refillMask = refills;
            coreMask = cores;
            cacheMask = caches;
            switchMask = switches;
            coinMask = coins;
            portal1X = p1x;
            portal1Y = p1y;
            portal2X = p2x;
            portal2Y = p2y;
        }

        Layout variant(Difficulty difficulty, int version, int cacheX, int cacheY,
                int droneStartX, int droneStartY, int monsterStartX, int monsterStartY) {
            if (version < 4) return this;
            if (difficulty == Difficulty.NORMAL && version < 5) return this;
            String[] variant = deck.clone();
            if (difficulty != Difficulty.NORMAL) {
                char[] entrance = variant[1].toCharArray();
                if (entrance[2] != '.') throw new IllegalStateException("Lối vào cần có ô sàn.");
                entrance[2] = difficulty == Difficulty.EASY ? 'B' : 'V';
                variant[1] = new String(entrance);
                if (difficulty == Difficulty.HARD) {
                    int spareTanks = Math.max(0, Integer.bitCount(tankMask) - 1);
                    boolean removed = false;
                    for (int y = variant.length - 2; y >= 1; y--) {
                        char[] row = variant[y].toCharArray();
                        for (int x = row.length - 2; x >= 1; x--) {
                            if (row[x] == 'B') row[x] = '.';
                            if (row[x] == 'O' && spareTanks > 0 && !removed) {
                                row[x] = '.';
                                removed = true;
                            }
                        }
                        variant[y] = new String(row);
                    }
                }
            }
            if (version >= 5) {
                char[] cacheRow = variant[cacheY].toCharArray();
                if (cacheRow[cacheX] != '.') throw new IllegalStateException("Vị trí két tiếp tế cần có ô sàn.");
                cacheRow[cacheX] = 'X';
                variant[cacheY] = new String(cacheRow);
            }
            if (version >= 7) {
                List<int[]> placed = new ArrayList<>();
                char[][] grid = new char[variant.length][];
                for (int y = 0; y < variant.length; y++) grid[y] = variant[y].toCharArray();
                for (int y = 1; y < grid.length - 1 && placed.size() < 6; y++) {
                    for (int x = 1; x < grid[y].length - 1 && placed.size() < 6; x++) {
                        if (grid[y][x] != '.') continue;
                        if ((x == 2 && y == 1) || (x == 1 && y == 1)) continue;
                        if (x == droneStartX && y == droneStartY) continue;
                        if (x == monsterStartX && y == monsterStartY) continue;
                        if (Math.abs(x - 1) + Math.abs(y - 1) < 3) continue;
                        boolean tooClose = false;
                        for (int[] other : placed) {
                            if (Math.abs(other[0] - x) + Math.abs(other[1] - y) < 5) {
                                tooClose = true;
                                break;
                            }
                        }
                        if (tooClose) continue;
                        grid[y][x] = '$';
                        placed.add(new int[] {x, y});
                    }
                }
                for (int y = 0; y < grid.length; y++) variant[y] = new String(grid[y]);
            }
            return new Layout(variant);
        }
    }

    public final UUID id;
    public final Difficulty difficulty;
    public final Scenario scenario;
    public final Skin skin;
    private final Layout layout;
    private final int version;
    public int x = 1;
    public int y = 1;
    public int oxygen = 100;
    public int health = 100;
    public int scrap;
    public int tanks;
    public int kits;
    public int patches;
    public int seconds;
    public int collected;
    public int droneHits;
    public int monsterX = -1;
    public int monsterY = -1;
    public int monsterHits;
    public int trapHits;
    public int teleports;
    public int coins;
    public int empCharges;
    public int empStunTicks;
    public boolean oxygenBoost;
    private int dronePauseTicks;
    public boolean repaired;
    public Status status = Status.RUNNING;
    public String message;

    public int facingX = 1;
    public int facingY;
    public int prevX = 1;
    public int prevY = 1;
    public long lastMoveMs;
    public int stepSequence;
    public int prevMonsterX = -1;
    public int prevMonsterY = -1;
    public long lastMonsterMoveMs;
    public int prevDroneX = -1;
    public int prevDroneY = -1;
    public long lastDroneMoveMs;

    public final List<BloodMark> bloodMarks = new ArrayList<>();
    public HitEvent lastHit;
    public CoinPickup lastCoinPickup;
    public ActionFx lastActionFx;
    private int fxSequence;

    public Mission(Difficulty difficulty) {
        this(difficulty, Scenario.RESCUE);
    }

    public Mission(Difficulty difficulty, Scenario scenario) {
        this(difficulty, scenario, Skin.PILOT);
    }

    public Mission(Difficulty difficulty, Scenario scenario, Skin skin) {
        this(difficulty, scenario, skin, 0, false);
    }

    public Mission(Difficulty difficulty, Scenario scenario, Skin skin, int empCharges, boolean oxygenBoost) {
        this(UUID.randomUUID(), difficulty, scenario, skin, (empCharges > 0 || oxygenBoost) ? 8 : 7);
        this.empCharges = Math.max(0, Math.min(3, empCharges));
        this.oxygenBoost = oxygenBoost;
        monsterX = scenario.monsterStartX;
        monsterY = scenario.monsterStartY;
        prevMonsterX = monsterX;
        prevMonsterY = monsterY;
        if (hasDrone()) {
            prevDroneX = scenario.droneStartX;
            prevDroneY = scenario.droneStartY;
        }
        if (difficulty == Difficulty.HARD) {
            oxygen = 85;
            health = 80;
        }
        if (this.oxygenBoost) {
            oxygen += OXYGEN_BOOST_BONUS;
        }
        message = scenario == Scenario.RESCUE
                ? Lang.t("Thu 2 mảnh hợp kim để chế tạo bộ sửa chữa.",
                        "Collect 2 alloys to craft a repair kit.")
                : scenario.briefing();
    }

    private Mission(UUID id, Difficulty difficulty, Scenario scenario, Skin skin, int version) {
        this.id = id;
        this.difficulty = difficulty;
        this.scenario = scenario;
        this.skin = skin;
        this.version = version;
        layout = scenario.layout(difficulty, version);
        this.message = Lang.t("Thu 2 mảnh hợp kim để chế tạo bộ sửa chữa.",
                "Collect 2 alloys to craft a repair kit.");
    }

    public int columns() { return layout.deck[0].length(); }
    public int rows() { return layout.deck.length; }
    public boolean needsNavCore() { return layout.coreMask != 0; }
    public boolean hasSideQuest() { return layout.cacheMask != 0; }
    public boolean sideQuestDone() { return hasSideQuest() && (collected & layout.cacheMask) != 0; }
    public boolean hasLaserSwitch() { return layout.switchMask != 0; }
    public boolean lasersOff() { return hasLaserSwitch() && (collected & layout.switchMask) != 0; }
    public boolean hasPortals() { return layout.portal1X >= 0 && layout.portal2X >= 0; }
    public boolean hasDrone() { return version >= 5 && scenario.droneStartX >= 0; }
    public boolean hasMonster() { return version >= 6 && scenario.monsterStartX >= 0; }
    public int totalCoinTiles() { return Integer.bitCount(layout.coinMask); }
    public int droneStartX() { return scenario.droneStartX; }
    public int droneStartY() { return scenario.droneStartY; }
    public int droneEndX() { return scenario.droneEndX; }
    public int droneEndY() { return scenario.droneEndY; }
    public int droneX() { return dronePositionAt(Math.max(0, seconds - dronePauseTicks))[0]; }
    public int droneY() { return dronePositionAt(Math.max(0, seconds - dronePauseTicks))[1]; }
    public int droneNextX() { return isEmpStunned() ? droneX() : dronePositionAt(Math.max(0, seconds - dronePauseTicks) + 1)[0]; }
    public int droneNextY() { return isEmpStunned() ? droneY() : dronePositionAt(Math.max(0, seconds - dronePauseTicks) + 1)[1]; }
    public boolean atDrone(int column, int row) { return hasDrone() && column == droneX() && row == droneY(); }
    public boolean atMonster(int column, int row) { return hasMonster() && column == monsterX && row == monsterY; }
    public boolean spikeActive() { return seconds % 3 < (difficulty == Difficulty.HARD ? 2 : 1); }
    public int maxOxygen() { return oxygenBoost ? 100 + OXYGEN_BOOST_BONUS : 100; }
    public boolean isEmpStunned() { return empStunTicks > 0; }

    public boolean hasActiveFx(long nowMs) {
        boolean hitActive = lastHit != null && nowMs - lastHit.timeMs < 850L;
        boolean coinActive = lastCoinPickup != null && nowMs - lastCoinPickup.timeMs < 750L;
        boolean actionActive = lastActionFx != null && nowMs - lastActionFx.timeMs < 750L;
        boolean moveActive = lastMoveMs > 0 && nowMs - lastMoveMs < 200L;
        return hitActive || coinActive || actionActive || moveActive;
    }

    public int tanksUsed() {
        return Math.max(0, Integer.bitCount(collected & layout.tankMask) + (sideQuestDone() ? 1 : 0) - tanks);
    }

    public int patchesUsed() {
        return Math.max(0, Integer.bitCount(collected & layout.patchMask) + (sideQuestDone() ? 1 : 0) - patches);
    }

    public boolean usedRefill() {
        return (collected & layout.refillMask) != 0;
    }

    private int[] dronePositionAt(int tick) {
        if (!hasDrone()) return new int[] {-1, -1};
        int dx = scenario.droneEndX - scenario.droneStartX;
        int dy = scenario.droneEndY - scenario.droneStartY;
        int length = Math.abs(dx) + Math.abs(dy);
        if (length == 0) return new int[] {scenario.droneStartX, scenario.droneStartY};
        int phase = Math.floorMod(tick, 2 * length);
        int offset = phase <= length ? phase : 2 * length - phase;
        return new int[] {
            scenario.droneStartX + Integer.signum(dx) * offset,
            scenario.droneStartY + Integer.signum(dy) * offset
        };
    }

    public char tile(int column, int row) {
        char tile = layout.deck[row].charAt(column);
        if ((collected & layout.resources[row][column]) != 0) return '.';
        if (tile == 'L' && hasKeycard()) return 'D';
        if (tile == 'F' && lasersOff()) return '.';
        return tile;
    }

    public boolean hasKeycard() {
        return (collected & layout.keyMask) != 0;
    }

    public boolean hasNavCore() {
        return (collected & layout.coreMask) != 0;
    }

    public boolean arcActive() {
        return seconds % 4 < (version >= 4 ? difficulty.drain : 2);
    }

    public void move(int dx, int dy) {
        if (status != Status.RUNNING) return;
        if (dx != 0 || dy != 0) {
            facingX = Integer.signum(dx);
            facingY = Integer.signum(dy);
        }
        int column = x + dx;
        int row = y + dy;
        char next = tile(column, row);
        if (next == '#') return;
        if (next == 'L') {
            message = Lang.t("Cửa an toàn đang khóa. Hãy tìm thẻ K hoặc đi qua vùng V.",
                    "Security door is locked. Find keycard K or cross vacuum zone V.");
            return;
        }
        if (next == 'F') {
            trapHits++;
            damage(15, Lang.t("Tia laser chặn đường. Tìm công tắc U để ngắt.",
                    "Laser beam seared your suit. Find switch U to disable it."), HitKind.TRAP);
            return;
        }
        prevX = x;
        prevY = y;
        x = column;
        y = row;
        lastMoveMs = System.currentTimeMillis();
        stepSequence++;
        boolean pickedCoin = false;
        if (next == '$') {
            collected |= layout.resources[y][x];
            coins += COIN_VALUE;
            recordCoinPickup(x, y, COIN_VALUE);
            pickedCoin = true;
        }
        if (atMonster(x, y) && !isEmpStunned()) {
            monsterHit(Lang.t("Va chạm sinh vật ký sinh.", "Mauled by the parasite!"));
        } else if (atDrone(x, y) && !isEmpStunned()) {
            droneHits++;
            damage(20, Lang.t("Va chạm với drone tuần tra.", "Struck by patrol drone!"), HitKind.DRONE);
        } else if (next == 'H') {
            damage(25, Lang.t("Rò rỉ năng lượng làm hỏng bộ đồ.", "Energy leak scorched your suit!"), HitKind.HAZARD);
        } else if (next == 'A' && arcActive()) {
            damage(18, Lang.t("Hồ quang đang phóng điện.", "High-voltage arc hit your suit!"), HitKind.TRAP);
        } else if (next == '^' && spikeActive()) {
            trapHits++;
            damage(22, Lang.t("Bẫy gai cơ khí bật lên.", "Impaled by mechanical spike trap!"), HitKind.TRAP);
        } else if (next == 'G') {
            trapHits++;
            oxygen = Math.max(0, oxygen - 10);
            damage(10, Lang.t("Khí độc ăn mòn bộ đồ và hút oxy.", "Toxic gas corroded your suit and drained oxygen!"),
                    HitKind.TRAP);
        } else if (next == 'V') {
            oxygen = Math.max(0, oxygen - 12);
            message = Lang.t("Mất áp suất: -12% oxy. Rời vùng V để ngừng hao thêm oxy.",
                    "Decompression: -12% oxygen. Leave zone V to stop leaking.");
        } else if (pickedCoin) {
            message = Lang.t("Đã nhặt +" + COIN_VALUE + " coin! (Tổng màn này: " + coins + " coin)",
                    "Collected +" + COIN_VALUE + " coins! (Run total: " + coins + " coins)");
        } else {
            message = switch (next) {
                case 'O', 'M', 'K', 'P', 'N' -> Lang.t("Nhấn nút E để thu thập vật phẩm tại đây.",
                        "Tap E to collect the item here.");
                case 'X' -> Lang.t("Két tiếp tế phụ: nhấn E để nhận +1 bình oxy, +1 miếng vá, +20 coin và +200 điểm.",
                        "Side cache: tap E for +1 oxygen tank, +1 patch, +20 coins, and +200 pts.");
                case 'U' -> Lang.t("Công tắc laser: nhấn E để ngắt toàn bộ lưới laser F.",
                        "Laser switch: tap E to shut down all F laser barriers.");
                case '1', '2' -> Lang.t("Cổng dịch chuyển lượng tử: nhấn E để dịch chuyển tức thời.",
                        "Quantum portal: tap E to warp instantly.");
                case 'B' -> Lang.t("Nhấn E để nạp đầy oxy tại trạm. Trạm dùng được một lần.",
                        "Tap E to refill oxygen to 100%. Single use.");
                case 'A' -> Lang.t("Hồ quang đã tắt. Di chuyển trước khi nó bật lại.",
                        "Electric arc is off. Cross before it fires again.");
                case '^' -> Lang.t("Bẫy gai đang thu lại. Hãy vượt qua nhanh.",
                        "Spike trap retracted. Move through quickly.");
                case 'C' -> Lang.t("Sàn lạnh làm hao độ bền khi đứng trên ô C.",
                        "Cryo floor damages suit integrity while standing on C.");
                case 'R' -> Lang.t("Nhấn E để sửa lò phản ứng khi có bộ sửa chữa.",
                        "Tap E to repair the reactor once you have a repair kit.");
                case 'E' -> Lang.t("Nhấn E để khởi động khoang thoát hiểm.",
                        "Tap E to launch the escape pod.");
                default -> Lang.t("Đang thăm dò trạm.", "Exploring the station.");
            };
        }
    }

    public void tick() {
        if (status != Status.RUNNING) return;
        int oldDroneX = droneX();
        int oldDroneY = droneY();
        boolean wasEmpStunned = empStunTicks > 0;
        seconds++;
        if (wasEmpStunned) {
            empStunTicks--;
            dronePauseTicks++;
        }
        if (hasDrone()) {
            int newDroneX = droneX();
            int newDroneY = droneY();
            if (oldDroneX != newDroneX || oldDroneY != newDroneY) {
                prevDroneX = oldDroneX;
                prevDroneY = oldDroneY;
                lastDroneMoveMs = System.currentTimeMillis();
            }
        }
        char terrain = tile(x, y);
        int leak = terrain == 'V' ? 4 : terrain == 'G' ? 5 : 0;
        oxygen = Math.max(0, oxygen - difficulty.drain - leak);
        if (terrain == 'C') {
            damage(6, Lang.t("Sàn lạnh đang làm hỏng bộ đồ. Hãy rời ô C.",
                    "Cryo floor is fracturing your suit. Leave tile C."), HitKind.HAZARD);
        }
        if (terrain == 'G') {
            trapHits++;
            damage(5, Lang.t("Khí độc đang ăn mòn bộ đồ. Hãy rời ô G.",
                    "Toxic gas is corroding your suit. Leave tile G."), HitKind.TRAP);
        }
        if (terrain == 'A' && seconds % 4 == 0) {
            damage(18, Lang.t("Hồ quang vừa bật. Hãy rời ô A.",
                    "Electric arc fired! Leave tile A."), HitKind.TRAP);
        }
        if (terrain == '^' && seconds % 3 == 0 && spikeActive()) {
            trapHits++;
            damage(22, Lang.t("Bẫy gai vừa bật dưới chân. Hãy rời ô ^.",
                    "Spikes erupted beneath you! Leave tile ^."), HitKind.TRAP);
        }
        if (status == Status.RUNNING && atDrone(x, y) && !wasEmpStunned) {
            droneHits++;
            damage(20, Lang.t("Drone tuần tra quét trúng bộ đồ.",
                    "Patrol drone slammed into your suit!"), HitKind.DRONE);
        }
        if (status == Status.RUNNING && !wasEmpStunned) stepMonster();
        if (status != Status.RUNNING) return;
        if (oxygen == 0) {
            health = Math.max(0, health - 15);
            lastHit = new HitEvent(++fxSequence, x, y, 15, HitKind.OXYGEN, System.currentTimeMillis());
            message = Lang.t("Hết oxy. Nhấn F để sử dụng bình dự trữ.",
                    "Out of oxygen! Tap F to use a spare tank.");
            checkHealth();
        }
    }

    private void stepMonster() {
        if (!hasMonster() || status != Status.RUNNING || isEmpStunned()) return;
        if (difficulty == Difficulty.EASY && seconds % 2 != 0) return;
        int oldMx = monsterX;
        int oldMy = monsterY;
        int dist = Math.abs(x - monsterX) + Math.abs(y - monsterY);
        int targetX = dist <= 6 ? x : scenario.monsterStartX;
        int targetY = dist <= 6 ? y : scenario.monsterStartY;
        int dx = targetX - monsterX;
        int dy = targetY - monsterY;
        int stepX = Integer.signum(dx);
        int stepY = Integer.signum(dy);
        if (dx == 0 && dy == 0) {
            int[][] patrol = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] dir : patrol) {
                int nx = monsterX + dir[0];
                int ny = monsterY + dir[1];
                if (monsterCanStep(nx, ny)
                        && Math.abs(nx - scenario.monsterStartX) + Math.abs(ny - scenario.monsterStartY) <= 1) {
                    monsterX = nx;
                    monsterY = ny;
                    break;
                }
            }
        } else {
            int[][] order = Math.abs(dx) >= Math.abs(dy)
                    ? new int[][] {{stepX, 0}, {0, stepY}}
                    : new int[][] {{0, stepY}, {stepX, 0}};
            for (int[] dir : order) {
                if (dir[0] == 0 && dir[1] == 0) continue;
                int nx = monsterX + dir[0];
                int ny = monsterY + dir[1];
                if (monsterCanStep(nx, ny)) {
                    monsterX = nx;
                    monsterY = ny;
                    break;
                }
            }
        }
        if (monsterX != oldMx || monsterY != oldMy) {
            prevMonsterX = oldMx;
            prevMonsterY = oldMy;
            lastMonsterMoveMs = System.currentTimeMillis();
        }
        if (atMonster(x, y)) monsterHit(Lang.t("Sinh vật ký sinh tấn công!", "Parasite attacked!"));
    }

    private boolean monsterCanStep(int col, int row) {
        if (col < 1 || row < 1 || col >= columns() - 1 || row >= rows() - 1) return false;
        char tile = tile(col, row);
        if (tile == '#' || tile == 'L' || tile == 'F') return false;
        return !atDrone(col, row);
    }

    private void monsterHit(String notice) {
        monsterHits++;
        oxygen = Math.max(0, oxygen - 8);
        damage(22, notice, HitKind.MONSTER);
    }

    public String interaction() {
        return switch (tile(x, y)) {
            case 'M' -> Lang.t("Nhặt hợp kim", "Pick up alloy");
            case 'O' -> Lang.t("Nhặt bình oxy", "Pick up oxygen");
            case 'K' -> Lang.t("Nhặt thẻ cửa", "Pick up keycard");
            case 'P' -> Lang.t("Nhặt miếng vá", "Pick up patch");
            case 'N' -> Lang.t("Lấy lõi dẫn đường", "Take nav core");
            case 'X' -> Lang.t("Mở két tiếp tế", "Open supply cache");
            case 'U' -> Lang.t("Ngắt lưới laser", "Disable lasers");
            case '1', '2' -> hasPortals() ? Lang.t("Dịch chuyển lượng tử", "Quantum warp") : null;
            case 'B' -> oxygen < maxOxygen() ? Lang.t("Nạp đầy oxy", "Refill oxygen") : null;
            case 'R' -> repaired ? null
                    : kits > 0 ? Lang.t("Sửa lò phản ứng", "Repair reactor")
                    : scrap >= 2 ? Lang.t("Chế tạo và sửa lò", "Craft & repair") : null;
            case 'E' -> repaired && (!needsNavCore() || hasNavCore())
                    ? Lang.t("Khởi động khoang", "Launch escape pod") : null;
            default -> scrap >= 2 ? Lang.t("Chế tạo bộ sửa chữa", "Craft repair kit") : null;
        };
    }

    public void interact() {
        if (status != Status.RUNNING) return;
        switch (tile(x, y)) {
            case 'M', 'O', 'K', 'P', 'N', 'X', 'U' -> gather();
            case '1', '2' -> teleport(tile(x, y));
            case 'B' -> refill();
            case 'R' -> {
                if (!repaired && kits == 0 && scrap >= 2) craft();
                repair();
            }
            case 'E' -> {
                if (repaired && (!needsNavCore() || hasNavCore())) {
                    status = Status.WON;
                    message = Lang.t("Khoang cứu hộ đã rời trạm an toàn.",
                            "The escape pod launched safely from the station.");
                } else if (!repaired) {
                    message = Lang.t("Hãy sửa lò phản ứng để cấp điện cho khoang thoát hiểm.",
                            "Repair the reactor first to power the escape pod.");
                } else {
                    message = Lang.t("Khoang cần lõi dẫn đường N để rời trạm.",
                            "The pod requires navigation core N before launch.");
                }
            }
            default -> {
                if (scrap >= 2) craft();
                else message = Lang.t("Đến ô có vật phẩm hoặc thiết bị để tương tác.",
                        "Move onto an item or terminal to interact.");
            }
        }
    }

    private void teleport(char portal) {
        if (!hasPortals()) return;
        if (portal == '1') {
            x = layout.portal2X;
            y = layout.portal2Y;
        } else {
            x = layout.portal1X;
            y = layout.portal1Y;
        }
        prevX = x;
        prevY = y;
        lastMoveMs = 0;
        teleports++;
        recordActionFx(x, y, ActionKind.WARP);
        if (atMonster(x, y) && !isEmpStunned()) {
            monsterHit(Lang.t("Vừa dịch chuyển trúng sinh vật ký sinh!", "Warped directly into the parasite!"));
        } else if (atDrone(x, y) && !isEmpStunned()) {
            droneHits++;
            damage(20, Lang.t("Vừa dịch chuyển trúng drone tuần tra!", "Warped directly into a patrol drone!"),
                    HitKind.DRONE);
        } else {
            message = Lang.t("Đã dịch chuyển qua cổng lượng tử.", "Warped through the quantum portal.");
        }
    }

    public void gather() {
        char tile = tile(x, y);
        if ("MOKPNXU".indexOf(tile) < 0) {
            message = Lang.t("Hãy đứng trên ô tài nguyên trước khi thu thập.",
                    "Stand on a resource tile before gathering.");
            return;
        }
        collected |= layout.resources[y][x];
        switch (tile) {
            case 'M' -> {
                scrap++;
                recordActionFx(x, y, ActionKind.GATHER);
                message = Lang.t("Đã thu 1 mảnh hợp kim.", "Collected 1 alloy shard.");
            }
            case 'O' -> {
                tanks++;
                recordActionFx(x, y, ActionKind.GATHER);
                message = Lang.t("Đã thu 1 bình oxy.", "Collected 1 oxygen tank.");
            }
            case 'K' -> {
                recordActionFx(x, y, ActionKind.GATHER);
                message = Lang.t("Đã thu thẻ K. Cửa an toàn đã mở.",
                        "Collected keycard K. Security door unlocked.");
            }
            case 'P' -> {
                patches++;
                recordActionFx(x, y, ActionKind.GATHER);
                message = Lang.t("Đã thu 1 miếng vá. Nhấn Q khi cần sửa bộ đồ.",
                        "Collected 1 suit patch. Tap Q to repair your suit.");
            }
            case 'N' -> {
                recordActionFx(x, y, ActionKind.GATHER);
                message = Lang.t("Đã thu lõi dẫn đường.", "Collected navigation core.");
            }
            case 'U' -> {
                recordActionFx(x, y, ActionKind.LASER_OFF);
                message = Lang.t("Đã ngắt toàn bộ lưới laser F.", "Disabled all F laser barriers.");
            }
            case 'X' -> {
                tanks++;
                patches++;
                if (version >= 7) {
                    coins += SIDE_COIN_BONUS;
                    recordCoinPickup(x, y, SIDE_COIN_BONUS);
                }
                recordActionFx(x, y, ActionKind.CACHE);
                message = Lang.t(
                        "Hoàn thành nhiệm vụ phụ: +1 bình oxy, +1 miếng vá, +20 coin (+200 điểm).",
                        "Side quest complete: +1 oxygen tank, +1 patch, +20 coins (+200 pts).");
            }
            default -> throw new IllegalStateException();
        }
    }

    public void craft() {
        if (scrap < 2) {
            message = Lang.t("Cần 2 mảnh hợp kim để chế tạo.", "Need 2 alloy shards to craft.");
            return;
        }
        scrap -= 2;
        kits++;
        recordActionFx(x, y, ActionKind.CRAFT);
        message = Lang.t("Đã chế tạo 1 bộ sửa chữa.", "Crafted 1 repair kit.");
    }

    public void repair() {
        if (repaired) {
            message = Lang.t("Lò phản ứng đã hoạt động. Hãy đến khoang thoát hiểm.",
                    "Reactor is already online. Head to the escape pod.");
        } else if (tile(x, y) != 'R') {
            message = Lang.t("Hãy đến ô lò phản ứng để sửa chữa.", "Move to the reactor tile to repair it.");
        } else if (kits == 0) {
            message = Lang.t("Cần 1 bộ sửa chữa để khôi phục nguồn điện.",
                    "Need 1 repair kit to restore power.");
        } else {
            kits--;
            repaired = true;
            recordActionFx(x, y, ActionKind.REPAIR);
            message = Lang.t("Đã khôi phục nguồn điện. Hãy đến khoang thoát hiểm.",
                    "Power restored! Proceed to the escape pod.");
        }
    }

    public void useTank() {
        if (tanks == 0) {
            message = Lang.t("Túi đồ không còn bình oxy.", "No oxygen tanks left in pack.");
        } else if (oxygen >= maxOxygen()) {
            message = Lang.t("Oxy đã đầy.", "Oxygen is already full.");
        } else {
            tanks--;
            oxygen = Math.min(maxOxygen(), oxygen + 50);
            recordActionFx(x, y, ActionKind.REFILL);
            message = Lang.t("Đã nạp oxy từ bình dự trữ.", "Refilled oxygen from spare tank.");
        }
    }

    public void usePatch() {
        if (patches == 0) {
            message = Lang.t("Túi đồ không còn miếng vá.", "No suit patches left in pack.");
        } else if (health == 100) {
            message = Lang.t("Bộ đồ đang nguyên vẹn.", "Suit integrity is already at 100%.");
        } else {
            patches--;
            health = Math.min(100, health + 35);
            recordActionFx(x, y, ActionKind.HEAL);
            message = Lang.t("Đã vá bộ đồ và hồi tối đa 35% độ bền.",
                    "Patched suit and restored up to 35% integrity.");
        }
    }

    public void useEmp() {
        if (status != Status.RUNNING) return;
        if (empCharges <= 0) {
            message = Lang.t("Không còn xung EMP. Mua thêm tại Kho trang phục.",
                    "No EMP pulses left. Buy more in the Armory.");
        } else {
            empCharges--;
            empStunTicks = EMP_STUN_DURATION;
            recordActionFx(x, y, ActionKind.EMP);
            message = Lang.t("Đã kích hoạt xung EMP! Drone và quái vật bị vô hiệu hóa "
                    + EMP_STUN_DURATION + " giây.",
                    "EMP pulse fired! Drones and parasites stunned for " + EMP_STUN_DURATION + " seconds.");
        }
    }

    private void refill() {
        if (oxygen >= maxOxygen()) {
            message = Lang.t("Oxy đã đầy. Trạm vẫn còn dùng được.",
                    "Oxygen is already full. Station remains available.");
            return;
        }
        collected |= layout.resources[y][x];
        oxygen = maxOxygen();
        recordActionFx(x, y, ActionKind.REFILL);
        message = Lang.t("Oxy đã đầy. Trạm nạp đã cạn.", "Oxygen refilled. Station depleted.");
    }

    private void recordActionFx(int tileX, int tileY, ActionKind kind) {
        lastActionFx = new ActionFx(++fxSequence, tileX, tileY, kind, System.currentTimeMillis());
    }

    private void recordCoinPickup(int tileX, int tileY, int amount) {
        lastCoinPickup = new CoinPickup(++fxSequence, tileX, tileY, amount, System.currentTimeMillis());
    }

    private void damage(int amount, String notice, HitKind kind) {
        int adjusted = version >= 4 ? Math.max(1, amount + (difficulty.drain - 2) * 5) : amount;
        health = Math.max(0, health - adjusted);
        long now = System.currentTimeMillis();
        int seq = ++fxSequence;
        lastHit = new HitEvent(seq, x, y, adjusted, kind, now);
        spawnBloodMarks(x, y, kind, seq);
        message = notice + Lang.t(" -" + adjusted + "% độ bền.", " -" + adjusted + "% suit.");
        checkHealth();
    }

    private void spawnBloodMarks(int tileX, int tileY, HitKind kind, int seq) {
        if (kind == HitKind.OXYGEN || kind == HitKind.NONE) return;
        boolean heavy = kind == HitKind.MONSTER || kind == HitKind.TRAP;
        int marksToAdd = heavy ? 3 : 2;
        long baseSeed = (id.getLeastSignificantBits() ^ (seq * 0x9E3779B97F4A7C15L));
        for (int i = 0; i < marksToAdd; i++) {
            long seed = baseSeed + i * 7919L;
            double ox = (((seed & 0xFF) / 255.0) - 0.5) * 0.62;
            double oy = ((((seed >> 8) & 0xFF) / 255.0) - 0.5) * 0.62;
            double radius = (heavy ? 0.16 : 0.12) + (((seed >> 16) & 0x3F) / 63.0) * (heavy ? 0.15 : 0.10);
            int droplets = heavy ? 6 : 4;
            if (bloodMarks.size() >= MAX_BLOOD_MARKS) bloodMarks.remove(0);
            bloodMarks.add(new BloodMark(tileX, tileY, ox, oy, radius, droplets, seed, heavy));
        }
    }

    private void checkHealth() {
        if (health == 0) {
            status = Status.LOST;
            message = Lang.t("Bộ đồ không còn duy trì được sự sống.",
                    "Suit failure: life support lost.");
        }
    }

    public int score() {
        return status == Status.WON
                ? 1000 * difficulty.drain + scenario.bonus + oxygen + health + Math.max(0, 300 - seconds)
                        + (sideQuestDone() ? 200 : 0)
                : 0;
    }

    public String checkpoint() {
        String state = String.join(",", "" + version, difficulty.name(), "" + x, "" + y, "" + oxygen,
                "" + health, "" + scrap, "" + tanks, "" + kits, "" + seconds, "" + collected,
                repaired ? "1" : "0");
        return switch (version) {
            case 1 -> state;
            case 2 -> state + "," + scenario.name();
            case 3, 4 -> state + "," + scenario.name() + "," + skin.name() + "," + patches;
            case 5 -> state + "," + scenario.name() + "," + skin.name() + "," + patches + "," + droneHits;
            case 6 -> state + "," + scenario.name() + "," + skin.name() + "," + patches + "," + droneHits
                    + "," + monsterX + "," + monsterY + "," + monsterHits + "," + trapHits + "," + teleports;
            case 7 -> state + "," + scenario.name() + "," + skin.name() + "," + patches + "," + droneHits
                    + "," + monsterX + "," + monsterY + "," + monsterHits + "," + trapHits + "," + teleports
                    + "," + coins;
            default -> state + "," + scenario.name() + "," + skin.name() + "," + patches + "," + droneHits
                    + "," + monsterX + "," + monsterY + "," + monsterHits + "," + trapHits + "," + teleports
                    + "," + coins + "," + empCharges + "," + empStunTicks + "," + (oxygenBoost ? "1" : "0")
                    + "," + dronePauseTicks;
        };
    }

    public static Scenario checkpointScenario(String checkpoint) {
        return checkpointScenario(checkpoint.split(",", -1));
    }

    private static Scenario checkpointScenario(String[] values) {
        if (values.length == 12 && values[0].equals("1")) return Scenario.RESCUE;
        if (values.length == 13 && values[0].equals("2")) return Scenario.valueOf(values[12]);
        if (values.length == 15 && (values[0].equals("3") || values[0].equals("4"))) return Scenario.valueOf(values[12]);
        if (values.length == 16 && values[0].equals("5")) return Scenario.valueOf(values[12]);
        if (values.length == 21 && values[0].equals("6")) return Scenario.valueOf(values[12]);
        if (values.length == 22 && values[0].equals("7")) return Scenario.valueOf(values[12]);
        if (values.length == 26 && values[0].equals("8")) return Scenario.valueOf(values[12]);
        throw new IllegalArgumentException(Lang.t(
                "Phiên bản dữ liệu lượt chơi không được hỗ trợ.",
                "Unsupported saved run version."));
    }

    public static Mission restore(UUID id, String checkpoint) {
        String[] values = checkpoint.split(",", -1);
        Scenario scenario = checkpointScenario(values);
        if (!values[11].equals("0") && !values[11].equals("1")) {
            throw new IllegalArgumentException(Lang.t(
                    "Trạng thái lò phản ứng không hợp lệ.",
                    "Invalid reactor state."));
        }
        int version = Integer.parseInt(values[0]);
        Skin skin = version >= 3 ? Skin.valueOf(values[13]) : Skin.PILOT;
        Mission run = new Mission(id, Difficulty.valueOf(values[1]), scenario, skin, version);
        run.x = Integer.parseInt(values[2]);
        run.y = Integer.parseInt(values[3]);
        run.prevX = run.x;
        run.prevY = run.y;
        run.oxygen = Integer.parseInt(values[4]);
        run.health = Integer.parseInt(values[5]);
        run.scrap = Integer.parseInt(values[6]);
        run.tanks = Integer.parseInt(values[7]);
        run.kits = Integer.parseInt(values[8]);
        run.seconds = Integer.parseInt(values[9]);
        run.collected = Integer.parseInt(values[10]);
        run.repaired = values[11].equals("1");
        if (version >= 3) run.patches = Integer.parseInt(values[14]);
        if (version >= 5) run.droneHits = Integer.parseInt(values[15]);
        if (version >= 6) {
            run.monsterX = Integer.parseInt(values[16]);
            run.monsterY = Integer.parseInt(values[17]);
            run.prevMonsterX = run.monsterX;
            run.prevMonsterY = run.monsterY;
            run.monsterHits = Integer.parseInt(values[18]);
            run.trapHits = Integer.parseInt(values[19]);
            run.teleports = Integer.parseInt(values[20]);
        }
        if (version >= 7) {
            run.coins = Integer.parseInt(values[21]);
        }
        if (version >= 8) {
            if (!values[24].equals("0") && !values[24].equals("1")) {
                throw new IllegalArgumentException(Lang.t(
                        "Trạng thái pin oxy không hợp lệ.",
                        "Invalid oxygen boost state."));
            }
            run.empCharges = Integer.parseInt(values[22]);
            run.empStunTicks = Integer.parseInt(values[23]);
            run.oxygenBoost = values[24].equals("1");
            run.dronePauseTicks = Integer.parseInt(values[25]);
        }
        if (run.hasDrone()) {
            run.prevDroneX = run.droneX();
            run.prevDroneY = run.droneY();
        }
        boolean validMonster = !run.hasMonster()
                ? (run.monsterX == -1 && run.monsterY == -1 && run.monsterHits == 0)
                : (run.monsterX >= 1 && run.monsterX < run.columns() - 1
                        && run.monsterY >= 1 && run.monsterY < run.rows() - 1
                        && run.tile(run.monsterX, run.monsterY) != '#');
        if (run.x < 1 || run.y < 1 || run.y >= run.rows() - 1 || run.x >= run.columns() - 1
                || run.tile(run.x, run.y) == '#' || run.tile(run.x, run.y) == 'L' || run.tile(run.x, run.y) == 'F'
                || run.oxygen < 0 || run.oxygen > run.maxOxygen()
                || run.health < 1 || run.health > 100 || run.scrap < 0 || run.tanks < 0
                || run.kits < 0 || run.seconds < 0 || run.droneHits < 0
                || run.monsterHits < 0 || run.trapHits < 0 || run.teleports < 0 || run.coins < 0
                || run.empCharges < 0 || run.empCharges > 3
                || run.empStunTicks < 0 || run.empStunTicks > EMP_STUN_DURATION
                || run.dronePauseTicks < 0 || run.dronePauseTicks > run.seconds || !validMonster
                || (!run.hasDrone() && run.droneHits != 0) || !run.matchesCollectedResources()) {
            throw new IllegalArgumentException(Lang.t(
                    "Dữ liệu lượt chơi không hợp lệ.",
                    "Invalid saved run data."));
        }
        run.message = Lang.t("Đã khôi phục lượt chơi.", "Saved run restored.");
        return run;
    }

    private boolean matchesCollectedResources() {
        int resourceMask = layout.alloyMask | layout.tankMask | layout.keyMask
                | layout.patchMask | layout.refillMask | layout.coreMask
                | layout.cacheMask | layout.switchMask | layout.coinMask;
        int collectedScrap = Integer.bitCount(collected & layout.alloyMask);
        int collectedTanks = Integer.bitCount(collected & layout.tankMask);
        int collectedCoins = Integer.bitCount(collected & layout.coinMask);
        int sideBonus = sideQuestDone() ? 1 : 0;
        long alloyUsed = 2L * kits + (repaired ? 2 : 0);
        int expectedCoins = version >= 7 ? collectedCoins * COIN_VALUE + sideBonus * SIDE_COIN_BONUS : 0;
        return (collected & ~resourceMask) == 0 && scrap + alloyUsed == collectedScrap
                && tanks <= collectedTanks + sideBonus
                && patches >= 0 && patches <= Integer.bitCount(collected & layout.patchMask) + sideBonus
                && coins == expectedCoins;
    }
}
