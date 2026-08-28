$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$electronDist = Join-Path $root 'node_modules/electron/dist'
$out = Join-Path $root 'dist/TikaLite'

# 准备后端 jar：优先复用 desktop 下的，其次 backend/target，缺失则先 mvn package
$jar = Join-Path $root 'tikalite-backend-0.1.0.jar'
if (-not (Test-Path $jar)) {
  $src = Join-Path $root '..' 'backend' 'target' 'tikalite-backend-0.1.0.jar'
  if (Test-Path $src) {
    Copy-Item -Force $src $jar
  } else {
    Write-Host '未找到 jar，执行 mvn package ...'
    Push-Location (Join-Path $root '..' 'backend')
    & mvn -q package
    Pop-Location
    Copy-Item -Force $src $jar
  }
}

if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force -Path $out | Out-Null

Copy-Item -Path (Join-Path $electronDist '*') -Destination $out -Recurse -Force

$appDir = Join-Path $out 'resources/app'
New-Item -ItemType Directory -Force -Path $appDir | Out-Null
Copy-Item -Path (Join-Path $root 'main.js') -Destination $appDir -Force
Copy-Item -Path (Join-Path $root 'preload.js') -Destination $appDir -Force
@{ name = 'tikalite-desktop'; main = 'main.js'; version = '0.1.0' } | ConvertTo-Json | Set-Content -Path (Join-Path $appDir 'package.json') -Encoding utf8

Copy-Item -Path (Join-Path $root 'jre') -Destination (Join-Path $out 'resources/jre') -Recurse -Force
Copy-Item -Path (Join-Path $root 'tikalite-backend-0.1.0.jar') -Destination (Join-Path $out 'resources/tikalite-backend-0.1.0.jar') -Force

$mv = Join-Path $out 'electron.exe'
if (Test-Path $mv) { Move-Item $mv (Join-Path $out 'TikaLite.exe') -Force }

$zip = Join-Path $root 'dist/TikaLite-Portable.zip'
if (Test-Path $zip) { Remove-Item $zip -Force }
Compress-Archive -Path (Join-Path $out '*') -DestinationPath $zip -Force

Write-Host "Built at $out"
Write-Host "Zip at $zip"
