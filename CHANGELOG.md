# Changelog

What each Nebula release brings, newest first, grouped by the Supernova
version it is built on: what it added, what it fixed and what it adjusted.

## Unreleased

## 0.3.5 (built on Supernova v0.3.5)

### 0.3.5.7 (2026-12-21)

Added:
- Shadows for the dock, search bars, drawer dock and long-press menu
- Shadow direction, for these and for widget backgrounds and content
- Fine positioning for widgets, in tiny steps and past the grid's edge
- Widgets have their own look, and each widget its own style page
- Clock line widget: time and date in one slim row
- More color choices for themed icons, with or without a plate
- Search bar can be placed freely on a page, moved and resized
- Search window that sits on the keyboard and grows up
- Hold an app over a drawer tab to move it there
- Separate setting for page transitions in the app drawer
- Uninstall available in a home app's menu

Fixed:
- Home icons that could be left empty
- Widgets cut off at the top of the home screen
- Search results scrolling over the search field
- Strong shadows being cut off

Adjusted:
- Improved live previews for home, dock, drawer, folders, widgets and search
- Improved preview collapse on scroll behaviour
- App drawer dock icons work like home dock icons, with gestures
- Improved and streamlined interface for surface pages and Edit sheets
- Recents stay in place in full-screen search, and its list fades out
- Simpler search bar placement: Top, Above dock, Bottom or freely

### 0.3.5.6 (2026-12-19)

Added:
- Better support for screen readers: the long-press menu is announced and read in full, apps in the drawer, a folder's apps and feed cards move with Move earlier and Move later, an icon's swipes, a list row's swipes and the home screen's own gestures are actions, and a feed widget resizes in steps
- Screen readers hear what was only drawn: result counts, paused apps, notification counts, open or closed sections, and the name of every switch; the letter bar, wallpaper crop, notification dismiss and widget stacks work without gestures
- The dock and drawer dock padding can go below zero, so the background wraps the icons alone, the drawer dock has a side padding, and the dock can be made much narrower
- An app's menu can add it to an existing folder, and a folder's app list shows what is in the tab it sits in

Fixed:
- A drawer tab without a dock no longer shows the last dock's fade for a moment
- A folder's arrow comes with the opening card and leans to point at its icon

Adjusted:
- An app dragged in the drawer goes to the home screen only after a short hold at the top, and letting go sooner puts it back
- The drawer's Home screen plate is shorter and see-through, so the top row shows and can be dropped on
- The tab highlight moves to the next tab halfway through a swipe
- The accessibility notice names the Power menu and screenshot gestures too

### 0.3.5.5 (2026-12-18)

Added:
- Seven curated and adjusted presets to start from, each shown as a small home screen, and any color, border or blur can be changed on top of one
- My themes: save your look under a name, switch between themes, share one or bring one in from a file
- Any part of the launcher can take the same look as another part
- Five new widgets: Media player, Battery, At a glance, Photo frame and Screen time
- Widgets can have text and background shadows and follow the theme's colors, and the widget picker shows each widget as it really looks
- Folders can darken and blur what is behind them, open on their own row or one row away, and point at their icon with a small arrow
- The List style can be placed on any home screen as one frame that moves and resizes
- Screen layouts (beta, in Labs): the unfolded screen and landscape each get a home screen of their own
- Norwegian (Bokmål)
- Settings can follow the launcher's look, opens where you left it, and lists every setting you have changed
- Search ignores accents, finds Chinese and Japanese app names by their sound, opens a web address in its app, and works with arrow keys
- Undo after a preset, a theme or a reset, and in the private and hidden app lists
- Automatic backups before every big change, each saying why it was taken
- A private app's menu has Add to home and App info, behind the lock

Fixed:
- Crashes on Android 9, and settings that could not be read there with a dark preset
- Private apps ask for the lock however they are started: from search, a widget, voice search or a link
- Panels, glass icons, switches and dialogs stay readable in every look, also on phones that can't blur
- Status bar icons and icon labels turn dark on a pale wallpaper
- A first run that was interrupted continues where it was left
- Open folders stay inside the screen and follow what happens to their folder
- Search results no longer jump or go stale while typing
- Widgets in the drawer dock are kept at start-up, and widget stacks take their swipes
- Dragged icons land where they are dropped
- A backup from a newer version restores, and a broken one stops cleanly
- Many fixes for screen readers and right-to-left languages

Adjusted:
- A new install starts on the Nebula preset, with the phone's own accent color
- The first run opens on the presets
- Reset to default puts back a new install's home screen
- The Material presets take their colors from the wallpaper
- Settings search finds more: single words, other words for a setting, and parts that are switched off
- Every search behaves the same wherever it is started
- Lock home screen locks the home screen only
- The home page has an outline while the home screen is edited, so it stands out from the wallpaper
- Small buttons are easier to hit, and animations have their own settings page
- The app is now built so that F-Droid can verify and offer it

### 0.3.5.3 (2026-12-18)

Added:
- Seven curated and adjusted presets to start from, each shown as a small home screen, and any color, border or blur can be changed on top of one
- My themes: save your look under a name, switch between themes, share one or bring one in from a file
- Any part of the launcher can take the same look as another part
- Five new widgets: Media player, Battery, At a glance, Photo frame and Screen time
- Widgets can have text and background shadows and follow the theme's colors, and the widget picker shows each widget as it really looks
- Folders can darken and blur what is behind them, open on their own row or one row away, and point at their icon with a small arrow
- The List style can be placed on any home screen as one frame that moves and resizes
- Screen layouts (beta, in Labs): the unfolded screen and landscape each get a home screen of their own
- Norwegian (Bokmål)
- Settings can follow the launcher's look, opens where you left it, and lists every setting you have changed
- Search ignores accents, finds Chinese and Japanese app names by their sound, opens a web address in its app, and works with arrow keys
- Undo after a preset, a theme or a reset, and in the private and hidden app lists
- Automatic backups before every big change, each saying why it was taken
- A private app's menu has Add to home and App info, behind the lock

