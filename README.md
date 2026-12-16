# Nebula Launcher

<p align="center">
  <a href="https://github.com/jwlei/nebula-launcher/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="80"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/jwlei/nebula-launcher"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>
</p>

A customizable Android home screen. Nebula is a fork of
[Supernova](https://github.com/tanujnotes/Supernova) by
[tanujnotes](https://github.com/tanujnotes). It follows Supernova's updates
and adds changes of its own, with a focus on a better user experience: extensive 
previews that show your changes, expanded functionality and customization
and a home screen that looks and works the way you like.

Nebula is its own app (`com.jwlei.nebula`), so you can install it beside
the official Supernova and both keep working. Like Supernova, it has no ads,
no tracking and no internet access.

## Gallery

See it moving on the [Nebula page](https://www.jleiros.com/nebula/), with
every preset, layout and icon pack.

<p align="center">
  <a href="https://www.jleiros.com/nebula/#widgets"><img src="docs/gallery/widgets.webp" alt="Frosted blur with Clock, Battery and At a glance widgets on panels that match the dock" width="200"></a>
  <a href="https://www.jleiros.com/nebula/#material"><img src="docs/gallery/material-you.webp" alt="Material You: the launcher and themed icons recolor as the wallpaper changes" width="200"></a>
  <a href="https://www.jleiros.com/nebula/#find"><img src="docs/gallery/search-by-index.webp" alt="Search by index: tapping S, M, G and B shows each letter's apps" width="200"></a>
  <img src="docs/gallery/drawer-dock.webp" alt="The drawer dock holding the Games folder and four apps" width="200">
</p>
<p align="center">
  <img src="docs/gallery/soft-blur.webp" alt="Soft blur: the wallpaper itself softened behind the home screen" width="160">
  <img src="docs/gallery/gradient-drawer.webp" alt="The app drawer filled with a gradient from the wallpaper" width="160">
  <img src="docs/gallery/color-order.webp" alt="The drawer in a custom order, sorted by icon color" width="160">
  <img src="docs/gallery/a-z-list.webp" alt="The A-Z list launcher style" width="160">
</p>

## What's different from Supernova

### Highlights

- **Improved, more consistent and user-friendly UI.** Settings are grouped
  logically and share one look. Undo a change or reset a page at any time.
- **Improved previews.** See changes live on your own wallpaper as you make
  them, and fold the preview to a strip or pin it open while you scroll.
- **Improved onboarding.** Pick a finished look from real previews, and try
  Nebula before making it your home screen.
- **Color presets.** Eleven ready-made looks, from pure black to glass and
  soft blur.
- **Blur for every surface.** Dock, drawer, folders, menus, search bars and
  feed, each with its own strength (needs the accessibility service).
- **Material You compatible.** Use your phone's colors across the whole
  launcher, or pick your own.
- **Search by index.** Tap a letter to see only the apps that start with it,
  in a layout of their own. Hold its app drawer button for your hidden and
  private apps.
- **Alphabet scroll bar.** Slide along the letters in the app drawer to jump
  through your apps.
- **New launcher styles (beta).** Use the alphabet list as your home screen,
  similar to Niagara, or use Search by index. Turn them on in Settings, Labs.
- **Improved search.** Also finds system settings, sets timers and alarms,
  creates events and opens web addresses.
- **Private apps.** Lock apps behind your fingerprint, face or PIN.
- **Multi-row dock.** Up to three rows of apps.
- **Drawer dock.** A row of apps and folders over the drawer's tab bar, one
  for every tab or each tab its own (sliding with the tab swipe), coloured
  like the drawer or on its own, with the dock's shape and spacing options.
- **Made for either hand.** Put the alphabet list and the Search by index
  button on the left or right.

### Also new

- **Widget stacks.** Swipe between up to four widgets in one spot, with
  their own direction, dots, background and turning by itself.
- **New widgets.** Clock, Calendar, Media player, Battery, At a glance,
  Photo frame, Screen time and a blurred background panel. The
  Clock's font, size, alignment, opacity and gradient are yours to set.
- **Widget style.** One screen for every widget, previewed on your
  wallpaper: color and blur behind it or on it, corners, padding, margin and
  scale.
- **Improved color picker.** Any color and opacity, or one of the gradients
  made from your wallpaper's colors, previewed on what you're coloring.
- **Icon gestures.** Swipe left, swipe right or double tap an icon for an
  action of its own, beside swipe up and down.
- **More gestures.** Flashlight, screenshot, camera, media controls and volume.
- **More ways to shape it.** Pill-shaped dock, borders, padding and margins.

### Small but useful

- Use your own font for labels.
- Turn off web results in search.
- Create a folder straight from an app's menu.
- Copy the look of one surface to another.
- Open search, the drawer and more from apps such as Tasker, through intent
  actions (`com.jwlei.nebula.action.*`).

See [CHANGELOG.md](CHANGELOG.md) for what each public release brings.

Everything else comes from Supernova: see its
[README](https://github.com/tanujnotes/Supernova#readme) for the features.

## Install

- **GitHub:** download the APK from the [latest release](https://github.com/jwlei/nebula-launcher/releases/latest).
- **Obtainium:** [add Nebula to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/jwlei/nebula-launcher)
  to get each new release as an update.

Releases marked Pre-release are test builds from the `dev` branch.

Nebula starts empty. To bring your setup across, export a backup from your
launcher and import it in Nebula (Settings > Backup > Import backup):

- **Supernova:** the whole backup (Settings > Backup in Supernova)
- **Nova Launcher, Lawnchair and Smart Launcher:** pick what to bring: the home
  screen and dock, the drawer's tabs and folders, and app names

Other launchers' backups can't be read.

## Supernova

If you want the original app, get Supernova from
[F-Droid](https://f-droid.org/packages/com.supernova.launcher) or
[its releases](https://github.com/tanujnotes/Supernova/releases). Please
report bugs in Nebula here, not to Supernova.

## Translate

To translate, see [TRANSLATING.md](TRANSLATING.md).

## License

AGPL-3.0, as Supernova: see [LICENSE](LICENSE). The code is Supernova's,
copyright its authors, with Nebula's changes on top.
