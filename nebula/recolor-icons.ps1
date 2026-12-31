# Puts Nebula's colours on the launcher action tiles Supernova draws itself
# (drawable/ic_action_*.xml). Supernova paints them denim blue with a brick
# red half on warm paper; Nebula's are ultraviolet with a magenta-pink half on the night
# blue of its own icon (ic_nebula), so they sit with it.
#
# Safe to run any number of times. Run it after merging upstream: when one of
# these files conflicts, take upstream's side, run this, and Nebula's colours
# are back. NebulaBrandingTest fails until it has been run.
#
# Not the settings tile (ic_action_settings.xml) and the placeholder app icon
# (ic_nebula_app.xml): upstream drew those anew in 0.3.6, and Nebula keeps the
# drawings it had, in its colours. When one of them conflicts, take Nebula's
# side.
#
#   powershell -File nebula/recolor-icons.ps1

$ErrorActionPreference = 'Stop'
$drawables = Join-Path $PSScriptRoot '..\app\src\main\res\drawable'
$utf8 = New-Object System.Text.UTF8Encoding($false)

$swaps = [ordered]@{
    '#3F72AF' = '#9059FF'                                       # blue -> ultraviolet
    '#D4574B' = '#FF4AA2'                                       # red -> magenta-pink
    '@color/launcherIconBackground' = '@color/nebulaIconBackground'
}

$files = Get-ChildItem $drawables -Filter 'ic_action_*.xml' | Where-Object { $_.Name -ne 'ic_action_settings.xml' }
foreach ($file in $files) {
    $text = [IO.File]::ReadAllText($file.FullName, $utf8)
    $new = $text
    foreach ($swap in $swaps.GetEnumerator()) {
        $new = $new.Replace($swap.Key, $swap.Value)
    }
    if ($new -ne $text) {
        [IO.File]::WriteAllText($file.FullName, $new, $utf8)
        Write-Output "recoloured drawable/$($file.Name)"
    }
}
