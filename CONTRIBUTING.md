# Contributing to Nebula

Nebula is a fork of [Super Launcher](https://github.com/tanujnotes/Supernova)
that keeps taking in its updates. Bug reports, ideas, translations and code
are all welcome.

## Report a bug or ask for a feature

Open an [issue](https://github.com/jwlei/nebula-launcher/issues/new/choose):
there is a form for each. Questions and everything else go to
[Discussions](https://github.com/jwlei/nebula-launcher/discussions). A
security problem is reported in private: see [SECURITY.md](SECURITY.md).

Report Nebula's bugs here, not to Super Launcher, also when the fault may be
in code that came from it.

A fix is in a test build first: the release marked Pre-release on the
[releases page](https://github.com/jwlei/nebula-launcher/releases). The issue
gets a comment when a test build has it, and is closed when a public release
brings it.

## Translate

See [TRANSLATING.md](TRANSLATING.md).

## Change the code

- **Base your work on the `dev` branch and open the pull request against
  `dev`** of `jwlei/nebula-launcher`. GitHub may offer `main`, or Super
  Launcher's repository, as the target: change it. `main` only moves for a
  public release.
- For anything larger than a fix, open an issue first, so what it should do
  is settled before you write it.
- One change a pull request. Say what changes for the user in one sentence:
  that sentence is also the commit's subject, with no prefix ("The search
  window opens with the keyboard").
- A fix for an issue names it at the end of the subject, `(#3)`, without
  "Fixes" or "Closes": the issue is closed when the fix is released.
- Keep the difference from Super Launcher small. A change in a new file
  beside its code merges cleanly at the next update; an edit inside its code
  can conflict. [docs/MAINTAINING.md](docs/MAINTAINING.md) lists what differs
  and where.
- Text the user sees goes in `strings.xml`, in English: see "For
  maintainers" in [TRANSLATING.md](TRANSLATING.md).
- Nebula never asks for internet access. A change that needs it won't be
  taken.
- Add or change a test for what you changed, and run the checks before you
  push:

  ```
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:detekt
  ```

  The same checks, and the tests on an emulator, run on GitHub for every pull
  request.

Your contribution is licensed under [AGPL-3.0](LICENSE), as the rest of
Nebula.
