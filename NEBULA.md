# Maintaining Nebula

Nebula is a fork of [Supernova](https://github.com/tanujnotes/Supernova)
that keeps taking in its updates. Everything here aims at one thing: keep
the difference from Supernova small, because every line that differs can
conflict on the next merge.

## What differs from Supernova

| What | Where |
|---|---|
| App id `com.jwlei.nebula` (debug: `com.jwlei.nebula.debug`), version suffix `-nebula` | `app/build.gradle.kts` |
| The name "Nebula" in all text, and links to this repo | `res/values*/strings.xml`, written by `nebula/rebrand-strings.ps1` |
| External actions `com.jwlei.nebula.action.*` | `gesture/ExternalActions.kt`, the manifest, `res/xml/shortcuts.xml` (main and debug) |
| This README | `README.md`, which always keeps Nebula's side in a merge (`.gitattributes`) |

The code namespace stays `com.supernova.launcher` on purpose. Renaming it
would change the package line and imports of every source file, and then
nearly every upstream commit would conflict. Users never see it.
`NebulaBrandingTest` fails when a merge brings back the Supernova name or a
shortcut that opens the official app.

## Remotes and branches

| Name | What it is |
|---|---|
| `origin` | jwlei/nebula-launcher, this fork |
| `upstream` | tanujnotes/Supernova |
| `main` | Nebula's release branch. Always builds; every release is tagged from it |
| `feat/<topic>` | One change each, off `main`, merged back with a pull request |
| `sync/upstream-<version>` | One upstream update, off `main`, merged back with a pull request |

Nebula follows `upstream/main`, Supernova's releases. Supernova merges its
`dev` into `main` with a merge commit, so `upstream/main` only ever moves
forward and its history is the same commits Nebula already has.

One-time setup in a fresh clone:

```
git remote add upstream https://github.com/tanujnotes/Supernova.git
git config merge.ours.driver true
```

The second line turns on the `merge=ours` rule in `.gitattributes`, which
keeps Nebula's README in every merge.

## Taking in a Supernova release

```
git fetch upstream
git switch -c sync/upstream-v0.3.4 main
git merge upstream/main
```

If `strings.xml` conflicts, take upstream's side and re-apply the name:

```
git checkout --theirs app/src/main/res/values*/strings.xml
powershell -File nebula/rebrand-strings.ps1
git add app/src/main/res
```

Then run the checks, push, and open a pull request into `main`:

```
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:detekt
```

To take only some upstream commits, cherry-pick them onto a `sync/` branch
instead: `git cherry-pick -x <sha>` (`-x` records where each one came from).
A cherry-picked commit is a copy, so when the full release is merged later,
git may show the same change twice. Prefer whole merges.

## Releasing

Nebula's version is upstream's: Nebula 0.3.3 is built on Supernova v0.3.3
(versionName `v0.3.3-nebula`).

1. On `main`: `./gradlew --no-daemon :app:assembleRelease`. The release key
   is read from `local/keystore.properties` (not in git).
2. Tag `nebula-vX.Y.Z`, push the tag, and attach
   `app/build/outputs/apk/release/app-release.apk` to a GitHub release
   "Nebula X.Y.Z" as `nebula-X.Y.Z.apk`.

A second Nebula release on the same upstream version needs a new
`versionCode` too, or phones won't offer it as an update.

Every Nebula APK must carry the same key, or it can't update the installed one.
