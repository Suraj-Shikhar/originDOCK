# Prints the current Windows media session (Spotify, YouTube in a browser, etc.) as one JSON line.
# `nowplaying.ps1 <seconds>` seeks the current track there instead; `-art <file>` saves the cover art there.
param([double]$seek = -1, [string]$art = '')
[Console]::OutputEncoding = [Text.Encoding]::UTF8  # song titles and device names can be emoji or Hindi
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$s = $mgr.GetCurrentSession()
if (-not $s) { '{}'; exit }
if ($seek -ge 0) { $ok = Await ($s.TryChangePlaybackPositionAsync([long]($seek * 1e7))) ([bool]); @{ ok = $ok } | ConvertTo-Json -Compress; exit }
$p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
if ($art) {
    $ErrorActionPreference = 'Stop'
    if (-not $p.Thumbnail) { exit 1 }
    $null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
    $st = Await ($p.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
    # PowerShell 5 can't cast WinRT streams itself; reflection lets the runtime do it
    $toNet = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [type[]]@([Windows.Storage.Streams.IInputStream]))
    $f = [System.IO.File]::Create($art)
    try { $toNet.Invoke($null, @($st)).CopyTo($f) } finally { $f.Close() }
    $st.ContentType; exit 0
}
$status = "$($s.GetPlaybackInfo().PlaybackStatus)"; $t = $s.GetTimelineProperties()
$pos = $t.Position.TotalSeconds
if ($status -eq 'Playing') { $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalSeconds }  # apps only report position now and then
@{ title = $p.Title; artist = $p.Artist; app = $s.SourceAppUserModelId; status = $status
   pos = [math]::Round([math]::Min($pos, $t.EndTime.TotalSeconds), 1); dur = [math]::Round($t.EndTime.TotalSeconds, 1) } | ConvertTo-Json -Compress
