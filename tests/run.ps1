$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot
$work = New-Item -ItemType Directory -Path (Join-Path ([IO.Path]::GetTempPath()) ("gym-check-" + [guid]::NewGuid()))
$bin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin" } else { Split-Path (Get-Command javac).Source }
Push-Location $work.FullName
try {
    Copy-Item (Join-Path $root "demo-accounts.txt") .
    $sources = (Get-ChildItem (Join-Path $root "src") -Filter *.java -Recurse).FullName
    & "$bin/javac" -encoding UTF-8 --module-path "$root/lib/javafx" --add-modules javafx.controls -d . $sources "$PSScriptRoot/OfflineChecks.java"
    if ($LASTEXITCODE) { throw "Build failed" }
    & "$bin/java" -cp . OfflineChecks
    if ($LASTEXITCODE) { throw "Offline checks failed" }
} finally {
    Pop-Location
    if ($work.Parent.FullName -eq [IO.Path]::GetTempPath().TrimEnd('\') -and $work.Name -match '^gym-check-[0-9a-f-]{36}$') {
        Remove-Item -LiteralPath $work.FullName -Recurse -Force
    }
}
