# Run the two-device instrumentation test on already prepared Android emulators.
param(
    [ValidatePattern('^emulator-[0-9]+$')] [string]$Owner = 'emulator-5576',
    [ValidatePattern('^emulator-[0-9]+$')] [string]$Guest = 'emulator-5578',
    [string]$AdbPath = 'adb.exe',
    [switch]$ManualAddress,
    [switch]$Demo,
    [switch]$BroadcastOnly,
    [switch]$NsdOnly
)

$ErrorActionPreference = 'Stop'
if ($Owner -eq $Guest) { throw 'Choose two different emulators.' }
if (($ManualAddress -and ($BroadcastOnly -or $NsdOnly)) -or ($BroadcastOnly -and $NsdOnly)) {
    throw 'Choose one connection method.'
}
$adb = (Get-Command -Name $AdbPath -CommandType Application | Select-Object -First 1).Source
$runner = 'com.niks0n.movieforevening.test/androidx.test.runner.AndroidJUnitRunner'
$test = 'com.niks0n.movieforevening.data.room.OnlineRoomPairTest'
$directory = Join-Path $PSScriptRoot '../app/build/paired-emulators'
New-Item -ItemType Directory -Force -Path $directory | Out-Null
$log = Join-Path $directory 'owner.txt'
$errors = Join-Path $directory 'owner-errors.txt'
$params = @('shell', 'am', 'instrument', '-w', '-r', '-e', 'class', $test)
if ($Demo) { $params += @('-e', 'pairDemo', 'true') }
if ($BroadcastOnly) { $params += @('-e', 'pairBroadcastOnly', 'true') }
if ($NsdOnly) { $params += @('-e', 'pairNsdOnly', 'true') }
$arguments = @('-s', $Owner) + $params + @('-e', 'pairRole', 'host', $runner)
$server = Start-Process -FilePath $adb -ArgumentList $arguments -PassThru -WindowStyle Hidden -RedirectStandardOutput $log -RedirectStandardError $errors
function Read-GlyanemStatus([string]$output, [string]$key) {
    if ($output -match "INSTRUMENTATION_STATUS: $key=([^\r\n]+)") { return $Matches[1].Trim() }
}
for ($step = 0; $step -lt 100; $step++) {
    Start-Sleep -Milliseconds 300
    $ownerLog = Get-Content -LiteralPath $log -Raw
    $code = Read-GlyanemStatus $ownerLog 'pairCode'
    $ip = Read-GlyanemStatus $ownerLog 'pairAddress'
    if ($server.HasExited -or ($code -and $ip)) { break }
}
if ($code -notmatch '^\d{6}$' -or $ip -notmatch '^\d+\.\d+\.\d+\.\d+$') {
    throw "Owner did not report an invitation. Check $log and $errors"
}
$params += @('-e', 'pairRole', 'guest', '-e', 'pairCode', $code)
if ($ManualAddress) { $params += @('-e', 'pairAddress', $ip) }
$guestLog = (& $adb -s $Guest @params $runner) -join [Environment]::NewLine
$guestLog | Set-Content -LiteralPath (Join-Path $directory 'guest.txt') -Encoding utf8
if ($guestLog -notmatch 'INSTRUMENTATION_STATUS_CODE: 0\b' -or $guestLog -notmatch 'INSTRUMENTATION_CODE: -1') {
    throw 'Guest failed. Check guest.txt in app/build/paired-emulators.'
}
if (!$server.WaitForExit(15000)) { throw 'Owner did not finish in time.' }
$ownerLog = Get-Content -LiteralPath $log -Raw
if ($ownerLog -notmatch 'INSTRUMENTATION_STATUS_CODE: 0\b' -or $ownerLog -notmatch 'INSTRUMENTATION_CODE: -1') {
    throw "Owner failed. Check $log"
}
foreach ($key in 'pairDecks','pairMatches') {
    $left = Read-GlyanemStatus $ownerLog $key
    $right = Read-GlyanemStatus $guestLog $key
    if (!$left -or $left -ne $right) { throw "The devices disagree on $key." }
    Write-Output ("Identical {0} entries on both devices: {1}" -f $key, $left.Split(',').Count)
}
