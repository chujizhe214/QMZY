# 还原演示数据库
#
# 把仓库里的 db/demo-dump.sql 还原到本机 PostgreSQL，得到与开发机一致的
# 品牌、监控问题、稿件、真实采集回答等数据（不含任何 API Key）。
#
# 用法（在仓库根目录执行）：
#   powershell -NoProfile -ExecutionPolicy Bypass -File .\db\restore-demo-db.ps1
#   powershell -NoProfile -ExecutionPolicy Bypass -File .\db\restore-demo-db.ps1 -Database geo_demo
#
# 前置条件：本机已安装 PostgreSQL（14+），且能用 -U/-d 指定的账号连上。

param(
    [string]$Host_ = '127.0.0.1',
    [int]$Port = 15432,
    [string]$User = 'geo_demo',
    [string]$Database = 'postgres',
    [string]$DumpFile = ''
)

$ErrorActionPreference = 'Stop'

function Find-PostgresBin {
    if ($env:GEO_PG_BIN) {
        if (!(Test-Path -LiteralPath (Join-Path $env:GEO_PG_BIN 'psql.exe'))) {
            throw 'GEO_PG_BIN 必须指向包含 psql.exe 的 PostgreSQL bin 目录。'
        }
        return $env:GEO_PG_BIN
    }
    $command = Get-Command psql.exe -ErrorAction SilentlyContinue
    if ($command) { return Split-Path -Parent $command.Source }
    $candidates = @(
        "$env:ProgramFiles\PostgreSQL",
        'D:\PostgreSQL17'
    ) | Where-Object { Test-Path -LiteralPath $_ }
    foreach ($base in $candidates) {
        $dirs = @(Get-ChildItem -LiteralPath $base -Directory -ErrorAction SilentlyContinue) +
                @(Get-Item -LiteralPath $base -ErrorAction SilentlyContinue)
        foreach ($dir in $dirs) {
            $bin = Join-Path $dir.FullName 'bin'
            if (Test-Path -LiteralPath (Join-Path $bin 'psql.exe')) { return $bin }
        }
    }
    throw '找不到 PostgreSQL。请安装，或把 GEO_PG_BIN 设为含 psql.exe 的 bin 目录。'
}

if (!$DumpFile) {
    $DumpFile = Join-Path $PSScriptRoot 'demo-dump.sql'
}
if (!(Test-Path -LiteralPath $DumpFile)) {
    throw "找不到转储文件：$DumpFile"
}

$pgBin = Find-PostgresBin
$psql = Join-Path $pgBin 'psql.exe'

Write-Host "使用转储：$DumpFile"
Write-Host "目标：$Host_:$Port 库=$Database 用户=$User"

if (!$env:PGPASSWORD) {
    $secure = Read-Host "请输入 $User 的数据库密码" -AsSecureString
    $env:PGPASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
}

& $psql -h $Host_ -p $Port -U $User -d $Database -c "SELECT 1" *> $null
if ($LASTEXITCODE -ne 0) {
    throw "无法连接数据库。请检查 PostgreSQL 是否运行、端口/账号/密码是否正确。"
}

Write-Host '开始还原（转储含 --clean，会覆盖同名表）…'
& $psql -h $Host_ -p $Port -U $User -d $Database -v ON_ERROR_STOP=1 -q -f $DumpFile
if ($LASTEXITCODE -ne 0) {
    throw '还原失败，请查看上方 psql 报错。'
}

Write-Host '还原完成。核对行数：'
& $psql -h $Host_ -p $Port -U $User -d $Database -c @'
SELECT 'brand' AS table_name, count(*) FROM brand
UNION ALL SELECT 'monitor_question', count(*) FROM monitor_question
UNION ALL SELECT 'article', count(*) FROM article
UNION ALL SELECT 'prompt_response', count(*) FROM prompt_response
UNION ALL SELECT 'workspace_account', count(*) FROM workspace_account
ORDER BY table_name;
'@

Write-Host ''
Write-Host '提示：转储里没有 API Key。要跑真实采集，需在应用内「引擎接入配置」里自行填入。'
