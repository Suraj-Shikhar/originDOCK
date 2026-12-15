# Control OBS over its built-in WebSocket (OBS 28+, protocol v5).
# Usage: powershell -File files/obs.ps1 start [-Scene Terminal] | stop -Label <broll-name> | scene <name> | replay-on | replay-save -Label <name> | status | scenes | mute <input>
# Files land in media/recordings as <timestamp>-<label>.<ext>
# Password: OBS -> Tools -> WebSocket Server Settings; store it once with  setx OBS_WS_PASSWORD "<password>"
param([Parameter(Mandatory)][ValidateSet('start','stop','scene','replay-on','replay-save','status','scenes','mute')][string]$Cmd,
      [string]$Name, [string]$Scene, [string]$Label = 'broll', [int]$Port = 4455)
$dir = (New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot '..\media\recordings')).FullName

$ws = New-Object System.Net.WebSockets.ClientWebSocket
$ct = [Threading.CancellationToken]::None
try { $ws.ConnectAsync([Uri]"ws://127.0.0.1:$Port", $ct).Wait() }
catch { Write-Error "OBS not reachable on port $Port. Is OBS open with WebSocket server enabled?"; exit 1 }

function Recv {
    $buf = New-Object byte[] 65536; $sb = New-Object Text.StringBuilder
    do { $r = $ws.ReceiveAsync([ArraySegment[byte]]$buf, $ct).Result
         [void]$sb.Append([Text.Encoding]::UTF8.GetString($buf, 0, $r.Count)) } until ($r.EndOfMessage)
    $sb.ToString() | ConvertFrom-Json
}
function Send($obj) {
    $bytes = [Text.Encoding]::UTF8.GetBytes(($obj | ConvertTo-Json -Depth 5 -Compress))
    $ws.SendAsync([ArraySegment[byte]]$bytes, 'Text', $true, $ct).Wait()
}
function Sha64([string]$s) {
    [Convert]::ToBase64String([Security.Cryptography.SHA256]::Create().ComputeHash([Text.Encoding]::UTF8.GetBytes($s)))
}
function Req($type, $data = @{}) {
    Send @{ op = 6; d = @{ requestType = $type; requestId = [guid]::NewGuid().ToString(); requestData = $data } }
    $res = Recv
    if (-not $res.d.requestStatus.result) { Write-Error "$type failed: $($res.d.requestStatus.comment)"; exit 1 }
    $res.d.responseData
}

# OBS names files by date; rename to the B-roll label (retry while OBS finishes writing the file)
function Rename-Clip([string]$path) {
    $new = Join-Path (Split-Path $path) ('{0:yyyyMMdd-HHmmss}-{1}{2}' -f (Get-Date), $Label, [IO.Path]::GetExtension($path))
    for ($i = 0; $i -lt 20; $i++) { try { Move-Item $path $new -ErrorAction Stop; return Remux $new } catch { Start-Sleep -Milliseconds 500 } }
    Write-Warning "Could not rename $path"; $path
}
# MKV survives crashes; remux (lossless copy, seconds) to MP4 for editors. Keeps the MKV if ffmpeg is missing or fails.
function Remux([string]$path) {
    if ([IO.Path]::GetExtension($path) -ne '.mkv' -or -not (Get-Command ffmpeg -ErrorAction SilentlyContinue)) { return $path }
    $mp4 = [IO.Path]::ChangeExtension($path, '.mp4')
    ffmpeg -y -v error -i $path -map 0 -c copy -movflags +faststart $mp4
    if ($LASTEXITCODE -eq 0) { Remove-Item $path; $mp4 } else { Write-Warning "Remux failed, kept $path"; $path }
}

# Handshake: Hello -> Identify (with auth if the server asks) -> Identified
# setx only reaches newly started shells, so also read the saved user variable directly
if (-not $env:OBS_WS_PASSWORD) { $env:OBS_WS_PASSWORD = [Environment]::GetEnvironmentVariable('OBS_WS_PASSWORD', 'User') }
$hello = Recv
$identify = @{ rpcVersion = 1; eventSubscriptions = 0 }  # no events, so every reply is our response
if ($hello.d.authentication) {
    if (-not $env:OBS_WS_PASSWORD) { Write-Error 'OBS wants a password: setx OBS_WS_PASSWORD "<password>" then reopen the terminal'; exit 1 }
    $a = $hello.d.authentication
    $identify.authentication = Sha64 ((Sha64 ($env:OBS_WS_PASSWORD + $a.salt)) + $a.challenge)
}
Send @{ op = 1; d = $identify }
if ((Recv).op -ne 2) { Write-Error 'OBS rejected the login (wrong password?)'; exit 1 }

switch ($Cmd) {
    'start'       { Req SetRecordDirectory @{ recordDirectory = $dir } | Out-Null
                    if ($Scene) { Req SetCurrentProgramScene @{ sceneName = $Scene } | Out-Null }
                    Req StartRecord | Out-Null; 'Recording started' + $(if ($Scene) { " (scene: $Scene)" }) }
    'stop'        { 'Saved: ' + (Rename-Clip (Req StopRecord).outputPath) }
    'scene'       { Req SetCurrentProgramScene @{ sceneName = $Name } | Out-Null; "Scene: $Name" }
    'replay-on'   { Req SetRecordDirectory @{ recordDirectory = $dir } | Out-Null; Req StartReplayBuffer | Out-Null; 'Replay buffer on' }
    'replay-save' { Req SaveReplayBuffer | Out-Null; Start-Sleep 2
                    'Saved: ' + (Rename-Clip (Req GetLastReplayBufferReplay).savedReplayPath) }
    'status'      { $r = Req GetRecordStatus; "Recording: $($r.outputActive)  Time: $($r.outputTimecode)" }
    'scenes'      { $r = Req GetSceneList; "current=$($r.currentProgramSceneName)"; $r.scenes | ForEach-Object { $_.sceneName } }
    'mute'        { $m = (Req ToggleInputMute @{ inputName = $Name }).inputMuted; "Muted ${Name}: $m" }
}
$ws.Dispose()
