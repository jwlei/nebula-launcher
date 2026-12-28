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
look the way you want, one part at a time.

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
  the whole launcher or one part of it, such as the dock.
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
- Icons and folders resized like widgets: drag an edge from one cell up to
  the whole grid, in whole cells or parts of one, as Grid precision is set.
  Resize also offers one cell, 2 × 2 and 4 × 4 at a tap.
  A wide one has its name beside the icon, and a larger one
  can have a background in the widgets' style or in colors, an opacity and
  a blur of its own.
- Empty pages removed when you leave them, all of them or all but one.
- A grid while you drag or resize: dots on the cell corners, lines for every
  place the item can land, and a frame that shows where it will land, that
  it makes a folder, or that there is no room.
- Edit mode with buttons you reorder, with or without their labels, and a
  title and Done button that can be hidden.
- Page dots, with a house icon for the home page if you like.
- A dock of up to three rows, as a pill, rounded or square, with adjustable
  margins and padding, and round or square bottom corners.
- A feed page beside the first home page, with cards for your calendar,
  contacts and playing media.
- Page overview: every home page at once as a small home screen on your
  wallpaper, in a grid or a row. Drag a page to move it, add or remove one;
  a pinch in opens it.
- Two more home styles in Labs (beta): an A to Z list with its letters down
  the side, or the letter buttons of Search by index. The list can also sit on
  any home page, moved and resized like a widget.
- Screen layouts in Labs (beta): a separate home screen for an unfolded
  foldable, and one for landscape.

**App drawer**
- Drawer styles: a vertical grid, horizontal pages with page dots, or a list.
- Sorted by name, most opened, recently used, newest installed or an order you
  drag into place, and grouped by letter if you like.
- Tabs and folders, and a dock over the tab bar. Hold an app over a tab to
  move it there, and drag the apps inside a drawer folder to reorder them.
- Tabs that don't fit on the bar are a swipe to the side, or in several rows.
- The All tab can be moved, renamed and given a different icon.
- Each tab can remember scroll position.
- Tabs other than All can have a different sort order, alphabet bar and
  scrollbar.
- A Sort button and a Search by index button beside the tab bar, beside the
  search bar or in it.
- New apps can go to a tab named New, until you move or clear them, or
  straight to a tab you pick. With the All tab hidden, New shows by itself.
- Apps at the top or, for easier reach, the bottom of the drawer while they
  don't fill it.
- An alphabet bar to jump through your apps, on the left or the right, as
  wide as you set it.
- Hidden apps, and private apps behind your fingerprint, face or PIN.

**Finding things**
- Search for apps, contacts and phone settings. Drag a contact from search
  to the home screen, and call or message a phone number you type. A contact
  opens in your messaging apps too, such as WhatsApp or Signal.
- Set a timer or an alarm, create an event or open a web address from the
  search bar. Web results can be turned off.
- With the drawer's search bar at the bottom, the best results can stand right
  above it.
- Search by index: tap a letter to see only the apps that start with it.
- A search window that can sit right above the keyboard, in reach of your
  thumb, with tabs for frequent, recent and new or updated apps.
- Search ignores accents and finds Chinese and Japanese app names by their
  sound.
- The top result as a card with the app's shortcuts, which can be turned off.

**Look**
- Seven presets: ready-made looks, from pure black to glass and blur.
- My themes: save your look under a name, switch between themes, and share
  one as a file.
- Color, opacity, blur, borders and corners for the dock, drawer, folders,
  menus, search bars, feed cards and widgets, set separately for each or in
  one general style. Folders and search bars can also be glass.
- Wallpaper dim for the app drawer: how dark the wallpaper gets behind it,
  down to none for a fully clear drawer.
- Shadows for the dock, search bars, drawer dock, menus and widgets, in your
  color, strength and direction.
- Material You colors from your phone or your wallpaper, any color you pick,
  or a gradient made from your wallpaper. The Clear blur and Clear glass
  presets have separate colors for light and dark mode.
- Icon packs, icon shapes and sizes, glass icons, and your own font for
  labels.
