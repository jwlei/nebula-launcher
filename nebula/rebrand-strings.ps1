# Puts Nebula's name into the app's text: every "Supernova" in
# app/src/*/res/values*/strings.xml becomes "Nebula", and links to the
# upstream repo point at this fork (AGPL: the source offered must be Nebula's).
#
# Safe to run any number of times. Run it after merging upstream: when a
# strings.xml conflicts, take upstream's side of the conflict, run this, and
# the Nebula text is back. NebulaBrandingTest fails until it has been run.
#
#   powershell -File nebula/rebrand-strings.ps1

$ErrorActionPreference = 'Stop'
$src = Join-Path $PSScriptRoot '..\app\src'
$utf8 = New-Object System.Text.UTF8Encoding($false)

# Every source set's resources: main, and debug's own labels.
Get-ChildItem $src -Directory | ForEach-Object { Join-Path $_.FullName 'res' } |
    Where-Object { Test-Path $_ } |
    ForEach-Object { Get-ChildItem $_ -Directory -Filter 'values*' } | ForEach-Object {
    $file = Join-Path $_.FullName 'strings.xml'
    if (-not (Test-Path $file)) { return }
    $text = [IO.File]::ReadAllText($file, $utf8)
    $new = $text.Replace('github.com/tanujnotes/Supernova', 'github.com/jwlei/nebula-launcher')
    # The word on its own only: not inside a URL path, not inside a longer
    # name, but also right after a \n escape (whose n is a word character).
    $new = [regex]::Replace($new, '(?:(?<=\\n)|(?<![/\w]))Supernova(?!\w)', 'Nebula')
    if ($new -ne $text) {
        [IO.File]::WriteAllText($file, $new, $utf8)
        Write-Output "rebranded $($_.Parent.Parent.Name)/res/$($_.Name)/strings.xml"
    }
}
