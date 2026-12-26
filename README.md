# Nebula Launcher

<p align="center">
  <a href="https://github.com/jwlei/nebula-launcher/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="80"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/jwlei/nebula-launcher"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>
  <a href="https://www.jleiros.com/nebula/guide/"><img src="docs/badge-guide.png" alt="Read the guide" height="80"></a>
</p>

> [!IMPORTANT]
> From January 2027, Google starts to block installs of Android apps from
> developers it has not verified. I'm trying to publish Nebula on Google
> Play. Until then,
> [allow apps from unverified developers](#apps-from-unverified-developers)
> on your phone to install and update Nebula. It takes 24 hours, so do it
> early. You can also get around the block: install Nebula with `adb`, or with
> an installer that uses Shizuku or root, such as InstallerX.

Nebula Launcher is a private, open-source home screen for Android that can
work and look exactly the way you want, so you find and launch your apps
quickly, with a workflow that fits you best. It is an independent fork of
[Super Launcher](https://github.com/tanujnotes/Supernova) (formerly Supernova)
by [tanujnotes](https://github.com/tanujnotes). Free, for Android 9 and newer.

## Why Nebula

A launcher has one job: getting you to the app you want, fast. Nebula lets
you choose how. Keep your everyday apps and folders in a dock inside the app
drawer, tap a letter to see only the apps that start with it, slide along the
alphabet under your thumb, type a name, or swipe on an icon. Then make it
look the way you want, one surface at a time.

- **Private by design.** Nebula has no internet permission, so it cannot show
  ads, track you or send anything off your phone. Every other permission
  stays off until you turn on a feature that needs it, and private apps sit
  behind your fingerprint, face or PIN.
  - Nebula will _never_ ask for internet access. That is also why a few
    things are left out on purpose: it has no weather widget of its own, for
    example, because a forecast has to be fetched from the internet. For
    those, add the widget of an app you trust: any app's widgets work in
    Nebula.
- **Works the way you want.** Find and launch apps your way: a grid, a list
  or the alphabet as your home screen, a dock on the home screen and another
  in the drawer, your own order for the drawer, search that also sets timers
  and opens settings, and gestures on the screen and on every single icon.
- **Looks the way you want.** Blur, glass, gradients, your phone's Material
  You colors (on Nebula's widgets too) or pure black, minimal or dense, for
  the whole launcher or one surface at a time.
- **Effortless to change.** Every settings page previews the change on your
  own wallpaper, Undo is one tap away, and any page can be reset. The first
  run builds a finished look before Nebula becomes your home screen, and
  imports your setup from Super Launcher, Nova Launcher, Lawnchair or Smart
  Launcher.

Nebula is its own app (`com.jwlei.nebula`), so it installs beside Super
Launcher and both keep working.

## Gallery

See it moving on the [Nebula page](https://www.jleiros.com/nebula/), with
every preset, layout and icon pack.

<table>
  <tr>
    <td align="center" valign="top" width="25%"><img src="docs/gallery/preset-clear-blur.webp" alt="The Clear blur preset: a blurred glass dock and search bar over the wallpaper" width="200"><br><b>Clear blur</b><br><sub>Preset: blurred glass over your wallpaper</sub></td>
    <td align="center" valign="top" width="25%"><img src="docs/gallery/preset-material-solid.webp" alt="The Material solid preset on a green wallpaper: the dock, search bar, widgets and tinted icons all take the wallpaper's colors" width="200"><br><b>Material solid</b><br><sub>Preset: surfaces, widgets and icons in your wallpaper's colors</sub></td>
    <td align="center" valign="top" width="25%"><img src="docs/gallery/color-picker.webp" alt="The color picker for the dock: opacity and blur sliders, colors from the wallpaper and the theme palette, and a preview of the dock above" width="200"><br><b>Color picker</b><br><sub>Colors from your wallpaper, with opacity and blur, for each surface</sub></td>
    <td align="center" valign="top" width="25%"><img src="docs/gallery/live-preview.webp" alt="The Dock settings page with a preview of the dock on the wallpaper above the settings" width="200"><br><b>Live preview</b><br><sub>Every page shows the change on your own wallpaper as you make it</sub></td>
  </tr>
  <tr>
    <td align="center" valign="top" width="25%"><img src="docs/gallery/drawer-dock.webp" alt="The app drawer with a dock of its own at the bottom, holding the Games folder and four apps" width="200"><br><b>Drawer dock</b><br><sub>A dock inside the app drawer</sub></td>
    <td align="center" valign="top" width="25%"><a href="https://www.jleiros.com/nebula/#find"><img src="docs/gallery/search-by-index.webp" alt="Search by index: tapping a letter shows the apps that start with it" width="200"></a><br><b>Search by index</b><br><sub>Tap a letter to see its apps</sub></td>
    <td align="center" valign="top" width="25%"><a href="https://www.jleiros.com/nebula/#widgets"><img src="docs/gallery/widgets.webp" alt="Clock, Battery and At a glance widgets on panels that match the dock" width="200"></a><br><b>Widgets</b><br><sub>Built-in widgets that take the dock's look</sub></td>
    <td align="center" valign="top" width="25%"><a href="https://www.jleiros.com/nebula/#material"><img src="docs/gallery/material-you.webp" alt="Material You: the launcher recolors as the wallpaper changes" width="200"></a><br><b>Material You</b><br><sub>The launcher follows your wallpaper's colors</sub></td>
  </tr>
</table>

## Guide

The [Nebula guide](https://www.jleiros.com/nebula/guide/) explains every
feature and where to find it, from the first run to backups and privacy,
with screenshots, troubleshooting and answers to common questions. Type a
setting's name in its search box to find it.

## Features

Everything in Nebula today: what it shares with Super Launcher and what it
adds. The [next section](#whats-different-from-super-launcher) lists the
additions.

**Home screen and dock**
- Pages with a grid you size, widgets, folders and a search bar on top,
  above the dock, at the bottom, off, or placed freely on a page and moved
  and resized like a widget.
- A dock of up to three rows, as a pill, rounded or square, with its own
  margins and padding, and round or square bottom corners.
- A feed page beside the first home page, with cards for your calendar,
  contacts and playing media.
- Page previews: every home page at once as a small home screen on your
  wallpaper, in a grid or a row. Drag a page to move it, add or remove one;
  a pinch in opens them.
- Two more home styles in Labs (beta): an A to Z list with its letters down
  the side, or Search by index as the home screen. The list can also sit on
  any home page as one frame that moves and resizes.
- Screen layouts in Labs (beta): the unfolded screen and landscape each get a
  home screen of their own.

**App drawer**
- A grid, a list or pages with page dots, sorted by name, grouped by letter
  with each letter sorted by most opened, recently used, newest or name, or
  in an order you drag into place.
- Tabs and folders, and a dock of its own over the tab bar. Hold an app
  over a tab to move it there, and drag the apps inside a drawer folder into
  your own order.
- The All tab can be moved, renamed and given an icon of its own.
- Each tab can remember scroll position.
- Apps at the top or the bottom of the drawer while they don't fill it.
- An alphabet bar that follows your finger, on the left or the right, as
  wide as you set it.
- Hidden apps, and private apps behind your fingerprint, face or PIN.

**Finding things**
- Search for apps, contacts and phone settings. Drag a contact from search
  to the home screen, and call or message a phone number you type.
- Set a timer or an alarm, create an event or open a web address from the
  search bar. Web results can be turned off.
- Search by index: tap a letter to see only the apps that start with it.
- A search window that can sit on the keyboard and grow upwards, in reach of
  your thumb, with tabs for frequent, recent and new or updated apps.
- Search ignores accents and finds Chinese and Japanese app names by their
  sound.

**Look**
- Seven presets, from pure black to glass and blur, as starting points.
- My themes: save your look under a name, switch between themes, and share
  one as a file.
- Color, opacity, blur, glass, borders and corners for the dock, drawer,
  folders, menus, search bars, feed cards and widgets, each on its own or
  following a general style.
- Wallpaper dim for the app drawer: how dark the wallpaper gets behind it,
  down to none for a fully clear drawer.
- Shadows for the dock, search bars, drawer dock, menus and widgets, in your
  color, strength and direction.
- Material You colors from your phone or your wallpaper, any color you pick,
  or a gradient made from your wallpaper. Light and dark mode keep their own
  values.
- Icon packs, icon shapes and sizes, glass icons, and your own font for
  labels.
- App animation: an app can open out of the icon you tap and settle back on
  it.
- Themed icons in your wallpaper's colors or ones you choose, with or
  without a plate behind them. An app that ships no themed icon gets one
  generated from its own icon, so the whole screen matches, and any single
  icon can be set to themed or kept as the app made it.

**Widgets**
- Any app's widgets, alone or in a stack of up to four that you swipe through.
- Nebula's own: Clock, Clock line, Calendar, Media player, Battery, At a
  glance, Photo frame, Screen time, a blurred background panel and Open
  folder.
- Open folder: a folder that stays open on the home screen, one you have or
  a new one. Drag its icons to reorder them; it scrolls when they don't fit.
- A look for all widgets and a settings page for each one, with the color,
  blur, corners, border, shadow and spacing of the rest of the launcher.
- Fine positioning: nudge a widget in tiny steps, past the edge of the grid.

**Folders**
- Open as a window by the icon, as a full screen, or immersive, where the
  folder fills the whole screen edge to edge, with their own columns,
  preview, colors and icon. They can darken and blur what is behind them.
- The folder's name at the top or the bottom, on the left, in the middle or on
  the right, and page dots when there are more apps than fit.
- Create a folder from an app's menu, or add the app to one you have.
- Swipe to open: a tap opens the folder's first app, a swipe up opens the
  folder.

**Gestures and actions**
- Swipes, double tap, pinch and two fingers on the home screen, and five
  gestures on every icon.
- Actions for each: an app or shortcut, the drawer, search, notifications,
  quick settings, recent apps, lock screen, flashlight, screenshot, camera,
  media controls, volume and more. On a rooted phone the screen can be
  locked with root.
- A short vibration as a gesture runs, with a switch of its own.
- Search, the drawer, the feed, notifications, quick settings, recent apps,
  settings and more for other apps such as Tasker, through intents
  (`com.jwlei.nebula.action.*`).

**Setting it up**
- A first run that builds a finished look from live previews, and can be run
  again later.
- A preview on every settings page, Undo, Reset this page, a search over all
  settings and a list of everything you changed.
- Support for screen readers: every drag and gesture also has an action, and
  what is only drawn is read out.
- Backups to a file, automatic backups before big changes, which can also be
  copied to a folder you pick, and import from Super Launcher, Nova
  Launcher, Lawnchair and Smart Launcher.
- Check for updates in Settings, which opens the latest release.

**Privacy**
- No internet permission, no ads, no tracking, no account, no Google services
  needed.
- Contacts, calendar, notifications and accessibility are asked for only when
  you turn on the feature that uses them.

## What's different from Super Launcher

### Highlights

- **Improved, more consistent and user-friendly UI.** Settings are grouped
  logically and share one look. Undo a change or reset a page at any time.
- **Improved previews.** See changes live on your own wallpaper as you make
  them, and fold the preview to a strip or pin it open while you scroll.
- **Improved onboarding.** Pick a finished look from real previews, and try
  Nebula before making it your home screen.
- **Color presets.** Seven ready-made looks, from pure black to glass and
  blur.
- **My themes.** Save your look under a name, switch between themes, and
  share one or bring one in from a file.
- **Blur for every surface.** Dock, drawer, folders, menus, search bars and
  feed, each with its own strength (needs the accessibility service).
- **Shadows.** The dock, search bars, drawer dock, menus and widgets cast a
  shadow in your color, strength and direction.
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
- **Support for screen readers.** Every drag and gesture also has an action,
  and what is only drawn on screen is read out.

### Also new

- **Widget stacks.** Swipe between up to four widgets in one spot, with
  their own direction, dots, background and turning by itself.
- **New widgets.** Clock, Clock line, Calendar, Media player, Battery, At a
  glance, Photo frame, Screen time and a blurred background panel. The
  Clock's font, size, alignment, opacity and gradient are yours to set.
- **Open folder widget.** A folder that stays open on the home screen, one
  you have or a new one, with its own columns, rows and header.
- **Widget style.** A look for all widgets and a page for each one,
  previewed on your wallpaper: color and blur behind it or on it, corners,
  border, shadows, padding, margin and scale.
- **Fine positioning for widgets.** Nudge a widget in tiny steps, past the
  edge of the grid.
- **Immersive full screen folders.** A folder can fill the whole screen,
  edge to edge, in its own color or blacked out.
- **App drawer grouped by letter.** Under each letter the apps follow the
  sort order you pick: most opened, recently used, newest installed or by
  name. Folders sit at the top or at their letter.
- **Page previews and edit mode.** Every home page at once as a small home
  screen on your wallpaper, in a grid or a row, with pages moved by
  dragging. Edit mode shows whole pages over one bar of actions.
- **Search bar anywhere.** Place the search bar freely on a page, then move
  and resize it like a widget. The search window can sit on the keyboard and
  grow upwards.
- **Themed icon colors.** Your wallpaper's colors or ones you choose, with
  or without a plate behind the icon, on generated themed icons as well.
- **Screen layouts (beta).** The unfolded screen and landscape each get a
  home screen of their own. Turn them on in Settings, Labs.
- **Improved color picker.** Any color and opacity, or one of the gradients
  made from your wallpaper's colors, previewed on what you're coloring.
- **Icon gestures.** Swipe left, swipe right or double tap an icon for an
  action of its own, beside swipe up and down.
- **More gestures.** Flashlight, screenshot, camera, media controls and volume.
- **More ways to shape it.** Pill-shaped dock, borders, padding and margins.

### Small but useful

- Use your own font for labels.
- Turn off web results in search.
- Create a folder straight from an app's menu, or add the app to one you
  have.
- Hold an app over a drawer tab to move it there.
- Each drawer tab can remember scroll position.
- Move and rename the drawer's All tab, and give it an icon of its own.
- Keep the drawer's apps at the bottom, in reach of your thumb, while they
  don't fill it.
- Put an open folder's name at its top or bottom, on the left, in the middle
  or on the right.
- Set how dark the wallpaper gets behind the app drawer, down to none.
- Call or message a phone number you type in search.
- Folders can darken and blur what is behind them.
- Search ignores accents and finds Chinese and Japanese app names by their
  sound.
- Automatic backups before every big change, copied to a folder you pick
  if you want them to outlive an uninstall.
- Check for updates from Settings.
- Copy the look of one surface to another.
- Open search, the drawer and more from apps such as Tasker, through intent
  actions (`com.jwlei.nebula.action.*`).

See [CHANGELOG.md](CHANGELOG.md) for what each public release brings.

Everything else in the [feature list](#features) comes from
[Super Launcher](https://github.com/tanujnotes/Supernova).

## Install

- **GitHub:** download the APK from the [latest release](https://github.com/jwlei/nebula-launcher/releases/latest).
- **Obtainium:** [add Nebula to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/jwlei/nebula-launcher)
  to get each new release as an update.

Releases marked Pre-release are test builds from the `dev` branch.

Every release is signed with the same key. To check an APK before you install
it, `apksigner verify --print-certs nebula-<version>.apk` prints its
certificate, or paste these two lines into
[AppVerifier](https://github.com/soupslurpr/AppVerifier):

```
com.jwlei.nebula
8A:89:44:E4:1A:B4:37:98:7C:31:FC:F6:4B:28:8C:BA:A1:17:93:E6:96:F8:95:7D:08:1F:8C:D7:C6:CF:38:78
```

To bring your setup across, export a backup from your launcher and import it
in Nebula: on the welcome page (Restore from a file), or later in Settings >
Backup > Import backup. Nebula imports backups from:

- Super Launcher
- Nova Launcher
- Lawnchair
- Smart Launcher

The guide walks through all of it:
[getting started](https://www.jleiros.com/nebula/guide/#start) and
[backup, restore and moving in](https://www.jleiros.com/nebula/guide/#backup).

### Apps from unverified developers

Until Nebula is on Google Play, a phone that Google's block has reached needs
this setting to install or update it from GitHub or Obtainium. You set it
once, for all apps:

1. Turn on Developer options: in Settings > About phone, tap Build number
   seven times. On Samsung phones it is under About phone > Software
   information.
2. In Settings > System > Developer options, turn on **Allow apps from
   unverified developers** and follow the steps on the screen.
3. Wait 24 hours, then choose to keep it on for seven days or indefinitely.

Android still shows a warning when you install: tap **Install anyway**.
Google explains it in
[its help page](https://support.google.com/android/answer/17588095).

You need none of this if you install with `adb`, or with an installer that
uses [Shizuku](https://shizuku.rikka.app) or root, such as
[InstallerX](https://github.com/wxxsfxyzm/InstallerX-Revived).

## Super Launcher

If you want the original app, get Super Launcher from
[F-Droid](https://f-droid.org/packages/com.supernova.launcher) or
[its releases](https://github.com/tanujnotes/Supernova/releases). Please
report bugs in Nebula here, not to Super Launcher.

## Contribute

Something not working? The guide's
[troubleshooting](https://www.jleiros.com/nebula/guide/#trouble) may already
have the fix. Found a bug or have an idea? Open an
[issue](https://github.com/jwlei/nebula-launcher/issues/new/choose). To
change the code, see [CONTRIBUTING.md](CONTRIBUTING.md); a security problem
is reported in private, see [SECURITY.md](SECURITY.md).

To translate, see [TRANSLATING.md](TRANSLATING.md).

## License

[AGPL-3.0](LICENSE). Nebula is a modified version of Super Launcher, changed
since December 2026.