- Change icon: the app's icon in every icon pack on one page, with the packs
  you used last on top.
- A transparent icon, for an app you want to tap but not see. A switch shows
  where they are, and so does dragging anything.
- Another icon pack for the apps on the home screen, in the dock or in
  folders, while the drawer keeps its own.
- Labels set once for every screen, or custom for the home screen, dock,
  drawer, folders and Search by index: size, font and shadow, with its color
  and strength.
- App opening animation: with Adaptive icon, an app opens out of the icon you
  tap and settles back on it.
- Animations you pick, each previewed in Settings: how the app drawer opens
  and closes, how apps open and how you return home, home page transitions,
  and how folders, the long-press menu and the search window open. The app
  drawer's can be turned off alone.
- Themed icons in your wallpaper's colors or ones you choose, with or
  without a background. An app that ships no themed icon gets one
  generated from its own icon, so the whole screen matches, and any single
  icon can be set to themed or kept as the app made it.

**Widgets**
- Any app's widgets, alone or in a stack of up to four that you swipe through.
- Nebula's own: Clock, Clock line, Calendar, Media player, Battery, At a
  glance (the date and what is next), Photo frame, Screen time, a blurred
  panel to set behind other widgets, and Open folder.
- Open folder: a folder that stays open on the home screen, one you have or
  a new one. Drag its icons to reorder them; it scrolls when they don't fit.
- Widget style: color, blur, corners, border, shadow and spacing, for all
  widgets at once or individual ones.
- Fine positioning: nudge a widget in tiny steps, past the edge of the grid.

**Folders**
- Open as a window by the icon or in a fixed place, as a full screen card, or
  full screen edge to edge. They can darken and blur what is behind them.
- Columns, colors and how they open, for all folders or individual ones. The
  icon can be a preview of the apps inside or one you pick.
- Folder icon layouts picked from a page of pictures, from a grid or a ring
  to a carousel or the first app larger, with the size of the apps and the
  background on or off, for all folders or individual ones.
- A tap can open a folder's first app and a double tap the folder.
- The folder's name at the top or the bottom, on the left, in the middle or on
  the right, and page dots when there are more apps than fit.
- Create a folder from an app's menu, or add the app to one you have.
- Swipe to open folder: a tap opens the folder's first app, a swipe up opens
  the folder.

**Gestures and actions**
- Swipes, double tap, pinch and two fingers on the home screen, and swipe up,
  down, left, right and double tap on every icon. Double tap works on the
  empty parts of a widget too.
- Actions for each: an app or shortcut, the drawer, search, notifications,
  quick settings, recent apps, lock screen, flashlight, screenshot, camera,
  media controls, volume and more. On a rooted phone the screen can be
  locked with root.
- A short vibration when a gesture runs, which can be turned off.
- Other apps, such as Tasker, can open search, the drawer, the feed,
  notifications, quick settings, recent apps, settings and more, through
  intents (`com.jwlei.nebula.action.*`).

**Setting it up**
- A first run that builds a finished look from live previews, and can be run
  again later.
- A preview on every settings page, Undo, Reset this page, a search over all
  settings and a list of everything you changed.
- Support for screen readers: every drag and gesture is also an action
  in the reader's menu, and parts drawn without text are described.
- Backups to a file, and import from Super Launcher, Nova Launcher, Lawnchair
  and Smart Launcher.
- Automatic backups before big changes, such as a preset or a reset, which
  can also be copied to a folder you pick. Each shows a picture of its home
  page and what a restore would change.
- Check for updates in Settings, which opens the latest release.
- What's new as a page, with a card in Settings after an update.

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
  in the drawer's layout or a different one. Hold the app drawer button at
  its top to show hidden or private apps.
- **Alphabet scroll bar.** Slide along the letters in the app drawer to jump
  through your apps, and fade the apps of the other letters if you like.
- **New launcher styles (beta).** Use an A to Z list as your home screen,
  similar to Niagara, or use Search by index. Turn them on in Settings, Labs.
