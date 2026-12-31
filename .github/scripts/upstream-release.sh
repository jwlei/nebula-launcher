#!/usr/bin/env bash
# Run from a checkout of dev. Opens an issue, labelled sync, when Supernova's
# latest release is newer than the version this checkout is built on, and
# closes that issue once it no longer is. One reminder at a time: a still
# newer release renames the open one.
#
# DRY_RUN=1 only says what it would do.
set -euo pipefail

repo="${GITHUB_REPOSITORY:-jwlei/nebula-launcher}"
upstream="tanujnotes/Supernova"
label="sync"

say() { echo "$*"; }
act() { if [ -n "${DRY_RUN:-}" ]; then say "would run: gh $*"; else gh "$@"; fi; }

# Supernova's release tags are v0.3.6; app/build.gradle.kts keeps its line,
# versionName = "v0.3.6", as the record of the Supernova version last merged.
# Nebula's own version is in nebula/release.properties and has no part in this.
latest=$(gh api "repos/$upstream/releases/latest" --jq .tag_name)
latest=${latest#v}
ours=$(grep -m1 -oE '^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"v?[0-9][0-9.]*"' app/build.gradle.kts \
  | grep -oE '[0-9][0-9.]*' || true)
if [ -z "$latest" ] || [ -z "$ours" ]; then
  say "could not read a version: Supernova's '$latest', this checkout's '$ours'"
  exit 1
fi

newest=$(printf '%s\n%s\n' "$ours" "$latest" | sort -V | tail -1)
open=$(gh issue list -R "$repo" --state open --label "$label" --json number,title \
  --jq '.[] | "\(.number)\t\(.title)"')
title="Supernova $latest is out"

if [ "$latest" != "$ours" ] && [ "$newest" = "$latest" ]; then
  if [ -z "$open" ]; then
    say "Supernova $latest is newer than $ours: opening the reminder"
    act issue create -R "$repo" --label "$label" --title "$title" --body "Nebula is built on Supernova $ours. [Supernova $latest](https://github.com/$upstream/releases/tag/v$latest) is the next version to take in: see \"Taking in a Supernova release\" in docs/MAINTAINING.md.

The weekly check opened this reminder, and closes it once \`dev\` is built on $latest."
  elif ! printf '%s\n' "$open" | cut -f2 | grep -qxF "$title"; then
    number=$(printf '%s\n' "$open" | head -1 | cut -f1)
    say "Supernova $latest is newer than the one #$number names: renaming it"
    act issue edit "$number" -R "$repo" --title "$title"
    act issue comment "$number" -R "$repo" --body "[Supernova $latest](https://github.com/$upstream/releases/tag/v$latest) is out too, and is now the version to take in."
  else
    say "Supernova $latest is newer than $ours, and the reminder is open already"
  fi
elif [ -n "$open" ]; then
  printf '%s\n' "$open" | cut -f1 | while read -r number; do
    say "dev is built on Supernova $ours: closing #$number"
    act issue close "$number" -R "$repo" --reason completed --comment "\`dev\` is built on Supernova $ours. The next public release brings it."
  done
else
  say "dev is built on Supernova $ours, and the latest is $latest: nothing to do"
fi
