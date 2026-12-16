package com.tramsao.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.window.OnBackInvokedDispatcher;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int TICK_MS = 1000;
    private static final int ANIM_MS = 33;
    private static final String PREFS = "tramsao_prefs";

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

        String title() { return Lang.t(vi, en); }
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tramsao-db");
        t.setDaemon(true);
        return t;
    });

    private LocalDatabase db;
    private AndroidSoundtrack soundtrack;
    private AndroidSfx sfx;
    private SharedPreferences prefs;
    private SecondaryScreens secondary;

    private Screen screen = Screen.MENU;
    private Screen detailsBack = Screen.PLAY;
    private LocalDatabase.Player player;
    private Campaign campaign;
    private Mission mission;
    private String savedCheckpoint;
    private boolean resultSaved;
    private boolean newClear;
    private int earnedCoins;
    private List<Achievement> newAchievements = new ArrayList<>();

    private boolean coordinates;
    private boolean fogOfWar;
    private boolean showDpad = true;
    private Skin.Tier armoryFilter;
    private Achievement.Tier achievementFilter;
    private int selectedStageIndex;

    private boolean tickRunning;
    private long nextTickDelay = TICK_MS;
    private long tickDeadlineMs;

    // Active play screen references
    private StationMapView mapView;
    private UiKit.MeterBar oxygenBar;
    private UiKit.MeterBar healthBar;
    private TextView objectiveView;
    private TextView sideObjectiveView;
    private TextView eventView;
    private TextView statsView;
    private TextView timerView;
    private Button actionBtn;
    private Button o2Btn;
    private Button patchBtn;
    private Button empBtn;

    private final List<View> animatedViews = new ArrayList<>();
    private Runnable audioRefresher;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!tickRunning || screen != Screen.PLAY || mission == null) return;
            tickDeadlineMs = System.currentTimeMillis() + TICK_MS;
            act(mission::tick);
            if (tickRunning && screen == Screen.PLAY && mission != null
                    && mission.status == Mission.Status.RUNNING) {
                mainHandler.postDelayed(this, TICK_MS);
            }
        }
    };

    private final Runnable animRunnable = new Runnable() {
        @Override
        public void run() {
            if (screen == Screen.PLAY && mapView != null) {
                mapView.invalidate();
                mainHandler.postDelayed(this, ANIM_MS);
            } else if (screen == Screen.ARMORY && !animatedViews.isEmpty()) {
                for (View v : animatedViews) v.invalidate();
                mainHandler.postDelayed(this, 45L);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Lang.init(this);
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        coordinates = prefs.getBoolean("coordinates", false);
        fogOfWar = prefs.getBoolean("fog_of_war", false);
        showDpad = prefs.getBoolean("show_dpad", true);

        db = new LocalDatabase(this);
        soundtrack = new AndroidSoundtrack(this);
        sfx = new AndroidSfx(this);
        secondary = new SecondaryScreens(this);
        campaign = Campaign.local(getFilesDir(), "guest");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBackNavigation);
        }
        open(Screen.MENU);
    }

    @Override
    protected void onPause() {
        super.onPause();
        pauseTimer();
        stopAnimLoop();
        if (soundtrack != null) soundtrack.onAppPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (soundtrack != null) soundtrack.onAppResume();
        if (screen == Screen.PLAY && mission != null && mission.status == Mission.Status.RUNNING) {
            resumeTimer();
            startAnimLoop();
        } else if (screen == Screen.ARMORY) {
            startAnimLoop();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pauseTimer();
        stopAnimLoop();
        if (soundtrack != null) soundtrack.close();
        if (sfx != null) sfx.close();
        dbExecutor.shutdownNow();
        if (db != null) db.close();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (screen == Screen.PLAY || screen == Screen.ARMORY) {
            open(screen);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        handleBackNavigation();
    }

    private void handleBackNavigation() {
        if (screen == Screen.MENU) {
            confirmAbandon(() -> finish());
        } else {
            open(back());
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (screen == Screen.PLAY && mission != null) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> { act(() -> mission.move(0, -1)); return true; }
                case KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> { act(() -> mission.move(0, 1)); return true; }
                case KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> { act(() -> mission.move(-1, 0)); return true; }
                case KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> { act(() -> mission.move(1, 0)); return true; }
                case KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE -> { act(mission::interact); return true; }
                case KeyEvent.KEYCODE_F -> { act(mission::useTank); return true; }
                case KeyEvent.KEYCODE_Q -> { act(mission::usePatch); return true; }
                case KeyEvent.KEYCODE_X -> { act(mission::useEmp); return true; }
                case KeyEvent.KEYCODE_I -> { showDetail(Screen.INVENTORY, Screen.PLAY); return true; }
                case KeyEvent.KEYCODE_M -> { showDetail(Screen.MAP, Screen.PLAY); return true; }
                case KeyEvent.KEYCODE_J -> { showDetail(Screen.OBJECTIVES, Screen.PLAY); return true; }
                case KeyEvent.KEYCODE_ESCAPE -> { open(Screen.PAUSE); return true; }
                default -> { }
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    // Accessors for SecondaryScreens
    LocalDatabase getDb() { return db; }
    AndroidSoundtrack getSoundtrack() { return soundtrack; }
    AndroidSfx getSfx() { return sfx; }
    LocalDatabase.Player currentPlayer() { return player; }
    Campaign currentCampaign() { return campaign; }
    Mission currentMission() { return mission; }
    boolean isCoordinates() { return coordinates; }
    boolean isFogOfWar() { return fogOfWar; }
    boolean isShowDpad() { return showDpad; }
    Skin.Tier getArmoryFilter() { return armoryFilter; }
    void setArmoryFilter(Skin.Tier tier) { armoryFilter = tier; }
    Achievement.Tier getAchievementFilter() { return achievementFilter; }
    void setAchievementFilter(Achievement.Tier tier) { achievementFilter = tier; }
    void setAudioRefresher(Runnable r) { audioRefresher = r; }
    void playSfx(AndroidSfx.Cue cue) { if (sfx != null) sfx.play(cue); }

    void setCoordinates(boolean enabled) {
        coordinates = enabled;
        prefs.edit().putBoolean("coordinates", enabled).apply();
    }

    void setFogOfWar(boolean enabled) {
        fogOfWar = enabled;
        prefs.edit().putBoolean("fog_of_war", enabled).apply();
    }

    void setShowDpad(boolean enabled) {
        showDpad = enabled;
        prefs.edit().putBoolean("show_dpad", enabled).apply();
    }

    void adjustMusicVolume(int delta) {
        soundtrack.adjustVolume(delta);
        if (audioRefresher != null) audioRefresher.run();
    }

    void adjustSfxVolume(int delta) {
        sfx.adjustVolume(delta);
        if (audioRefresher != null) audioRefresher.run();
        if (sfx.isAudible()) sfx.play(AndroidSfx.Cue.PICKUP);
    }

    void showDetail(Screen target, Screen backScreen) {
        detailsBack = backScreen;
        open(target);
    }

    void syncProgress() {
        LocalDatabase.Player owner = player;
        if (owner == null) return;
        LocalDatabase.ProgressSnapshot snap = campaign.exportProgress();
        dbExecutor.execute(() -> {
            try {
                db.saveProgress(owner, snap);
            } catch (Throwable ignored) {
                // Best-effort sync.
            }
        });
    }

    void authenticate(String name, char[] secret, boolean register, TextView status) {
        status.setTextColor(Palette.MUTED);
        status.setText(Lang.t("Đang xác thực…", "Authenticating…"));
        dbExecutor.execute(() -> {
            try {
                LocalDatabase.Player authed = db.authenticate(name, secret, register);
                List<LocalDatabase.SavedRun> wins = register ? new ArrayList<>() : db.runs(authed, false);
                LocalDatabase.ProgressSnapshot snap = register ? null : db.loadProgress(authed);
                mainHandler.post(() -> {
                    player = authed;
                    campaign = Campaign.local(getFilesDir(), "player-" + authed.username);
                    campaign.mergeProgress(snap);
                    campaign.mergeWins(wins);
                    syncProgress();
                    playSfx(AndroidSfx.Cue.UNLOCK);
                    open(Screen.MENU);
                });
            } catch (Throwable err) {
                String msg = err.getMessage() != null ? err.getMessage()
                        : Lang.t("Không thể xác thực tài khoản.", "Authentication failed.");
                mainHandler.post(() -> {
                    status.setTextColor(Palette.RED);
                    status.setText(msg);
                });
            } finally {
                Arrays.fill(secret, '\0');
            }
        });
    }

    void changePassword(char[] cur, char[] next, TextView status) {
        LocalDatabase.Player owner = player;
        if (owner == null) return;
        status.setTextColor(Palette.MUTED);
        status.setText(Lang.t("Đang cập nhật mật khẩu…", "Updating password…"));
        dbExecutor.execute(() -> {
            try {
                db.changePassword(owner, cur, next);
                mainHandler.post(() -> {
                    status.setTextColor(Palette.ACCENT);
                    status.setText(Lang.t("Đã đổi mật khẩu thành công.", "Password updated successfully."));
                });
            } catch (Throwable err) {
                String msg = err.getMessage() != null ? err.getMessage()
                        : Lang.t("Đổi mật khẩu thất bại.", "Failed to update password.");
                mainHandler.post(() -> {
                    status.setTextColor(Palette.RED);
                    status.setText(msg);
                });
            } finally {
                Arrays.fill(cur, '\0');
                Arrays.fill(next, '\0');
            }
        });
    }

    void signOut() {
        confirmAbandon(() -> {
            player = null;
            campaign = Campaign.local(getFilesDir(), "guest");
            mission = null;
            savedCheckpoint = null;
            newAchievements = new ArrayList<>();
            open(Screen.MENU);
        });
    }

    void resumeSavedMission(Mission restored, String checkpoint) {
        mission = restored;
        savedCheckpoint = checkpoint;
        nextTickDelay = TICK_MS;
        resultSaved = false;
        newClear = false;
        earnedCoins = 0;
        newAchievements = new ArrayList<>();
        open(Screen.PLAY);
    }

    private Screen back() {
        return switch (screen) {
            case PLAY -> Screen.PAUSE;
            case PAUSE -> Screen.PLAY;
            case MAP, INVENTORY, OBJECTIVES, HELP, LOGS, RANK -> detailsBack;
            default -> Screen.MENU;
        };
    }

    void open(Screen next) {
        pauseTimer();
        stopAnimLoop();
        animatedViews.clear();
        audioRefresher = null;
        mapView = null;
        screen = next;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Palette.BG);
        final int padH = UiKit.dp(this, next == Screen.PLAY ? 8 : 14);
        final int padV = UiKit.dp(this, next == Screen.PLAY ? 6 : 12);
        root.setPadding(padH, padV, padH, padV);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(padH + bars.left, padV + bars.top, padH + bars.right, padV + bars.bottom);
            } else {
                v.setPadding(padH + insets.getSystemWindowInsetLeft(),
                        padV + insets.getSystemWindowInsetTop(),
                        padH + insets.getSystemWindowInsetRight(),
                        padV + insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        if (next != Screen.PLAY) {
            root.addView(buildHeader(), UiKit.fullWidth(this, 10));
        }

        View content = buildContent(next);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        if (mission != null && (next == Screen.PLAY || next == Screen.PAUSE || next == Screen.MAP
                || next == Screen.INVENTORY || next == Screen.OBJECTIVES)) {
            soundtrack.play(mission.scenario.music);
        } else {
            soundtrack.play("menu.mid");
        }

        if (next == Screen.PLAY && mission != null && mission.status == Mission.Status.RUNNING) {
            resumeTimer();
            startAnimLoop();
        } else if (next == Screen.ARMORY) {
            startAnimLoop();
        }
    }

    private View buildHeader() {
        LinearLayout header = UiKit.row(this);
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.addView(UiKit.label(this, screen.title(), screen == Screen.MENU ? 21f : 18f, Palette.TEXT, true));
        if (screen == Screen.MENU) {
            titleCol.addView(UiKit.label(this, player == null
                    ? Lang.t("Chế độ khách", "Guest Mode")
                    : Lang.t("Phi hành gia  /  ", "Astronaut  /  ") + player.username,
                    12.5f, Palette.ACCENT, true));
        }
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (screen != Screen.MENU) {
            header.addView(UiKit.compactButton(this, Lang.t("Quay lại", "Back"), false, () -> open(back())));
        } else {
            header.addView(UiKit.compactButton(this, Lang.isEn() ? "VI" : "EN", false, () -> {
                Lang.set(Lang.isEn() ? Lang.Language.VI : Lang.Language.EN);
                open(Screen.MENU);
            }));
        }
        return header;
    }

    private View buildContent(Screen target) {
        return switch (target) {
            case MENU -> buildMenu();
            case LOGIN -> secondary.buildCredentials(false);
            case REGISTER -> secondary.buildCredentials(true);
            case PROFILE -> secondary.buildProfile();
            case HELP -> secondary.buildGuide();
            case SETTINGS -> secondary.buildSettings();
            case DIFFICULTY -> buildDifficulty();
            case ARMORY -> secondary.buildArmory(animatedViews);
            case ACHIEVEMENTS -> secondary.buildAchievements();
            case LOGS -> secondary.buildStationLogs();
            case LOAD -> secondary.buildLoad();
            case HISTORY -> secondary.buildHistory();
            case RANK -> secondary.buildLeaderboard();
            case PLAY -> buildPlay();
            case MAP -> secondary.buildMapPage();
            case INVENTORY -> secondary.buildInventory();
            case OBJECTIVES -> secondary.buildObjectives();
            case PAUSE -> buildPause();
            case WIN, LOSE -> buildResult();
        };
    }

    private View buildMenu() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Hero Banner Card with station-hero.png
        FrameLayout heroFrame = new FrameLayout(this);
        heroFrame.setBackground(UiKit.roundedBox(this, Palette.PANEL, Palette.LINE, 14f, 1.2f));
        StationMapView heroArtwork = new StationMapView(this);
        heroFrame.addView(heroArtwork, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(this, 172)));

        LinearLayout heroOverlay = new LinearLayout(this);
        heroOverlay.setOrientation(LinearLayout.VERTICAL);
        heroOverlay.setGravity(Gravity.BOTTOM);
        int hp = UiKit.dp(this, 14);
        heroOverlay.setPadding(hp, hp, hp, hp);
        heroOverlay.addView(UiKit.label(this, Lang.t("CHIẾN DỊCH THOÁT HIỂM", "ESCAPE CAMPAIGN"),
                11.5f, Palette.ACCENT, true));
        heroOverlay.addView(UiKit.label(this, Lang.t("Trạm mất liên lạc", "Station Offline"),
                21f, Palette.TEXT, true));
        heroOverlay.addView(UiKit.label(this,
                campaign.distinctStagesCleared() + "/" + Mission.Scenario.values().length
                        + Lang.t(" màn  ·  ", " stages  ·  ") + campaign.coins() + " Coin  ·  "
                        + campaign.selected().label(),
                13f, Palette.GOLD, true));
        heroFrame.addView(heroOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(heroFrame, UiKit.fullWidth(this, 12));

        // Primary Start / Continue CTA
        Button startBtn = UiKit.button(this, Lang.t("Bắt đầu nhiệm vụ", "Start Mission"), true,
                () -> confirmAbandon(() -> open(Screen.DIFFICULTY)));
        if (mission != null && mission.status == Mission.Status.RUNNING) {
            LinearLayout ctaRow = UiKit.row(this);
            ctaRow.addView(UiKit.button(this, Lang.t("Tiếp tục chơi", "Continue Run"), true,
                    () -> open(Screen.PLAY)), UiKit.weighted(this, 1f, 8));
            Button newRun = UiKit.button(this, Lang.t("Màn mới", "New Run"), false,
                    () -> confirmAbandon(() -> open(Screen.DIFFICULTY)));
            ctaRow.addView(newRun, UiKit.weighted(this, 1f, 0));
            root.addView(ctaRow, UiKit.fullWidth(this, 10));
        } else if (mission != null && player != null && !resultSaved) {
            LinearLayout ctaRow = UiKit.row(this);
            ctaRow.addView(startBtn, UiKit.weighted(this, 1f, 8));
            ctaRow.addView(UiKit.button(this, Lang.t("Kết quả chưa lưu", "Unsaved Result"), false,
                    () -> open(mission.status == Mission.Status.WON ? Screen.WIN : Screen.LOSE)),
                    UiKit.weighted(this, 1f, 0));
            root.addView(ctaRow, UiKit.fullWidth(this, 10));
        } else {
            root.addView(startBtn, UiKit.fullWidth(this, 10));
        }

        // Main Grid
        LinearLayout row1 = UiKit.row(this);
        row1.addView(UiKit.button(this, Lang.t("Kho trang phục", "Armory & Shop"), false,
                () -> open(Screen.ARMORY)), UiKit.weighted(this, 1f, 8));
        row1.addView(UiKit.button(this, Lang.t("Thành tích", "Achievements"), false,
                () -> open(Screen.ACHIEVEMENTS)), UiKit.weighted(this, 1f, 0));
        root.addView(row1, UiKit.fullWidth(this, 8));

        LinearLayout row2 = UiKit.row(this);
        row2.addView(UiKit.button(this, Lang.t("Tải lượt chơi", "Load Run"), false,
                () -> requireAccount(Screen.LOAD)), UiKit.weighted(this, 1f, 8));
        row2.addView(UiKit.button(this, Lang.t("Cài đặt", "Settings"), false,
                () -> open(Screen.SETTINGS)), UiKit.weighted(this, 1f, 0));
        root.addView(row2, UiKit.fullWidth(this, 8));

        LinearLayout row3 = UiKit.row(this);
        row3.addView(UiKit.button(this, Lang.t("Nhật ký trạm", "Station Logs"), false,
                () -> showDetail(Screen.LOGS, Screen.MENU)), UiKit.weighted(this, 1f, 8));
        row3.addView(UiKit.button(this, Lang.t("Bảng xếp hạng", "Leaderboard"), false,
                () -> showDetail(Screen.RANK, Screen.MENU)), UiKit.weighted(this, 1f, 0));
        root.addView(row3, UiKit.fullWidth(this, 8));

        LinearLayout row4 = UiKit.row(this);
        if (player == null) {
            row4.addView(UiKit.button(this, Lang.t("Đăng nhập", "Sign In"), false,
                    () -> open(Screen.LOGIN)), UiKit.weighted(this, 1f, 8));
            row4.addView(UiKit.button(this, Lang.t("Đăng ký", "Register"), false,
                    () -> open(Screen.REGISTER)), UiKit.weighted(this, 1f, 0));
        } else {
            row4.addView(UiKit.button(this, Lang.t("Hồ sơ", "Profile"), false,
                    () -> open(Screen.PROFILE)), UiKit.weighted(this, 1f, 8));
            row4.addView(UiKit.button(this, Lang.t("Lịch sử", "History"), false,
                    () -> open(Screen.HISTORY)), UiKit.weighted(this, 1f, 0));
        }
        root.addView(row4, UiKit.fullWidth(this, 12));

        String footerNote = player == null
                ? Lang.t("Chế độ khách mở 3 màn đầu. Đăng ký tài khoản offline trên máy để chơi đủ 10 màn, lưu tiến độ và đua BXH!",
                        "Guest mode unlocks the first 3 stages. Create an offline account to unlock all 10 stages, save runs & Leaderboard!")
                : Lang.t("Nhấn Tạm dừng trong lúc chơi để lưu tiến độ bất cứ lúc nào.",
                        "Pause during a mission to save progress anytime.");
        root.addView(UiKit.label(this, footerNote, 12.5f, Palette.MUTED, false));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private View buildDifficulty() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        int maxAvail = player == null
                ? Math.min(campaign.cleared(), Campaign.GUEST_STAGE_LIMIT - 1)
                : Math.min(campaign.cleared(), Mission.Scenario.values().length - 1);
        if (selectedStageIndex < 0 || selectedStageIndex >= Mission.Scenario.values().length) {
            selectedStageIndex = maxAvail;
        }

        // Horizontal Stage Pills (1..10)
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout stageStrip = UiKit.row(this);
        Button[] stageBtns = new Button[Mission.Scenario.values().length];

        LinearLayout detailCard = UiKit.card(this);
        TextView stageTitle = UiKit.label(this, "", 18f, Palette.TEXT, true);
        TextView stageBrief = UiKit.label(this, "", 13f, Palette.MUTED, false);
        TextView stageUnlock = UiKit.label(this, "", 13f, Palette.GOLD, true);
        Button signInGate = UiKit.compactButton(this,
                Lang.t("Đăng nhập để mở màn 4–10", "Sign in to unlock stages 4–10"), false,
                () -> open(Screen.LOGIN));

        CheckBox bringEmp = UiKit.checkBox(this,
                Lang.t("Mang 1 Xung EMP (Kho: " + campaign.empStock() + ")",
                        "Bring 1 EMP (Stock: " + campaign.empStock() + ")"),
                campaign.empStock() > 0, campaign.empStock() > 0 ? Palette.ACCENT : Palette.MUTED);
        bringEmp.setEnabled(campaign.empStock() > 0);

        CheckBox bringBoost = UiKit.checkBox(this,
                Lang.t("Dùng 1 Pin Oxy +25% (Kho: " + campaign.oxygenBoostStock() + ")",
                        "Use 1 O2 +25% (Stock: " + campaign.oxygenBoostStock() + ")"),
                false, campaign.oxygenBoostStock() > 0 ? Palette.GOLD : Palette.MUTED);
        bringBoost.setEnabled(campaign.oxygenBoostStock() > 0);

        StationMapView previewMap = new StationMapView(this);
        TextView previewMeta = UiKit.label(this, "", 12f, Palette.MUTED, true);
        Button[] launchBtns = new Button[Mission.Difficulty.values().length];

        Runnable refreshSelection = () -> {
            Mission.Scenario stage = Mission.Scenario.values()[selectedStageIndex];
            boolean signedIn = player != null;
            boolean guestLocked = campaign.guestLocked(stage, signedIn);
            boolean available = campaign.available(stage, signedIn);

            for (int i = 0; i < stageBtns.length; i++) {
                Mission.Scenario s = Mission.Scenario.values()[i];
                boolean selected = i == selectedStageIndex;
                boolean avail = campaign.available(s, signedIn);
                String tag = campaign.complete(s) ? "✓" : (avail ? "" : "🔒");
                stageBtns[i].setText((i + 1) + (tag.isEmpty() ? "" : " " + tag));
                stageBtns[i].setBackground(UiKit.buttonBackground(this, selected, 0));
                stageBtns[i].setTextColor(selected ? Palette.BG : (avail ? Palette.TEXT : Palette.MUTED));
            }

            stageTitle.setText((selectedStageIndex + 1) + ". " + stage.label());
            stageBrief.setText(stage.briefing());
            if (guestLocked) {
                stageUnlock.setTextColor(Palette.RED);
                stageUnlock.setText(Lang.t("Chế độ khách giới hạn 3 màn đầu. Đăng nhập để mở màn 4–10.",
                        "Guest mode is limited to stages 1–3. Sign in for stages 4–10."));
            } else if (available) {
                stageUnlock.setTextColor(Palette.GOLD);
                Skin reward = Skin.rewardForStage(selectedStageIndex + 1);
                if (reward != null) {
                    stageUnlock.setText(Lang.t("Thưởng vượt màn: ", "Clear reward: ")
                            + reward.label() + " (" + reward.tier.label() + ")");
                } else {
                    stageUnlock.setText(Lang.t("Nhặt coin ($) trong màn để mua skin tại Kho trang phục",
                            "Collect coins ($) in this sector to buy suits in Armory"));
                }
            } else {
                stageUnlock.setTextColor(Palette.GOLD);
                stageUnlock.setText(Lang.t("Cần vượt: ", "Requires clearing: ")
                        + Mission.Scenario.values()[selectedStageIndex - 1].label());
            }
            signInGate.setVisibility(guestLocked ? View.VISIBLE : View.GONE);
            for (Button lb : launchBtns) lb.setEnabled(available);
            previewMeta.setText(Lang.t("Sơ đồ  ·  Nhạc: ", "Preview  ·  Music: ")
                    + AndroidSoundtrack.title(stage.music));
            previewMap.setMission(new Mission(Mission.Difficulty.NORMAL, stage, campaign.selected()), false, false);
        };

        for (int i = 0; i < Mission.Scenario.values().length; i++) {
            final int idx = i;
            Button pill = UiKit.compactButton(this, String.valueOf(i + 1), false, () -> {
                selectedStageIndex = idx;
                refreshSelection.run();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(UiKit.dp(this, 6));
            stageStrip.addView(pill, lp);
            stageBtns[i] = pill;
        }
        hsv.addView(stageStrip);
        root.addView(hsv, UiKit.fullWidth(this, 10));

        detailCard.addView(stageTitle, UiKit.fullWidth(this, 4));
        detailCard.addView(stageBrief, UiKit.fullWidth(this, 6));
        detailCard.addView(stageUnlock, UiKit.fullWidth(this, 6));
        detailCard.addView(signInGate, UiKit.fullWidth(this, 8));
        detailCard.addView(bringEmp, UiKit.fullWidth(this, 2));
        detailCard.addView(bringBoost, UiKit.fullWidth(this, 8));

        detailCard.addView(UiKit.label(this, Lang.t("Chọn độ khó để xuất phát:", "Select difficulty to launch:"),
                13.5f, Palette.TEXT, true), UiKit.fullWidth(this, 8));

        LinearLayout diffRow = UiKit.row(this);
        for (Mission.Difficulty d : Mission.Difficulty.values()) {
            Button btn = UiKit.button(this, d.label() + "\n-" + d.drain + "% O₂/s",
                    d == Mission.Difficulty.NORMAL, () -> {
                        Mission.Scenario stage = Mission.Scenario.values()[selectedStageIndex];
                        if (!campaign.available(stage, player != null)) return;
                        int empCharges = (bringEmp.isChecked() && campaign.consumeEmpForMission()) ? 1 : 0;
                        boolean o2Boost = bringBoost.isChecked() && campaign.consumeOxygenBoostForMission();
                        if (empCharges > 0 || o2Boost) syncProgress();
                        mission = new Mission(d, stage, campaign.selected(), empCharges, o2Boost);
                        savedCheckpoint = null;
                        nextTickDelay = TICK_MS;
                        resultSaved = false;
                        newClear = false;
                        earnedCoins = 0;
                        newAchievements = new ArrayList<>();
                        open(Screen.PLAY);
                    });
            launchBtns[d.ordinal()] = btn;
            diffRow.addView(btn, UiKit.weighted(this, 1f, d.ordinal() < 2 ? 6 : 0));
        }
        detailCard.addView(diffRow, UiKit.fullWidth(this, 8));
        detailCard.addView(UiKit.label(this,
                Lang.t("Dễ: thêm trạm oxy đầu màn · Khó: 85% oxy, 80% giáp, bẫy gắt hơn",
                        "Easy: extra entrance O2 · Hard: 85% O2, 80% suit, harsher traps"),
                11.5f, Palette.MUTED, false));
        root.addView(detailCard, UiKit.fullWidth(this, 10));

        LinearLayout previewCard = UiKit.card(this);
        previewCard.addView(previewMeta, UiKit.fullWidth(this, 6));
        previewCard.addView(previewMap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(this, 185)));
        root.addView(previewCard, UiKit.fullWidth(this, 0));

        refreshSelection.run();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private View buildPlay() {
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;

        mapView = new StationMapView(this);
        mapView.setMission(mission, coordinates, fogOfWar);
        mapView.setGestureListener(new StationMapView.GestureListener() {
            @Override
            public void onSwipeMove(int dx, int dy) {
                act(() -> mission.move(dx, dy));
            }

            @Override
            public void onTapInteract() {
                if (mission != null && mission.interaction() != null) {
                    act(mission::interact);
                }
            }
        });

        oxygenBar = new UiKit.MeterBar(this);
        healthBar = new UiKit.MeterBar(this);
        objectiveView = UiKit.label(this, "", 13.5f, Palette.TEXT, true);
        sideObjectiveView = UiKit.label(this, "", 11.5f, Palette.GOLD, true);
        eventView = UiKit.label(this, mission.message, 12f, Palette.ACCENT, false);
        eventView.setMaxLines(2);
        statsView = UiKit.monoLabel(this, "", 12f, Palette.GOLD);
        timerView = UiKit.monoLabel(this, "00:00", 13f, Palette.ACCENT);

        // Top HUD Strip
        LinearLayout hud = UiKit.card(this, Palette.PANEL, Palette.LINE);
        int hp = UiKit.dp(this, 8);
        hud.setPadding(hp, hp, hp, hp);

        LinearLayout topLine = UiKit.row(this);
        topLine.addView(UiKit.label(this,
                mission.scenario.label() + " · " + mission.difficulty.label(),
                12.5f, Palette.ACCENT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topLine.addView(timerView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout quickBtns = UiKit.row(this);
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp.setMarginStart(UiKit.dp(this, 6));
        Button invBtn = UiKit.compactButton(this, Lang.t("Túi", "Pack"), false,
                () -> showDetail(Screen.INVENTORY, Screen.PLAY));
        Button mapBtn = UiKit.compactButton(this, Lang.t("Bản đồ", "Map"), false,
                () -> showDetail(Screen.MAP, Screen.PLAY));
        Button objBtn = UiKit.compactButton(this, Lang.t("NV", "Obj"), false,
                () -> showDetail(Screen.OBJECTIVES, Screen.PLAY));
        Button pauseBtn = UiKit.compactButton(this, "⏸", false, () -> open(Screen.PAUSE));
        quickBtns.addView(invBtn, qLp);
        quickBtns.addView(mapBtn, qLp);
        quickBtns.addView(objBtn, qLp);
        quickBtns.addView(pauseBtn, qLp);
        topLine.addView(quickBtns);
        hud.addView(topLine, UiKit.fullWidth(this, 6));

        // Meters + Resource Counters Row
        LinearLayout metersRow = UiKit.row(this);
        LinearLayout.LayoutParams barLp1 = new LinearLayout.LayoutParams(0, UiKit.dp(this, 20), 1f);
        barLp1.setMarginEnd(UiKit.dp(this, 6));
        LinearLayout.LayoutParams barLp2 = new LinearLayout.LayoutParams(0, UiKit.dp(this, 20), 1f);
        barLp2.setMarginEnd(UiKit.dp(this, 8));
        metersRow.addView(oxygenBar, barLp1);
        metersRow.addView(healthBar, barLp2);
        metersRow.addView(statsView);
        hud.addView(metersRow, UiKit.fullWidth(this, 5));

        LinearLayout objRow = UiKit.row(this);
        objRow.addView(objectiveView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        objRow.addView(sideObjectiveView);
        hud.addView(objRow, UiKit.fullWidth(this, 2));
        hud.addView(eventView);

        // Mobile Touch Controls Panel
        actionBtn = UiKit.button(this, Lang.t("Tương tác [E]", "Interact [E]"), true, () -> act(mission::interact));
        o2Btn = UiKit.compactButton(this, "O₂ [F]", false, () -> act(mission::useTank));
        patchBtn = UiKit.compactButton(this, Lang.t("Vá [Q]", "Patch [Q]"), false, () -> act(mission::usePatch));
        empBtn = UiKit.compactButton(this, "EMP [X]", false, () -> act(mission::useEmp));

        LinearLayout actionsCol = new LinearLayout(this);
        actionsCol.setOrientation(LinearLayout.VERTICAL);
        actionsCol.setGravity(Gravity.CENTER_VERTICAL);
        actionBtn.setMinimumHeight(UiKit.dp(this, 52));
        actionsCol.addView(actionBtn, UiKit.fullWidth(this, 8));

        LinearLayout utilRow = UiKit.row(this);
        utilRow.addView(o2Btn, UiKit.weighted(this, 1f, 6));
        utilRow.addView(patchBtn, UiKit.weighted(this, 1f, 6));
        utilRow.addView(empBtn, UiKit.weighted(this, 1f, 0));
        actionsCol.addView(utilRow, UiKit.fullWidth(this, 0));

        LinearLayout controlsBar = UiKit.card(this, Palette.PANEL, Palette.LINE);
        controlsBar.setPadding(hp, hp, hp, hp);
        if (showDpad) {
            LinearLayout ctrlRow = UiKit.row(this);
            View dpad = buildDpad();
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dLp.setMarginEnd(UiKit.dp(this, 10));
            ctrlRow.addView(dpad, dLp);
            ctrlRow.addView(actionsCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            controlsBar.addView(ctrlRow);
        } else {
            controlsBar.addView(actionsCol);
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.addView(hud, UiKit.fullWidth(this, 6));

        if (landscape) {
            LinearLayout body = UiKit.row(this);
            LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.45f);
            mLp.setMarginEnd(UiKit.dp(this, 8));
            body.addView(mapView, mLp);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            body.addView(controlsBar, cLp);
            container.addView(body, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            mLp.bottomMargin = UiKit.dp(this, 6);
            container.addView(mapView, mLp);
            container.addView(controlsBar, UiKit.fullWidth(this, 0));
        }

        updateHud();
        return container;
    }

    private View buildDpad() {
        int btnSize = UiKit.dp(this, 44);
        int gap = UiKit.dp(this, 4);
        LinearLayout dpad = new LinearLayout(this);
        dpad.setOrientation(LinearLayout.VERTICAL);
        dpad.setGravity(Gravity.CENTER_HORIZONTAL);

        Button up = UiKit.repeatButton(this, "▲", () -> act(() -> mission.move(0, -1)));
        LinearLayout.LayoutParams upLp = new LinearLayout.LayoutParams(btnSize, btnSize);
        upLp.bottomMargin = gap;
        dpad.addView(up, upLp);

        LinearLayout mid = UiKit.row(this);
        Button left = UiKit.repeatButton(this, "◀", () -> act(() -> mission.move(-1, 0)));
        Button center = UiKit.compactButton(this, "E", true, () -> act(mission::interact));
        Button right = UiKit.repeatButton(this, "▶", () -> act(() -> mission.move(1, 0)));

        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(btnSize, btnSize);
        leftLp.setMarginEnd(gap);
        LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(btnSize, btnSize);
        midLp.setMarginEnd(gap);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(btnSize, btnSize);
        mid.addView(left, leftLp);
        mid.addView(center, midLp);
        mid.addView(right, rightLp);
        LinearLayout.LayoutParams midRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        midRowLp.bottomMargin = gap;
        dpad.addView(mid, midRowLp);

        Button down = UiKit.repeatButton(this, "▼", () -> act(() -> mission.move(0, 1)));
        dpad.addView(down, new LinearLayout.LayoutParams(btnSize, btnSize));
        return dpad;
    }

    private void updateHud() {
        if (mission == null || oxygenBar == null) return;
        oxygenBar.setState(mission.oxygen, mission.maxOxygen(),
                mission.oxygen <= 25 ? Palette.RED : Palette.ACCENT,
                "O₂ " + mission.oxygen + "%");
        healthBar.setState(mission.health, 100,
                mission.health <= 30 ? Palette.RED : Palette.GOLD,
                Lang.t("Giáp ", "Suit ") + mission.health + "%");

        String next;
        if (mission.repaired && mission.needsNavCore() && !mission.hasNavCore()) {
            next = Lang.t("→ Tìm lõi dẫn đường N", "→ Find nav core N");
        } else if (mission.repaired) {
            next = Lang.t("→ Đến khoang thoát hiểm E", "→ Reach escape pod E");
        } else if (mission.kits > 0) {
            next = Lang.t("→ Đến lò phản ứng R", "→ Go to reactor R");
        } else if (mission.scrap >= 2) {
            next = Lang.t("→ Chế tạo hoặc đến lò R", "→ Craft kit or go to R");
        } else {
            next = Lang.t("→ Thu hợp kim ", "→ Alloys ") + mission.scrap + "/2";
        }
        objectiveView.setText(next);

        if (mission.hasSideQuest()) {
            sideObjectiveView.setText(mission.sideQuestDone()
                    ? Lang.t("★ Két X ✓", "★ Cache X ✓")
                    : Lang.t("★ Két X", "★ Cache X"));
            sideObjectiveView.setTextColor(mission.sideQuestDone() ? Palette.ACCENT : Palette.GOLD);
        } else {
            sideObjectiveView.setText("");
        }

        statsView.setText("M:" + mission.scrap + "  $:" + mission.coins);
        timerView.setText(String.format(Locale.ROOT, "%02d:%02d", mission.seconds / 60, mission.seconds % 60));

        String action = mission.interaction();
        actionBtn.setText(action == null ? Lang.t("Tương tác  [E]", "Interact  [E]") : action + "  [E]");
        actionBtn.setEnabled(action != null);

        o2Btn.setText("O₂ (" + mission.tanks + ")");
        o2Btn.setEnabled(mission.tanks > 0 && mission.oxygen < mission.maxOxygen());

        patchBtn.setText(Lang.t("Vá (", "Patch (") + mission.patches + ")");
        patchBtn.setEnabled(mission.patches > 0 && mission.health < 100);

        if (mission.isEmpStunned()) {
            empBtn.setText("EMP " + mission.empStunTicks + "s");
            empBtn.setEnabled(false);
        } else {
            empBtn.setText("EMP (" + mission.empCharges + ")");
            empBtn.setEnabled(mission.empCharges > 0);
        }

        eventView.setText(mission.message);
        if (mapView != null) mapView.invalidate();
    }

    private void act(Runnable action) {
        if (mission == null) return;
        int prevHitSeq = mission.lastHit == null ? 0 : mission.lastHit.sequence;
        int prevCoinSeq = mission.lastCoinPickup == null ? 0 : mission.lastCoinPickup.sequence;
        int prevActionSeq = mission.lastActionFx == null ? 0 : mission.lastActionFx.sequence;
        int prevStepSeq = mission.stepSequence;

        action.run();

        boolean hitTriggered = mission.lastHit != null && mission.lastHit.sequence != prevHitSeq;
        boolean coinTriggered = mission.lastCoinPickup != null && mission.lastCoinPickup.sequence != prevCoinSeq;
        boolean actionTriggered = mission.lastActionFx != null && mission.lastActionFx.sequence != prevActionSeq;
        boolean stepTriggered = mission.stepSequence != prevStepSeq;

        if (mission.status != Mission.Status.RUNNING) {
            playSfx(mission.status == Mission.Status.WON ? AndroidSfx.Cue.WIN : AndroidSfx.Cue.LOSE);
            earnedCoins = campaign.bankCoins(mission);
            if (mission.status == Mission.Status.WON) {
                newClear = campaign.clear(mission.scenario);
                newAchievements = new ArrayList<>(campaign.recordWin(mission));
            } else {
                newClear = false;
                newAchievements = new ArrayList<>();
            }
            syncProgress();
            open(mission.status == Mission.Status.WON ? Screen.WIN : Screen.LOSE);
            return;
        }

        if (hitTriggered) {
            playSfx(mission.lastHit.kind == Mission.HitKind.MONSTER ? AndroidSfx.Cue.MONSTER : AndroidSfx.Cue.HIT);
        } else if (actionTriggered) {
            switch (mission.lastActionFx.kind) {
                case EMP -> {
                    playSfx(AndroidSfx.Cue.EMP);
                    if (mapView != null) mapView.showToast(
                            Lang.t("Xung EMP kích hoạt", "EMP Pulse Fired"),
                            Lang.t("Drone & Quái vật bị vô hiệu hóa " + Mission.EMP_STUN_DURATION + "s",
                                    "Drones & parasites stunned for " + Mission.EMP_STUN_DURATION + "s"),
                            Palette.ACCENT);
                }
                case WARP -> playSfx(AndroidSfx.Cue.WARP);
                case REPAIR -> {
                    playSfx(AndroidSfx.Cue.REPAIR);
                    if (mapView != null) mapView.showToast(
                            Lang.t("Lò phản ứng đã hoạt động", "Reactor Online"),
                            Lang.t("Di chuyển đến khoang thoát hiểm E", "Head to escape pod E"),
                            Palette.GOLD);
                }
                case CRAFT -> playSfx(AndroidSfx.Cue.CRAFT);
                case HEAL, REFILL -> playSfx(AndroidSfx.Cue.HEAL);
                case CACHE -> {
                    playSfx(AndroidSfx.Cue.UNLOCK);
                    if (mapView != null) mapView.showToast(
                            Lang.t("Nhiệm vụ phụ hoàn tất!", "Side Quest Complete!"),
                            Lang.t("+1 Oxy · +1 Vá · +20 Coin · +200đ", "+1 O2 · +1 Patch · +20$ · +200pts"),
                            Palette.GOLD);
                }
                case LASER_OFF -> {
                    playSfx(AndroidSfx.Cue.UNLOCK);
                    if (mapView != null) mapView.showToast(
                            Lang.t("Lưới laser đã ngắt", "Laser Grid Offline"),
                            Lang.t("Toàn bộ rào chắn F đã tắt an toàn", "All F laser barriers disabled"),
                            Palette.ACCENT);
                }
                case GATHER -> playSfx(AndroidSfx.Cue.PICKUP);
            }
        } else if (coinTriggered) {
            playSfx(AndroidSfx.Cue.COIN);
        } else if (stepTriggered) {
            playSfx(AndroidSfx.Cue.STEP);
        }
        updateHud();
    }

    private View buildPause() {
        LinearLayout card = UiKit.card(this);
        card.addView(UiKit.label(this, Lang.t("Oxy đang được giữ nguyên", "Oxygen timer paused"),
                19f, Palette.TEXT, true), UiKit.fullWidth(this, 12));
        card.addView(UiKit.button(this, Lang.t("Tiếp tục nhiệm vụ", "Resume Mission"), true,
                () -> open(Screen.PLAY)), UiKit.fullWidth(this, 10));

        LinearLayout refRow = UiKit.row(this);
        refRow.addView(UiKit.compactButton(this, Lang.t("Túi đồ", "Inventory"), false,
                () -> showDetail(Screen.INVENTORY, Screen.PAUSE)), UiKit.weighted(this, 1f, 6));
        refRow.addView(UiKit.compactButton(this, Lang.t("Bản đồ", "Map"), false,
                () -> showDetail(Screen.MAP, Screen.PAUSE)), UiKit.weighted(this, 1f, 6));
        refRow.addView(UiKit.compactButton(this, Lang.t("Nhiệm vụ", "Objectives"), false,
                () -> showDetail(Screen.OBJECTIVES, Screen.PAUSE)), UiKit.weighted(this, 1f, 0));
        card.addView(refRow, UiKit.fullWidth(this, 10));

        CheckBox fogToggle = UiKit.checkBox(this,
                Lang.t("Chế độ Đèn pin (Fog of War)", "Flashlight (Fog of War)"), fogOfWar, Palette.TEXT);
        fogToggle.setOnCheckedChangeListener((b, checked) -> setFogOfWar(checked));
        card.addView(fogToggle, UiKit.fullWidth(this, 8));

        TextView status = UiKit.label(this,
                player == null
                        ? Lang.t("Đăng nhập để lưu tiến độ vào máy.", "Sign in to save progress on device.")
                        : "",
                13f, Palette.MUTED, false);

        if (player != null) {
            card.addView(UiKit.button(this, Lang.t("Lưu tiến độ", "Save Progress"), false,
                    () -> saveCurrentRun(status)), UiKit.fullWidth(this, 10));
        }
        card.addView(UiKit.button(this, Lang.t("Về menu chính", "Main Menu"), false,
                () -> open(Screen.MENU)), UiKit.fullWidth(this, 8));
        card.addView(status);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(card, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private View buildResult() {
        boolean won = mission.status == Mission.Status.WON;
        LinearLayout card = UiKit.card(this, Palette.PANEL, won ? Palette.ACCENT : Palette.RED);
        card.addView(UiKit.label(this,
                won ? Lang.t("TÍN HIỆU ĐÃ KHÔI PHỤC", "SIGNAL RESTORED")
                        : Lang.t("MẤT TÍN HIỆU", "SIGNAL LOST"),
                14f, won ? Palette.ACCENT : Palette.RED, true), UiKit.fullWidth(this, 4));
        card.addView(UiKit.label(this, mission.score() + Lang.t(" điểm", " pts"),
                32f, Palette.TEXT, true), UiKit.fullWidth(this, 6));
        card.addView(UiKit.label(this, mission.message, 14f, Palette.MUTED, false), UiKit.fullWidth(this, 6));
        card.addView(UiKit.label(this,
                mission.scenario.label() + "  ·  " + mission.seconds + Lang.t(" giây  ·  ", "s  ·  ")
                        + mission.difficulty.label(),
                13.5f, Palette.MUTED, false), UiKit.fullWidth(this, 10));

        if (earnedCoins > 0) {
            card.addView(UiKit.label(this,
                    Lang.t("Đã thu về +" + earnedCoins + " Coin (Tổng ví: " + campaign.coins() + " Coin)",
                            "Banked +" + earnedCoins + " Coins (Wallet: " + campaign.coins() + " Coins)"),
                    14.5f, Palette.GOLD, true), UiKit.fullWidth(this, 6));
        }
        if (won && mission.sideQuestDone()) {
            card.addView(UiKit.label(this,
                    Lang.t("★ Hoàn thành nhiệm vụ phụ (+200 điểm)", "★ Side quest completed (+200 pts)"),
                    13.5f, Palette.ACCENT, true), UiKit.fullWidth(this, 6));
        }
        if (newClear) {
            int stageNum = mission.scenario.ordinal() + 1;
            Skin reward = Skin.rewardForStage(stageNum);
            if (reward != null) {
                card.addView(UiKit.label(this,
                        Lang.t("Đã mở khóa trang phục: ", "Unlocked suit: ")
                                + reward.label() + " (" + reward.tier.label() + ")",
                        15f, Palette.GOLD, true), UiKit.fullWidth(this, 6));
            }
            if (stageNum < Mission.Scenario.values().length) {
                String nextName = Mission.Scenario.values()[stageNum].label();
                String notice = (player == null && stageNum >= Campaign.GUEST_STAGE_LIMIT)
                        ? Lang.t("Màn kế tiếp: " + nextName + " (Đăng nhập để mở)",
                                "Next stage: " + nextName + " (Sign in to unlock)")
                        : Lang.t("Đã mở màn kế tiếp: ", "Unlocked next stage: ") + nextName;
                card.addView(UiKit.label(this, notice, 14f, Palette.ACCENT, true), UiKit.fullWidth(this, 6));
            }
        }
        if (!newAchievements.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            int show = Math.min(3, newAchievements.size());
            for (int i = 0; i < show; i++) {
                if (i > 0) sb.append(", ");
                sb.append(newAchievements.get(i).title());
            }
            if (newAchievements.size() > show) {
                sb.append(Lang.t(" và " + (newAchievements.size() - show) + " thành tích khác",
                        " and " + (newAchievements.size() - show) + " more"));
            }
            card.addView(UiKit.label(this, Lang.t("Thành tích mới: ", "New achievements: ") + sb,
                    13.5f, Palette.GOLD, true), UiKit.fullWidth(this, 6));
        }
        if (newClear || newAchievements.contains(Achievement.SIDE_CONTRACT)) {
            card.addView(UiKit.label(this,
                    Lang.t("Đã giải mã bản ghi mới trong Nhật ký trạm.",
                            "Decrypted a new entry in Station Logs."),
                    13f, Palette.ACCENT, false), UiKit.fullWidth(this, 8));
        }

        TextView status = UiKit.label(this,
                player == null
                        ? Lang.t("Chế độ khách. Đăng nhập để lưu lịch sử & BXH.",
                                "Guest mode. Sign in to record history & Leaderboard.")
                        : Lang.t("Nhấn Lưu kết quả để ghi vào lịch sử và bảng xếp hạng.",
                                "Tap Save Result to record in history & Leaderboard."),
                13f, Palette.MUTED, false);

        if (player != null) {
            card.addView(UiKit.button(this, Lang.t("Lưu kết quả", "Save Result"), true,
                    () -> saveCurrentRun(status)), UiKit.fullWidth(this, 10));
        }
        card.addView(UiKit.button(this,
                newClear ? Lang.t("Chọn màn tiếp theo", "Next Mission") : Lang.t("Chọn màn chơi", "Select Mission"),
                player == null, () -> confirmAbandon(() -> {
                    if (newClear && mission.scenario.ordinal() + 1 < Mission.Scenario.values().length) {
                        selectedStageIndex = mission.scenario.ordinal() + 1;
                    }
                    open(Screen.DIFFICULTY);
                })), UiKit.fullWidth(this, 8));
        card.addView(UiKit.button(this, Lang.t("Về menu chính", "Main Menu"), false,
                () -> confirmAbandon(() -> open(Screen.MENU))), UiKit.fullWidth(this, 10));
        card.addView(status);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(card, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private void saveCurrentRun(TextView status) {
        Mission current = mission;
        LocalDatabase.Player owner = player;
        if (current == null || owner == null) return;
        String prev = savedCheckpoint;
        status.setTextColor(Palette.MUTED);
        status.setText(Lang.t("Đang lưu…", "Saving…"));
        dbExecutor.execute(() -> {
            try {
                String cp = db.save(owner, current, prev);
                mainHandler.post(() -> {
                    savedCheckpoint = cp;
                    resultSaved = current.status != Mission.Status.RUNNING;
                    playSfx(AndroidSfx.Cue.PICKUP);
                    status.setTextColor(Palette.ACCENT);
                    status.setText(Lang.t("Đã lưu thành công vào máy.", "Saved successfully on device."));
                });
            } catch (Throwable err) {
                String msg = err.getMessage() != null ? err.getMessage()
                        : Lang.t("Không thể lưu lượt chơi.", "Failed to save run.");
                mainHandler.post(() -> {
                    status.setTextColor(Palette.RED);
                    status.setText(msg);
                });
            }
        });
    }

    private void requireAccount(Screen destination) {
        if (player == null) {
            new AlertDialog.Builder(this)
                    .setTitle(Lang.t("Cần đăng nhập", "Sign In Required"))
                    .setMessage(Lang.t("Hãy đăng nhập tài khoản để tải các lượt chơi đã lưu.",
                            "Please sign in to load your saved runs."))
                    .setPositiveButton(Lang.t("Đăng nhập", "Sign In"), (d, w) -> open(Screen.LOGIN))
                    .setNegativeButton(Lang.t("Đóng", "Close"), null)
                    .show();
        } else {
            confirmAbandon(() -> open(destination));
        }
    }

    private void confirmAbandon(Runnable proceed) {
        if (mission == null || (mission.status != Mission.Status.RUNNING && (player == null || resultSaved))) {
            proceed.run();
            return;
        }
        String prompt = mission.status == Mission.Status.RUNNING
                ? Lang.t("Rời lượt chơi hiện tại? Bạn có thể lưu tiến độ trong menu Tạm dừng trước.",
                        "Leave current run? You can save progress from the Pause menu first.")
                : Lang.t("Kết quả lượt chơi chưa được lưu. Bạn muốn rời lượt này?",
                        "This mission result is unsaved. Leave anyway?");
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("Lượt chơi hiện tại", "Active Run"))
                .setMessage(prompt)
                .setPositiveButton(Lang.t("Rời đi", "Leave"), (d, w) -> proceed.run())
                .setNegativeButton(Lang.t("Ở lại", "Stay"), null)
                .show();
    }

    private void pauseTimer() {
        if (!tickRunning) return;
        tickRunning = false;
        nextTickDelay = Math.max(0L, tickDeadlineMs - System.currentTimeMillis());
        mainHandler.removeCallbacks(tickRunnable);
    }

    private void resumeTimer() {
        if (tickRunning) return;
        tickRunning = true;
        tickDeadlineMs = System.currentTimeMillis() + nextTickDelay;
        mainHandler.removeCallbacks(tickRunnable);
        mainHandler.postDelayed(tickRunnable, nextTickDelay);
    }

    private void startAnimLoop() {
        mainHandler.removeCallbacks(animRunnable);
        mainHandler.post(animRunnable);
    }

    private void stopAnimLoop() {
        mainHandler.removeCallbacks(animRunnable);
    }
}