- **Improved search.** Also finds system settings, sets timers and alarms,
  creates events and opens web addresses.
- **Private apps.** Lock apps behind your fingerprint, face or PIN.
- **Multi-row dock.** Up to three rows of apps.
- **Drawer dock.** A row of apps and folders over the drawer's tab bar, the
  same in every tab or a different one in each, with adjustable colors, shape
  and spacing.
- **Made for either hand.** Put the alphabet list and the Search by index
  button on the left or right.
- **Support for screen readers.** Every drag and gesture is also an
  action in the reader's menu, and parts drawn without text are described.

### Also new

- **Widget stacks.** Swipe between up to four widgets in one spot, sideways or
  up and down, with dots and a background, or let the stack turn by itself.
- **New widgets.** Clock, Clock line, Calendar, Media player, Battery, At a
  glance, Photo frame, Screen time and a blurred background panel. The
  Clock's font, size, alignment, opacity and gradient are yours to set.
- **Open folder widget.** A folder that stays open on the home screen, one
  you have or a new one, with adjustable columns, rows and header.
- **Widget style.** Color, blur, corners, border, shadows, padding, margin and
  scale, for all widgets at once or individual ones.
- **Fine positioning for widgets.** Nudge a widget in tiny steps, past the
  edge of the grid.
- **Immersive full screen folders.** A folder can fill the whole screen,
  edge to edge, over a background in any color and opacity.
- **App drawer grouped by letter.** Under each letter the apps follow the
  sort order you pick: most opened, recently used, newest installed or by
  name. Folders sit at the top or at their letter. The tabs beside All can
  have a separate sort order, with or without letters and a scrollbar.
- **Page overview and edit mode.** Every home page at once as a small home
  screen on your wallpaper, in a grid or a row, with pages moved by
  dragging. Edit mode shows whole pages over one bar of actions,
  which you can reorder and show with or without their names.
- **Search bar anywhere.** Place the search bar freely on a page, then move
  and resize it like a widget. The search window can open right above the
  keyboard.
- **Themed icon colors.** Your wallpaper's colors or ones you choose, with
  or without a background, on generated themed icons as well.
- **Screen layouts (beta).** A separate home screen for an unfolded foldable,
  and one for landscape. Turn them on in Settings, Labs.
- **Improved color picker.** Any color and opacity, or one of the gradients
  made from your wallpaper's colors, previewed on what you're coloring.
- **Change icon page.** See an app's icon in every icon pack at once, with the
  packs you used last on top, or make it transparent.
- **Icons on the home screen.** Give the apps on the home screen, in the dock
  or in folders another icon pack in one go, or reset them.
- **New apps in the drawer.** New apps can wait in a tab named New until you
  move or clear them, or go straight to a tab you pick.
- **Icon gestures.** Give any icon an action for swipe left, swipe right and
  double tap, beside swipe up and down.
- **More gesture actions.** Flashlight, screenshot, camera, media, volume.
- **More ways to shape it.** Pill-shaped dock, borders, padding and margins.
- **Icons and folders of any size.** Resize one on the home screen like a
  widget, wide, tall or large, with a background if you want one.
- **Animations to pick from.** How the app drawer, apps, folders, home pages,
  the long-press menu and the search window open and close, each previewed
  in Settings.
- **Folder icon layouts.** Many ways to arrange the small apps in a folder's
  icon, at the size you set, with or without a background, for all folders
  or individual ones.
- **A grid while you drag.** Dots, lines and a frame show every place an
  icon, folder or widget can land, and where it will.

### Small but useful

- Use your own font for labels.
- Turn off web results in search.
- Create a folder straight from an app's menu, or add the app to one you
  have.
- Hold an app over a drawer tab to move it there.
- Each drawer tab can remember scroll position.
- Move and rename the drawer's All tab, and change its icon.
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
  if you want them to outlive an uninstall, each with a picture of its home
  page and what a restore would change.
- Check for updates from Settings.
- Copy the colors, opacity and blur of one part of the launcher to another.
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
