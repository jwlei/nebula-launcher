# Changelog

What changed in each Nebula release, newest first. Releases are grouped
by the Supernova version they are built on (0.x.x); each Nebula release on
it (0.x.x.y) is listed inside its group. The app's Settings > About >
What's new shows the same group for the version installed, from
`fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.

## Unreleased

## 0.3.5 (built on Supernova v0.3.5)

### 0.3.5.20 (2026-12-13, dev release)

Search by index and the search bars each get their own switch.

- Search by index has its switch and placement on its own page, apart from the search bar's
- Each search bar's page starts with a switch to enable it
- With only Search by index in the drawer, the home search bar opens the search window, as the drawer has no bar to type in

### 0.3.5.19 (2026-12-13, dev release)

Your own colors over Material You.

- With Material You on, pick a color for the dock, drawer, folders, menus, cards or a search bar and it is used there: turn on Override theme on its page
- The rest stays Material You, and Default goes back to it
- Border and folder icon colors can be picked over it too
- Text stays readable on the color you pick

### 0.3.5.18 (2026-12-13, dev release)

A clearer first run, and app name fonts that work.

- Choose System to follow your phone's colors everywhere
- Blurred: frosted icons with a blurred app drawer, folders and feed
- Each material is shown on a small home screen and says what it does
- Try Nebula without setting it as your home screen
- Narrow, Serif and Mono names now look different on phones that swap fonts (OxygenOS)

### 0.3.5.17 (2026-12-13, dev release)

The long-press menu blurs what is really behind it.

- The menu's blur includes the icons behind it, not only the wallpaper
- A small arrow on the menu points at the icon it was opened from
- Material You no longer leaves the drawer and dock navy on phones whose own palette misses a tone (OxygenOS)

### 0.3.5.16 (2026-12-13, dev release)

Material You means Material You, everywhere you turn it on.

- Material You takes over every picked color, border color and the accent; your colors come back when it is off
- Opacity and blur stay yours to set
- Theme starts with Launcher colors, and Settings has its own page, Settings look, with its own Material You
- Settings set to light opens light while the phone is dark
- Copy from is an icon beside the palette button

### 0.3.5.15 (2026-12-13, dev release)

Padding, margins and colors you set one by one, and softer fades.

- Search by index: its own colors, blur, border and letter buttons
- Copy from: take another surface's colors, opacity and blur
- Dock padding top and bottom, margins side and bottom; margins for Search by index and the home search bar
- Settings that need Override theme stay in view, greyed
- Wider, softer faded borders, and Extra thick
- Blur behind the navigation bar shows the real wallpaper

### 0.3.5.14 (2026-12-13, dev release)

Calmer Settings: color now only means "this is open".

- Folded settings are plain; open one and it is tinted together with the rows under it
- No more boxes inside boxes, tiles around icons or lines beside arrows
- Groups open and close in one smooth motion, and the arrow turns with them
- The Theme page drops its repeated labels, and Border has its own icon

### 0.3.5.13 (2026-12-13, dev release)

Settings that show what belongs together, and a border that fades.

- A setting and the ones under it share a colored block, and folds are remembered
- Faded blur, a border that melts into the wallpaper
- On and off switches for search bars, the page indicator and the tab bar
- Search by index has its own page and follows the app drawer
- Every color picker is a full page with a preview
- Override theme comes first
- The alphabet list's preview is its real size

### 0.3.5.12 (2026-12-13, dev release)

Search that stays on your phone, and tidier previews.

- Web search can be turned off, on the Search page and both search bars' pages
- Previews show one wallpaper, edge to edge, with nothing stretched
- The Panels color picker shows the text and accent colors
- Back in Settings returns to where you were on the page

### 0.3.5.11 (2026-12-13, dev release)

Blur that follows your finger.

- Blur changes with every percent and shows as you drag
- Blur set to Off is off, on every surface that follows a Theme style and in the app drawer
- Blur sliders reach 100%
- Revert in a color picker puts the blur back too

### 0.3.5.10 (2026-12-12, dev release)

Material You on every surface, and previews that keep up.

- Material You surfaces under Theme: dock, drawer, folders, menus, search bars, Clock and Calendar in your palette's tones
- Color picker previews follow color and opacity
- Revert is an icon, so the page stays put
- A folded preview stays folded; a header button opens it
- Search by index updates live with the app drawer

### 0.3.5.9 (2026-12-12)

A clearer Theme page and one look for every color picker.

- Color pickers are full pages showing the real dock, drawer, folder or menu
- Pin a page's preview so it stays while you scroll
- Theme shows what follows each style, on your wallpaper
- Blur goes up to 32dp, in percent; stronger blurs are lowered to it
- Settings warns when blur needs something
- Blur works on popup menus, and a dock behind the navigation bar can have square corners
- Setup's Packed grid fits its icons

### 0.3.5.8 (2026-12-11)

Settings in Material You or any color.

- Settings colors under Theme: Nebula's own, Material You, or tones from any color you pick
- The Settings style and Settings colors sheets show a Settings window as it would look, in light or dark with a tap

### 0.3.5.7 (2026-12-11)

A new look for Settings, and follow-ups to the last release.

- Settings has its own look in light and dark, and a Settings theme under Theme
- Border is a switch, with thickness, sides and color under it
- Opacity and blur are at the top of the color picker
- The first scroll on a settings page no longer jitters
- Lock layout is the button in edit mode, no longer in settings

### 0.3.5.6 (2026-12-11)

Settings that are quicker to find and undo.

- Long-press a changed setting to reset it, or reset a page from its menu, with Undo
- Sliders mark their default; search shows each value and its switches work
- The color picker opens on swatches; the brush opens any color and its hex
- Color sheets have Revert
- Drawer, folder, popup, feed, search and backup pages are regrouped
- The dark mode schedule is one sheet

### 0.3.5.5 (2026-12-11)

A new look for About.

- About opens on Nebula's logo, name and version; tap the version to copy it with your phone's details

### 0.3.5.4 (2026-12-11)

The Lock layout button is back in edit mode.

- Edit mode has its Lock layout button again, beside Wallpapers and Settings; once locked, the padlock in the sheet unlocks

### 0.3.5.3 (2026-12-11)

A dock of up to three rows, locked apps, widgets and new gesture actions.

- Dock rows: up to three rows of icons in the dock
- Locked apps: apps behind your fingerprint, face or PIN, apart from the hidden ones
- Clock and Calendar widgets
- New gesture actions: Flashlight, Screenshot, Power menu, Camera, Alarms, media controls, Volume and Locked apps
- Blur no longer stutters and goes up to 60dp
- The glass presets are gone from the colour sheet

### 0.3.5.2 (2026-12-11)

A fix for the slimmer tabs.

- Tabs such as Background, Text and Accent no longer show small lines at their ends

### 0.3.5.1 (2026-12-11)

Search by index and the colour sheet get new options.

- Search by index: show or hide its title; button style, shape, shadow and size; columns and rows, Auto or fixed
- A tap off Search by index closes it; the app drawer button sits at the top right
- Glass presets for a background: Frosted, Clear, Light glass and Smoked
- Blur is set in dp, from 0 to 100dp; saved blurs look stronger
- Slimmer tabs, chips and colour bars; the colour sheet can rise to the top

### 0.3.5 (2026-12-11)

Built on Supernova 0.3.5: glass, a layout padlock and a dock that follows your finger.

- Glass with Frost and Tint for icons, search bars and folders
- Edit mode's padlock unlocks the layout and can relock it, in place of the Lock layout button
- The dock follows your finger between pages
- Home opens on the default page after a reboot
- Samsung phones blur behind the drawer and feed
- The drawer closes behind a launched app by default
- Animations follow the phone's Remove animations

## 0.3.3 (built on Supernova v0.3.3)

### 0.3.3.20 (2026-12-11)

Theme opens on its general styles.

- Theme starts with the general styles; tap a sample in its preview, now a panel under a search bar and a menu, to edit it
- Every page opens on its Appearance; Own style is now Override theme, Colors is Colors and background
- Blur is set in the colour sheet only, under Opacity; the sheet shows the page's preview and keeps it in sight
- A more compact colour picker and palette
- Sub-settings such as Border fold away
- Negative folder padding works

### 0.3.3.19 (2026-12-11)

Settings open again.

- Fixes Settings closing as soon as it opened in 0.3.3.18

### 0.3.3.18 (2026-12-11)

General styles in Theme.

- Panels, windows and menus, and search bars each get a general style in Theme, with a preview on your wallpaper; a surface follows it until given its own
- Opacity is set in the colour picker only, which opens on the picker; steppers move by one and blur by 0.1%
- Borders for the drawer and feed cards, and on some sides of folders
- The drawer search row shows the bar, Search by index or both; pull to search opens either
- Long-press on home can lock the layout

### 0.3.3.17 (2026-12-11)

Folder margins.

- Open folders have a margin at the sides and at the top and bottom: how far the card's edge sits from the icons, set apart from the gap between them

### 0.3.3.16 (2026-12-11)

Each surface's look in one place.

- Every surface's colors now sit on its own settings page, in an Appearance group with its opacity, blur, border and corners
- The Style tab is now Theme: palette, light or dark and accent, then a row per surface that leads to its page
- Options that only show while a setting is on sit on a tinted tray under it, so it's clear which setting they belong to

### 0.3.3.15 (2026-12-11)

A roomier, tidier alphabet list.

- The alphabet list shows only letters with apps, a little bigger, on 60% of the screen's height by default; the height can be set
- It can hide until you scroll, and its tick per letter can be turned off
- The current letter can show in a circle beside your finger
- The drawer makes room for the letters, so icons don't sit under them

### 0.3.3.14 (2026-12-11)

Opacity for every style colour.

- The Style sheet's Text and Accent colours have an opacity, as the surface and the border colours do

### 0.3.3.13 (2026-12-11)

An alphabet list to scroll the app drawer by.

- The drawer's fast scroller can be an alphabet list: touch and slide along the letters, which swell out in a wave under your finger and light up the letter the list is at
- The fast scroller can sit on the left or the right
- The alphabet list's letters have their own colour

### 0.3.3.12 (2026-12-11)

A pill-shaped dock, finer borders and no more flash.

- The dock can be a pill, and its distance from the screen's edges can be set
- Borders are Off, Thin or Thick, and the dock's can run along some sides only
- Folder and dock padding go below 0, bringing the background in closer
- Search by index from another app no longer shows the home screen first

### 0.3.3.11 (2026-12-11)

Colour sheets that leave the preview in view.

- A colour picked from a settings row opens in a low sheet with no dim, so the page's live preview stays visible above it
- Colour sheets take the settings pages' colour

### 0.3.3.10 (2026-12-11)

A live preview for the Blur panel, and an accent that follows the system.

- The Blur panel's settings look like the Style sheet, with a live sample of the panel on your wallpaper
- The accent picker has a Follow system colour switch (Android 12 and up)
- Search by index or Open drawer from a shortcut outside the home screen opens straight in the drawer, without the home screen flashing
- What's new shows every change for your Supernova version

### 0.3.3.9 (2026-12-11)

Any accent colour, and a Blur panel widget.

- The accent can be any colour, picked in the colour picker, with System and the fixed accents as presets
- The Custom palette's colour is picked there too
- New Blur panel widget: blurred wallpaper to set behind other widgets, with its own tint, opacity, blur, corners and margins
- The privacy policy now covers Nebula

### 0.3.3.8 (2026-12-11)

A new colour picker, and opacity, blur and borders for every surface.

- Pick colours on a square with hue and opacity bars, or from your wallpaper's and theme's colours; copy and paste hex
- Every surface has an opacity and a blur
- Borders for the dock, folders and the popup menu
- Accent can follow your system's Material You colour
- A Search by index button beside the drawer's tabs
- Folder padding spaces the icons

### 0.3.3.7 (2026-12-10)

Sharper blur, kept up to date with your wallpaper.

- Blur shows only your wallpaper: no icons, clock or bars in it
- Light blur stays smooth, and the sliders move by 1%
- A new wallpaper brings a notification that updates the blur
- Previews show the wallpaper round the sample, with a link to take its picture
- Search by index shows apps as the drawer does, long press included

### 0.3.3.6 (2026-12-10)

Blur where you set everything else.

- Background blur sliders on the Home, Dock, Folders, Search bar and Feed pages, under the opacity, live in the preview
- The Style sheet has a Blur bar, and shows its sample on your wallpaper
- The folder preview shows your wallpaper and two full rows

### 0.3.3.5 (2026-12-10)

Blur, a new icon and folder padding.

- Blur behind the dock, folders, drawer, menus, search bar and feed cards (Style > Blur; needs the accessibility service)
- A new Nebula icon, and action icons to match
- Folders get horizontal and vertical padding
- Search by index has buttons back to the app drawer and to the letters

### 0.3.3.4 (2026-12-10)

Launcher action icons in Nebula's colours.

- Action icons are violet and pink on night blue, to match Nebula's icon
- The widget picker's Nebula row shows Nebula's icon

### 0.3.3.3 (2026-12-10)

Search by index moves into the app drawer, and quick tab swipes run smooth.

- Search by index opens in the app drawer, in place of its list, not over the home screen's icons
- Back goes from a letter to its tiles, then closes the drawer; typing switches to search
- Quick drawer tab swipes in a row no longer jitter: the next swipe takes over as the last one finishes

### 0.3.3.2 (2026-12-10)

Search by index, and every Nebula action as an app shortcut.

- Search by index: a tile for each first letter your apps start with; tap one to see that letter's apps. Set it on a gesture, the home button or a home-screen action icon, or open it from the long-press menu on Nebula's icon
- Every Nebula action (search, search by index, drawer, feed, notifications, home page, desktop previews) is an app shortcut that gesture apps, Tasker and other launchers can list
- In the drawer, a tap or swipe right after switching tabs is no longer ignored for a moment

### 0.3.3.1 (2026-12-10)

Nebula's own icon.

- A spiral round a red core, on the home screen, for Nebula Settings in the drawer, as a themed icon and on the welcome page

### 0.3.3 (2026-12-10)

First Nebula release: a fork of Supernova v0.3.3 that installs beside the official app (`com.jwlei.nebula`).

- Launcher actions other apps can open (`com.jwlei.nebula.action.*`)
- A Search shortcut on the icon, and a Nebula actions shortcut picker
- Nebula starts empty: export a backup in Supernova and import it here
