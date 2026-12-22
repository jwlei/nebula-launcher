# Puts Nebula's colours on the icons Supernova draws itself: the launcher
# action tiles (drawable/ic_action_*.xml) and the placeholder app icon
# (drawable/ic_supernova.xml). Supernova paints them denim blue with a brick
# red half on warm paper; Nebula's are ultraviolet with a magenta-pink half on the night
# blue of its own icon (ic_nebula), so they sit with it. The settings action
# wears the settings entry's icon since 0.3.6: here, Nebula Settings' gear.
#
# Safe to run any number of times. Run it after merging upstream: when one of
# these files conflicts, take upstream's side, run this, and Nebula's colours
# are back. NebulaBrandingTest fails until it has been run.
#
#   powershell -File nebula/recolor-icons.ps1

$ErrorActionPreference = 'Stop'
$drawables = Join-Path $PSScriptRoot '..\app\src\main\res\drawable'
$utf8 = New-Object System.Text.UTF8Encoding($false)

$swaps = [ordered]@{
    '#3F72AF' = '#9059FF'                                       # blue -> ultraviolet
    '#D4574B' = '#FF4AA2'                                       # red -> magenta-pink
    '#F4F0E9' = '#0A081C'                                       # paper -> space navy (ic_supernova's own)
    '@color/launcherIconBackground' = '@color/nebulaIconBackground'
    '@color/launcherIconBlue' = '#9059FF'                       # the same two by name, since 0.3.6
    '@color/launcherIconRed' = '#FF4AA2'
    '@drawable/ic_launcher_gear' = '@drawable/ic_nebula_gear'   # and its _mono, for the themed icon
}

$files = @(Get-ChildItem $drawables -Filter 'ic_action_*.xml') + @(Get-Item (Join-Path $drawables 'ic_supernova.xml'))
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
