package com.tramsao.android;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class LocalDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "sinh_ton_tram_sao.db";
    private static final int DB_VERSION = 1;
    private static final int PBKDF2_ITERATIONS = 65_536;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final class Player {
        public final int id;
        public final String username;

        public Player(int id, String username) {
            this.id = id;
            this.username = username;
        }
    }

    public static final class ProgressSnapshot {
        public final int cleared;
        public final int stageMask;
        public final int hardStageMask;
        public final int sideStageMask;
        public final int stealthStageMask;
        public final boolean perfectNexus;
        public final int coins;
        public final String selectedSkin;
        public final String purchasedSkins;
        public final String achievements;
        public final int empStock;
        public final int boostStock;

        public ProgressSnapshot(int cleared, int stageMask, int hardStageMask, int sideStageMask,
                int stealthStageMask, boolean perfectNexus, int coins, String selectedSkin,
                String purchasedSkins, String achievements, int empStock, int boostStock) {
            this.cleared = cleared;
            this.stageMask = stageMask;
            this.hardStageMask = hardStageMask;
            this.sideStageMask = sideStageMask;
            this.stealthStageMask = stealthStageMask;
            this.perfectNexus = perfectNexus;
            this.coins = coins;
            this.selectedSkin = selectedSkin;
            this.purchasedSkins = purchasedSkins;
            this.achievements = achievements;
            this.empStock = empStock;
            this.boostStock = boostStock;
        }
    }

    public static final class SavedRun {
        public final UUID id;
        public final String difficulty;
        public final String status;
        public final int score;
        public final String checkpoint;
        public final String updated;

        public SavedRun(UUID id, String difficulty, String status, int score, String checkpoint, String updated) {
            this.id = id;
            this.difficulty = difficulty;
            this.status = status;
            this.score = score;
            this.checkpoint = checkpoint;
            this.updated = updated;
        }

        public String scenarioLabel() {
            try {
                return Mission.checkpointScenario(checkpoint).label();
            } catch (IllegalArgumentException error) {
                return Lang.t("Nhiệm vụ không xác định", "Unknown mission");
            }
        }

        @Override
        public String toString() {
            return updated + " UTC  ·  " + scenarioLabel() + "  ·  "
                    + Mission.Difficulty.valueOf(difficulty).label();
        }
    }

    public LocalDatabase(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE Players ("
                + "PlayerId INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "Username TEXT NOT NULL UNIQUE,"
                + "PasswordSalt BLOB NOT NULL,"
                + "PasswordHash BLOB NOT NULL,"
                + "CreatedAt TEXT NOT NULL)");
        db.execSQL("CREATE TABLE Runs ("
                + "RunId TEXT PRIMARY KEY,"
                + "PlayerId INTEGER NOT NULL,"
                + "Difficulty TEXT NOT NULL,"
                + "RunStatus TEXT NOT NULL,"
                + "Score INTEGER NOT NULL DEFAULT 0,"
                + "GameState TEXT NOT NULL,"
                + "UpdatedAt TEXT NOT NULL,"
                + "FOREIGN KEY(PlayerId) REFERENCES Players(PlayerId))");
        db.execSQL("CREATE INDEX idx_runs_player_status ON Runs(PlayerId, RunStatus, UpdatedAt)");
        db.execSQL("CREATE TABLE PlayerProgress ("
                + "PlayerId INTEGER PRIMARY KEY,"
                + "ClearedStages INTEGER NOT NULL DEFAULT 0,"
                + "StageMask INTEGER NOT NULL DEFAULT 0,"
                + "HardStageMask INTEGER NOT NULL DEFAULT 0,"
                + "SideStageMask INTEGER NOT NULL DEFAULT 0,"
                + "StealthStageMask INTEGER NOT NULL DEFAULT 0,"
                + "PerfectNexus INTEGER NOT NULL DEFAULT 0,"
                + "Coins INTEGER NOT NULL DEFAULT 0,"
                + "SelectedSkin TEXT NOT NULL DEFAULT 'PILOT',"
                + "PurchasedSkins TEXT NOT NULL DEFAULT '',"
                + "Achievements TEXT NOT NULL DEFAULT '',"
                + "EmpStock INTEGER NOT NULL DEFAULT 0,"
                + "BoostStock INTEGER NOT NULL DEFAULT 0,"
                + "UpdatedAt TEXT NOT NULL,"
                + "FOREIGN KEY(PlayerId) REFERENCES Players(PlayerId))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Initial schema version 1.
    }

    public Player authenticate(String enteredName, char[] password, boolean register)
            throws GeneralSecurityException {
        String name = enteredName == null ? "" : enteredName.trim().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{3,24}")) {
            throw new IllegalArgumentException(Lang.t(
                    "Tên đăng nhập cần 3–24 ký tự gồm a–z, 0–9 hoặc dấu gạch dưới.",
                    "Username must be 3–24 characters using a–z, 0–9, or underscore."));
        }
        if (password == null || password.length < 8 || password.length > 128) {
            throw new IllegalArgumentException(Lang.t(
                    "Mật khẩu cần 8–128 ký tự.",
                    "Password must be 8–128 characters."));
        }
        SQLiteDatabase db = getWritableDatabase();
        if (register) {
            byte[] salt = new byte[16];
            RANDOM.nextBytes(salt);
            ContentValues cv = new ContentValues();
            cv.put("Username", name);
            cv.put("PasswordSalt", salt);
            cv.put("PasswordHash", hash(password, salt));
            cv.put("CreatedAt", nowUtc());
            try {
                long rowId = db.insertOrThrow("Players", null, cv);
                return new Player((int) rowId, name);
            } catch (SQLiteConstraintException duplicate) {
                throw new IllegalArgumentException(Lang.t(
                        "Tên đăng nhập đã được sử dụng.",
                        "Username is already taken."));
            }
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT PlayerId, PasswordSalt, PasswordHash FROM Players WHERE Username = ?",
                new String[] {name})) {
            if (cursor.moveToFirst()) {
                int id = cursor.getInt(0);
                byte[] salt = cursor.getBlob(1);
                byte[] expected = cursor.getBlob(2);
                if (MessageDigest.isEqual(expected, hash(password, salt))) {
                    return new Player(id, name);
                }
            }
        }
        throw new IllegalArgumentException(Lang.t(
                "Tên đăng nhập hoặc mật khẩu chưa đúng.",
                "Incorrect username or password."));
    }

    public void changePassword(Player player, char[] currentPassword, char[] newPassword)
            throws GeneralSecurityException {
        if (newPassword == null || newPassword.length < 8 || newPassword.length > 128) {
            throw new IllegalArgumentException(Lang.t(
                    "Mật khẩu mới cần 8–128 ký tự.",
                    "New password must be 8–128 characters."));
        }
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT PasswordSalt, PasswordHash FROM Players WHERE PlayerId = ?",
                new String[] {String.valueOf(player.id)})) {
            if (!cursor.moveToFirst()
                    || !MessageDigest.isEqual(cursor.getBlob(1), hash(currentPassword, cursor.getBlob(0)))) {
                throw new IllegalArgumentException(Lang.t(
                        "Mật khẩu hiện tại chưa đúng.",
                        "Current password is incorrect."));
            }
        }
        byte[] nextSalt = new byte[16];
        RANDOM.nextBytes(nextSalt);
        ContentValues cv = new ContentValues();
        cv.put("PasswordSalt", nextSalt);
        cv.put("PasswordHash", hash(newPassword, nextSalt));
        db.update("Players", cv, "PlayerId = ?", new String[] {String.valueOf(player.id)});
    }

    public String save(Player player, Mission run, String expectedCheckpoint) {
        String checkpoint = run.checkpoint();
        SQLiteDatabase db = getWritableDatabase();
        String runId = run.id.toString();
        String now = nowUtc();
        db.beginTransaction();
        try {
            try (Cursor cursor = db.rawQuery(
                    "SELECT PlayerId, RunStatus, Score, GameState FROM Runs WHERE RunId = ?",
                    new String[] {runId})) {
                if (cursor.moveToFirst()) {
                    int ownerId = cursor.getInt(0);
                    String status = cursor.getString(1);
                    int score = cursor.getInt(2);
                    String existingState = cursor.getString(3);
                    if (ownerId != player.id) {
                        throw new IllegalStateException(Lang.t(
                                "Lượt chơi không còn khả dụng.", "Run is no longer available."));
                    }
                    if (status.equals(run.status.name()) && score == run.score()
                            && checkpoint.equals(existingState)) {
                        db.setTransactionSuccessful();
                        return checkpoint;
                    }
                    if (!Mission.Status.RUNNING.name().equals(status)) {
                        throw new IllegalStateException(Lang.t(
                                "Lượt chơi này đã kết thúc.",
                                "This run was already finished."));
                    }
                    if (expectedCheckpoint != null && !expectedCheckpoint.equals(existingState)) {
                        throw new IllegalStateException(Lang.t(
                                "Lượt chơi đã thay đổi. Hãy tải lại tiến độ.",
                                "This run was modified. Please reload your save."));
                    }
                    ContentValues cv = new ContentValues();
                    cv.put("RunStatus", run.status.name());
                    cv.put("Score", run.score());
                    cv.put("GameState", checkpoint);
                    cv.put("UpdatedAt", now);
                    db.update("Runs", cv, "RunId = ? AND PlayerId = ?",
                            new String[] {runId, String.valueOf(player.id)});
                } else {
                    ContentValues cv = new ContentValues();
                    cv.put("RunId", runId);
                    cv.put("PlayerId", player.id);
                    cv.put("Difficulty", run.difficulty.name());
                    cv.put("RunStatus", run.status.name());
                    cv.put("Score", run.score());
                    cv.put("GameState", checkpoint);
                    cv.put("UpdatedAt", now);
                    db.insertOrThrow("Runs", null, cv);
                }
            }
            db.setTransactionSuccessful();
            return checkpoint;
        } finally {
            db.endTransaction();
        }
    }

    public List<SavedRun> runs(Player player, boolean active) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = active
                ? "SELECT RunId, Difficulty, RunStatus, Score, GameState, UpdatedAt "
                        + "FROM Runs WHERE PlayerId = ? AND RunStatus = 'RUNNING' ORDER BY UpdatedAt DESC, RunId"
                : "SELECT RunId, Difficulty, RunStatus, Score, GameState, UpdatedAt "
                        + "FROM Runs WHERE PlayerId = ? AND RunStatus IN ('WON', 'LOST') ORDER BY UpdatedAt DESC, RunId";
        List<SavedRun> out = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, new String[] {String.valueOf(player.id)})) {
            while (cursor.moveToNext()) {
                out.add(new SavedRun(
                        UUID.fromString(cursor.getString(0)),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getInt(3),
                        cursor.getString(4),
                        cursor.getString(5)));
            }
        }
        return out;
    }

    public boolean deleteRun(Player player, UUID runId) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete("Runs",
                "RunId = ? AND PlayerId = ? AND RunStatus = 'RUNNING'",
                new String[] {runId.toString(), String.valueOf(player.id)});
        return rows > 0;
    }

    public List<String[]> leaderboard(Mission.Scenario stageFilter, Mission.Difficulty difficultyFilter) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = difficultyFilter == null
                ? "SELECT Players.Username, Runs.Score, Runs.GameState "
                        + "FROM Runs INNER JOIN Players ON Runs.PlayerId = Players.PlayerId "
                        + "WHERE Runs.RunStatus = 'WON'"
                : "SELECT Players.Username, Runs.Score, Runs.GameState "
                        + "FROM Runs INNER JOIN Players ON Runs.PlayerId = Players.PlayerId "
                        + "WHERE Runs.RunStatus = 'WON' AND Runs.Difficulty = ?";
        String[] args = difficultyFilter == null ? null : new String[] {difficultyFilter.name()};
        Map<String, Integer> bestByUser = new HashMap<>();
        try (Cursor cursor = db.rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                String user = cursor.getString(0);
                int score = cursor.getInt(1);
                String state = cursor.getString(2);
                if (stageFilter != null) {
                    try {
                        if (Mission.checkpointScenario(state) != stageFilter) continue;
                    } catch (IllegalArgumentException ignored) {
                        continue;
                    }
                }
                Integer prev = bestByUser.get(user);
                if (prev == null || score > prev) {
                    bestByUser.put(user, score);
                }
            }
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(bestByUser.entrySet());
        sorted.sort(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                .thenComparing(Map.Entry::getKey));
        List<String[]> result = new ArrayList<>();
        int limit = Math.min(20, sorted.size());
        for (int i = 0; i < limit; i++) {
            Map.Entry<String, Integer> entry = sorted.get(i);
            result.add(new String[] {String.valueOf(i + 1), entry.getKey(), String.valueOf(entry.getValue())});
        }
        return result;
    }

    public ProgressSnapshot loadProgress(Player player) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT ClearedStages, StageMask, HardStageMask, SideStageMask, StealthStageMask, "
                + "PerfectNexus, Coins, SelectedSkin, PurchasedSkins, Achievements, EmpStock, BoostStock "
                + "FROM PlayerProgress WHERE PlayerId = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[] {String.valueOf(player.id)})) {
            if (!cursor.moveToFirst()) return null;
            return new ProgressSnapshot(
                    cursor.getInt(0), cursor.getInt(1), cursor.getInt(2), cursor.getInt(3),
                    cursor.getInt(4), cursor.getInt(5) != 0, cursor.getInt(6),
                    cursor.getString(7), cursor.getString(8), cursor.getString(9),
                    cursor.getInt(10), cursor.getInt(11));
        }
    }

    public void saveProgress(Player player, ProgressSnapshot progress) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("PlayerId", player.id);
        cv.put("ClearedStages", progress.cleared);
        cv.put("StageMask", progress.stageMask);
        cv.put("HardStageMask", progress.hardStageMask);
        cv.put("SideStageMask", progress.sideStageMask);
        cv.put("StealthStageMask", progress.stealthStageMask);
        cv.put("PerfectNexus", progress.perfectNexus ? 1 : 0);
        cv.put("Coins", progress.coins);
        cv.put("SelectedSkin", progress.selectedSkin);
        cv.put("PurchasedSkins", progress.purchasedSkins);
        cv.put("Achievements", progress.achievements);
        cv.put("EmpStock", progress.empStock);
        cv.put("BoostStock", progress.boostStock);
        cv.put("UpdatedAt", nowUtc());
        db.insertWithOnConflict("PlayerProgress", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int countPlayers() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM Players", null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    private static byte[] hash(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    private static String nowUtc() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return fmt.format(new Date());
    }
}
