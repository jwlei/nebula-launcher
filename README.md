# Nebula Launcher

A customizable Android home screen. Nebula is a fork of
[Supernova](https://github.com/tanujnotes/Supernova) by
[tanujnotes](https://github.com/tanujnotes). It follows Supernova's updates
and adds changes of its own.

Nebula is its own app (`com.jwlei.nebula`), so you can install it beside
the official Supernova and both keep working. Like Supernova, it has no ads,
no tracking and no internet access.

## What Nebula adds

- **Launcher actions for other apps.** Tasker, edge-gesture apps and Quick
  Settings tile apps can open search, the drawer, the feed, notifications,
  the default page or desktop previews through intent actions
  (`com.jwlei.nebula.action.*`). A long press on the Nebula icon has a
  Search shortcut, and a "Nebula actions" picker makes home-screen shortcuts
  for each action.

Everything else comes from Supernova: see its
[README](https://github.com/tanujnotes/Supernova#readme) for the features.

## Install

Download the APK from [Releases](https://github.com/jwlei/nebula-launcher/releases).

Nebula starts empty. To bring your Supernova setup across, export a backup
in Supernova (Settings > Backup) and import it in Nebula.

## Supernova

If you want the original app, get Supernova from
[F-Droid](https://f-droid.org/packages/com.supernova.launcher) or
[its releases](https://github.com/tanujnotes/Supernova/releases). Please
report bugs in Nebula here, not to Supernova.

## Developing

How this fork pulls in Supernova's updates, and how its branches work:
[NEBULA.md](NEBULA.md). To translate, see [TRANSLATING.md](TRANSLATING.md).

## License

AGPL-3.0, as Supernova: see [LICENSE](LICENSE). The code is Supernova's,
copyright its authors, with Nebula's changes on top.
