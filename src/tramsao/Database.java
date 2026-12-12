package tramsao;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Database {
    record Player(int id, String username) {}

    record ProgressSnapshot(int cleared, int stageMask, int hardStageMask, int sideStageMask,
            int stealthStageMask, boolean perfectNexus, int coins, String selectedSkin,
            String purchasedSkins, String achievements, int empStock, int boostStock) {}

    record SavedRun(UUID id, String difficulty, String status, int score, String checkpoint,
            String updated) {
        String scenarioLabel() {
            try {
                return Mission.checkpointScenario(checkpoint).label();
            } catch (IllegalArgumentException error) {
                return Lang.t("Nhiệm vụ không xác định", "Unknown mission");
            }
        }

        @Override
        public String toString() {
            return updated + " UTC   ·   " + scenarioLabel() + "   ·   "
                    + Mission.Difficulty.valueOf(difficulty).label();
        }
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    boolean configured() {
        String url = System.getenv("TRAMSAO_DB_URL");
        return url != null && !url.isBlank();
    }

    private Connection connect() throws SQLException {
        if (!configured()) {
            throw new IllegalStateException(Lang.t(
                    "Chưa đặt TRAMSAO_DB_URL. Xem README.md để kết nối SQL Server.",
                    "TRAMSAO_DB_URL is not set. See README.md to connect SQL Server."));
        }
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException missingDriver) {
            throw new IllegalStateException(Lang.t(
                    "Chưa tìm thấy Microsoft JDBC Driver trong classpath.",
                    "Microsoft JDBC Driver not found on classpath."));
        }
        Properties properties = new Properties();
        properties.setProperty("loginTimeout", "5");
        properties.setProperty("socketTimeout", "10000");
        String user = System.getenv("TRAMSAO_DB_USER");
        String password = System.getenv("TRAMSAO_DB_PASSWORD");
        if (user != null && !user.isBlank()) properties.setProperty("user", user);
        if (password != null) properties.setProperty("password", password);
        return DriverManager.getConnection(System.getenv("TRAMSAO_DB_URL"), properties);
    }

    void check() throws SQLException {
        try (var connection = connect(); var statement = connection.createStatement()) {
            statement.execute("SELECT TOP (0) Players.PlayerId, Runs.RunId FROM dbo.Players CROSS JOIN dbo.Runs");
        }
    }

    Player authenticate(String enteredName, char[] password, boolean register)
            throws SQLException, GeneralSecurityException {
        String name = enteredName.strip().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{3,24}")) {
            throw new IllegalArgumentException(Lang.t(
                    "Tên đăng nhập cần 3–24 ký tự gồm a–z, 0–9 hoặc dấu gạch dưới.",
                    "Username must be 3–24 characters using a–z, 0–9, or underscore."));
        }
        if (password.length < 8 || password.length > 128) {
            throw new IllegalArgumentException(Lang.t(
                    "Mật khẩu cần 8–128 ký tự.",
                    "Password must be 8–128 characters."));
        }
        try (var connection = connect()) {
            if (register) {
                byte[] salt = new byte[16];
                RANDOM.nextBytes(salt);
                String sql = "INSERT INTO dbo.Players (Username, PasswordSalt, PasswordHash) "
                        + "OUTPUT inserted.PlayerId VALUES (?, ?, ?)";
                try (var command = connection.prepareStatement(sql)) {
                    command.setString(1, name);
                    command.setBytes(2, salt);
                    command.setBytes(3, hash(password, salt));
                    try (var rows = command.executeQuery()) {
                        rows.next();
                        return new Player(rows.getInt(1), name);
                    }
                } catch (SQLException error) {
                    if (error.getErrorCode() == 2601 || error.getErrorCode() == 2627) {
                        throw new IllegalArgumentException(Lang.t(
                                "Tên đăng nhập đã được sử dụng.",
                                "Username is already taken."));
                    }
                    throw error;
                }
            }
            try (var command = connection.prepareStatement(
                    "SELECT PlayerId, PasswordSalt, PasswordHash FROM dbo.Players WHERE Username = ?")) {
                command.setString(1, name);
                try (var rows = command.executeQuery()) {
                    if (rows.next() && MessageDigest.isEqual(rows.getBytes(3), hash(password, rows.getBytes(2)))) {
                        return new Player(rows.getInt(1), name);
                    }
                }
            }
        }
        throw new IllegalArgumentException(Lang.t(
                "Tên đăng nhập hoặc mật khẩu chưa đúng.",
                "Incorrect username or password."));
    }

    private static byte[] hash(char[] password, byte[] salt) throws GeneralSecurityException {
        var spec = new PBEKeySpec(password, salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    String save(Player player, Mission run, String expectedCheckpoint) throws SQLException {
        String checkpoint = run.checkpoint();
        String sql = """
                MERGE dbo.Runs WITH (HOLDLOCK) AS target
                USING (SELECT CAST(? AS uniqueidentifier) AS RunId, ? AS PlayerId,
                              CAST(? AS varchar(8)) AS Difficulty, CAST(? AS varchar(8)) AS RunStatus,
                              ? AS Score, CAST(? AS varchar(160)) AS GameState,
                              CAST(? AS varchar(160)) AS ExpectedState) AS source
                ON target.RunId = source.RunId
                WHEN MATCHED AND target.PlayerId = source.PlayerId AND target.RunStatus = 'RUNNING'
                             AND target.GameState = source.ExpectedState
                    THEN UPDATE SET RunStatus = source.RunStatus, Score = source.Score,
                                    GameState = source.GameState, UpdatedAt = SYSUTCDATETIME()
                WHEN NOT MATCHED AND source.ExpectedState IS NULL
                    THEN INSERT (RunId, PlayerId, Difficulty, RunStatus, Score, GameState)
                    VALUES (source.RunId, source.PlayerId, source.Difficulty, source.RunStatus,
                            source.Score, source.GameState);
                """;
        try (Connection connection = connect(); PreparedStatement command = connection.prepareStatement(sql)) {
            command.setString(1, run.id.toString());
            command.setInt(2, player.id());
            command.setString(3, run.difficulty.name());
            command.setString(4, run.status.name());
            command.setInt(5, run.score());
            command.setString(6, checkpoint);
            command.setString(7, expectedCheckpoint);
            if (command.executeUpdate() == 0) verifySave(connection, player, run, checkpoint);
        }
        return checkpoint;
    }

    private void verifySave(Connection connection, Player player, Mission run, String checkpoint) throws SQLException {
        String sql = "SELECT RunStatus, Score, GameState FROM dbo.Runs "
                + "WHERE RunId = CAST(? AS uniqueidentifier) AND PlayerId = ?";
        try (var command = connection.prepareStatement(sql)) {
            command.setString(1, run.id.toString());
            command.setInt(2, player.id());
            try (var rows = command.executeQuery()) {
                if (!rows.next()) throw new IllegalStateException(Lang.t(
                        "Lượt chơi không còn khả dụng.", "Run is no longer available."));
                String status = rows.getString(1);
                if (status.equals(run.status.name()) && rows.getInt(2) == run.score()
                        && checkpoint.equals(rows.getString(3))) return;
                if (!status.equals(Mission.Status.RUNNING.name())) {
                    throw new IllegalStateException(Lang.t(
                            "Lượt chơi này đã kết thúc ở một phiên khác.",
                            "This run was already finished in another session."));
                }
                throw new IllegalStateException(Lang.t(
                        "Lượt chơi đã thay đổi ở một phiên khác. Hãy tải lại tiến độ.",
                        "This run was modified in another session. Please reload your save."));
            }
        }
    }

    List<SavedRun> runs(Player player, boolean active) throws SQLException {
        String sql = """
                SELECT RunId, Difficulty, RunStatus, Score, GameState, CONVERT(varchar(19), UpdatedAt, 120)
                FROM dbo.Runs WHERE PlayerId = ? AND
                ((? = 1 AND RunStatus = 'RUNNING') OR (? = 0 AND RunStatus IN ('WON', 'LOST')))
                ORDER BY UpdatedAt DESC, RunId
                """;
        List<SavedRun> runs = new ArrayList<>();
        try (var connection = connect(); var command = connection.prepareStatement(sql)) {
            command.setInt(1, player.id());
            command.setInt(2, active ? 1 : 0);
            command.setInt(3, active ? 1 : 0);
            try (var rows = command.executeQuery()) {
                while (rows.next()) {
                    runs.add(new SavedRun(UUID.fromString(rows.getString(1)), rows.getString(2),
                            rows.getString(3), rows.getInt(4), rows.getString(5), rows.getString(6)));
                }
            }
        }
        return runs;
    }

    List<String[]> leaderboard() throws SQLException {
        return leaderboard(null, null);
    }

    List<String[]> leaderboard(Mission.Scenario stageFilter, Mission.Difficulty difficultyFilter) throws SQLException {
        if (stageFilter == null && difficultyFilter == null) {
            String sql = """
                    SELECT TOP (20) Players.Username, MAX(Runs.Score) AS BestScore
                    FROM dbo.Runs INNER JOIN dbo.Players ON Runs.PlayerId = Players.PlayerId
                    WHERE Runs.RunStatus = 'WON'
                    GROUP BY Players.Username ORDER BY BestScore DESC, Players.Username
                    """;
            List<String[]> players = new ArrayList<>();
            try (var connection = connect(); var command = connection.prepareStatement(sql);
                    var rows = command.executeQuery()) {
                while (rows.next()) {
                    players.add(new String[] {String.valueOf(players.size() + 1), rows.getString(1), rows.getString(2)});
                }
            }
            return players;
        }
        String sql = """
                SELECT Players.Username, Runs.Score, Runs.GameState
                FROM dbo.Runs INNER JOIN dbo.Players ON Runs.PlayerId = Players.PlayerId
                WHERE Runs.RunStatus = 'WON' AND (? IS NULL OR Runs.Difficulty = ?)
                """;
        Map<String, Integer> bestByUser = new HashMap<>();
        try (var connection = connect(); var command = connection.prepareStatement(sql)) {
            if (difficultyFilter == null) {
                command.setNull(1, java.sql.Types.VARCHAR);
                command.setNull(2, java.sql.Types.VARCHAR);
            } else {
                command.setString(1, difficultyFilter.name());
                command.setString(2, difficultyFilter.name());
            }
            try (var rows = command.executeQuery()) {
                while (rows.next()) {
                    String user = rows.getString(1);
                    int score = rows.getInt(2);
                    String state = rows.getString(3);
                    if (stageFilter != null) {
                        try {
                            if (Mission.checkpointScenario(state) != stageFilter) continue;
                        } catch (IllegalArgumentException ignored) {
                            continue;
                        }
                    }
                    bestByUser.merge(user, score, Math::max);
                }
            }
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(bestByUser.entrySet());
        sorted.sort(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                .thenComparing(Map.Entry::getKey));
        List<String[]> result = new ArrayList<>();
        int limit = Math.min(20, sorted.size());
        for (int i = 0; i < limit; i++) {
            var entry = sorted.get(i);
            result.add(new String[] {String.valueOf(i + 1), entry.getKey(), String.valueOf(entry.getValue())});
        }
        return result;
    }

    void changePassword(Player player, char[] currentPassword, char[] newPassword)
            throws SQLException, GeneralSecurityException {
        if (newPassword == null || newPassword.length < 8 || newPassword.length > 128) {
            throw new IllegalArgumentException(Lang.t(
                    "Mật khẩu mới cần 8–128 ký tự.",
                    "New password must be 8–128 characters."));
        }
        try (var connection = connect()) {
            try (var check = connection.prepareStatement(
                    "SELECT PasswordSalt, PasswordHash FROM dbo.Players WHERE PlayerId = ?")) {
                check.setInt(1, player.id());
                try (var rows = check.executeQuery()) {
                    if (!rows.next() || !MessageDigest.isEqual(rows.getBytes(2), hash(currentPassword, rows.getBytes(1)))) {
                        throw new IllegalArgumentException(Lang.t(
                                "Mật khẩu hiện tại chưa đúng.",
                                "Current password is incorrect."));
                    }
                }
            }
            byte[] nextSalt = new byte[16];
            RANDOM.nextBytes(nextSalt);
            byte[] nextHash = hash(newPassword, nextSalt);
            try (var update = connection.prepareStatement(
                    "UPDATE dbo.Players SET PasswordSalt = ?, PasswordHash = ? WHERE PlayerId = ?")) {
                update.setBytes(1, nextSalt);
                update.setBytes(2, nextHash);
                update.setInt(3, player.id());
                update.executeUpdate();
            }
        }
    }

    boolean deleteRun(Player player, UUID runId) throws SQLException {
        String sql = "DELETE FROM dbo.Runs WHERE RunId = CAST(? AS uniqueidentifier) "
                + "AND PlayerId = ? AND RunStatus = 'RUNNING'";
        try (var connection = connect(); var command = connection.prepareStatement(sql)) {
            command.setString(1, runId.toString());
            command.setInt(2, player.id());
            return command.executeUpdate() > 0;
        }
    }

    private static void ensureProgressTable(Connection connection) throws SQLException {
        String ddl = """
                IF OBJECT_ID(N'dbo.PlayerProgress', N'U') IS NULL
                BEGIN
                    CREATE TABLE dbo.PlayerProgress (
                        PlayerId INT PRIMARY KEY REFERENCES dbo.Players(PlayerId),
                        ClearedStages INT NOT NULL DEFAULT 0 CHECK (ClearedStages >= 0),
                        StageMask INT NOT NULL DEFAULT 0,
                        HardStageMask INT NOT NULL DEFAULT 0,
                        SideStageMask INT NOT NULL DEFAULT 0,
                        StealthStageMask INT NOT NULL DEFAULT 0,
                        PerfectNexus BIT NOT NULL DEFAULT 0,
                        Coins INT NOT NULL DEFAULT 0 CHECK (Coins >= 0),
                        SelectedSkin VARCHAR(32) NOT NULL DEFAULT 'PILOT',
                        PurchasedSkins NVARCHAR(500) NOT NULL DEFAULT '',
                        Achievements NVARCHAR(2000) NOT NULL DEFAULT '',
                        EmpStock INT NOT NULL DEFAULT 0 CHECK (EmpStock >= 0),
                        BoostStock INT NOT NULL DEFAULT 0 CHECK (BoostStock >= 0),
                        UpdatedAt DATETIME2(0) NOT NULL DEFAULT SYSUTCDATETIME()
                    );
                END
                """;
        try (var statement = connection.createStatement()) {
            statement.execute(ddl);
        }
    }

    ProgressSnapshot loadProgress(Player player) throws SQLException {
        try (var connection = connect()) {
            try (var check = connection.prepareStatement(
                    "SELECT OBJECT_ID(N'dbo.PlayerProgress', N'U')")) {
                try (var meta = check.executeQuery()) {
                    if (!meta.next() || meta.getObject(1) == null) return null;
                }
            }
            String sql = """
                    SELECT ClearedStages, StageMask, HardStageMask, SideStageMask, StealthStageMask,
                           PerfectNexus, Coins, SelectedSkin, PurchasedSkins, Achievements, EmpStock, BoostStock
                    FROM dbo.PlayerProgress WHERE PlayerId = ?
                    """;
            try (var command = connection.prepareStatement(sql)) {
                command.setInt(1, player.id());
                try (var rows = command.executeQuery()) {
                    if (!rows.next()) return null;
                    return new ProgressSnapshot(
                            rows.getInt(1), rows.getInt(2), rows.getInt(3), rows.getInt(4),
                            rows.getInt(5), rows.getBoolean(6), rows.getInt(7),
                            rows.getString(8), rows.getString(9), rows.getString(10),
                            rows.getInt(11), rows.getInt(12));
                }
            }
        }
    }

    void saveProgress(Player player, ProgressSnapshot progress) throws SQLException {
        try (var connection = connect()) {
            ensureProgressTable(connection);
            String sql = """
                    MERGE dbo.PlayerProgress WITH (HOLDLOCK) AS target
                    USING (SELECT ? AS PlayerId, ? AS ClearedStages, ? AS StageMask, ? AS HardStageMask,
                                  ? AS SideStageMask, ? AS StealthStageMask, ? AS PerfectNexus,
                                  ? AS Coins, ? AS SelectedSkin, ? AS PurchasedSkins,
                                  ? AS Achievements, ? AS EmpStock, ? AS BoostStock) AS source
                    ON target.PlayerId = source.PlayerId
                    WHEN MATCHED THEN UPDATE SET
                        ClearedStages = source.ClearedStages,
                        StageMask = source.StageMask,
                        HardStageMask = source.HardStageMask,
                        SideStageMask = source.SideStageMask,
                        StealthStageMask = source.StealthStageMask,
                        PerfectNexus = source.PerfectNexus,
                        Coins = source.Coins,
                        SelectedSkin = source.SelectedSkin,
                        PurchasedSkins = source.PurchasedSkins,
                        Achievements = source.Achievements,
                        EmpStock = source.EmpStock,
                        BoostStock = source.BoostStock,
                        UpdatedAt = SYSUTCDATETIME()
                    WHEN NOT MATCHED THEN INSERT (
                        PlayerId, ClearedStages, StageMask, HardStageMask, SideStageMask, StealthStageMask,
                        PerfectNexus, Coins, SelectedSkin, PurchasedSkins, Achievements, EmpStock, BoostStock)
                    VALUES (
                        source.PlayerId, source.ClearedStages, source.StageMask, source.HardStageMask,
                        source.SideStageMask, source.StealthStageMask, source.PerfectNexus, source.Coins,
                        source.SelectedSkin, source.PurchasedSkins, source.Achievements, source.EmpStock,
                        source.BoostStock);
                    """;
            try (var command = connection.prepareStatement(sql)) {
                command.setInt(1, player.id());
                command.setInt(2, progress.cleared());
                command.setInt(3, progress.stageMask());
                command.setInt(4, progress.hardStageMask());
                command.setInt(5, progress.sideStageMask());
                command.setInt(6, progress.stealthStageMask());
                command.setBoolean(7, progress.perfectNexus());
                command.setInt(8, progress.coins());
                command.setString(9, progress.selectedSkin());
                command.setString(10, progress.purchasedSkins());
                command.setString(11, progress.achievements());
                command.setInt(12, progress.empStock());
                command.setInt(13, progress.boostStock());
                command.executeUpdate();
            }
        }
    }
}
