# Puts Nebula's name into the app's text: every "Super Launcher", and the
# "Supernova" it was called before 0.3.6, in app/src/*/res/values*/strings.xml
# becomes "Nebula", and links to the upstream repo point at this fork (AGPL: the
# source offered must be Nebula's). The store listing's titles and descriptions
# (fastlane/metadata) too, except where they credit "Supernova by tanujnotes".
#
# Safe to run any number of times. Run it after merging upstream: when a
# strings.xml conflicts, take upstream's side of the conflict, run this, and
# the Nebula text is back. NebulaBrandingTest fails until it has been run.
#
#   powershell -File nebula/rebrand-strings.ps1

$ErrorActionPreference = 'Stop'
$src = Join-Path $PSScriptRoot '..\app\src'
$utf8 = New-Object System.Text.UTF8Encoding($false)

# The name on its own only: not inside a URL path, not inside a longer name,
# but also right after a \n escape (whose n is a letter), and with another
# script's letters right against it, as Japanese writes it. So Latin letters
# are what makes a longer name, not \w.
$start = '(?:(?<=\\n)|(?<![/A-Za-z0-9_]))'
$end = '(?![A-Za-z0-9_])'
$word = "${start}(?:Supernova|Super Launcher)$end"

# Upstream shortens the name to "Super" in its settings entry's label and in
# the texts that name that entry ("Super Settings"). By string name: elsewhere
# "Super" can be a word of its own.
$short = "(?<=<string name=""(?:settings_launcher_label|badge_test_text|badge_test_summary)""[^<]*)${start}Super$end"

# Turkish endings follow the name's last sound: Launcher's genitive 'in and
# accusative 'i are 'nin and 'yi after Nebula (with the dotless i, \u0131).
$turkish = "${start}Super Launcher(\\?['\u2019])"

function Get-Rebranded([string]$text) {
    $text = [regex]::Replace($text, "$turkish(?=\u0131n)", 'Nebula$1n')
    $text = [regex]::Replace($text, "$turkish(?=\u0131(?!\w))", 'Nebula$1y')
    $text = [regex]::Replace($text, $word, 'Nebula')
    return [regex]::Replace($text, $short, 'Nebula')
}

# Every source set's resources: main, and debug's own labels.
Get-ChildItem $src -Directory | ForEach-Object { Join-Path $_.FullName 'res' } |
    Where-Object { Test-Path $_ } |
    ForEach-Object { Get-ChildItem $_ -Directory -Filter 'values*' } | ForEach-Object {
    $file = Join-Path $_.FullName 'strings.xml'
    if (-not (Test-Path $file)) { return }
    $text = [IO.File]::ReadAllText($file, $utf8)
    $new = $text.Replace('github.com/tanujnotes/Supernova', 'github.com/jwlei/nebula-launcher')
    $new = Get-Rebranded $new
    if ($new -ne $text) {
        [IO.File]::WriteAllText($file, $new, $utf8)
        Write-Output "rebranded $($_.Parent.Parent.Name)/res/$($_.Name)/strings.xml"
    }
}

# The store listing F-Droid shows, in every language. The title is the whole
# name, Nebula Launcher; the texts say Nebula.
$listing = Join-Path $PSScriptRoot '..\fastlane\metadata\android'
Get-ChildItem $listing -Recurse -File -Include 'title.txt', 'short_description.txt', 'full_description.txt' |
    ForEach-Object {
        $text = [IO.File]::ReadAllText($_.FullName, $utf8)
        $new = $text
        if ($_.Name -eq 'title.txt') { $new = $new.Replace('Super Launcher', 'Nebula Launcher') }
        $new = [regex]::Replace($new, "$word(?! by tanujnotes)", 'Nebula')
        if ($new -ne $text) {
            [IO.File]::WriteAllText($_.FullName, $new, $utf8)
            Write-Output "rebranded fastlane/$($_.Directory.Name)/$($_.Name)"
        }
    }
