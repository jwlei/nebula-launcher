# Nebula Launcher

A customizable Android home screen. Nebula is a fork of
[Supernova](https://github.com/tanujnotes/Supernova) by
[tanujnotes](https://github.com/tanujnotes). It follows Supernova's updates
and adds changes of its own, with a focus on a better user experience: fewer
steps to the app you want, settings that show what they do before you pick
them, and a home screen that looks and works the way you like.

Nebula is its own app (`com.jwlei.nebula`), so you can install it beside
the official Supernova and both keep working. Like Supernova, it has no ads,
no tracking and no internet access.

## What Nebula adds

- **Launcher actions for other apps.** Tasker, edge-gesture apps and Quick
  Settings tile apps can open search, the drawer, the feed, notifications,
  the default page or desktop previews through intent actions
  (`com.jwlei.nebula.action.*`). A long press on the Nebula icon has a
  Search shortcut, and a "Nebula actions" picker makes home-screen shortcuts
  for each action. Opened from another app, the drawer actions come up
  straight in the drawer.
- **Launcher styles (beta).** Other home screens to try. Turn them on in Settings,
  Labs, then pick Grid, List or Index under Launcher style on the main menu; the settings below it follow the one you pick, and the Gestures page sets that style's Home button, and gestures of its own if you like. *List* shows your favorites, then every app; slide down the letters
  to see only that letter's apps, and swipe up or down for the next or previous one, or scroll smoothly through them all. The letters go on the left or right, and the
  apps in a list or a grid, with or without labels. Your favorites can hold widgets too, in a list or a grid that
  starts from the top, center or bottom, with a dock under it if you like. The apps, the letters and the whole list can each have
  a background, colored with the theme or on their own. *Index* keeps the letter tiles on the
  lower half of the home screen. Each style has its own layout: move and resize
  its pieces on the grid and add your own widgets around them. *Grid* is your standard
  home screen, kept for when you switch back.
- **Search by index.** A tile for each first letter your apps start with (and each number, or one # for them all),
  in the app drawer; on a gesture, the home button, a home-screen action
  icon, a button beside the drawer's tabs or its search bar, pulling past the end of the drawer, or the long press on
  Nebula's icon. Set its buttons' style, shape, shadow and size, and fixed
  columns and rows for a panel that keeps one height; a letter's apps keep it too, from the
  top, the center or the bottom, and scroll when they don't fit. The panel and its
  buttons can each have their own colors and blur.
- **Room where you want it.** The dock's padding over and under its icons
  and its side and bottom margins are set apart, and Search by index and
  the home search bar have margins of their own.
- **Blur.** The blurred wallpaper behind the dock, folders, drawer, menus,
  search bars and feed cards, each at its own strength up to 32dp, kept
  up to date when the wallpaper changes (needs the accessibility service).
  The long-press menu blurs the icons behind it too, and has a small arrow
  to the one it was opened from.
- **Every surface's look in one place.** Colors, opacity, blur and
  borders for each surface sit together on its own settings page, with a
  live preview on your wallpaper; the Theme tab holds the palette, light or
  dark and the accent, and leads to each surface. Pin a page's preview to
  keep it in view while you scroll.
- **Color presets.** Eleven finished looks, from pure black and solid Material to
  haze, glass, a softly blurred wallpaper and high contrast, each shown on a wallpaper before you
  pick it. They are in the first run and under Theme, and everything they set
  can be changed afterwards.
- **Pickers that match Settings.** Choosing apps for a folder or a tab, and
  adding widgets, happens on a sheet in your settings colors: what you have
  picked stays in a tray at the top, and widgets can be browsed by app icon.
- **General styles.** Panels (dock and drawer), windows and menus (folders,
  popup menu, feed cards, index buttons) and search bars each have a general style in
  Theme, previewed on your wallpaper with a panel under a search bar and a
  menu (tap one to edit it); a surface follows its kind's until you turn
  on Override theme on its page, where Default is what your preset gives it, or
  Nebula's own look without one.
- **A new colour picker** for every colour, the accent included: it opens
  on a palette of your wallpaper's and theme's colours, and the palette button opens
  any colour, on a saturation square with hue and opacity bars and a hex
  field to copy and paste. It is a full page, with the surface you are
  colouring as its sample. Every colour but the accent has an opacity, and
  Revert takes a sheet back to the colour it opened on. Copy from shows
  the surface in every other one's colours, opacity and blur, to tap one. The accent
  can be any colour, or follow the system's.
- **Settings you can undo.** Long-press a changed setting to put it back to
  its default, or reset a whole page from its menu, with Undo; sliders mark
  their default, and a settings search shows each value.
- **Settings in Material You or any color.** Settings look, under Theme,
  has a Color palette of its own, Default or the phone's, or a background,
  text and accent you pick, with a preview of the Settings window in light and dark.
- **Material You on every surface.** Color palette under Theme gives the dock,
  drawer, folders, menus, search bars, the accent and the Clock and Calendar
  widgets the phone's colors, the wallpaper's or tones of one you pick, light
  or dark; Settings has its own.
  Pick a color on one surface and it wins there; those you had before are
  back with Default.
- **Search without the web.** One switch keeps every search to what is on
  the phone.
- **A first run with more to pick.** The phone's own colors, a blurred
  material, and a way in without making Nebula your home screen first.
- **Blur panel widget.** A blank panel of blurred wallpaper to set behind
  other widgets, with its own tint, opacity, blur, corners and margins.
- **An alphabet list in the drawer.** The fast scroller as # and your
  language's letters, on either side: slide along them and they swell out in
  a wave, the letter the list is at lit up.
- **Dock shape and borders.** A pill-shaped dock, as round as you set it, at a distance you set from
  the screen's edges, and borders Off, Thin or Thick on the dock, drawer,
  folders, menus and feed cards, along some sides only on the dock, drawer
  and folders. Over blur, the border can be a fade instead: the surface
  melts into the wallpaper at its edges (all but the drawer).
- **A dock of up to three rows**, the rows added above the one you have.
- **More gesture actions**: flashlight, screenshot, power menu, camera,
  alarms, media controls (play or pause, next, previous) and the volume
  panel, also as home-screen action icons.
- **Clock and Calendar widgets**: the time, date and next alarm; and
  today's date over the coming week's events, each opening in its app.
- **Search does more.** Type "timer 5 min", "alarm 7:30", "event Dentist"
  or a web address and it is one tap away, and so are the phone's own
  settings, such as Bluetooth. All of it on the phone, with no internet.
- **New folder, anywhere.** From an app's menu or a tab's in the drawer, or
  an app's on the home screen. In the drawer it comes first in its tab and
  offers that tab's apps first. Smart folders can stay off.
- **Widget stacks.** Up to four widgets in one spot: hold a widget, tap
  Stack another widget, then swipe sideways between them.
- **Your own font.** A .ttf or .otf file for the labels.
- **Private apps.** Apps behind your fingerprint, face or PIN, kept apart
  from the hidden ones: out of the drawer, search and folders, and shown
  in their own card: hold any drawer tab or the drawer's search bar,
  search for "Private apps", or set a gesture.
- **Folder padding and margins**: the gap between icons, down to below 0,
  and how far the card's edge sits from them; and Nebula's own icon.

See [CHANGELOG.md](CHANGELOG.md) for what each public release brings.

Everything else comes from Supernova: see its
[README](https://github.com/tanujnotes/Supernova#readme) for the features.

## Install

Download the APK from [Releases](https://github.com/jwlei/nebula-launcher/releases).
The ones marked Pre-release are test builds from the `dev` branch.

Nebula starts empty. To bring your Supernova setup across, export a backup
in Supernova (Settings > Backup) and import it in Nebula.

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
