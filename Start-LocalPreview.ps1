param(
    [string]$MySqlHome = 'D:/Software/MySql/server',
    [string]$ImportPreview,
    [switch]$Restart,
    [int]$HttpPort = 64329,
    [int]$DbPort = 64330
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$local = Join-Path $PSScriptRoot '.local-preview'
$data = Join-Path $local 'mysql'
$config = Join-Path $local 'database.json'
$secret = Join-Path $local 'database.credential'
$jar = Join-Path $PSScriptRoot 'target/smartdoc-ai-0.0.1-SNAPSHOT.jar'
if (!(Test-Path $jar)) { throw 'Build the JAR first: .\mvnw.cmd package' }
$serverExe = Join-Path $MySqlHome 'bin/mysqld.exe'
$client = Join-Path $MySqlHome 'bin/mysql.exe'
if (!(Test-Path $serverExe)) { throw 'Specify the installed MySQL server directory with -MySqlHome.' }
function Test-Port($port) {
    $socket = [Net.Sockets.TcpClient]::new()
    try { $socket.Connect('127.0.0.1', $port); return $true } catch { return $false } finally { $socket.Dispose() }
}
$appRecord = Join-Path $local 'application.json'
if ($Restart -and (Test-Path $appRecord)) {
    $previous = Get-Content -LiteralPath $appRecord -Raw | ConvertFrom-Json
    $running = Get-Process -Id $previous.id -ErrorAction SilentlyContinue
    if ($running -and $running.ProcessName -eq 'java' -and $running.StartTime.ToUniversalTime().Ticks -eq [long]$previous.started -and $previous.port -eq $HttpPort) {
        Stop-Process -InputObject $running
        $running.WaitForExit(15000) | Out-Null
    }
}
if (Test-Port $HttpPort) { throw "HTTP port $HttpPort is already in use; stop that application first." }
$bootstrap = $false
if (!(Test-Path $config)) {
    if (Test-Path $data) { throw 'Existing database found without configuration. Refusing to reset it.' }
    if (!$ImportPreview) { throw 'No persistent local preview exists. Explicitly import a stopped preview with -ImportPreview <preview.json>.' }
    $old = Get-Content -LiteralPath $ImportPreview -Raw | ConvertFrom-Json
    if ($old.schema -notmatch '^gp_[a-f0-9]{12}$') { throw 'Not an isolated preview schema.' }
    $source = (Resolve-Path -LiteralPath $old.dir).Path
    $targetRoot = (Resolve-Path 'target').Path + [IO.Path]::DirectorySeparatorChar
    if (!$source.StartsWith($targetRoot,[StringComparison]::OrdinalIgnoreCase) -or !(Test-Path (Join-Path $source $old.schema))) { throw 'Not a known isolated preview directory.' }
    if (Get-Process mysqld -ErrorAction SilentlyContinue) { throw 'Stop the isolated MySQL preview before copying its data directory.' }
    New-Item -ItemType Directory -Path $data -Force | Out-Null
    # Copy database files, not browser profiles or application logs. Never mutate the source.
    Get-ChildItem -LiteralPath $source -Force | Where-Object { $_.Name -notlike 'public-edge*' -and $_.Name -notlike '*.log' -and $_.Name -notlike '*.err' -and $_.Name -notlike '*.pid' } | Copy-Item -Destination $data -Recurse
    $password = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    ConvertTo-SecureString $password -AsPlainText -Force | ConvertFrom-SecureString | Set-Content -LiteralPath $secret
    @{ schema=$old.schema; port=$DbPort } | ConvertTo-Json | Set-Content -LiteralPath $config
    $bootstrap = $true
} elseif ($ImportPreview) { throw 'Persistent preview already configured; refusing to replace it.' }
$db = Get-Content -LiteralPath $config -Raw | ConvertFrom-Json
if ($db.schema -notmatch '^gp_[a-f0-9]{12}$' -or $db.port -ne $DbPort -or !(Test-Path $secret) -or !(Test-Path (Join-Path $data $db.schema))) { throw 'Persistent database configuration is incomplete or differs; refusing to create a replacement.' }
$password = [Net.NetworkCredential]::new('',(Get-Content -LiteralPath $secret | ConvertTo-SecureString)).Password
$env:MYSQL_PWD = $password
$init = Join-Path $local 'bootstrap.sql'
try {
    if (!(Test-Port $DbPort)) {
        $args = @('--no-defaults', "--basedir=`"$MySqlHome`"", "--datadir=`"$data`"", '--bind-address=127.0.0.1', "--port=$DbPort", '--mysqlx=OFF', '--secure-file-priv=NULL', "--log-error=`"$local/mysql.log`"")
        if ($bootstrap) {
            # Only on the copied database; rotate its database administrator password and create a scoped user.
            $rootPassword = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
            ConvertTo-SecureString $rootPassword -AsPlainText -Force | ConvertFrom-SecureString | Set-Content -LiteralPath (Join-Path $local 'admin.credential')
            @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPassword';
CREATE USER 'preview_app'@'localhost' IDENTIFIED BY '$password';
GRANT ALL ON $($db.schema).* TO 'preview_app'@'localhost';
"@ | Set-Content -LiteralPath $init -Encoding ascii
            $args += "--init-file=`"$init`""
        }
        $mysql = Start-Process $serverExe -ArgumentList $args -WindowStyle Hidden -PassThru
        for ($i=0; $i -lt 60 -and !(Test-Port $DbPort); $i++) {
            if ($mysql.HasExited) { throw 'Persistent MySQL startup failed; inspect the local MySQL log.' }
            Start-Sleep -Seconds 1
        }
    }
    $actual = & $client --no-defaults --protocol=TCP -h 127.0.0.1 "--port=$DbPort" -u preview_app "--database=$($db.schema)" -BN -e 'SELECT DATABASE()'
    if ($LASTEXITCODE -ne 0 -or $actual -ne $db.schema) { throw 'Persistent database identity check failed; no fallback database will be used.' }
} finally {
    if (Test-Path $init) { Remove-Item -LiteralPath $init }
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
$env:SMARTDOC_DB_URL = "jdbc:mysql://127.0.0.1:$DbPort/$($db.schema)?sslMode=DISABLED&allowPublicKeyRetrieval=true"
$env:SMARTDOC_DB_USER = 'preview_app'
$env:SMARTDOC_DB_PASSWORD = $password
# Explicitly override inherited test database/profile settings for this preview.
$env:SPRING_DATASOURCE_URL = $env:SMARTDOC_DB_URL
$env:SPRING_DATASOURCE_USERNAME = $env:SMARTDOC_DB_USER
$env:SPRING_DATASOURCE_PASSWORD = $password
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'update'
$env:SPRING_PROFILES_ACTIVE = 'local-preview'
$env:GROWTH_MODEL_BACKEND = 'reference'
try {
    $app = Start-Process java -ArgumentList @('-jar',"`"$jar`"","--server.port=$HttpPort",'--server.address=127.0.0.1') -WindowStyle Hidden -PassThru -RedirectStandardOutput "$local/app.log" -RedirectStandardError "$local/app.err"
    @{ id=$app.Id; started=$app.StartTime.ToUniversalTime().Ticks.ToString(); port=$HttpPort } | ConvertTo-Json | Set-Content -LiteralPath $appRecord
    for ($i=0; $i -lt 90; $i++) {
        if ($app.HasExited) { throw 'Application startup failed; inspect .local-preview/app.log.' }
        try {
            $r = Invoke-WebRequest "http://127.0.0.1:$HttpPort/" -TimeoutSec 2
            if ($r.StatusCode -eq 200) { Write-Output "Preview ready: http://127.0.0.1:$HttpPort/ (persistent schema $($db.schema), application PID $($app.Id))"; return }
        } catch {}
        Start-Sleep -Seconds 1
    }
    throw 'Application readiness timed out.'
} finally {
    Remove-Item Env:SMARTDOC_DB_PASSWORD,Env:SPRING_DATASOURCE_PASSWORD -ErrorAction SilentlyContinue
}