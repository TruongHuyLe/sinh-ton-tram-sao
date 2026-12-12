IF DB_ID(N'SinhTonTramSao') IS NULL
    CREATE DATABASE SinhTonTramSao;
GO

USE SinhTonTramSao;
GO

IF OBJECT_ID(N'dbo.Players', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Players (
        PlayerId INT IDENTITY PRIMARY KEY,
        Username NVARCHAR(24) NOT NULL UNIQUE,
        PasswordSalt VARBINARY(16) NOT NULL,
        PasswordHash VARBINARY(32) NOT NULL,
        CreatedAt DATETIME2(0) NOT NULL DEFAULT SYSUTCDATETIME()
    );
END;

IF OBJECT_ID(N'dbo.Runs', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Runs (
        RunId UNIQUEIDENTIFIER PRIMARY KEY,
        PlayerId INT NOT NULL REFERENCES dbo.Players(PlayerId),
        Difficulty VARCHAR(8) NOT NULL CHECK (Difficulty IN ('EASY', 'NORMAL', 'HARD')),
        RunStatus VARCHAR(8) NOT NULL CHECK (RunStatus IN ('RUNNING', 'WON', 'LOST')),
        Score INT NOT NULL CHECK (Score >= 0),
        GameState VARCHAR(160) NOT NULL,
        UpdatedAt DATETIME2(0) NOT NULL DEFAULT SYSUTCDATETIME()
    );
    CREATE INDEX IX_Runs_Player_Status ON dbo.Runs (PlayerId, RunStatus, UpdatedAt DESC);
END;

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
END;
GO