Fixed:
- Crashes on Android 9, and settings that could not be read there with a dark preset
- Private apps ask for the lock however they are started: from search, a widget, voice search or a link
- Panels, glass icons, switches and dialogs stay readable in every look, also on phones that can't blur
- Status bar icons and icon labels turn dark on a pale wallpaper
- A first run that was interrupted continues where it was left
- Open folders stay inside the screen and follow what happens to their folder
- Search results no longer jump or go stale while typing
- Widgets in the drawer dock are kept at start-up, and widget stacks take their swipes
- Dragged icons land where they are dropped
- A backup from a newer version restores, and a broken one stops cleanly
- Many fixes for screen readers and right-to-left languages

Adjusted:
- A new install starts on the Nebula preset, with the phone's own accent color
- The first run opens on the presets
- Reset to default puts back a new install's home screen
- The Material presets take their colors from the wallpaper
- Settings search finds more: single words, other words for a setting, and parts that are switched off
- Every search behaves the same wherever it is started
- Lock home screen locks the home screen only
- The home page has an outline while the home screen is edited, so it stands out from the wallpaper
- Small buttons are easier to hit, and animations have their own settings page

### 0.3.5.2 (2026-12-16)

Added:
- A dock in the app drawer, over its tab bar: shared by every tab, or one per tab that slides with the tab swipe
- The drawer dock holds apps, folders, shortcuts and widgets, dragged to any cell, off the dock or into a tab
- The drawer dock has its own look: background, pill or corner radius, a border per side, padding, margins, icon size and labels
- Custom order: arrange the app drawer by drag, into folders, the dock or your own order, with Undo
- A style for each folder: colors, columns, rows shown and which way it opens
- Folders can open on the row above or below, or centred on the screen
- A live preview while editing a folder, as when editing an app
- Widget stacks can be placed from the widget picker, with settings for swipe direction, dots, background, padding and turning by themselves
- Any widget can be scaled
- Clock styles: where the date sits and its format, alignment, font, size, opacity, tight digits, gradient and shadow
- Widget precision: widgets move and resize in parts of a cell, down to an eighth
- Swipe left, swipe right and double tap actions on single icons
- Wallpaper gradients fill the dock, drawer, folders, menus and search window, in any of eight directions, flipped or with their brightness set
- Vivid gradients made from your wallpaper, and its colors grouped by color in the picker
- Glass as a background for search bars and the folder window
- The home, drawer and Feed search bars each have their own Search the web
- Lock home screen and Lock app drawer buttons at the top of Settings
- Settings previews fold to a strip, and can fold by themselves as you scroll
- Your own font file can be picked in every font picker
- Change icon shows each icon pack's own icon beside its name
- Support for screen readers: the drawer's letter column and widget stacks can be used with one, and gradients are named by their colors

Fixed:
- Calendar widget events open again on Android 14 and later
- A tap on the Clock or Calendar widget's date opens today, not the day the widget was last drawn
- A private app's shortcuts and notifications stay behind its lock
- Private apps no longer show in the Hidden apps and Badged apps lists
- Widget styles and Clock styles are kept in backups and on a new phone, and go when their widget does
- A wallpaper gradient picked for dark or light mode now shows in that mode
- A Clock's shadow shows at any size, and a widget's blur follows its slider without waiting
- No title in Settings is cut off
- Menus in Settings no longer take the popup menu's color
- The flashlight toggle keeps its state when the phone refuses to switch the light
- The home screen takes no touch for the moment it is hidden while the wallpaper is captured for blur
- A crash that repeats can no longer fill the storage with its log

Adjusted:
- Improved settings layout: related settings grouped together, spacing options folded into one row per page, and one name for each kind of setting
- Settings search finds options that only a dialog held, and still finds every setting by its old name
- New default color scheme
- Improved blur to better reflect what's directly behind: folders and menus blur the icons behind them too
- Improved widget settings screen with live preview: one Style screen for every widget, shown on your wallpaper
- UI improvements to the popup menu, the Edit sheet and the settings previews
- The dock's background has its own margin and padding, and one corner radius that ends at a full pill
- Exported backups, icons and the crash log are named Nebula
- Less work while scrolling the drawer and drawing the search bars

### 0.3.5 (2026-12-14)

The first public release.

Added:
- Search by index: tap a letter to see its apps, hidden and private ones too
- Launcher styles in Labs: an A-Z list or Search by index as your home screen
- Material You across the whole launcher, color presets and any accent color
- Blur behind the dock, folders, drawer, menus and search bar
- Glass for icons, search bars and folders
- One Theme page, with a new color picker
- A new look for Settings, with live previews, reset and Undo
- A dock of up to three rows
- Apps locked behind your fingerprint, face or PIN
- Clock and Calendar widgets, widget stacks and more gesture actions
- An alphabet list to scroll the app drawer by
- Search also finds system settings and sets timers and alarms
- Improved onboarding and your own label font
- Installs beside Supernova, and imports its backup or the parts you pick of another launcher's
