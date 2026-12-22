# Starts the packaged server the way its owner would, with two games that only this computer can
# reach, types some commands and checks the answers. Build it first: gradlew distWindowsServer
# usage: try-server.ps1 -Game <folder of the official Windows game, or its jar>
param([Parameter(Mandatory)][string]$Game, [int]$Port = 25596)
$ErrorActionPreference = 'Stop'
$Game = (Resolve-Path $Game).Path
$root = Split-Path $PSScriptRoot
$out = "$root\run\try server"  # with a space, as many folders have
if (Test-Path $out) { Remove-Item $out -Recurse -Force -Confirm:$false }
Expand-Archive (Get-ChildItem "$root\dist\spd-coop-server-windows-*.zip" | Select-Object -Last 1) $out
$dir = "$out\spd-coop-server"
[IO.File]::WriteAllText("$dir\server.txt", "game = $Game`nrooms = 2`nport = $Port`nname = Halls`n2.password = secret`n2.difficulty = easy`n")
$i = New-Object Diagnostics.ProcessStartInfo cmd.exe, "/c `"`"$dir\start-server.bat`"`""
$i.UseShellExecute = $false; $i.CreateNoWindow = $true; $i.RedirectStandardInput = $true; $i.RedirectStandardOutput = $true
$p = [Diagnostics.Process]::Start($i)
$said = New-Object Collections.Generic.List[string]
$script:next = $p.StandardOutput.ReadLineAsync()
# Collects what is printed until a line like this has come so often.
function Wait-Line([string]$Like, [int]$Times = 1, [int]$Seconds = 40) {
    $end = (Get-Date).AddSeconds($Seconds); $n = 0
    while ((Get-Date) -lt $end) {
        if (-not $script:next.Wait(200)) { continue }
        $line = $script:next.Result
        if ($null -eq $line) { return $false }
        $said.Add($line); $script:next = $p.StandardOutput.ReadLineAsync()
        if ($line -like $Like -and ++$n -ge $Times) { return $true }
    }
    $false
}
$ok = [ordered]@{}
try {
    $ok['both games start'] = Wait-Line '*Ready on port*' 2
    $p.StandardInput.WriteLine('list'); $ok['a command goes to both'] = Wait-Line '*0 of 5 players in Halls*' 2 10
    $p.StandardInput.WriteLine('2 kick bob'); $ok['or to one'] = Wait-Line '*2] Nobody called bob*' 1 10
    $p.StandardInput.WriteLine('stop'); $ok['stop ends it'] = Wait-Line 'Stopped.' 1 25
    $p.StandardInput.WriteLine(''); $p.StandardInput.Close()  # "pause" in the batch file
    $ok['nothing is left running'] = $p.WaitForExit(10000)
} finally {
    if (-not $p.HasExited) { $p.StandardInput.Close(); if (-not $p.WaitForExit(25000)) { "Process $($p.Id) is still running" } }
}
$said | ForEach-Object { "  $_" }
foreach ($k in $ok.Keys) { "$(if ($ok[$k]) { 'ok  ' } else { 'FAIL' }) $k" }
if ($ok.Values -contains $false) { 'SERVER FAILED'; exit 1 }
'SERVER PASSED'
