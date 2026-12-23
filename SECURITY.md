# Security

Nebula has no internet permission, so it can't send anything off your phone.
What it does hold is what a launcher needs: your apps and layout, and, when
you turn them on, an accessibility service, notification access, usage access
and a lock for private apps ([PRIVACY.md](PRIVACY.md) lists all of it). A
fault that lets another app, or another person with the phone in hand, get at
any of that is a security problem.

## Report it in private

Use [Report a vulnerability](https://github.com/jwlei/nebula-launcher/security/advisories/new)
on GitHub. Only the maintainer sees the report. Please don't open a public
issue for it.

Say which Nebula version you have (Settings > About), your phone and Android
version, and how to make it happen.

Some examples:

- a private or hidden app shown or opened without the lock
- another app making Nebula run an action, hand over data or crash by sending
  it an intent
- the accessibility service or notification access doing something the user
  didn't ask for

A fault in code Nebula took from Super Launcher is reported here all the
same.

## Which versions get fixes

The latest public release. A fix goes into the next release, and is in the
test build (marked Pre-release) before that.
