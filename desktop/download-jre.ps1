$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$ver = '17'
# Adoptium Temurin JRE（Windows x64，hotspot），latest GA
$url = "https://api.adoptium.net/v3/binary/latest/$ver/ga/windows/x64/jre/hotspot/normal/eclipse"
$zip = Join-Path $root 'jre-tmp.zip'
$dest = Join-Path $root 'jre'

Write-Host "下载 JRE ($url) ..."
Invoke-WebRequest -Uri $url -OutFile $zip -MaximumRedirection 10

if (Test-Path $dest) { Remove-Item $dest -Recurse -Force }
New-Item -ItemType Directory -Force -Path $dest | Out-Null
Expand-Archive -Path $zip -DestinationPath $dest -Force

# Adoptium 压缩包顶层为单个文件夹（如 jdk-17.x+xx-jre），将其内容提升到 jre/ 下
$top = Get-ChildItem $dest | Select-Object -First 1
if ($top -and $top.PSIsContainer) {
  Get-ChildItem $top.FullName | Move-Item -Destination $dest -Force
  Remove-Item $top.FullName -Force
}

Remove-Item $zip
$java = Join-Path $dest (Join-Path 'bin' 'java.exe')
if (-not (Test-Path $java)) { throw "未找到 $java，JRE 解压结构异常" }
Write-Host "JRE 已就绪：$java"
