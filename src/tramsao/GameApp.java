package tramsao;

import static tramsao.Theme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

public final class GameApp {
    private static final int TICK_MS = 1000;
    private static final long NANOS_PER_MS = 1_000_000L;

    enum Screen {
        MENU("Sinh Tồn Trạm Sao", "Star Station Survival"),
        LOGIN("Đăng nhập", "Sign In"),
        REGISTER("Đăng ký", "Register"),
        PROFILE("Hồ sơ phi hành gia", "Astronaut Profile"),
        HELP("Hướng dẫn chơi", "How to Play"),
        SETTINGS("Cài đặt", "Settings"),
        DIFFICULTY("Chọn nhiệm vụ", "Select Mission"),
        LOAD("Tải lượt chơi", "Load Saved Run"),
        HISTORY("Lịch sử nhiệm vụ", "Mission History"),
        RANK("Bảng xếp hạng", "Leaderboard"),
        PLAY("Điều khiển trạm", "Station Control"),
        MAP("Bản đồ trạm", "Station Map"),
        INVENTORY("Túi đồ", "Inventory"),
        OBJECTIVES("Nhiệm vụ", "Objectives"),
        PAUSE("Tạm dừng", "Paused"),
        ARMORY("Kho trang phục", "Armory & Shop"),
        ACHIEVEMENTS("Thành tích", "Achievements"),
        LOGS("Nhật ký trạm", "Station Logs"),
        WIN("Thoát hiểm thành công", "Escape Successful"),
        LOSE("Nhiệm vụ thất bại", "Mission Failed");

        private final String vi;
        private final String en;

        Screen(String vi, String en) {
            this.vi = vi;
            this.en = en;
        }

        String title() {
            return Lang.t(vi, en);
        }
    }

