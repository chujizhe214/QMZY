param([switch]$DatabaseOnly)

$ErrorActionPreference = 'Stop'

function Find-PostgresBin {
    if ($env:GEO_PG_BIN) {
        if (!(Test-Path -LiteralPath (Join-Path $env:GEO_PG_BIN 'pg_ctl.exe'))) {
            throw 'GEO_PG_BIN 必须指向包含 pg_ctl.exe 的 PostgreSQL bin 目录。'
        }
        return $env:GEO_PG_BIN
    }
    $command = Get-Command pg_ctl.exe -ErrorAction SilentlyContinue
    if ($command) { return Split-Path -Parent $command.Source }

    $installed = @(Get-ChildItem -LiteralPath "$env:ProgramFiles\PostgreSQL" -Directory -ErrorAction SilentlyContinue |
        Sort-Object { [int]($_.Name -replace '^([0-9]+).*', '$1') } -Descending |
        ForEach-Object { Join-Path $_.FullName 'bin' })
    $candidates = $installed + @('D:\PostgreSQL17\bin', 'D:\develop\pgsql\bin')
    foreach ($candidate in $candidates) {
        if (Test-Path -LiteralPath (Join-Path $candidate 'pg_ctl.exe')) { return $candidate }
    }
    throw '找不到 PostgreSQL。请把 GEO_PG_BIN 设为安装目录下的 bin 路径。'
}

function Find-JavaHome {
    $command = Get-Command javac.exe -ErrorAction SilentlyContinue
    $candidates = @($env:JAVA_HOME, $(if ($command) { Split-Path -Parent (Split-Path -Parent $command.Source) }), 'D:\java\JDK25')
    foreach ($candidate in $candidates) {
        if (!$candidate) { continue }
        $release = Join-Path $candidate 'release'
        $compiler = Join-Path $candidate 'bin\javac.exe'
        if ((Test-Path -LiteralPath $release) -and (Test-Path -LiteralPath $compiler)) {
            $version = [regex]::Match((Get-Content -LiteralPath $release -Raw), '(?m)^JAVA_VERSION="([0-9]+)')
            if ($version.Success -and [int]$version.Groups[1].Value -ge 21) { return $candidate }
        }
    }
    throw '请安装 JDK 21 或更高版本，并将 JAVA_HOME 设为 JDK 目录。'
}

function Start-DemoDatabase {
    $root = if ($env:GEO_DEMO_DATA) { $env:GEO_DEMO_DATA } else { Join-Path $env:USERPROFILE 'QMZY-GEO' }
    $data = Join-Path $root 'postgres-data'
    $passwordFile = Join-Path $root 'postgres.local'
    $pgBin = Find-PostgresBin
    $pgCtl = Join-Path $pgBin 'pg_ctl.exe'
    $pgInit = Join-Path $pgBin 'initdb.exe'
    $port = 15432

    New-Item -ItemType Directory -Path $root -Force | Out-Null
    if ((Get-Item -LiteralPath $root).Attributes -band [IO.FileAttributes]::Encrypted) {
        throw '演示数据库目录启用了 EFS 加密。请把 GEO_DEMO_DATA 指向普通本地目录。'
    }
    if (!(Test-Path -LiteralPath $passwordFile)) {
        if (Test-Path -LiteralPath (Join-Path $data 'PG_VERSION')) {
            throw "已存在本地演示数据库，缺少密码文件：$passwordFile"
        }
        $random = [Security.Cryptography.RandomNumberGenerator]::Create()
        try {
            $bytes = New-Object byte[] 32
            $random.GetBytes($bytes)
            Set-Content -LiteralPath $passwordFile -Value ([Convert]::ToBase64String($bytes)) -Encoding ascii
        } finally { $random.Dispose() }
    }
    if (!(Test-Path -LiteralPath (Join-Path $data 'PG_VERSION'))) {
        & $pgInit -D $data -U geo_demo -A scram-sha-256 --pwfile $passwordFile -E UTF8 --no-locale
        if ($LASTEXITCODE -ne 0) { throw '演示数据库初始化失败。' }
    }
    # 用 pg_isready 探测端口，比 pg_ctl status 可靠：
    # pg_ctl status 依赖 postmaster.pid 里的路径文本匹配，路径写法略有差异时会误报
    # 「no server running」，进而重复启动第二个实例，导致同一数据目录被两个进程争用而崩溃。
    $pgReady = Join-Path $pgBin 'pg_isready.exe'
    $running = $false
    if (Test-Path -LiteralPath $pgReady) {
        & $pgReady -h 127.0.0.1 -p $port -q *> $null
        $running = ($LASTEXITCODE -eq 0)
    } else {
        & $pgCtl status -D $data *> $null
        $running = ($LASTEXITCODE -eq 0)
    }
    if (!$running) {
        & $pgCtl start -D $data -l (Join-Path $root 'postgres.log') -o "-h 127.0.0.1 -p $port" -w -t 20
        if ($LASTEXITCODE -ne 0) { throw "演示数据库启动失败。请检查端口 $port 和 $root\postgres.log。" }
    }
    $env:GEO_DB_URL = "jdbc:postgresql://127.0.0.1:$port/postgres"
    $env:GEO_DB_USER = 'geo_demo'
    $env:GEO_DB_PASSWORD = (Get-Content -LiteralPath $passwordFile -Raw).Trim()
    Write-Host "演示数据库已就绪。数据目录 $data"
}

if ($DatabaseOnly) {
    Start-DemoDatabase
    exit 0
}

$env:JAVA_HOME = Find-JavaHome
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if (!$maven) { throw '找不到 Maven。请安装 Maven 并将其 bin 目录加入 PATH。' }
Start-DemoDatabase
$env:GEO_DEMO_ACCOUNTS = 'true'
# 演示种子默认为开，但允许在启动前用 $env:GEO_DEMO_SAMPLES='false' 关掉，
# 以便做「只保留真实采集数据」的演示。
if ([string]::IsNullOrEmpty($env:GEO_DEMO_SAMPLES)) { $env:GEO_DEMO_SAMPLES = 'true' }
$env:GEO_BIND_ADDRESS = '127.0.0.1'
Write-Host '启动后访问 http://127.0.0.1:8080'
& $maven.Source -B -f (Join-Path $PSScriptRoot 'server\pom.xml') spring-boot:run
exit $LASTEXITCODE
