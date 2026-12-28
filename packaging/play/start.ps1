# Gets what the game needs (first run only), then starts it with the mods.
# Everything is kept inside this folder. Delete the folder and it is all gone.
param([string]$Task = 'runGame')
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$source = Join-Path $root 'source'
Set-Location -LiteralPath $source
$get = Join-Path $root 'downloads'
New-Item -ItemType Directory -Force -Path $get | Out-Null

function Get-Checked($what, $url, $file, $sha) {
    if ((Test-Path -LiteralPath $file) -and ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -eq $sha)) { return }
    Write-Host "Downloading $what ..."
    & curl.exe -L --fail --progress-bar -o $file $url
    if ($LASTEXITCODE -ne 0) { throw "Could not download $what. Check your internet connection and try again." }
    $hash = (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash
    if ($hash -ne $sha) { Remove-Item -LiteralPath $file; throw "The download of $what is damaged or has changed (SHA-256 $hash). Nothing was run." }
}

try {
    $game = Join-Path $get 'ShatteredPD-v4.0.4-Java.jar'
    Get-Checked 'Shattered Pixel Dungeon 4.0.4' 'https://github.com/00-Evan/shattered-pixel-dungeon/releases/download/v4.0.4/ShatteredPD-v4.0.4-Java.jar' $game '1e98d7d7b15034c1853f83a177bb92fb2244810686fbfb259cc2f1197e0a8d7f'

    $jdk = Join-Path $get 'jdk'
    $java = Get-ChildItem -Path $jdk -Directory -ErrorAction SilentlyContinue | Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\javac.exe') } | Select-Object -First 1
    if (-not $java) {
        $zip = Join-Path $get 'jdk17.zip'
        Get-Checked 'Java 17 (about 190 MB)' 'https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk_x64_windows_hotspot_17.0.21.1_2.zip' $zip 'eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87'
        Write-Host 'Unpacking Java ...'
        New-Item -ItemType Directory -Force -Path $jdk | Out-Null
        & tar.exe -xf $zip -C $jdk
        if ($LASTEXITCODE -ne 0) { throw 'Could not unpack Java.' }
        Remove-Item -LiteralPath $zip
        $java = Get-ChildItem -Path $jdk -Directory | Select-Object -First 1
    }

    $env:JAVA_HOME = $java.FullName
    $env:SPD_GAME_JAR = $game
    $log = Join-Path $root "log-$($Task -replace " .*").txt"
    Write-Host "Building the mods and running $Task. The first time takes a few minutes ..."
    $ErrorActionPreference = 'Continue'
    & (Join-Path $source 'gradlew.bat') ($Task -split " ") --no-daemon --console=plain 2>&1 | ForEach-Object { "$_" } | Tee-Object -FilePath $log
    $code = $LASTEXITCODE
    if ($code -ne 0) { Write-Host "`nSomething went wrong. Send Claude this file: $log" -ForegroundColor Yellow }
    elseif ($Task -ne 'runGame') { Write-Host "`nAll checks passed." -ForegroundColor Green }
    exit $code
} catch {
    Write-Host "`n$($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
