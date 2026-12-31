# Gives code that a merge from Supernova brought in Nebula's names: the package
# com.supernova.launcher becomes com.jwlei.nebula, and the classes, styles and
# drawables named Supernova are named Nebula (docs/MAINTAINING.md, "The code's
# name"). A file still under com/supernova/launcher moves to the new folder.
#
# Safe to run any number of times. Run it after merging upstream, once the
# conflicts are resolved. NebulaBrandingTest fails until it has been run.
#
#   powershell -File nebula/rename-code.ps1

$ErrorActionPreference = 'Stop'
$app = (Resolve-Path (Join-Path $PSScriptRoot '..\app')).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

# What names Supernova on purpose: the code that brings what an older install
# stored to today's names, and its tests.
$keep = 'RenamedClasses.kt', 'RenamedClassesTest.kt', 'RenamedFiles.kt', 'RenamedFilesTest.kt',
    'UsageRenamedTest.kt', 'OldGrantsTest.kt', 'RenamedStoreTest.kt', 'NebulaBrandingTest.kt'

$names = @(
    # Not the two names icon packs and icon pack apps call by: those are kept
    # beside Nebula's own (ApplyIconPackActivity).
    ('com\.supernova\.launcher(?!\.(?:APPLY_ICON_THEME|extra\.ICON_THEME_PACKAGE)\b)', 'com.jwlei.nebula'),
    # Classes, and values named after one: SupernovaApp, supernovaStore.
    ('\bSupernova(?=[A-Z])', 'Nebula'),
    ('\bsupernova(?=[A-Z])', 'nebula'),
    # Styles: Theme.Supernova.Overlay, R.style.Theme_Supernova_Overlay.
    ('(?<=\w[._])Supernova(?![A-Za-z0-9])', 'Nebula'),
    ('\bic_supernova\b', 'ic_nebula_app')
)

$sets = Get-ChildItem (Join-Path $app 'src') -Directory | ForEach-Object { $_.FullName }

foreach ($set in $sets) {
    $old = Join-Path $set 'java\com\supernova\launcher'
    if (-not (Test-Path $old)) { continue }
    foreach ($file in Get-ChildItem $old -Recurse -File) {
        $rest = $file.FullName.Substring($old.Length + 1) -creplace '(^|\\)Supernova(?=[A-Z])', '$1Nebula'
        $to = Join-Path $set "java\com\jwlei\nebula\$rest"
        if (Test-Path $to) { throw "Both are there, merge them by hand: $($file.FullName) and $to" }
        [void](New-Item -ItemType Directory -Force (Split-Path $to))
        [IO.File]::Move($file.FullName, $to)
        Write-Output "moved $rest"
    }
    Remove-Item (Join-Path $set 'java\com\supernova') -Recurse
}

$files = @($sets | ForEach-Object { Get-ChildItem $_ -Recurse -File -Include '*.kt', '*.java', '*.xml' }) +
    @(Get-ChildItem $app -File | Where-Object { $_.Name -eq 'proguard-rules.pro' })
foreach ($file in $files) {
    if ($keep -contains $file.Name) { continue }
    $text = [IO.File]::ReadAllText($file.FullName, $utf8)
    $new = $text
    foreach ($name in $names) { $new = $new -creplace $name[0], $name[1] }
    if ($new -cne $text) {
        [IO.File]::WriteAllText($file.FullName, $new, $utf8)
        Write-Output "renamed in $($file.FullName.Substring($app.Length + 1))"
    }
}
