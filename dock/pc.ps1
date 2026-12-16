# PC utilities for the dock (no admin needed).
# Usage: pc.ps1 state | bright <up|down|0-100> | radio <WiFi|Bluetooth|All> <On|Off>
param([Parameter(Mandatory)][ValidateSet('state','bright','radio')][string]$Cmd, [string]$A, [string]$B)
[Console]::OutputEncoding = [Text.Encoding]::UTF8  # song titles and device names can be emoji or Hindi
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }
$null = [Windows.Devices.Radios.Radio, Windows.System.Devices, ContentType = WindowsRuntime]

function Radios {
    $null = Await ([Windows.Devices.Radios.Radio]::RequestAccessAsync()) ([Windows.Devices.Radios.RadioAccessStatus])
    Await ([Windows.Devices.Radios.Radio]::GetRadiosAsync()) ([System.Collections.Generic.IReadOnlyList[Windows.Devices.Radios.Radio]])
}
function Brightness { (Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightness -ErrorAction SilentlyContinue | Select-Object -First 1).CurrentBrightness }

switch ($Cmd) {
    'bright' {
        $now = Brightness
        if ($null -eq $now) { '{"error":"no internal display"}'; exit 1 }
        $new = if ($A -match '^\d+$') { [int]$A } else { $now + $(if ($A -eq 'up') { 10 } else { -10 }) }
        $new = [Math]::Max(0, [Math]::Min(100, $new))
        Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightnessMethods | Invoke-CimMethod -MethodName WmiSetBrightness -Arguments @{ Timeout = 1; Brightness = [byte]$new } | Out-Null
    }
    'radio' {
        $rs = @(Radios | Where-Object { $A -eq 'All' -or "$($_.Kind)" -eq $A })  # All = airplane mode
        if (-not $rs) { "{`"error`":`"no $A radio`"}"; exit 1 }
        foreach ($r in $rs) { $null = Await ($r.SetStateAsync([Windows.Devices.Radios.RadioState]::$B)) ([Windows.Devices.Radios.RadioAccessStatus]) }
    }
}
# Always finish with the current state, so the UI can update from one call.
$state = @{ brightness = Brightness }
Radios | ForEach-Object { $state["$($_.Kind)"] = "$($_.State)" -eq 'On' }
$state.airplane = -not ($state.WiFi -or $state.Bluetooth)
$state | ConvertTo-Json -Compress
