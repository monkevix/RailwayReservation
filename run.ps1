# Windows launcher (PowerShell). Mirrors run.sh.
$ErrorActionPreference = "Stop"
Set-Location -Path $PSScriptRoot

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Write-Host "JDK not found. Install JDK 8+ or set JAVA_HOME and add it to PATH." -ForegroundColor Red
    exit 1
}

$cp = "out;lib/*"
New-Item -ItemType Directory -Force -Path out | Out-Null

$sources = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -cp $cp -d out $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

java -cp $cp railway.Main
