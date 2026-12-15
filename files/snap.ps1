# Screenshot every monitor -> media/snaps/<timestamp>-<label>-screen<N>.png  (B-roll / docs)
# Usage: powershell -File files/snap.ps1 -Label "macro-deck-running" [-Screen 2]
param([string]$Label = 'snap', [int]$Screen = 0)  # 0 = all monitors
Add-Type -MemberDefinition '[DllImport("user32.dll")] public static extern bool SetProcessDpiAwarenessContext(int v);' -Name U -Namespace W
[W.U]::SetProcessDpiAwarenessContext(-4) | Out-Null  # per-monitor v2: real pixels on mixed-scaling monitors
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
$dir = Join-Path $PSScriptRoot '..\media\snaps'
New-Item -ItemType Directory -Force $dir | Out-Null
$stamp = '{0:yyyyMMdd-HHmmss}' -f (Get-Date)
$screens = [System.Windows.Forms.Screen]::AllScreens
for ($i = 0; $i -lt $screens.Count; $i++) {
    if ($Screen -and $Screen -ne $i + 1) { continue }
    $b = $screens[$i].Bounds
    $img = New-Object System.Drawing.Bitmap $b.Width, $b.Height
    $g = [System.Drawing.Graphics]::FromImage($img)
    $g.CopyFromScreen($b.Location, [System.Drawing.Point]::Empty, $b.Size)
    $out = Join-Path $dir "$stamp-$Label-screen$($i + 1).png"
    $img.Save($out); $g.Dispose(); $img.Dispose()
    (Resolve-Path $out).Path
}