    private final Database database = new Database();
    private final Soundtrack soundtrack;
    private final Sfx sfx;
    private JFrame frame;
    private Screen screen;
    private Database.Player player;
    private Mission mission;
    private Campaign campaign;
    private final boolean persistCampaign;
    private boolean newClear;
    private int earnedCoins;
    private List<Achievement> newAchievements = List.of();
    private String savedCheckpoint;
    private int nextTickDelay = TICK_MS;
    private long tickDeadline;
    private final Timer timer = new Timer(TICK_MS, event -> {
        tickDeadline = System.nanoTime() + TICK_MS * NANOS_PER_MS;
        act(mission::tick);
    });
    private JPanel armoryGrid;
    private final Timer effectTimer = new Timer(45, event -> repaintEffects());
    private Skin.Tier armoryFilter;
    private Achievement.Tier achievementFilter;
    private StationMap map;
    private Screen detailsBack = Screen.PLAY;
    private JLabel objective;
    private JLabel sideObjective;
    private JLabel alloys;
    private JLabel tanks;
    private JLabel patches;
    private JLabel runCoins;
    private JLabel elapsed;
    private JButton actionButton;
    private JButton empButton;
    private JLabel eventText;
    private JProgressBar oxygen;
    private JProgressBar health;
    private boolean coordinates;
    private boolean fogOfWar;
    private boolean busy;
    private boolean resultSaved;
    private final List<Runnable> audioRefreshers = new ArrayList<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GameApp(true).open(Screen.MENU));
    }

    GameApp() {
        this(false);
    }

    private GameApp(boolean persistCampaign) {
        this.persistCampaign = persistCampaign;
        if (persistCampaign) {
            Lang.initLocal();
            loadDisplayConfig();
        } else {
            Lang.resetInMemory();
        }
        this.soundtrack = persistCampaign ? Soundtrack.local() : new Soundtrack(false);
        this.sfx = persistCampaign ? Sfx.local() : new Sfx(false);
        campaign = campaignFor("guest");
        UIManager.put("ProgressBar.selectionForeground", BG);
        UIManager.put("ProgressBar.selectionBackground", TEXT);
    }

    void closeAudio() {
        soundtrack.close();
        sfx.close();
    }

    private static Path displayConfigFile() {
        return Path.of(System.getProperty("user.home"), ".sinh-ton-tram-sao", "display.txt");
    }

    private void loadDisplayConfig() {
        Path file = displayConfigFile();
        if (!Files.isRegularFile(file)) return;
        try {
            for (String raw : Files.readAllLines(file)) {
                String line = raw.strip();
                if (line.startsWith("coordinates=")) {
                    coordinates = Boolean.parseBoolean(line.substring("coordinates=".length()).strip());
                } else if (line.startsWith("fogOfWar=")) {
                    fogOfWar = Boolean.parseBoolean(line.substring("fogOfWar=".length()).strip());
                }
            }
        } catch (IOException ignored) {
            // Keep display defaults on read error.
        }
    }

    private void saveDisplayConfig() {
        if (!persistCampaign) return;
        try {
            Path file = displayConfigFile();
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.write(file, List.of("coordinates=" + coordinates, "fogOfWar=" + fogOfWar));
        } catch (IOException ignored) {
            // Best-effort local persistence.
        }
    }

    private void syncProgressAsync() {
        Database.Player owner = player;
        if (owner == null || !database.configured()) return;
        Database.ProgressSnapshot snapshot = campaign.exportProgress();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                try {
                    database.saveProgress(owner, snapshot);
                } catch (Exception ignored) {
                    // Best-effort background sync; local profile stays intact.
                }
                return null;
            }
        }.execute();
    }

    private void adjustVolume(int delta) {
        soundtrack.adjustVolume(delta);
        refreshAudioControls();
    }

    private void setMusicEnabled(boolean enabled) {
        soundtrack.setEnabled(enabled);
        refreshAudioControls();
    }

    private void adjustSfxVolume(int delta) {
        sfx.adjustVolume(delta);
        refreshAudioControls();
        if (sfx.isAudible()) sfx.play(Sfx.Cue.PICKUP);
    }

    private void setSfxEnabled(boolean enabled) {
        sfx.setEnabled(enabled);
        refreshAudioControls();
        if (sfx.isAudible()) sfx.play(Sfx.Cue.PICKUP);
    }

    private void refreshAudioControls() {
        audioRefreshers.forEach(Runnable::run);
    }

    private Campaign campaignFor(String profile) {
        return persistCampaign ? Campaign.local(profile) : new Campaign();
    }

    private void repaintEffects() {
        if (frame == null || !frame.isDisplayable()) {
            effectTimer.stop();
            return;
        }
        if (screen == Screen.PLAY && mission != null && map != null) {
            map.repaint();
        } else if (screen == Screen.ARMORY && armoryGrid != null) {
            armoryGrid.repaint();
        } else {
            effectTimer.stop();
        }
    }

    private void ensurePlayEffectTimer() {
        if (screen != Screen.PLAY || mission == null) return;
        effectTimer.setDelay(45);
        if (!effectTimer.isRunning()) effectTimer.start();
    }

    void open(Screen next) {
        pauseTimer();
        effectTimer.stop();
        armoryGrid = null;
        audioRefreshers.clear();
        JFrame previous = frame;
        screen = next;
        frame = new JFrame(Screen.MENU.title() + "  ·  " + next.title());
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (busy) return;
                if (screen == Screen.MENU) {
                    if (confirmAbandon()) {
                        closeAudio();
                        frame.dispose();
                    }
                } else {
                    open(back());
                }
            }

            @Override
            public void windowIconified(WindowEvent event) {
                if (next == Screen.PLAY && frame == event.getWindow()) pauseTimer();
            }

            @Override
            public void windowDeiconified(WindowEvent event) {
                if (next == Screen.PLAY && frame == event.getWindow()) resumeTimer();
            }
        });
        frame.setMinimumSize(new Dimension(930, 695));
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(BG);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        root.add(header(), BorderLayout.NORTH);
        root.add(content(), BorderLayout.CENTER);
        if (next != Screen.MENU && next != Screen.PLAY) {
            bind(root, "ESCAPE", () -> open(back()));
        }
        if (next != Screen.LOGIN && next != Screen.REGISTER) {
            for (String key : List.of("MINUS", "SUBTRACT")) {
                bind(root, key, () -> adjustVolume(-Soundtrack.VOLUME_STEP));
            }
            for (String key : List.of("EQUALS", "shift EQUALS", "ADD", "PLUS")) {
                bind(root, key, () -> adjustVolume(Soundtrack.VOLUME_STEP));
            }
        }
        frame.setContentPane(root);
        if (previous == null) {
            frame.setSize(1120, 730);
            frame.setLocationRelativeTo(null);
        } else {
            frame.setBounds(previous.getBounds());
            previous.dispose();
        }
        frame.setVisible(true);
        if (mission != null && (next == Screen.PLAY || next == Screen.PAUSE || next == Screen.MAP
                || next == Screen.INVENTORY || next == Screen.OBJECTIVES)) {
            soundtrack.play(mission.scenario.music);
        } else {
            soundtrack.play("menu.mid");
        }
        if (next == Screen.PLAY) {
            resumeTimer();
            ensurePlayEffectTimer();
        }
        if (next == Screen.ARMORY) {
            effectTimer.setDelay(45);
            effectTimer.start();
        }
    }

    private void pauseTimer() {
        if (!timer.isRunning()) return;
        nextTickDelay = Math.max(0, (int) Math.ceil((tickDeadline - System.nanoTime()) / (double) NANOS_PER_MS));
        timer.stop();
    }

    private void resumeTimer() {
        if (timer.isRunning()) return;
        timer.setInitialDelay(nextTickDelay);
        tickDeadline = System.nanoTime() + nextTickDelay * NANOS_PER_MS;
        timer.start();
    }

    private JPanel header() {
        JLabel title = label(screen.title(), screen == Screen.MENU ? 36 : 28, TEXT, true);
        JLabel operator = label(player == null
                ? Lang.t("Chế độ khách", "Guest Mode")
                : Lang.t("Phi hành gia  /  ", "Astronaut  /  ") + player.username(), 14, ACCENT, true);
        JComponent trailing = (screen != Screen.MENU && screen != Screen.PLAY)
                ? button(Lang.t("Quay lại", "Back"), false, () -> open(back()))
                : operator;

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(trailing, BorderLayout.EAST);
        return header;
    }

    private Screen back() {
        return switch (screen) {
            case PLAY -> Screen.PAUSE;
            case PAUSE -> Screen.PLAY;
            case MAP, INVENTORY, OBJECTIVES, HELP, LOGS, RANK -> detailsBack;
            default -> Screen.MENU;
        };
    }

    private JComponent content() {
        return switch (screen) {
            case MENU -> menu();
            case LOGIN -> credentials(false);
            case REGISTER -> credentials(true);
            case PROFILE -> profile();
            case HELP -> guide();
            case SETTINGS -> settings();
            case DIFFICULTY -> difficulty();
            case ARMORY -> armory();
            case ACHIEVEMENTS -> achievements();
            case LOGS -> stationLogs();
            case LOAD -> load();
            case HISTORY -> history();
            case RANK -> leaderboard();
            case PLAY -> play();
            case MAP -> mapPage();
            case INVENTORY -> supplies();
            case OBJECTIVES -> objectives();
            case PAUSE -> pause();
            case WIN, LOSE -> result();
        };
    }

    private boolean allStagesUnlockedByMode() {
        return player != null || !database.configured();
    }

    private JPanel menu() {
        JPanel choices = column(
                label(Lang.t("CHIẾN DỊCH THOÁT HIỂM", "ESCAPE CAMPAIGN"), 13, ACCENT, true),
                label(Lang.t("Trạm mất liên lạc", "Station Offline"), 30, TEXT, true),
                text(Lang.t("Vượt 10 khu vực mê cung, thu thập coin\nvà mở khóa bộ đồ phi hành gia.",
                        "Survive 10 maze sectors, gather coins,\nand unlock astronaut suits.")),
                label(campaign.distinctStagesCleared() + "/" + Mission.Scenario.values().length
                        + Lang.t(" màn  ·  ", " stages  ·  ")
                        + campaign.coins() + " Coin  ·  "
                        + campaign.selected().label(), 14, GOLD, true));
        choices.add(Box.createVerticalStrut(14));
        JButton start = button(Lang.t("Bắt đầu nhiệm vụ", "Start Mission"), true, () -> {
            if (confirmAbandon()) open(Screen.DIFFICULTY);
        });
        start.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (mission != null && mission.status == Mission.Status.RUNNING) {
            choices.add(grid(2, start, button(Lang.t("Tiếp tục nhiệm vụ", "Continue Mission"), false,
                    () -> open(Screen.PLAY))));
        } else if (mission != null && player != null && !resultSaved) {
            choices.add(grid(2, start, button(Lang.t("Xem kết quả chưa lưu", "Unsaved Result"), false,
                    () -> open(mission.status == Mission.Status.WON ? Screen.WIN : Screen.LOSE))));
        } else {
            choices.add(start);
        }
        choices.add(Box.createVerticalGlue());
        choices.add(Box.createVerticalStrut(16));
        choices.add(grid(2,
                button(Lang.t("Kho trang phục", "Armory & Shop"), false, () -> open(Screen.ARMORY)),
                button(Lang.t("Thành tích", "Achievements"), false, () -> open(Screen.ACHIEVEMENTS)),
                button(Lang.t("Tải lượt chơi", "Load Run"), false, () -> requireAccount(Screen.LOAD)),
                button(Lang.t("Cài đặt", "Settings"), false, () -> open(Screen.SETTINGS))));
        choices.add(Box.createVerticalStrut(12));
        choices.add(player == null
                ? grid(2, button(Lang.t("Đăng nhập", "Sign In"), false, () -> open(Screen.LOGIN)),
                        button(Lang.t("Đăng ký", "Register"), false, () -> open(Screen.REGISTER)))
                : grid(2, button(Lang.t("Hồ sơ", "Profile"), false, () -> open(Screen.PROFILE)),
                        button(Lang.t("Lịch sử", "History"), false, () -> open(Screen.HISTORY))));
        choices.setPreferredSize(new Dimension(415, 490));
        card(choices);
        JPanel panel = split(choices, new StationMap(null, false), BorderLayout.WEST);
        String progressStatus = player != null
                ? Lang.t("Tạm dừng trong nhiệm vụ để lưu tiến độ.",
                        "Pause during a mission to save your progress.")
                : !database.configured()
                        ? Lang.t("Chế độ Offline: chơi trọn bộ 10 màn, lưu tiến trình trên máy. Kết nối SQL Server để đồng bộ & BXH.",
                                "Offline mode: all 10 stages playable with local saves. Connect SQL Server for cloud sync & leaderboard.")
                        : Lang.t("Chế độ khách chơi tối đa " + Campaign.GUEST_STAGE_LIMIT
                                + " màn đầu. Đăng nhập để mở đủ 10 màn và lưu SQL Server.",
                                "Guest mode unlocks the first " + Campaign.GUEST_STAGE_LIMIT
                                        + " stages. Sign in for all 10 stages & SQL Server saves.");
        if (persistCampaign && !campaign.writable()) {
            progressStatus = Lang.t(
                    "Không ghi được hồ sơ trên máy. Mở khóa hiện chỉ được giữ trong phiên này.",
                    "Unable to write local profile. Unlocks will persist only for this session.");
        }
        panel.add(label(progressStatus, 14, MUTED, false), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel guide() {
        return grid(2,
                guideSection(Lang.t("Điều khiển", "Controls"), Lang.t("""
                        WASD hoặc phím mũi tên · Di chuyển
                        E · Thu thập, ngắt laser U, dịch chuyển 1-2
                        F · Dùng bình oxy         Q · Vá bộ đồ
                        I · Túi đồ   M · Bản đồ   J · Nhiệm vụ
                        Esc · Tạm dừng hoặc quay lại
                        - / + · Giảm hoặc tăng âm lượng nhạc nền
                        """, """
                        WASD or Arrow Keys · Move
                        E · Gather, flip laser switch U, warp 1–2
                        F · Use oxygen tank       Q · Patch suit
                        I · Inventory  M · Map    J · Objectives
                        Esc · Pause or go back
                        - / + · Decrease or increase music volume
                        """)),
                guideSection(Lang.t("Thoát hiểm & Skin", "Escape & Skins"), Lang.t("""
                        Nhặt 2 hợp kim M rồi nhấn E tại lò phản ứng R.
                        Màn cuối cần thêm lõi N để kích hoạt khoang E.
                        Đi qua ô $ để tự động nhặt coin (+10 coin);
                        két phụ X tặng thêm +20 coin và +200 điểm.
                        Một số skin mở khi qua màn 1, 3, 5, 10; các
                        skin còn lại mua bằng coin trong Kho trang phục.
                        """, """
                        Collect 2 alloys (M) then press E at reactor R.
                        Final stages also need nav core N for pod E.
                        Walk over $ tiles to auto-collect +10 coins;
                        side cache X awards +20 coins and +200 score.
                        Stages 1, 3, 5, 10 unlock milestone skins;
                        buy remaining skins with coins in Armory.
                        """)),
                guideSection(Lang.t("Cạm bẫy & Quái vật", "Traps & Monsters"), Lang.t("""
                        O, P, B hồi oxy/giáp; K mở L; U ngắt laser F.
                        Cổng 1–2 dịch chuyển tức thời qua vách ngăn.
                        Hồ quang A, bẫy gai ^ bật theo nhịp; C, H, V,
                        khí độc G và sinh vật ký sinh W rút giáp và oxy.
                        Từ màn 2 có Drone tuần tra gây hại khi va chạm.
                        """, """
                        O, P, B restore oxygen/suit; K opens L; U kills F.
                        Portals 1–2 warp instantly across bulkheads.
                        Arcs A and spikes ^ cycle on timers; C, H, V,
                        gas G and parasite W drain suit integrity & O2.
                        Stage 2+ patrol drones damage on contact.
                        """)),
                guideSection(Lang.t("Chọn độ khó", "Difficulty"), Lang.t("""
                        Dễ thêm trạm oxy tại lối vào và giảm hư hại.
                        Thường dùng bố trí tiêu chuẩn của từng màn.
                        Khó bắt đầu với 85% oxy và 80% độ bền.
                        Bản đồ có thêm ô rò, ít vật tư oxy hơn,
                        hồ quang bật lâu hơn và bộ đồ dễ hỏng hơn.
                        """, """
                        Easy adds an entrance oxygen station & less damage.
                        Normal uses each sector's standard layout.
                        Hard starts at 85% oxygen and 80% suit integrity.
                        Maps add vacuum leaks, fewer oxygen tanks,
                        longer arc bursts, and deadlier traps.
                        """)));
    }

    private static JPanel guideSection(String heading, String copy) {
        JPanel section = column(label(heading, 20, ACCENT, true), copyBlock(copy.strip(), 6));
        card(section);
        return section;
    }

    private static JTextArea copyBlock(String value, int lines) {
        JTextArea area = text(value);
        int height = lines * area.getFontMetrics(area.getFont()).getHeight();
        area.setPreferredSize(new Dimension(1, height));
        area.setMinimumSize(new Dimension(0, height));
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return area;
    }

    private void requireAccount(Screen destination) {
        if (player == null) {
            JOptionPane.showMessageDialog(frame, Lang.t(
                    "Hãy đăng nhập để tải các lượt chơi của bạn.",
                    "Please sign in to load your saved runs."));
            open(Screen.LOGIN);
        } else if (confirmAbandon()) {
            open(destination);
        }
    }

    private JPanel credentials(boolean register) {
        JTextField username = new JTextField(22);
        JPasswordField password = new JPasswordField(22);
        field(username);
        field(password);
        JLabel userLabel = label(Lang.t("Tên đăng nhập", "Username"), 15, TEXT, true);
        JLabel passwordLabel = label(Lang.t("Mật khẩu", "Password"), 15, TEXT, true);
        userLabel.setLabelFor(username);
        passwordLabel.setLabelFor(password);
        JLabel status = label(" ", 14, RED, false);
        var submit = button(register ? Lang.t("Tạo tài khoản", "Create Account") : Lang.t("Đăng nhập", "Sign In"),
                true, () -> {
                    String name = username.getText();
                    char[] secret = password.getPassword();
                    password.setText("");
                    query(status, () -> {
                        try {
                            Database.Player authenticated = database.authenticate(name, secret, register);
                            List<Database.SavedRun> wins = List.of();
                            Database.ProgressSnapshot progress = null;
                            if (!register) {
                                try {
                                    wins = database.runs(authenticated, false);
                                } catch (java.sql.SQLException | IllegalStateException unavailable) {
                                    // Sign-in succeeded. History can be loaded later.
                                }
                                try {
                                    progress = database.loadProgress(authenticated);
                                } catch (java.sql.SQLException | IllegalStateException unavailable) {
                                    // Progress sync optional on legacy schemas.
                                }
                            }
                            return new SignedIn(authenticated, wins, progress);
                        } finally {
                            Arrays.fill(secret, '\0');
                        }
                    }, authenticated -> {
                        player = authenticated.player();
                        campaign = campaignFor("player-" + player.username());
                        campaign.mergeProgress(authenticated.progress());
                        campaign.mergeWins(authenticated.wins());
                        syncProgressAsync();
                        open(Screen.MENU);
                    });
                });
        frame.getRootPane().setDefaultButton(submit);
        return shelf(column(userLabel, username, passwordLabel, password,
                text(Lang.t("Tên đăng nhập gồm 3–24 ký tự a–z, 0–9 hoặc _. Mật khẩu từ 8 ký tự.",
                        "Username: 3–24 characters (a–z, 0–9, _). Password: at least 8 characters.")),
                submit, button(register ? Lang.t("Đã có tài khoản", "Already have an account")
                        : Lang.t("Tạo tài khoản", "Create Account"), false,
                        () -> open(register ? Screen.LOGIN : Screen.REGISTER)), status));
    }

    private record SignedIn(Database.Player player, List<Database.SavedRun> wins,
            Database.ProgressSnapshot progress) {}

    private JComponent profile() {
        JLabel syncStatus = label(Lang.t(
                "Đã vượt " + campaign.cleared() + "/" + Mission.Scenario.values().length + " màn  ·  "
                        + campaign.coins() + " Coin  ·  " + campaign.achievementCount() + "/"
                        + Achievement.values().length + " Thành tích  ·  EMP: " + campaign.empStock()
                        + "  ·  Pin Oxy: " + campaign.oxygenBoostStock(),
                "Cleared " + campaign.cleared() + "/" + Mission.Scenario.values().length + " stages  ·  "
                        + campaign.coins() + " Coins  ·  " + campaign.achievementCount() + "/"
                        + Achievement.values().length + " Achievements  ·  EMP: " + campaign.empStock()
                        + "  ·  O2 Cells: " + campaign.oxygenBoostStock()),
                14, ACCENT, true);

        JPasswordField currentPass = new JPasswordField(22);
        JPasswordField nextPass = new JPasswordField(22);
        JPasswordField confirmPass = new JPasswordField(22);
        field(currentPass);
        field(nextPass);
        field(confirmPass);
        JLabel passStatus = label(" ", 14, MUTED, false);

        JButton changePassBtn = button(Lang.t("Cập nhật mật khẩu", "Update Password"), false, () -> {
            char[] cur = currentPass.getPassword();
            char[] next = nextPass.getPassword();
            char[] conf = confirmPass.getPassword();
            currentPass.setText("");
            nextPass.setText("");
            confirmPass.setText("");
            if (!Arrays.equals(next, conf)) {
                Arrays.fill(cur, '\0');
                Arrays.fill(next, '\0');
                Arrays.fill(conf, '\0');
                passStatus.setForeground(RED);
                passStatus.setText(Lang.t("Xác nhận mật khẩu mới chưa khớp.",
                        "New password confirmation does not match."));
                return;
            }
            Database.Player owner = player;
            query(passStatus, () -> {
                try {
                    database.changePassword(owner, cur, next);
                    return Lang.t("Đã đổi mật khẩu thành công.", "Password updated successfully.");
                } finally {
                    Arrays.fill(cur, '\0');
                    Arrays.fill(next, '\0');
                    Arrays.fill(conf, '\0');
                }
            }, msg -> {
                passStatus.setForeground(ACCENT);
                passStatus.setText(msg);
            });
        });

        JPanel accountCard = column(
                label(player.username(), 26, TEXT, true),
                syncStatus,
                text(Lang.t("Tiến độ, ví coin, trang phục, thành tích và trang bị được đồng bộ theo tài khoản SQL Server.",
                        "Campaign progress, wallet coins, skins, achievements, and gear sync to your SQL Server account.")),
                grid(3,
                        button(Lang.t("Xem lịch sử nhiệm vụ", "View Mission History"), true, () -> open(Screen.HISTORY)),
                        button(Lang.t("Đồng bộ SQL ngay", "Sync to SQL Now"), false, () -> {
                            Database.Player owner = player;
                            Database.ProgressSnapshot snap = campaign.exportProgress();
                            query(passStatus, () -> {
                                database.saveProgress(owner, snap);
                                return Lang.t("Đã đồng bộ tiến độ lên SQL Server.",
                                        "Synced progress snapshot to SQL Server.");
                            }, msg -> {
                                passStatus.setForeground(ACCENT);
                                passStatus.setText(msg);
                            });
                        }),
                        button(Lang.t("Đăng xuất", "Sign Out"), false, () -> {
                            if (!confirmAbandon()) return;
                            player = null;
                            campaign = campaignFor("guest");
                            mission = null;
                            newAchievements = List.of();
                            savedCheckpoint = null;
                            open(Screen.MENU);
                        })),
                label(Lang.t("Đổi mật khẩu tài khoản", "Change Account Password"), 18, TEXT, true),
                label(Lang.t("Mật khẩu hiện tại", "Current Password"), 14, MUTED, true), currentPass,
                label(Lang.t("Mật khẩu mới (8–128 ký tự)", "New Password (8–128 chars)"), 14, MUTED, true), nextPass,
                label(Lang.t("Xác nhận mật khẩu mới", "Confirm New Password"), 14, MUTED, true), confirmPass,
                changePassBtn, passStatus);
        card(accountCard);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(accountCard, BorderLayout.NORTH);
        JScrollPane sp = scroll(wrapper);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG);
        return sp;
    }

    private JComponent settings() {
        JPanel langRow = grid(2,
                button(Lang.Language.VI.label, Lang.current() == Lang.Language.VI, () -> {
                    Lang.set(Lang.Language.VI);
                    open(Screen.SETTINGS);
                }),
                button(Lang.Language.EN.label, Lang.current() == Lang.Language.EN, () -> {
                    Lang.set(Lang.Language.EN);
                    open(Screen.SETTINGS);
                }));

        JPanel extrasRow = grid(3,
                button(Lang.t("Hướng dẫn chơi", "How to Play"), false, () -> showDetail(Screen.HELP, Screen.SETTINGS)),
                button(Lang.t("Nhật ký trạm", "Station Logs"), false, () -> showDetail(Screen.LOGS, Screen.SETTINGS)),
                button(Lang.t("Bảng xếp hạng", "Leaderboard"), false, () -> showDetail(Screen.RANK, Screen.SETTINGS)));

        JCheckBox gridLabels = new JCheckBox(Lang.t("Hiện tọa độ trên bản đồ", "Show map grid coordinates"),
                coordinates);
        gridLabels.setForeground(TEXT);
        gridLabels.setFont(BODY);
        gridLabels.setOpaque(false);
        gridLabels.addActionListener(event -> {
            coordinates = gridLabels.isSelected();
            saveDisplayConfig();
        });

        JCheckBox fogToggle = new JCheckBox(Lang.t("Chế độ Đèn pin / Tầm nhìn tối (Fog of War)",
                "Flashlight / Fog of War mode"), fogOfWar);
        fogToggle.setForeground(TEXT);
        fogToggle.setFont(BODY);
        fogToggle.setOpaque(false);
        fogToggle.addActionListener(event -> {
            fogOfWar = fogToggle.isSelected();
            saveDisplayConfig();
        });

        JCheckBox musicToggle = new JCheckBox(Lang.t("Bật nhạc nền (OpenGameArt CC0)",
                "Enable background music (OpenGameArt CC0)"), soundtrack.isEnabled());
        musicToggle.setForeground(TEXT);
        musicToggle.setFont(BODY);
        musicToggle.setOpaque(false);
        musicToggle.addActionListener(event -> setMusicEnabled(musicToggle.isSelected()));

        JLabel volumeTitle = label("", 15, TEXT, true);
        JButton volumeDown = button(Lang.t("Giảm âm (−)", "Volume Down (−)"), false,
                () -> adjustVolume(-Soundtrack.VOLUME_STEP));
        JButton volumeUp = button(Lang.t("Tăng âm (+)", "Volume Up (+)"), false,
                () -> adjustVolume(Soundtrack.VOLUME_STEP));
        JProgressBar volumeMeter = meter(Lang.t("Âm lượng nhạc nền", "Music volume"));
        volumeMeter.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        volumeMeter.setToolTipText(Lang.t("Nhấn vào thanh để chọn nhanh mức âm lượng",
                "Click anywhere on the bar to set music volume"));
        volumeMeter.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                int width = volumeMeter.getWidth();
                if (width <= 0) return;
                int raw = (int) Math.round(event.getX() * 100.0 / width);
                int snapped = Math.round(Soundtrack.clampVolume(raw) / (float) Soundtrack.VOLUME_STEP)
                        * Soundtrack.VOLUME_STEP;
                soundtrack.setVolume(snapped);
                if (snapped > 0 && !soundtrack.isEnabled()) {
                    soundtrack.setEnabled(true);
                }
                refreshAudioControls();
            }
        });
        JPanel meterBox = new JPanel(new BorderLayout());
        meterBox.setOpaque(false);
        meterBox.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        meterBox.add(volumeMeter, BorderLayout.CENTER);
        JPanel volumeRow = new JPanel(new BorderLayout(12, 0));
        volumeRow.setOpaque(false);
        volumeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        volumeRow.add(volumeDown, BorderLayout.WEST);
        volumeRow.add(meterBox, BorderLayout.CENTER);
        volumeRow.add(volumeUp, BorderLayout.EAST);
        volumeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, volumeDown.getPreferredSize().height));

        JCheckBox sfxToggle = new JCheckBox(Lang.t("Bật hiệu ứng âm thanh (SFX)",
                "Enable sound effects (SFX)"), sfx.isEnabled());
        sfxToggle.setForeground(TEXT);
        sfxToggle.setFont(BODY);
        sfxToggle.setOpaque(false);
        sfxToggle.addActionListener(event -> setSfxEnabled(sfxToggle.isSelected()));

        JLabel sfxTitle = label("", 15, TEXT, true);
        JButton sfxDown = button(Lang.t("Giảm SFX", "SFX Down"), false,
                () -> adjustSfxVolume(-Sfx.VOLUME_STEP));
        JButton sfxUp = button(Lang.t("Tăng SFX", "SFX Up"), false,
                () -> adjustSfxVolume(Sfx.VOLUME_STEP));
        JProgressBar sfxMeter = meter(Lang.t("Âm lượng hiệu ứng", "SFX volume"));
        sfxMeter.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sfxMeter.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                int width = sfxMeter.getWidth();
                if (width <= 0) return;
                int raw = (int) Math.round(event.getX() * 100.0 / width);
                int snapped = Math.round(Sfx.clampVolume(raw) / (float) Sfx.VOLUME_STEP) * Sfx.VOLUME_STEP;
                sfx.setVolume(snapped);
                if (snapped > 0 && !sfx.isEnabled()) sfx.setEnabled(true);
                refreshAudioControls();
                if (sfx.isAudible()) sfx.play(Sfx.Cue.PICKUP);
            }
        });
        JPanel sfxMeterBox = new JPanel(new BorderLayout());
        sfxMeterBox.setOpaque(false);
        sfxMeterBox.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        sfxMeterBox.add(sfxMeter, BorderLayout.CENTER);
        JPanel sfxRow = new JPanel(new BorderLayout(12, 0));
        sfxRow.setOpaque(false);
        sfxRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sfxRow.add(sfxDown, BorderLayout.WEST);
        sfxRow.add(sfxMeterBox, BorderLayout.CENTER);
        sfxRow.add(sfxUp, BorderLayout.EAST);
        sfxRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, sfxDown.getPreferredSize().height));

        Runnable sync = () -> {
            int level = soundtrack.volume();
            boolean enabled = soundtrack.isEnabled();
            boolean audible = soundtrack.isAudible();
            musicToggle.setSelected(enabled);
            volumeTitle.setText(audible
                    ? Lang.t("Âm lượng nhạc nền: " + level + "%", "Music Volume: " + level + "%")
                    : Lang.t("Âm lượng nhạc nền: " + level + "% (Đang tắt)",
                            "Music Volume: " + level + "% (Muted)"));
            volumeMeter.setValue(level);
            volumeMeter.setString(audible ? level + "%" : level + Lang.t("% (Tắt)", "% (Off)"));
            volumeMeter.setForeground(audible ? ACCENT : MUTED);
            volumeDown.setEnabled(level > Soundtrack.MIN_VOLUME);
            volumeUp.setEnabled(!enabled || level < Soundtrack.MAX_VOLUME);

            int sfxLevel = sfx.volume();
            boolean sfxOn = sfx.isEnabled();
            boolean sfxAudible = sfx.isAudible();
            sfxToggle.setSelected(sfxOn);
            sfxTitle.setText(sfxAudible
                    ? Lang.t("Âm lượng hiệu ứng (SFX): " + sfxLevel + "%", "SFX Volume: " + sfxLevel + "%")
                    : Lang.t("Âm lượng hiệu ứng (SFX): " + sfxLevel + "% (Đang tắt)",
                            "SFX Volume: " + sfxLevel + "% (Muted)"));
            sfxMeter.setValue(sfxLevel);
            sfxMeter.setString(sfxAudible ? sfxLevel + "%" : sfxLevel + Lang.t("% (Tắt)", "% (Off)"));
            sfxMeter.setForeground(sfxAudible ? GOLD : MUTED);
            sfxDown.setEnabled(sfxLevel > Sfx.MIN_VOLUME);
            sfxUp.setEnabled(!sfxOn || sfxLevel < Sfx.MAX_VOLUME);
        };
        sync.run();
        audioRefreshers.add(sync);

        JLabel trackInfo = label(Lang.t("Bản nhạc hiện tại: ", "Current track: ")
                + Soundtrack.title(soundtrack.currentResource()), 13, MUTED, false);
        JLabel status = label(database.configured()
                ? Lang.t("Đã đặt URL kết nối SQL Server.", "SQL Server connection URL is configured.")
                : Lang.t("Chưa cấu hình kết nối. Xem README.md.", "Database not configured. See README.md."),
                14, MUTED, false);

        JPanel content = column(
                label(Lang.t("Ngôn ngữ / Language", "Language / Ngôn ngữ"), 20, TEXT, true), langRow,
                label(Lang.t("Thông tin & Tiện ích", "Info & Extras"), 20, TEXT, true), extrasRow,
                label(Lang.t("Hiển thị & Âm thanh", "Display & Audio"), 20, TEXT, true),
                gridLabels, fogToggle, musicToggle, volumeTitle, volumeRow,
                sfxToggle, sfxTitle, sfxRow, trackInfo,
                label(Lang.t("Cơ sở dữ liệu", "Database"), 20, TEXT, true), status,
                button(Lang.t("Kiểm tra SQL Server", "Test SQL Server"), false, () -> query(status, () -> {
                    database.check();
                    return Lang.t("Đã kết nối và đọc được các bảng của trò chơi.",
                            "Connected and verified game database tables.");
                }, status::setText)));
        card(content);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(content, BorderLayout.NORTH);
        JScrollPane sp = scroll(wrapper);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG);
        return sp;
    }

    private JPanel difficulty() {
        JList<Mission.Scenario> stages = new JList<>(Mission.Scenario.values());
        stages.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stages.setBackground(PANEL);
        stages.setFixedCellHeight(56);
        stages.getAccessibleContext().setAccessibleName(Lang.t("Màn chơi chiến dịch", "Campaign stages"));
        stages.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                Mission.Scenario stage = (Mission.Scenario) value;
                boolean unlockedAll = allStagesUnlockedByMode();
                boolean guestLocked = campaign.guestLocked(stage, unlockedAll);
                String status = guestLocked ? Lang.t("Cần đăng nhập", "Sign in required")
                        : campaign.complete(stage) ? Lang.t("Hoàn tất", "Cleared")
                        : campaign.available(stage) ? Lang.t("Sẵn sàng", "Ready")
                        : Lang.t("Đang khóa", "Locked");
                setText((index + 1) + "   " + stage.label() + "   ·   " + status);
                setFont(BODY.deriveFont(java.awt.Font.BOLD));
                setBackground(selected ? LINE : PANEL);
                setForeground(campaign.available(stage, unlockedAll) ? TEXT : MUTED);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(focus ? ACCENT : getBackground()),
                        BorderFactory.createEmptyBorder(8, 16, 8, 12)));
                return this;
            }
        });
        JLabel title = label("", 25, TEXT, true);
        var briefing = text("");
        briefing.setRows(2);
        briefing.setMinimumSize(new Dimension(0, 44));
        briefing.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JLabel unlock = label("", 15, GOLD, true);
        JButton signInGate = button(Lang.t("Đăng nhập để mở màn 4–10", "Sign in to unlock stages 4–10"),
                false, () -> open(Screen.LOGIN));
        signInGate.setVisible(!allStagesUnlockedByMode());
        JCheckBox bringEmp = new JCheckBox(Lang.t(
                "Mang 1 Xung EMP [X] (Kho: " + campaign.empStock() + ")",
                "Bring 1 EMP Pulse [X] (Stock: " + campaign.empStock() + ")"),
                campaign.empStock() > 0);
        bringEmp.setForeground(campaign.empStock() > 0 ? ACCENT : MUTED);
        bringEmp.setFont(BODY);
        bringEmp.setOpaque(false);
        bringEmp.setEnabled(campaign.empStock() > 0);

        JCheckBox bringBoost = new JCheckBox(Lang.t(
                "Dùng 1 Pin Oxy +25% (Kho: " + campaign.oxygenBoostStock() + ")",
                "Use 1 O2 Booster +25% (Stock: " + campaign.oxygenBoostStock() + ")"),
                false);
        bringBoost.setForeground(campaign.oxygenBoostStock() > 0 ? GOLD : MUTED);
        bringBoost.setFont(BODY);
        bringBoost.setOpaque(false);
        bringBoost.setEnabled(campaign.oxygenBoostStock() > 0);

        JPanel loadoutRow = grid(2, bringEmp, bringBoost);

        JPanel choices = column(title, briefing, unlock, signInGate, loadoutRow,
                label(Lang.t("Độ khó · Oxy hao mỗi giây", "Difficulty · Oxygen drain per second"), 16, MUTED, true));
        JPanel preview = new JPanel(new BorderLayout());
        preview.setBackground(BG);
        Consumer<Mission.Difficulty> showPreview = difficulty -> {
            Mission.Scenario stage = stages.getSelectedValue();
            if (stage == null) return;
            preview.removeAll();
            preview.add(label(Lang.t("Sơ đồ  ·  ", "Preview  ·  ") + difficulty.label()
                    + Lang.t("  ·  Nhạc: ", "  ·  Music: ") + Soundtrack.title(stage.music),
                    13, MUTED, true), BorderLayout.NORTH);
            preview.add(new StationMap(new Mission(difficulty, stage, campaign.selected()), false));
            preview.revalidate();
            preview.repaint();
        };
        JButton[] launchButtons = new JButton[Mission.Difficulty.values().length];
        JPanel[] options = new JPanel[launchButtons.length];
        for (Mission.Difficulty difficulty : Mission.Difficulty.values()) {
            JButton launch = button(difficulty.label() + "  ·  -" + difficulty.drain + "%",
                    difficulty == Mission.Difficulty.NORMAL, () -> {
                        Mission.Scenario stage = stages.getSelectedValue();
                        if (stage == null || !campaign.available(stage, allStagesUnlockedByMode())) return;
                        int empCharges = (bringEmp.isSelected() && campaign.consumeEmpForMission()) ? 1 : 0;
                        boolean o2Boost = bringBoost.isSelected() && campaign.consumeOxygenBoostForMission();
                        if (empCharges > 0 || o2Boost) syncProgressAsync();
                        mission = new Mission(difficulty, stage, campaign.selected(), empCharges, o2Boost);
                        savedCheckpoint = null;
                        nextTickDelay = TICK_MS;
                        resultSaved = false;
                        newClear = false;
                        earnedCoins = 0;
                        newAchievements = List.of();
                        open(Screen.PLAY);
                    });
            launchButtons[difficulty.ordinal()] = launch;
            launch.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    if (launch.isEnabled()) showPreview.accept(difficulty);
                }
            });
            launch.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent event) {
                    if (launch.isEnabled()) showPreview.accept(difficulty);
                }
            });
            options[difficulty.ordinal()] = column(launch, copyBlock(difficulty.description(), 4));
        }
        choices.add(Box.createVerticalStrut(10));
        choices.add(grid(3, options));
        stages.addListSelectionListener(event -> {
            Mission.Scenario stage = stages.getSelectedValue();
            if (stage == null) return;
            boolean unlockedAll = allStagesUnlockedByMode();
            boolean guestLocked = campaign.guestLocked(stage, unlockedAll);
            boolean available = campaign.available(stage, unlockedAll);
            title.setText(stage.label());
            briefing.setText(stage.briefing());
            if (guestLocked) {
                unlock.setForeground(RED);
                unlock.setText(Lang.t(
                        "Chế độ khách giới hạn 3 màn đầu. Đăng nhập để chơi màn " + (stage.ordinal() + 1) + "–10.",
                        "Guest mode is limited to the first 3 stages. Sign in to play stages "
                                + (stage.ordinal() + 1) + "–10."));
            } else if (available) {
                unlock.setForeground(GOLD);
                Skin reward = Skin.rewardForStage(stage.ordinal() + 1);
                if (reward != null) {
                    unlock.setText(Lang.t("Thưởng vượt màn  ·  ", "Stage clear skin  ·  ")
                            + reward.label() + " (" + reward.tier.label() + ")");
                } else {
                    unlock.setText(Lang.t(
                            "Nhặt coin ($) trong màn để mua thêm skin tại Kho trang phục",
                            "Collect coins ($) in this sector to buy skins in the Armory"));
                }
            } else {
                unlock.setForeground(GOLD);
                unlock.setText(Lang.t("Cần vượt  ·  ", "Requires clearing  ·  ")
                        + Mission.Scenario.values()[stage.ordinal() - 1].label());
            }
            signInGate.setVisible(guestLocked);
            for (JButton launch : launchButtons) launch.setEnabled(available);
            showPreview.accept(Mission.Difficulty.NORMAL);
        });
        int maxIdx = !allStagesUnlockedByMode()
                ? Math.min(campaign.cleared(), Campaign.GUEST_STAGE_LIMIT - 1)
                : Math.min(campaign.cleared(), Mission.Scenario.values().length - 1);
        stages.setSelectedIndex(maxIdx);
        var stageList = scroll(stages);
        stageList.setPreferredSize(new Dimension(385, 420));
        JPanel briefingPanel = new JPanel(new BorderLayout(0, 12));
        briefingPanel.setOpaque(false);
        card(choices);
        briefingPanel.add(choices, BorderLayout.NORTH);
        briefingPanel.add(preview, BorderLayout.CENTER);
        return split(stageList, briefingPanel, BorderLayout.WEST);
    }

    private JPanel armory() {
        int normalCount = 0;
        int premiumCount = 0;
        int ownedCount = 0;
        for (Skin skin : Skin.values()) {
            if (skin.tier == Skin.Tier.NORMAL) normalCount++;
            else premiumCount++;
            if (campaign.available(skin)) ownedCount++;
        }

        JPanel walletBar = new JPanel(new BorderLayout(16, 0));
        card(walletBar);
        JLabel coinBadge = label(Lang.t("Coin hiện có: ", "Coins: ") + campaign.coins(), 20, GOLD, true);
        coinBadge.setIcon(StationMap.itemIcon('$'));
        coinBadge.setIconTextGap(12);
        walletBar.add(coinBadge, BorderLayout.WEST);
        walletBar.add(column(
                label(Lang.t("Đã sở hữu: ", "Owned: ") + ownedCount + "/" + Skin.values().length, 16, TEXT, true),
                label(Lang.t("Qua màn 1, 3, 5, 10 mở skin mốc · Mua skin còn lại bằng coin nhặt trong màn",
                        "Stages 1, 3, 5, 10 unlock milestone skins · Buy remaining skins with coins"),
                        13, MUTED, false)), BorderLayout.EAST);

        JPanel filters = grid(3,
                button(Lang.t("Tất cả", "All") + " (" + Skin.values().length + ")", armoryFilter == null, () -> {
                    armoryFilter = null;
                    open(Screen.ARMORY);
                }),
                button(Skin.Tier.NORMAL.label() + " (" + normalCount + ")", armoryFilter == Skin.Tier.NORMAL, () -> {
                    armoryFilter = Skin.Tier.NORMAL;
                    open(Screen.ARMORY);
                }),
                button(Skin.Tier.PREMIUM.label() + " (" + premiumCount + ")", armoryFilter == Skin.Tier.PREMIUM, () -> {
                    armoryFilter = Skin.Tier.PREMIUM;
                    open(Screen.ARMORY);
                }));

        JPanel gridPanel = new JPanel(new GridLayout(0, 3, 12, 12));
        gridPanel.setOpaque(false);
        for (Skin skin : Skin.values()) {
            if (armoryFilter != null && skin.tier != armoryFilter) continue;
            boolean equipped = skin == campaign.selected();
            boolean available = campaign.available(skin);
            boolean canBuy = campaign.canBuy(skin);
            JPanel portrait = new JPanel() {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics);
                    Graphics2D g2 = (Graphics2D) graphics;
                    long now = System.currentTimeMillis();
                    skin.paintCardBackdrop(g2, getWidth(), getHeight(), now);
                    int size = Math.min(getWidth() - 28, getHeight() - 20);
                    if (size > 0) skin.paint(g2,
                            (getWidth() - size) / 2, (getHeight() - size) / 2 + 1, size, now);
                }
            };
            portrait.setOpaque(false);
            portrait.setPreferredSize(new Dimension(112, 116));
            portrait.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));

            JButton actionBtn;
            if (equipped) {
                actionBtn = button(Lang.t("Đang mặc", "Equipped"), false, () -> {});
                actionBtn.setEnabled(false);
            } else if (available) {
                actionBtn = button(Lang.t("Trang bị", "Equip"), true, () -> {
                    if (campaign.select(skin)) {
                        sfx.play(Sfx.Cue.PICKUP);
                        syncProgressAsync();
                        open(Screen.ARMORY);
                    }
                });
            } else if (skin.isShopSkin()) {
                String buyCaption = Lang.t("Mua · " + skin.price + " Coin", "Buy · " + skin.price + " Coins");
                actionBtn = button(buyCaption, canBuy, () -> {
                    if (campaign.buy(skin)) {
                        campaign.select(skin);
                        sfx.play(Sfx.Cue.UNLOCK);
                        syncProgressAsync();
                        open(Screen.ARMORY);
                    }
                });
                actionBtn.setEnabled(canBuy);
            } else {
                actionBtn = button(Lang.t("Đang khóa", "Locked"), false, () -> {});
                actionBtn.setEnabled(false);
            }

            String requirement;
            if (available) {
                requirement = skin.suit();
            } else if (skin.achievementUnlock) {
                requirement = Lang.t(
                        skin.price + " Coin / 1 thành tựu Ẩn / 20 thành tựu",
                        skin.price + " Coins / 1 Hidden / 20 Achievements");
            } else if (skin.isShopSkin()) {
                int missing = Math.max(0, skin.price - campaign.coins());
                requirement = missing == 0
                        ? Lang.t("Đủ coin để mua ngay", "Enough coins to buy now")
                        : Lang.t("Cần thêm " + missing + " coin (Giá: " + skin.price + ")",
                                "Need " + missing + " more coins (Price: " + skin.price + ")");
            } else if (!allStagesUnlockedByMode() && skin.unlockStage > Campaign.GUEST_STAGE_LIMIT) {
                requirement = Lang.t("Đăng nhập & qua màn " + skin.unlockStage,
                        "Sign in & clear Stage " + skin.unlockStage);
            } else {
                requirement = Lang.t("Qua màn " + skin.unlockStage + " để mở",
                        "Clear Stage " + skin.unlockStage + " to unlock");
            }
            JLabel tierLabel = label(skin.tier.label()
                    + (skin.tier == Skin.Tier.PREMIUM ? "  ·  " + skin.effect() : ""),
                    12, skin.tier == Skin.Tier.PREMIUM ? GOLD : ACCENT, true);
            JPanel card = column(portrait, label(skin.label(), 18, skin.accent, true),
                    tierLabel, label(requirement, 13, MUTED, false), actionBtn);
            card(card);
            if (skin.tier == Skin.Tier.PREMIUM) {
                Color innerEdge = new Color(skin.accent.getRed(), skin.accent.getGreen(), skin.accent.getBlue(), 135);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(GOLD),
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(innerEdge),
                                BorderFactory.createEmptyBorder(14, 14, 14, 14))));
            }
            gridPanel.add(card);
        }
        armoryGrid = gridPanel;
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(gridPanel, BorderLayout.NORTH);
        JScrollPane listScroll = scroll(wrapper);
        listScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.getViewport().setBackground(BG);

        JButton buyEmpBtn = button(Lang.t(
                "Mua Xung EMP · " + Campaign.EMP_PRICE + " Coin (Kho " + campaign.empStock() + "/"
                        + Campaign.EMP_MAX_STOCK + ")",
                "Buy EMP Pulse · " + Campaign.EMP_PRICE + " Coins (Stock " + campaign.empStock() + "/"
                        + Campaign.EMP_MAX_STOCK + ")"),
                campaign.canBuyEmp(), () -> {
                    if (campaign.buyEmp()) {
                        sfx.play(Sfx.Cue.COIN);
                        syncProgressAsync();
                        open(Screen.ARMORY);
                    }
                });
        buyEmpBtn.setEnabled(campaign.canBuyEmp());

        JButton buyBoostBtn = button(Lang.t(
                "Mua Pin Oxy +25% · " + Campaign.OXYGEN_BOOST_PRICE + " Coin (Kho "
                        + campaign.oxygenBoostStock() + "/" + Campaign.OXYGEN_BOOST_MAX_STOCK + ")",
                "Buy O2 Booster +25% · " + Campaign.OXYGEN_BOOST_PRICE + " Coins (Stock "
                        + campaign.oxygenBoostStock() + "/" + Campaign.OXYGEN_BOOST_MAX_STOCK + ")"),
                campaign.canBuyOxygenBoost(), () -> {
                    if (campaign.buyOxygenBoost()) {
                        sfx.play(Sfx.Cue.COIN);
                        syncProgressAsync();
                        open(Screen.ARMORY);
                    }
                });
        buyBoostBtn.setEnabled(campaign.canBuyOxygenBoost());

        JPanel gearBar = column(
                label(Lang.t("Trang bị chiến thuật (mang vào màn chơi)",
                        "Tactical Gear (deployable in missions)"), 14, ACCENT, true),
                grid(2, buyEmpBtn, buyBoostBtn));
        card(gearBar);

        JPanel topPanel = new JPanel(new BorderLayout(0, 10));
        topPanel.setOpaque(false);
        topPanel.add(walletBar, BorderLayout.NORTH);
        topPanel.add(gearBar, BorderLayout.CENTER);
        topPanel.add(filters, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(listScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel achievements() {
        int unlocked = campaign.achievementCount();
        int total = Achievement.values().length;
        JProgressBar progress = new JProgressBar(0, total);
        progress.setValue(unlocked);
        progress.setForeground(unlocked == total ? GOLD : ACCENT);
        progress.setBackground(BG);
        progress.setStringPainted(true);
        progress.setString(unlocked + " / " + total);
        progress.setFont(MONO);
        progress.setPreferredSize(new Dimension(220, 24));
        progress.getAccessibleContext().setAccessibleName(Lang.t("Tiến độ thành tích", "Achievement progress"));

        JPanel summary = new JPanel(new BorderLayout(16, 0));
        card(summary);
        summary.add(column(label(Lang.t("Tiến độ thành tích", "Achievement Progress"), 20, TEXT, true),
                label(unlocked + "/" + total
                        + Lang.t(" thành tích đã mở khóa  ·  (10 Dễ · 20 Khá · 10 Khó · 6 Ẩn)",
                                " achievements unlocked  ·  (10 Easy · 20 Medium · 10 Hard · 6 Hidden)"),
                        14, GOLD, true)), BorderLayout.WEST);
        JPanel barBox = new JPanel(new java.awt.GridBagLayout());
        barBox.setOpaque(false);
        barBox.add(progress);
        summary.add(barBox, BorderLayout.EAST);

        int[] counts = new int[Achievement.Tier.values().length];
        for (Achievement achievement : Achievement.values()) counts[achievement.tier.ordinal()]++;
        JPanel filters = grid(5,
                button(Lang.t("Tất cả", "All") + " (" + total + ")", achievementFilter == null, () -> {
                    achievementFilter = null;
                    open(Screen.ACHIEVEMENTS);
                }),
                button(Achievement.Tier.EASY.label() + " (" + counts[0] + ")",
                        achievementFilter == Achievement.Tier.EASY, () -> {
                            achievementFilter = Achievement.Tier.EASY;
                            open(Screen.ACHIEVEMENTS);
                        }),
                button(Achievement.Tier.MEDIUM.label() + " (" + counts[1] + ")",
                        achievementFilter == Achievement.Tier.MEDIUM, () -> {
                            achievementFilter = Achievement.Tier.MEDIUM;
                            open(Screen.ACHIEVEMENTS);
                        }),
                button(Achievement.Tier.HARD.label() + " (" + counts[2] + ")",
                        achievementFilter == Achievement.Tier.HARD, () -> {
                            achievementFilter = Achievement.Tier.HARD;
                            open(Screen.ACHIEVEMENTS);
                        }),
                button(Achievement.Tier.HIDDEN.label() + " (" + counts[3] + ")",
                        achievementFilter == Achievement.Tier.HIDDEN, () -> {
                            achievementFilter = Achievement.Tier.HIDDEN;
                            open(Screen.ACHIEVEMENTS);
                        }));

        JPanel cards = new JPanel(new GridLayout(0, 2, 12, 10));
        cards.setOpaque(false);
        for (Achievement achievement : Achievement.values()) {
            if (achievementFilter != null && achievement.tier != achievementFilter) continue;
            boolean earned = campaign.unlocked(achievement);
            boolean masked = !earned && achievement.tier == Achievement.Tier.HIDDEN;
            JLabel icon = new JLabel(StationMap.itemIcon(masked ? '?' : achievement.icon));
            String displayTitle = masked ? Lang.t("Thành tựu ẩn", "Hidden Achievement") : achievement.title();
            String displayDesc = masked ? achievement.hiddenHint() : achievement.description();
            String statusText = earned ? Lang.t("Đã mở khóa", "Unlocked") : Lang.t("Chưa đạt", "Locked");
            JLabel title = label(displayTitle, 17, earned ? achievement.color : MUTED, true);
            title.getAccessibleContext().setAccessibleName(displayTitle + " · " + statusText);
            JLabel state = label("[" + achievement.tier.label() + "]  " + statusText,
                    12, earned ? GOLD : achievement.tier.color, true);
            JPanel top = new JPanel(new BorderLayout(8, 0));
            top.setOpaque(false);
            top.add(title, BorderLayout.CENTER);
            top.add(state, BorderLayout.EAST);
            JPanel tile = new JPanel(new BorderLayout(14, 0));
            card(tile);
            tile.add(icon, BorderLayout.WEST);
            tile.add(column(top, copyBlock(displayDesc, 2)), BorderLayout.CENTER);
            cards.add(tile);
        }
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(cards, BorderLayout.NORTH);
        JScrollPane listScroll = scroll(wrapper);
        listScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.getViewport().setBackground(BG);

        JPanel topPanel = new JPanel(new BorderLayout(0, 10));
        topPanel.setOpaque(false);
        topPanel.add(summary, BorderLayout.NORTH);
        topPanel.add(filters, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(listScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel stationLogs() {
        JList<StationLog> logs = new JList<>(StationLog.values());
        logs.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        logs.setBackground(PANEL);
        logs.setFixedCellHeight(54);
        logs.getAccessibleContext().setAccessibleName(Lang.t("Danh sách nhật ký trạm", "Station logs list"));
        logs.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                StationLog entry = (StationLog) value;
                boolean unlocked = entry.unlocked(campaign);
                setText(entry.code + "  " + entry.title() + "  ·  "
                        + (unlocked ? Lang.t("Đã mở", "Unlocked") : Lang.t("Khóa", "Locked")));
                setFont(BODY.deriveFont(java.awt.Font.BOLD));
                setBackground(selected ? LINE : PANEL);
                setForeground(unlocked ? TEXT : MUTED);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(focus ? ACCENT : getBackground()),
                        BorderFactory.createEmptyBorder(8, 12, 8, 12)));
                return this;
            }
        });

        JLabel meta = label("", 13, ACCENT, true);
        JLabel title = label("", 24, TEXT, true);
        JLabel author = label("", 13, MUTED, false);
        JTextArea body = new JTextArea();
        body.setEditable(false);
        body.setOpaque(true);
        body.setBackground(BG);
        body.setForeground(TEXT);
        body.setFont(BODY);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JTextArea tip = copyBlock("", 2);
        JPanel tipBox = column(label(Lang.t("Ghi chú chiến thuật", "Tactical Note"), 13, GOLD, true), tip);
        tipBox.setOpaque(true);
        tipBox.setBackground(BG);
        tipBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        JPanel detail = new JPanel(new BorderLayout(0, 14));
        card(detail);
        detail.add(column(meta, title, author), BorderLayout.NORTH);
        detail.add(scroll(body), BorderLayout.CENTER);
        detail.add(tipBox, BorderLayout.SOUTH);

        logs.addListSelectionListener(event -> {
            StationLog entry = logs.getSelectedValue();
            if (entry == null) return;
            boolean unlocked = entry.unlocked(campaign);
            meta.setText(entry.code + "  ·  " + entry.sector() + "  ·  "
                    + (unlocked ? Lang.t("ĐÃ GIẢI MÃ", "DECRYPTED") : Lang.t("ĐANG KHÓA", "ENCRYPTED")));
            meta.setForeground(unlocked ? ACCENT : RED);
            title.setText(entry.title());
            author.setText(unlocked
                    ? Lang.t("Nguồn: ", "Source: ") + entry.author()
                    : Lang.t("Quyền truy cập: Đang khóa", "Access: Locked"));
            body.setForeground(unlocked ? TEXT : MUTED);
            body.setText(unlocked ? entry.body()
                    : Lang.t("Bản ghi đang được mã hóa.\n\n", "This log is encrypted.\n\n") + entry.unlockRequirement());
            body.setCaretPosition(0);
            tip.setText(unlocked ? entry.tip()
                    : Lang.t("Giải mã bản ghi để xem ghi chú chiến thuật.", "Decrypt this log to reveal tactical notes."));
        });
        logs.setSelectedIndex(0);

        var logList = scroll(logs);
        logList.setPreferredSize(new Dimension(420, 420));
        JPanel panel = split(logList, detail, BorderLayout.WEST);
        panel.add(label(Lang.t("Đã giải mã ", "Decrypted ") + campaign.unlockedLogCount() + "/"
                + StationLog.values().length + Lang.t(" bản ghi trạm.", " station logs."),
                14, MUTED, false), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel play() {
        map = new StationMap(mission, coordinates, fogOfWar);
        eventText = label(mission.message, 14, TEXT, false);
        objective = label("", 18, TEXT, true);
        sideObjective = label("", 13, GOLD, true);
        alloys = label("0", 22, GOLD, true);
        tanks = label("0", 22, ACCENT, true);
        patches = label("0", 22, TEXT, true);
        runCoins = label("Coin: 0", 14, GOLD, true);
        elapsed = label("", 15, ACCENT, true);
        elapsed.setFont(MONO);
        actionButton = button(Lang.t("Tương tác  [E]", "Interact  [E]"), true, () -> act(mission::interact));
        empButton = button(Lang.t("Xung EMP  [X]", "EMP Pulse  [X]"), false, () -> act(mission::useEmp));
        oxygen = meter(Lang.t("Oxy", "Oxygen"));
        health = meter(Lang.t("Độ bền bộ đồ", "Suit integrity"));

        JPanel stageBar = new JPanel(new BorderLayout(8, 0));
        stageBar.setOpaque(false);
        stageBar.add(label(mission.scenario.label() + "  /  " + mission.difficulty.label(), 14, ACCENT, true),
                BorderLayout.WEST);
        stageBar.add(runCoins, BorderLayout.EAST);
        stageBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JPanel controls = column(
                stageBar,
                column(label(Lang.t("Mục tiêu kế tiếp", "Next Objective"), 13, MUTED, false), objective, sideObjective),
                grid(2, column(label(Lang.t("Oxy", "Oxygen"), 14, TEXT, true), oxygen),
                        column(label(Lang.t("Độ bền", "Suit"), 14, TEXT, true), health)),
                grid(3, counter(Lang.t("Hợp kim", "Alloys"), alloys),
                        counter(Lang.t("Oxy · F", "O2 · F"), tanks),
                        counter(Lang.t("Vá · Q", "Patch · Q"), patches)),
                actionButton,
                empButton,
                button(Lang.t("Tạm dừng  [Esc]", "Pause  [Esc]"), false, () -> open(Screen.PAUSE)));
        controls.setPreferredSize(new Dimension(320, 440));
        card(controls);
        JPanel panel = split(controls, map, BorderLayout.EAST);
        JPanel footer = new JPanel(new BorderLayout(14, 0));
        footer.add(column(eventText, label(Lang.t(
                "WASD / mũi tên  ·  Đi     E  ·  Hành động     X  ·  EMP     I  ·  Túi     M  ·  Bản đồ",
                "WASD / Arrows  ·  Move     E  ·  Action     X  ·  EMP     I  ·  Pack     M  ·  Map"),
                13, MUTED, false)));
        footer.add(elapsed, BorderLayout.EAST);
        card(footer);
        panel.add(footer, BorderLayout.SOUTH);
        for (String key : List.of("W", "UP")) bind(panel, key, () -> act(() -> mission.move(0, -1)));
        for (String key : List.of("S", "DOWN")) bind(panel, key, () -> act(() -> mission.move(0, 1)));
        for (String key : List.of("A", "LEFT")) bind(panel, key, () -> act(() -> mission.move(-1, 0)));
        for (String key : List.of("D", "RIGHT")) bind(panel, key, () -> act(() -> mission.move(1, 0)));
        bind(panel, "E", () -> act(mission::interact));
        bind(panel, "F", () -> act(mission::useTank));
        bind(panel, "Q", () -> act(mission::usePatch));
        bind(panel, "X", () -> act(mission::useEmp));
        bind(panel, "I", () -> showDetail(Screen.INVENTORY, Screen.PLAY));
        bind(panel, "M", () -> showDetail(Screen.MAP, Screen.PLAY));
        bind(panel, "J", () -> showDetail(Screen.OBJECTIVES, Screen.PLAY));
        bind(panel, "ESCAPE", () -> open(Screen.PAUSE));
        updateHud();
        return panel;
    }

    private void showDetail(Screen target, Screen backScreen) {
        detailsBack = backScreen;
        open(target);
    }

    private static JPanel counter(String name, JLabel value) {
        JPanel counter = new JPanel(new BorderLayout(0, 4));
        counter.setBackground(BG);
        counter.setPreferredSize(new Dimension(82, 62));
        counter.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(7, 8, 7, 8)));
        counter.add(value, BorderLayout.NORTH);
        counter.add(label(name, 12, MUTED, false), BorderLayout.SOUTH);
        return counter;
    }

    private static JProgressBar meter(String name) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setForeground(ACCENT);
        bar.setBackground(BG);
        bar.setStringPainted(true);
        bar.setFont(MONO);
        bar.setPreferredSize(new Dimension(120, 22));
        bar.getAccessibleContext().setAccessibleName(name);
        return bar;
    }

    private void updateHud() {
        oxygen.setMaximum(mission.maxOxygen());
        oxygen.setValue(mission.oxygen);
        oxygen.setString(mission.oxygen + "%");
        oxygen.setForeground(mission.oxygen <= 25 ? RED : ACCENT);
        health.setValue(mission.health);
        health.setForeground(mission.health <= 30 ? RED : GOLD);
        String next;
        if (mission.repaired && mission.needsNavCore() && !mission.hasNavCore()) {
            next = Lang.t("Tìm lõi dẫn đường", "Find navigation core N");
        } else if (mission.repaired) {
            next = Lang.t("Đến khoang sơ tán", "Reach the escape pod");
        } else if (mission.kits > 0) {
            next = Lang.t("Đến lò phản ứng", "Go to reactor R");
        } else if (mission.scrap >= 2) {
            next = Lang.t("Chế tạo hoặc đến lò R", "Craft kit or go to R");
        } else {
            next = Lang.t("Thu hợp kim  ", "Gather alloys  ") + mission.scrap + "/2";
        }
        objective.setText(next);
        if (mission.hasSideQuest()) {
            sideObjective.setText(mission.sideQuestDone()
                    ? Lang.t("Phụ: Đã mở két X (+200đ, +20 Coin)", "Side: Cache X opened (+200pts, +20 Coins)")
                    : Lang.t("Phụ: ", "Side: ") + mission.scenario.sideQuest());
            sideObjective.setForeground(mission.sideQuestDone() ? ACCENT : GOLD);
        } else {
            sideObjective.setText("");
        }
        alloys.setText(Integer.toString(mission.scrap));
        tanks.setText(Integer.toString(mission.tanks));
        patches.setText(Integer.toString(mission.patches));
        runCoins.setText("Coin: " + mission.coins);
        elapsed.setText(String.format(java.util.Locale.ROOT, "%02d:%02d", mission.seconds / 60, mission.seconds % 60));
        String action = mission.interaction();
        actionButton.setText(action == null ? Lang.t("Tương tác  [E]", "Interact  [E]") : action + "  [E]");
        actionButton.setEnabled(action != null);
        if (empButton != null) {
            if (mission.isEmpStunned()) {
                empButton.setText(Lang.t("EMP đang choáng (" + mission.empStunTicks + "s)",
                        "EMP Active (" + mission.empStunTicks + "s)"));
                empButton.setEnabled(false);
            } else {
                empButton.setText(Lang.t("Xung EMP (" + mission.empCharges + ")  [X]",
                        "EMP Pulse (" + mission.empCharges + ")  [X]"));
                empButton.setEnabled(mission.empCharges > 0);
            }
        }
        eventText.setText(mission.message);
        map.getAccessibleContext().setAccessibleDescription(
                Lang.t("Vị trí ", "Position ") + mission.x + ", " + mission.y + ". " + mission.message);
        ensurePlayEffectTimer();
        map.repaint();
    }

    private void act(Runnable action) {
        int prevHitSeq = mission.lastHit == null ? 0 : mission.lastHit.sequence();
        int prevCoinSeq = mission.lastCoinPickup == null ? 0 : mission.lastCoinPickup.sequence();
        int prevActionSeq = mission.lastActionFx == null ? 0 : mission.lastActionFx.sequence();
        int prevStepSeq = mission.stepSequence;

        action.run();

        boolean hitTriggered = mission.lastHit != null && mission.lastHit.sequence() != prevHitSeq;
        boolean coinTriggered = mission.lastCoinPickup != null && mission.lastCoinPickup.sequence() != prevCoinSeq;
        boolean actionTriggered = mission.lastActionFx != null && mission.lastActionFx.sequence() != prevActionSeq;
        boolean stepTriggered = mission.stepSequence != prevStepSeq;

        if (mission.status != Mission.Status.RUNNING) {
            sfx.play(mission.status == Mission.Status.WON ? Sfx.Cue.WIN : Sfx.Cue.LOSE);
            earnedCoins = campaign.bankCoins(mission);
            if (mission.status == Mission.Status.WON) {
                newClear = campaign.clear(mission.scenario);
                newAchievements = campaign.recordWin(mission);
            } else {
                newClear = false;
                newAchievements = List.of();
            }
            syncProgressAsync();
            open(mission.status == Mission.Status.WON ? Screen.WIN : Screen.LOSE);
        } else {
            if (hitTriggered) {
                sfx.play(mission.lastHit.kind() == Mission.HitKind.MONSTER ? Sfx.Cue.MONSTER : Sfx.Cue.HIT);
            } else if (actionTriggered) {
                switch (mission.lastActionFx.kind()) {
                    case EMP -> {
                        sfx.play(Sfx.Cue.EMP);
                        if (map != null) map.showToast(
                                Lang.t("Xung EMP kích hoạt", "EMP Pulse Fired"),
                                Lang.t("Drone & Quái vật bị vô hiệu hóa " + Mission.EMP_STUN_DURATION + " giây",
                                        "Drones & parasites stunned for " + Mission.EMP_STUN_DURATION + "s"),
                                ACCENT);
                    }
                    case WARP -> sfx.play(Sfx.Cue.WARP);
                    case REPAIR -> {
                        sfx.play(Sfx.Cue.REPAIR);
                        if (map != null) map.showToast(
                                Lang.t("Lò phản ứng đã hoạt động", "Reactor Online"),
                                Lang.t("Di chuyển đến khoang thoát hiểm E", "Head to escape pod E"),
                                GOLD);
                    }
                    case CRAFT -> sfx.play(Sfx.Cue.CRAFT);
                    case HEAL, REFILL -> sfx.play(Sfx.Cue.HEAL);
                    case CACHE -> {
                        sfx.play(Sfx.Cue.UNLOCK);
                        if (map != null) map.showToast(
                                Lang.t("Nhiệm vụ phụ hoàn tất!", "Side Quest Complete!"),
                                Lang.t("+1 Oxy · +1 Vá · +20 Coin · +200 điểm",
                                        "+1 O2 · +1 Patch · +20 Coins · +200 pts"),
                                GOLD);
                    }
                    case LASER_OFF -> {
                        sfx.play(Sfx.Cue.UNLOCK);
                        if (map != null) map.showToast(
                                Lang.t("Lưới laser đã ngắt", "Laser Grid Offline"),
                                Lang.t("Toàn bộ rào chắn F đã tắt an toàn",
                                        "All F laser barriers are now disabled"),
                                ACCENT);
                    }
                    case GATHER -> sfx.play(Sfx.Cue.PICKUP);
                }
            } else if (coinTriggered) {
                sfx.play(Sfx.Cue.COIN);
            } else if (stepTriggered) {
                sfx.play(Sfx.Cue.STEP);
            }
            updateHud();
        }
    }

    private JPanel mapPage() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(new StationMap(mission, coordinates));
        JPanel legend = column(
                label(Lang.t(
                        "S  Xuất phát     D  Cửa nối     M  Hợp kim     O  Bình oxy     $  Coin (+10)     X  Két phụ",
                        "S  Start     D  Door     M  Alloy     O  Oxygen     $  Coin (+10)     X  Side Cache"),
                        14, MUTED, false),
                label(Lang.t(
                        "H  Rò rỉ năng lượng     R  Lò phản ứng     E  Khoang thoát hiểm",
                        "H  Energy Leak     R  Reactor     E  Escape Pod")
                        + (mission.hasDrone()
                                ? Lang.t("     Drone đỏ  Tuần tra tự động", "     Red Drone  Patrol") : ""),
                        14, MUTED, false));
        if (mission.scenario.ordinal() >= Mission.Scenario.BLACKOUT.ordinal()
                || mission.difficulty != Mission.Difficulty.NORMAL) {
            legend.add(Box.createVerticalStrut(10));
            legend.add(label(Lang.t(
                    "K  Thẻ mở cửa     L  Cửa khóa     V  Vùng mất áp suất     A  Hồ quang     C  Sàn lạnh",
                    "K  Keycard     L  Locked Door     V  Vacuum     A  Electric Arc     C  Cryo Floor"),
                    14, MUTED, false));
            legend.add(Box.createVerticalStrut(8));
            legend.add(label(Lang.t(
                    "P  Miếng vá     B  Trạm oxy     N  Lõi dẫn đường",
                    "P  Suit Patch     B  Oxygen Station     N  Navigation Core"), 14, MUTED, false));
        }
        if (mission.scenario.ordinal() >= Mission.Scenario.BIOLAB.ordinal()) {
            legend.add(Box.createVerticalStrut(8));
            legend.add(label(Lang.t(
                    "^  Bẫy gai     G  Khí độc     F  Tia laser     U  Công tắc laser     1/2  Dịch chuyển     W  Ký sinh",
                    "^  Spikes     G  Toxic Gas     F  Laser     U  Laser Switch     1/2  Portals     W  Parasite"),
                    14, MUTED, false));
        }
        panel.add(legend, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel supplies() {
        JPanel items = new JPanel(new BorderLayout());
        items.setOpaque(false);
        JLabel status = label(mission.message, 14, ACCENT, false);
        Runnable refresh = () -> {
            JPanel slots = new JPanel(new GridLayout(0, 3, 12, 12));
            slots.setOpaque(false);
            addItem(slots, 'M', Lang.t("Hợp kim", "Alloy"), mission.scrap);
            addItem(slots, 'O', Lang.t("Bình oxy", "Oxygen Tank"), mission.tanks);
            addItem(slots, 'T', Lang.t("Bộ sửa chữa", "Repair Kit"), mission.kits);
            addItem(slots, 'P', Lang.t("Miếng vá", "Suit Patch"), mission.patches);
            addItem(slots, 'K', Lang.t("Thẻ mở cửa", "Keycard"), mission.hasKeycard() ? 1 : 0);
            addItem(slots, 'N', Lang.t("Lõi dẫn đường", "Nav Core"), mission.hasNavCore() ? 1 : 0);
            addItem(slots, '$', Lang.t("Coin màn này", "Run Coins"), mission.coins);
            items.removeAll();
            items.add(slots.getComponentCount() == 0
                    ? label(Lang.t("Túi đồ đang trống.", "Inventory is empty."), 16, MUTED, false)
                    : slots);
            status.setText(mission.message);
            items.revalidate();
            items.repaint();
        };
        refresh.run();
        JButton oxygenButton = button(Lang.t("Dùng bình oxy", "Use Oxygen Tank"), true, () -> {
            mission.useTank();
            refresh.run();
        });
        JButton patchButton = button(Lang.t("Dùng miếng vá", "Use Suit Patch"), false, () -> {
            mission.usePatch();
            refresh.run();
        });
        return shelf(column(items,
                text(Lang.t("F nạp tối đa 50% oxy. Q hồi tối đa 35% độ bền.",
                        "F restores up to 50% oxygen. Q restores up to 35% suit integrity.")),
                grid(2, oxygenButton, patchButton), status));
    }

    private static void addItem(JPanel slots, char item, String name, int count) {
        if (count == 0) return;
        JLabel entry = label(name, 15, TEXT, true);
        entry.setIcon(StationMap.itemIcon(item));
        entry.setIconTextGap(12);
        entry.getAccessibleContext().setAccessibleName(name + Lang.t(", số lượng ", ", count ") + count);
        JLabel quantity = label("×" + count, 16, item == '$' ? GOLD : ACCENT, true);
        JPanel slot = new JPanel(new BorderLayout(12, 0));
        card(slot);
        slot.add(entry, BorderLayout.CENTER);
        slot.add(quantity, BorderLayout.EAST);
        slots.add(slot);
    }

    private JPanel objectives() {
        String collection = mission.kits > 0 || mission.repaired
                ? Lang.t("Hoàn tất", "Done")
                : mission.scrap + Lang.t("/2 hợp kim", "/2 alloys");
        List<String> lines = new ArrayList<>();
        if (mission.scenario == Mission.Scenario.DOCK || mission.scenario == Mission.Scenario.NEXUS) {
            lines.add(mission.hasKeycard()
                    ? Lang.t("Thẻ cửa  ·  Đã có", "Keycard  ·  Acquired")
                    : Lang.t("Tìm thẻ K để mở cửa ngăn khu vực.", "Find keycard K to unlock the bulkhead door."));
            lines.add(Lang.t("Lõi dẫn đường  ·  ", "Navigation Core  ·  ")
                    + (mission.hasNavCore() ? Lang.t("Đã có", "Acquired")
                            : Lang.t("Tìm ô N trước khi tới khoang", "Find tile N before launching")));
        } else if (mission.scenario == Mission.Scenario.BLACKOUT) {
            lines.add(mission.hasKeycard()
                    ? Lang.t("Đã có thẻ. Cửa an toàn đã mở.", "Keycard acquired. Security door unlocked.")
                    : Lang.t("Tìm thẻ K để mở cửa an toàn, hoặc mang đủ oxy để đi qua vùng V.",
                            "Find keycard K to unlock the door, or bring enough oxygen to cross zone V."));
        } else if (mission.scenario.ordinal() >= Mission.Scenario.GRID.ordinal()) {
            lines.add(mission.scenario.briefing());
        }
        if (mission.hasLaserSwitch()) {
            lines.add(Lang.t("Lưới laser  ·  ", "Laser Grid  ·  ")
                    + (mission.lasersOff() ? Lang.t("Đã ngắt mạch", "Disabled")
                            : Lang.t("Tìm công tắc U để tắt laser F", "Flip switch U to disable lasers F")));
        }
        if (mission.hasPortals()) {
            lines.add(Lang.t("Cổng lượng tử  ·  Đứng lên ô 1 hoặc 2 và nhấn E để dịch chuyển.",
                    "Quantum Portals  ·  Stand on tile 1 or 2 and press E to warp."));
        }
        lines.add(Lang.t("Thu hợp kim và chế tạo bộ sửa chữa  ·  ", "Collect alloys & craft repair kit  ·  ")
                + collection);
        lines.add(Lang.t("Khôi phục lò phản ứng  ·  ", "Restore reactor  ·  ")
                + (mission.repaired ? Lang.t("Hoàn tất", "Done") : Lang.t("Đang chờ", "Pending")));
        lines.add(Lang.t("Đến khoang thoát hiểm và nhấn E  ·  ", "Reach escape pod & press E  ·  ")
                + (mission.repaired ? Lang.t("Đã cấp điện", "Powered") : Lang.t("Chưa có điện", "Unpowered")));
        if (mission.hasSideQuest()) {
            lines.add(Lang.t("Nhiệm vụ phụ  ·  ", "Side Quest  ·  ") + mission.scenario.sideQuest() + "  ·  "
                    + (mission.sideQuestDone()
                            ? Lang.t("Hoàn tất (+200đ, +20 Coin)", "Done (+200pts, +20 Coins)")
                            : Lang.t("Tìm két X", "Find cache X")));
        }
        if (mission.hasDrone()) {
            lines.add(Lang.t("Cảnh báo an ninh  ·  Tránh va chạm với drone tuần tra trên tuyến màu đỏ.",
                    "Security Alert  ·  Avoid patrol drones along the red dashed lane."));
        }
        if (mission.hasMonster()) {
            lines.add(Lang.t("Cảnh báo sinh vật  ·  Sinh vật ký sinh W truy đuổi ở cự ly gần và rút oxy.",
                    "Bio Alert  ·  Parasite W hunts at close range and drains oxygen."));
        }
        return page(mission.scenario.label(), lines.toArray(String[]::new));
    }

    private JPanel pause() {
        JLabel status = label(player == null
                ? Lang.t("Đăng nhập để sử dụng tính năng lưu tiến độ.", "Sign in to save progress to SQL Server.")
                : " ", 14, MUTED, false);
        var menuBtn = button(Lang.t("Về menu chính", "Main Menu"), false, () -> open(Screen.MENU));
        var resume = button(Lang.t("Tiếp tục", "Resume"), true, () -> open(Screen.PLAY));
        var title = label(Lang.t("Oxy đang được giữ nguyên", "Oxygen timer paused"), 24, TEXT, true);
        JPanel references = grid(3,
                button(Lang.t("Túi đồ", "Inventory"), false, () -> showDetail(Screen.INVENTORY, Screen.PAUSE)),
                button(Lang.t("Bản đồ", "Map"), false, () -> showDetail(Screen.MAP, Screen.PAUSE)),
                button(Lang.t("Nhiệm vụ", "Objectives"), false, () -> showDetail(Screen.OBJECTIVES, Screen.PAUSE)));
        return shelf(player == null ? column(title, resume, references, menuBtn, status)
                : column(title, resume, references,
                        button(Lang.t("Lưu tiến độ", "Save Progress"), false, () -> save(status)), menuBtn, status));
    }

    private JPanel result() {
        JLabel status = label(player == null
                ? Lang.t("Chế độ khách.", "Guest mode.")
                : Lang.t("Lưu để ghi kết quả vào lịch sử nhiệm vụ.", "Save to record this run in your mission history."),
                14, MUTED, false);
        JPanel result = column(
                label(mission.status == Mission.Status.WON
                        ? Lang.t("TÍN HIỆU ĐÃ KHÔI PHỤC", "SIGNAL RESTORED")
                        : Lang.t("MẤT TÍN HIỆU", "SIGNAL LOST"),
                        15, mission.status == Mission.Status.WON ? ACCENT : RED, true),
                label(mission.score() + Lang.t(" điểm", " pts"), 40, TEXT, true),
                text(mission.message),
                label(mission.scenario.label() + "  ·  " + mission.seconds + Lang.t(" giây  ·  ", "s  ·  ")
                        + mission.difficulty.label(), 16, MUTED, false));
        if (earnedCoins > 0) {
            result.add(Box.createVerticalStrut(10));
            result.add(label(Lang.t("Đã thu về +" + earnedCoins + " Coin (Tổng ví: " + campaign.coins() + " Coin)",
                    "Banked +" + earnedCoins + " Coins (Wallet total: " + campaign.coins() + " Coins)"),
                    16, GOLD, true));
        }
        if (mission.status == Mission.Status.WON && mission.sideQuestDone()) {
            result.add(Box.createVerticalStrut(10));
            result.add(label(Lang.t("Đã hoàn thành nhiệm vụ phụ (+200 điểm)",
                    "Side quest completed (+200 pts)"), 15, ACCENT, true));
        }
        if (newClear) {
            int stageNum = mission.scenario.ordinal() + 1;
            Skin reward = Skin.rewardForStage(stageNum);
            if (reward != null) {
                result.add(Box.createVerticalStrut(10));
                result.add(label(Lang.t("Đã mở khóa trang phục  ·  ", "Unlocked suit  ·  ")
                        + reward.label() + " (" + reward.tier.label() + ")", 18, GOLD, true));
            }
            if (stageNum < Mission.Scenario.values().length) {
                result.add(Box.createVerticalStrut(10));
                String nextName = Mission.Scenario.values()[stageNum].label();
                String nextNotice = (!allStagesUnlockedByMode() && stageNum >= Campaign.GUEST_STAGE_LIMIT)
                        ? Lang.t("Màn kế tiếp  ·  " + nextName + " (Đăng nhập SQL Server để mở)",
                                "Next stage  ·  " + nextName + " (Sign in to unlock)")
                        : Lang.t("Màn kế tiếp  ·  ", "Next stage  ·  ") + nextName;
                result.add(label(nextNotice, 16, ACCENT, true));
            }
        }
        if (!newAchievements.isEmpty()) {
            result.add(Box.createVerticalStrut(10));
            String summaryText = newAchievements.size() <= 2
                    ? newAchievements.stream().map(Achievement::title).collect(Collectors.joining(", "))
                    : newAchievements.stream().limit(2).map(Achievement::title).collect(Collectors.joining(", "))
                            + Lang.t(" và " + (newAchievements.size() - 2) + " thành tích khác",
                                    " and " + (newAchievements.size() - 2) + " more");
            result.add(label(Lang.t("Thành tích mới  ·  ", "New achievements  ·  ") + summaryText, 15, GOLD, true));
        }
        if (newClear || newAchievements.contains(Achievement.SIDE_CONTRACT)) {
            result.add(Box.createVerticalStrut(10));
            result.add(label(Lang.t("Đã giải mã bản ghi mới trong Nhật ký trạm.",
                    "Decrypted a new entry in Station Logs."), 14, ACCENT, false));
        }
        if (player != null) {
            result.add(Box.createVerticalStrut(12));
            result.add(button(Lang.t("Lưu kết quả", "Save Result"), true, () -> save(status)));
        }
        result.add(Box.createVerticalStrut(12));
        result.add(button(newClear
                ? Lang.t("Chọn màn tiếp theo", "Next Mission")
                : Lang.t("Chọn màn chơi", "Select Mission"), false, () -> {
                    if (confirmAbandon()) open(Screen.DIFFICULTY);
                }));
        result.add(Box.createVerticalStrut(12));
        result.add(status);
        return shelf(result);
    }

    private void save(JLabel status) {
        Mission current = mission;
        Database.Player owner = player;
        String previousCheckpoint = savedCheckpoint;
        query(status, () -> database.save(owner, current, previousCheckpoint), checkpoint -> {
            savedCheckpoint = checkpoint;
            resultSaved = current.status != Mission.Status.RUNNING;
            status.setText(Lang.t("Đã lưu vào SQL Server.", "Saved to SQL Server."));
        });
    }

    private JPanel load() {
        JLabel status = label(" ", 14, MUTED, false);
        JList<Database.SavedRun> saves = new JList<>();
        saves.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        saves.setFont(BODY);
        saves.setBackground(PANEL);
        saves.setForeground(TEXT);
        saves.setSelectionBackground(LINE);
        saves.setSelectionForeground(TEXT);
        saves.setFixedCellHeight(42);
        saves.getAccessibleContext().setAccessibleName(Lang.t("Các lượt chơi đã lưu", "Saved runs"));
        var resume = button(Lang.t("Tiếp tục lượt đã chọn", "Resume Selected Run"), true, () -> {
            Database.SavedRun saved = saves.getSelectedValue();
            try {
                mission = Mission.restore(saved.id(), saved.checkpoint());
                savedCheckpoint = saved.checkpoint();
                nextTickDelay = TICK_MS;
                resultSaved = false;
                newClear = false;
                earnedCoins = 0;
                newAchievements = List.of();
                open(Screen.PLAY);
            } catch (IllegalArgumentException error) {
                status.setText(Lang.t("Dữ liệu lượt chơi này bị hỏng hoặc không tương thích.",
                        "This saved run is corrupted or incompatible."));
            }
        });
        resume.setEnabled(false);
        var deleteBtn = button(Lang.t("Xóa lượt đã chọn", "Delete Selected"), false, () -> {
            Database.SavedRun saved = saves.getSelectedValue();
            if (saved == null) return;
            int confirm = JOptionPane.showConfirmDialog(frame,
                    Lang.t("Xóa vĩnh viễn lượt lưu này khỏi SQL Server?",
                            "Permanently delete this saved run from SQL Server?"),
                    Lang.t("Xóa lượt lưu", "Delete Saved Run"), JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
            Database.Player owner = player;
            query(status, () -> database.deleteRun(owner, saved.id()), deleted -> {
                if (deleted) open(Screen.LOAD);
                else status.setText(Lang.t("Không tìm thấy lượt chơi để xóa.",
                        "Saved run could not be deleted."));
            });
        });
        deleteBtn.setEnabled(false);
        saves.addListSelectionListener(event -> {
            boolean selected = saves.getSelectedIndex() >= 0;
            resume.setEnabled(selected);
            deleteBtn.setEnabled(selected);
        });
        query(status, () -> database.runs(player, true), runs -> {
            var list = new javax.swing.DefaultListModel<Database.SavedRun>();
            runs.forEach(list::addElement);
            saves.setModel(list);
            status.setText(runs.isEmpty()
                    ? Lang.t("Chưa có lượt chơi đã lưu.", "No saved runs found.")
                    : Lang.t("Chọn một lượt chơi để tiếp tục hoặc xóa.", "Select a saved run to resume or delete."));
        });
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(scroll(saves));
        panel.add(column(status, grid(2, resume, deleteBtn)), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel history() {
        return records(new String[] {
                Lang.t("Cập nhật (UTC)", "Updated (UTC)"),
                Lang.t("Nhiệm vụ", "Mission"),
                Lang.t("Độ khó", "Difficulty"),
                Lang.t("Kết quả", "Result"),
                Lang.t("Điểm", "Score")
        }, () -> database.runs(player, false).stream().map(run -> new String[] {
                run.updated(), run.scenarioLabel(), Mission.Difficulty.valueOf(run.difficulty()).label(),
                "WON".equals(run.status()) ? Lang.t("Thoát hiểm", "Escaped") : Lang.t("Thất bại", "Failed"),
                "" + run.score()
        }).toList());
    }

    private JPanel leaderboard() {
        String[] columns = new String[] {
                Lang.t("Hạng", "Rank"),
                Lang.t("Phi hành gia", "Astronaut"),
                Lang.t("Điểm cao nhất", "Best Score")
        };
        var tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        table.setRowHeight(38);
        table.setFont(BODY);
        table.setBackground(PANEL);
        table.setSelectionBackground(LINE);
        table.setSelectionForeground(TEXT);
        table.setForeground(TEXT);
        table.setGridColor(LINE);

        String[] stageOptions = new String[Mission.Scenario.values().length + 1];
        stageOptions[0] = Lang.t("Tất cả màn (1–10)", "All Stages (1–10)");
        for (Mission.Scenario s : Mission.Scenario.values()) {
            stageOptions[s.ordinal() + 1] = (s.ordinal() + 1) + ". " + s.label();
        }
        JComboBox<String> stageBox = new JComboBox<>(stageOptions);
        stageBox.setFont(BODY);
        stageBox.setBackground(PANEL);
        stageBox.setForeground(TEXT);

        String[] diffOptions = new String[Mission.Difficulty.values().length + 1];
        diffOptions[0] = Lang.t("Tất cả độ khó", "All Difficulties");
        for (Mission.Difficulty d : Mission.Difficulty.values()) {
            diffOptions[d.ordinal() + 1] = d.label();
        }
        JComboBox<String> diffBox = new JComboBox<>(diffOptions);
        diffBox.setFont(BODY);
        diffBox.setBackground(PANEL);
        diffBox.setForeground(TEXT);

        JLabel status = label(" ", 14, MUTED, false);
        Runnable reload = () -> {
            int stageIdx = stageBox.getSelectedIndex();
            int diffIdx = diffBox.getSelectedIndex();
            Mission.Scenario stageFilter = stageIdx > 0 ? Mission.Scenario.values()[stageIdx - 1] : null;
            Mission.Difficulty diffFilter = diffIdx > 0 ? Mission.Difficulty.values()[diffIdx - 1] : null;
            query(status, () -> database.leaderboard(stageFilter, diffFilter), rows -> {
                tableModel.setRowCount(0);
                rows.forEach(tableModel::addRow);
                status.setText(rows.isEmpty()
                        ? Lang.t("Chưa có kết quả phù hợp bộ lọc.", "No matching leaderboard records.")
                        : rows.size() + Lang.t(" kết quả", " records"));
            });
        };
        JButton applyFilter = button(Lang.t("Lọc bảng xếp hạng", "Filter Leaderboard"), true, reload);

        JPanel filterBar = grid(3, stageBox, diffBox, applyFilter);
        card(filterBar);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(scroll(table), BorderLayout.CENTER);
        panel.add(status, BorderLayout.SOUTH);
        reload.run();
        return panel;
    }

    private JPanel records(String[] columns, Callable<List<String[]>> load) {
        var tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        table.setRowHeight(38);
        table.setFont(BODY);
        table.setBackground(PANEL);
        table.setSelectionBackground(LINE);
        table.setSelectionForeground(TEXT);
        table.setForeground(TEXT);
        table.setGridColor(LINE);
        JLabel status = label(" ", 14, MUTED, false);
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(scroll(table));
        panel.add(status, BorderLayout.SOUTH);
        query(status, load, rows -> {
            rows.forEach(tableModel::addRow);
            status.setText(rows.isEmpty()
                    ? Lang.t("Chưa có kết quả.", "No records yet.")
                    : rows.size() + Lang.t(" kết quả", " records"));
        });
        return panel;
    }

    private <T> void query(JLabel status, Callable<T> action, Consumer<T> success) {
        if (busy) return;
        JFrame target = frame;
        busy = true;
        target.setEnabled(false);
        status.setForeground(MUTED);
        status.setText(Lang.t("Đang xử lý với SQL Server…", "Contacting SQL Server…"));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return action.call();
            }

            @Override
            protected void done() {
                busy = false;
                target.setEnabled(true);
                try {
                    success.accept(get());
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    status.setForeground(RED);
                    status.setText(Lang.t("Kết nối đã bị ngắt.", "Connection interrupted."));
                } catch (ExecutionException error) {
                    Throwable cause = error.getCause();
                    status.setForeground(RED);
                    status.setText(cause instanceof IllegalArgumentException || cause instanceof IllegalStateException
                            ? cause.getMessage()
                            : Lang.t("SQL Server không phản hồi yêu cầu. Kiểm tra kết nối và chạy sql/setup.sql.",
                                    "SQL Server did not respond. Check your connection and run sql/setup.sql."));
                }
            }
        }.execute();
    }

    private boolean confirmAbandon() {
        if (mission == null) return true;
        if (mission.status != Mission.Status.RUNNING && (player == null || resultSaved)) return true;
        String prompt = mission.status == Mission.Status.RUNNING
                ? Lang.t("Rời lượt chơi hiện tại? Bạn có thể tải lại tiến độ đã lưu.",
                        "Leave current run? You can reload your saved progress later.")
                : Lang.t("Kết quả lượt chơi chưa được lưu. Bạn muốn rời lượt này?",
                        "This mission result is unsaved. Leave anyway?");
        return JOptionPane.showConfirmDialog(frame, prompt, Lang.t("Lượt chơi hiện tại", "Active Run"),
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private static JPanel split(JComponent side, JComponent center, String edge) {
        JPanel panel = new JPanel(new BorderLayout(16, 12));
        panel.setOpaque(false);
        panel.add(side, edge);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel page(String title, String... lines) {
        JPanel panel = column(label(title, 24, TEXT, true));
        for (String line : lines) {
            panel.add(Box.createVerticalStrut(12));
            panel.add(text(line));
        }
        return shelf(panel);
    }

    private static JPanel shelf(JPanel cardPanel) {
        card(cardPanel);
        JPanel shelf = new JPanel(new BorderLayout());
        shelf.setOpaque(false);
        shelf.add(cardPanel, BorderLayout.NORTH);
        return shelf;
    }

    private static void bind(JComponent component, String key, Runnable action) {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        component.getActionMap().put(key, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }
}
