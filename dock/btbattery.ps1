# Battery of connected Bluetooth devices (mouse, earbuds...), as Windows reports it. One JSON line.
[Console]::OutputEncoding = [Text.Encoding]::UTF8  # song titles and device names can be emoji or Hindi
$ids = (Get-PnpDevice -PresentOnly -ErrorAction SilentlyContinue | Where-Object { $_.InstanceId -match '^BTH' }).InstanceId
if (-not $ids) { '[]'; exit }
$battery = '{104EA319-6EE2-4701-BD47-8DDBF425BBE5} 2'; $connected = '{83DA6326-97A6-4088-9453-A1923F573B29} 15'
$list = Get-PnpDeviceProperty -InstanceId $ids -KeyName $battery, $connected, 'DEVPKEY_Device_FriendlyName' -ErrorAction SilentlyContinue |
    Group-Object InstanceId | ForEach-Object {
        $p = @{}; $_.Group | ForEach-Object { $p[$_.KeyName] = $_.Data }
        if ($p[$battery] -ne $null -and $p[$connected]) {
            [pscustomobject]@{ name = $p['DEVPKEY_Device_FriendlyName'] -replace ' Hands-Free.*$', ''; battery = [int]$p[$battery] } }
    } | Sort-Object name -Unique
ConvertTo-Json -Compress -InputObject @($list)
