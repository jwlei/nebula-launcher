# Checks that an upstream merge kept Nebula's own strings. A strings.xml that
# conflicts is easy to settle by taking upstream's whole file, which drops
# every string Nebula added to it. In a translation nothing then fails: the
# text silently falls back to English.
#
# Nebula's own strings are the names a file has on -Ours that the common
# ancestor with -Theirs doesn't have. Each must still be in the file as it is
# now on disk. Run it on the sync branch, after resolving and rebranding:
#
#   powershell -File nebula/check-strings.ps1                        # dev against upstream/main
#   powershell -File nebula/check-strings.ps1 -Theirs upstream/dev
#
# Exit code 1 lists what is gone. A string the sync removes on purpose is
# removed in a commit of its own after the merge, where this no longer looks.

param(
    [string]$Ours = 'dev',
    [string]$Theirs = 'upstream/main'
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$named = '<(?:string|plurals|string-array)\s[^>]*?name="([^"]+)"'

function Get-Names([string]$text) {
    $names = New-Object 'System.Collections.Generic.HashSet[string]'
    foreach ($m in [regex]::Matches($text, $named)) { [void]$names.Add($m.Groups[1].Value) }
    return , $names
}

# The file's text at a commit, or '' when the commit doesn't have it.
function Get-TextAt([string]$commit, [string]$path) {
    # ls-tree says nothing for a missing path; git show would write to stderr,
    # which Windows PowerShell turns into an error.
    if (-not (& git -C $root ls-tree --name-only $commit -- $path)) { return '' }
    return ((& git -C $root show "${commit}:$path") -join "`n")
}

$base = (& git -C $root merge-base $Ours $Theirs)
if ($LASTEXITCODE -ne 0 -or -not $base) { throw "No common ancestor of $Ours and $Theirs" }

$files = & git -C $root ls-tree -r --name-only $Ours -- app/src |
    Where-Object { $_ -match '/res/values[^/]*/strings\.xml$' }

$lost = 0
foreach ($path in $files) {
    $own = Get-Names (Get-TextAt $Ours $path)
    $own.ExceptWith((Get-Names (Get-TextAt $base $path)))
    $file = Join-Path $root $path
    $now = if (Test-Path $file) { Get-Names ([IO.File]::ReadAllText($file)) } else { Get-Names '' }
    $own.ExceptWith($now)
    foreach ($name in ($own | Sort-Object)) {
        Write-Output "lost: $name in $path"
        $lost++
    }
}

if ($lost -gt 0) {
    Write-Output "$lost of Nebula's own strings are gone. Put them back from ${Ours}: git show ${Ours}:<path>"
    exit 1
}
Write-Output "Nebula's own strings are all there ($($files.Count) files checked against $Ours)."
