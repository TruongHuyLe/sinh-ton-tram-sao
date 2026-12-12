[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$administrator = [Security.Principal.WindowsPrincipal]::new([Security.Principal.WindowsIdentity]::GetCurrent())
if (-not $administrator.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    throw 'Run this script from an administrator PowerShell.'
}

$port = 14330
$instanceKey = Get-ItemProperty -LiteralPath 'HKLM:\SOFTWARE\Microsoft\Microsoft SQL Server\Instance Names\SQL'
$instance = $instanceKey.MSSQLSERVER
if ($instance -notmatch '^MSSQL\d+\.MSSQLSERVER$') { throw 'The default SQL Server instance was not found.' }
$tcpPath = "HKLM:\SOFTWARE\Microsoft\Microsoft SQL Server\$instance\MSSQLServer\SuperSocketNetLib\Tcp"
$settings = Get-ItemProperty -LiteralPath $tcpPath
$addresses = @(Get-ChildItem -LiteralPath $tcpPath | Where-Object PSChildName -ne 'IPAll' |
    ForEach-Object { Get-ItemProperty -LiteralPath $_.PSPath })
$loopback = @($addresses | Where-Object IpAddress -eq '127.0.0.1')
if ($loopback.Count -ne 1) { throw 'A unique SQL Server IPv4 loopback entry was not found.' }
$loopback = $loopback[0]

$confirmTarget = @'
IF DB_ID(N'SinhTonTramSao') IS NULL OR CAST(SERVERPROPERTY('InstanceName') AS sysname) IS NOT NULL
    THROW 50000, 'The default instance does not contain the game database.', 1;
IF EXISTS(SELECT 1 FROM sys.databases WHERE database_id > 4 AND name <> N'SinhTonTramSao')
    THROW 50000, 'The default instance hosts another application database.', 1;
IF EXISTS(SELECT 1 FROM sys.dm_exec_sessions WHERE is_user_process = 1 AND session_id <> @@SPID AND open_transaction_count > 0)
    THROW 50000, 'A user transaction is open. Close it before restarting SQL Server.', 1;
'@
& sqlcmd -S 'lpc:localhost' -E -C -l 4 -b -d master -Q $confirmTarget
if ($LASTEXITCODE -ne 0) { throw 'Could not verify the game-only instance.' }

function Test-GameTcp {
    & sqlcmd -S "tcp:127.0.0.1,$port" -E -C -l 4 -b -d SinhTonTramSao -Q `
        "SET NOCOUNT ON; SELECT CAST(DB_NAME() AS varchar(24)) AS GameDatabase, CAST(CONNECTIONPROPERTY('local_tcp_port') AS int) AS LocalPort;"
    if ($LASTEXITCODE -ne 0) { throw 'The SQL TCP endpoint did not pass the connection check.' }
}

if ($settings.Enabled -eq 1 -and $settings.ListenOnAllIPs -eq 0 -and
    $loopback.Enabled -eq 1 -and $loopback.TcpPort -eq "$port" -and !$loopback.TcpDynamicPorts -and
    @($addresses | Where-Object { $_.IpAddress -ne '127.0.0.1' -and $_.Enabled -eq 1 }).Count -eq 0) {
    Test-GameTcp
    return
}

if ($settings.Enabled -ne 0 -or @($addresses | Where-Object Enabled -eq 1).Count -ne 0) {
    throw 'Existing SQL TCP configuration needs review before changing it.'
}
if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) {
    throw "TCP port $port is already in use."
}
if ((Get-Service -Name MSSQLSERVER).Status -ne 'Running' -or
    @(Get-Service -Name MSSQLSERVER -DependentServices | Where-Object Status -eq 'Running').Count -ne 0) {
    throw 'The default SQL Server service or its running dependents need review.'
}

$restartAttempted = $false
try {
    Set-ItemProperty -LiteralPath $tcpPath -Name ListenOnAllIPs -Value 0
    Set-ItemProperty -LiteralPath $loopback.PSPath -Name TcpDynamicPorts -Value ''
    Set-ItemProperty -LiteralPath $loopback.PSPath -Name TcpPort -Value "$port"
    Set-ItemProperty -LiteralPath $loopback.PSPath -Name Enabled -Value 1
    Set-ItemProperty -LiteralPath $tcpPath -Name Enabled -Value 1
    $restartAttempted = $true
    Restart-Service -Name MSSQLSERVER
    Test-GameTcp
} catch {
    Set-ItemProperty -LiteralPath $tcpPath -Name Enabled -Value $settings.Enabled
    Set-ItemProperty -LiteralPath $tcpPath -Name ListenOnAllIPs -Value $settings.ListenOnAllIPs
    foreach ($property in 'TcpDynamicPorts','TcpPort','Enabled') {
        Set-ItemProperty -LiteralPath $loopback.PSPath -Name $property -Value $loopback.$property
    }
    if ($restartAttempted) { Restart-Service -Name MSSQLSERVER }
    throw
}
