# Changelog

What each Nebula release brings, newest first: what it added, what it fixed
and what it adjusted. A line that answers a reported issue links to it.

### 0.3.6.1 (2026-12-24)

Happy holidays, and thank you for using Nebula!

Added:
- App drawer: the All tab can be moved, renamed and given its own icon
- App drawer: apps at the top or the bottom while they don't fill the drawer ([#7](https://github.com/jwlei/nebula-launcher/issues/7))
- App drawer: Undo after dropping an app on a folder or on another app
- Open folders: the name at the top or bottom, on the left, middle or right
- Open folders with more apps than fit show page dots
- Dock: round bottom corners as a switch of their own, at any corner radius
- Widgets and shortcuts: swipe sideways to change tab ([#9](https://github.com/jwlei/nebula-launcher/issues/9))

Fixed:
- Border corners showed a sliver of background, a gap or blur outside the line ([#5](https://github.com/jwlei/nebula-launcher/issues/5))
- The full-screen search window froze as it opened on a phone with many apps
- A live wallpaper kept setting off the New wallpaper notice or a screen blink
- Blur showed the wallpaper out of place after turning or unfolding the phone
- Jump to page opened the wrong page after pages were moved or removed
- Rows of a list widget ignored taps after you left its page and came back
- Icons kept their old look after Themed icons or dark mode was switched
- Uninstalled apps, deleted folders and removed work profiles left icons behind
- Folders on a phone held sideways cut off their last row or showed too few apps
- Nebula could crash at every start while the phone's storage was full
- An app's menu could close as a notification came in or another app updated
- The page dots and the plus in edit mode stood left of the middle ([#10](https://github.com/jwlei/nebula-launcher/issues/10))
- Color resets, presets and saved themes left some colors as they were
- The blur settings disappeared while battery saver was on
- Many smaller fixes for screen readers, settings, widgets and the feed

Adjusted:
- The app drawer stays behind an app while it opens, and closes once it is open ([#4](https://github.com/jwlei/nebula-launcher/issues/4))
- Gestures that open an app or do something else vibrate, with a switch for it ([#6](https://github.com/jwlei/nebula-launcher/issues/6))
- Imports bring hidden apps, folders inside folders, dock widgets and page order
- Eleven languages now cover all of Nebula, translated with AI
- App drawer: Swipe between tabs now works in Horizontal pages too
- Search by index shows more letters to a row on wide screens
- Folder badges now show in the List style too
- Settings that fold away say how many options they hold
- The Undo bar is a smaller, centered pill
- The Permissions page lists the phone permission and usage access too

### 0.3.6 (2026-12-23)

Added:
- Open folder widget: a folder that stays open on the home screen ([#2](https://github.com/jwlei/nebula-launcher/issues/2))
- Immersive full screen folders, where the folder fills the whole screen
- App drawer: apps grouped by letter, each sorted by most opened, newest or name
- App drawer: drag to reorder the apps inside a drawer folder
- App drawer: each tab can remember scroll position
- App drawer: wallpaper dim adjustable from none to black
- App drawer: page dots, a scrollbar width and corners as round as the screen's
- Apps can open out of the icon you tap and settle back on it
- Search window: tabs for frequent, recent and new or updated apps
- Search: call or message a phone number you typed
- Search: drag a contact to the home screen
- Automatic backups can be copied to a folder you pick
- Lock the screen with root, on rooted phones
- Greek, Japanese and Turkish translations
- Check for updates, in Settings

Fixed:
- Swipes over some widgets did not open the app drawer or run their gesture ([#3](https://github.com/jwlei/nebula-launcher/issues/3))
- The search window sometimes opened without the keyboard
- The app drawer could not be made fully transparent
- Corner notification badges were cut off in an open folder
- Folder badges counted the same app more than once
- Private apps could show in widgets, shortcuts, the feed and the drawer dock
- The Private apps list was still open when you came back to it
- A restore or import lost the dock, links, work apps and dock widgets
- Text was hard to read on some background colors picked in Theme
- A widget's text color tinted the whole widget, not only its text
- Another app or a damaged usage file could crash Nebula
- The calculator in search got percentages and long decimals wrong
- Search missed folders and shortcuts typed without their accents
- Some search widgets, such as Firefox's, were missing from Replace
- App names slightly too wide lost their last letter
- A picked letter could land in the wrong place or stay lit
- Many smaller fixes for widgets, gestures, icons and the feed

Adjusted:
- Settings: every page tidied, with clearer names, groups and order
- Settings: a row that cannot do anything now says why
- Settings: swipe sideways between Settings and Theme
- Settings search groups results by page, forgives a typo and knows old names
- Home screen edit mode reworked: whole pages and one bar of actions
- Home screen previews reworked: a grid of pages, drag to reorder, pinch to open
- The gesture picker's search finds actions, apps and shortcuts at once
- Faded blur borders can now be set on individual widgets
- Widget previews update while you drag a slider or pick a color
- Search results can be scrolled with the keyboard up
- Back from a folder inside a folder returns to the outer folder
- A restore keeps the place of apps still installing and names skipped ones
- One dock per tab starts each tab with the apps already in the dock
- Drawer dock: its apps can now be added, moved and removed in Settings
- Screen readers: pages and folders are announced, and more can be moved
- Wallpapers can now be picked from Settings too
- Removing a home page takes a second tap to confirm

### 0.3.5.7 (2026-12-21)

Added:
- Shadows for the dock, search bars, drawer dock and long-press menu
- Widgets: fine positioning, in tiny steps and past the grid's edge
- Widgets: a look of their own, and a style page for each widget
- Clock line widget: time and date in one slim row
- Themed icons: more color choices, with or without a plate
- Search bar: free placement on a page, movable and resizable
- Search window that sits on the keyboard and grows upward
- App drawer: hold an app over a tab to move it there
- App drawer: its own page transition setting
- Uninstall in a home screen app's menu

Fixed:
- Home screen icons could be left empty
- Widgets were cut off at the top of the home screen
- Search results scrolled over the search field
- Strong shadows were cut off

Adjusted:
- Widget shadows can now fall in any direction
- Better live previews for home, dock, drawer, folders, widgets and search
- Settings previews collapse more smoothly as you scroll
- Drawer dock icons work like home dock icons, with gestures
- Simpler, tidier settings pages and Edit sheets
- Full-screen search: recents stay in place and the list fades out
- Simpler search bar placement: Top, Above dock, Bottom or free

### 0.3.5.6 (2026-12-19)

Added:
- Screen readers: menus are read in full, and items move without dragging
- Screen readers: swipes and gestures work as actions, and more is read aloud
- Add an app to an existing folder from its menu

Fixed:
- A drawer tab without a dock briefly showed the previous dock's fade
- A folder's arrow appeared late and did not point at its icon

Adjusted:
- Dock and drawer dock padding can go below zero, to hug the icons
- The dock can be made much narrower, and the drawer dock has side padding
- A folder's app picker shows the apps of the tab the folder is in
- App drawer: dragging an app to the home screen needs a short hold at the top
- App drawer: the Home screen drop area is shorter and see-through
- App drawer: the tab highlight moves halfway through a swipe
- The accessibility notice also names the Power menu and screenshot gestures

### 0.3.5.5 (2026-12-18)

Added:
- Seven presets to start from, each shown as a small home screen
- My themes: save, switch, share and import your own looks
- Any part of the launcher can take the same look as another part
- Five new widgets: Media player, Battery, At a glance, Photo frame, Screen time
- Widgets: text and background shadows, and theme colors
- Folders: dim and blur behind them, and an arrow pointing at their icon
- Folders can open on their own row or one row away
- List style: place it on any home screen as a movable, resizable frame
- Screen layouts (beta): separate home screens for unfolded and landscape
- Norwegian (Bokmål)
- Settings can follow the launcher's look and reopen where you left off
- A list of every setting you have changed
- Search: ignores accents, opens web addresses in their app, arrow key support
- Search: finds Chinese and Japanese app names by how they sound
- Undo after a preset, theme or reset, and in the private and hidden app lists
- Automatic backups before every big change
- Private apps: Add to home and App info in their menu, behind the lock

Fixed:
- Crashes on Android 9, and settings that could not be read with a dark preset
- Private apps could be opened without the lock from search, widgets or links
- Panels, glass icons, switches and dialogs were hard to read in some looks
- Status bar icons and labels stayed light on a pale wallpaper
- An interrupted first run did not continue where it stopped
- Open folders could extend past the screen or go out of date
- Search results jumped or went stale while typing
- Drawer dock widgets were lost at start-up, and stacks ignored swipes
- Dragged icons did not always land where they were dropped
- Backups from a newer version failed to restore
- Many fixes for screen readers and right-to-left languages

Adjusted:
- New installs start on the Nebula preset, with the phone's accent color
- The first run opens on the presets
- Reset to default restores a new install's home screen
- Material presets take their colors from the wallpaper
- Widget picker shows each widget as it really looks
- Settings search finds more: single words, synonyms and switched-off parts
- Every search behaves the same wherever it is started
- Lock home screen locks only the home screen
- The home page is outlined while you edit the home screen
- Small buttons are easier to hit
- Animations have their own settings page
- Built so that F-Droid can verify and offer the app

### 0.3.5.3 (2026-12-18)

Added:
- Seven presets to start from, each shown as a small home screen
- My themes: save, switch, share and import your own looks
- Any part of the launcher can take the same look as another part
- Five new widgets: Media player, Battery, At a glance, Photo frame, Screen time
- Widgets: text and background shadows, and theme colors
- Folders: dim and blur behind them, and an arrow pointing at their icon
- Folders can open on their own row or one row away
- List style: place it on any home screen as a movable, resizable frame
- Screen layouts (beta): separate home screens for unfolded and landscape
- Norwegian (Bokmål)
- Settings can follow the launcher's look and reopen where you left off
- A list of every setting you have changed
- Search: ignores accents, opens web addresses in their app, arrow key support
- Search: finds Chinese and Japanese app names by how they sound
- Undo after a preset, theme or reset, and in the private and hidden app lists
- Automatic backups before every big change
- Private apps: Add to home and App info in their menu, behind the lock

Fixed:
- Crashes on Android 9, and settings that could not be read with a dark preset
- Private apps could be opened without the lock from search, widgets or links
- Panels, glass icons, switches and dialogs were hard to read in some looks
- Status bar icons and labels stayed light on a pale wallpaper
- An interrupted first run did not continue where it stopped
- Open folders could extend past the screen or go out of date
- Search results jumped or went stale while typing
- Drawer dock widgets were lost at start-up, and stacks ignored swipes
- Dragged icons did not always land where they were dropped
- Backups from a newer version failed to restore
- Many fixes for screen readers and right-to-left languages

Adjusted:
- New installs start on the Nebula preset, with the phone's accent color
- The first run opens on the presets
- Reset to default restores a new install's home screen
- Material presets take their colors from the wallpaper
- Widget picker shows each widget as it really looks
- Settings search finds more: single words, synonyms and switched-off parts
- Every search behaves the same wherever it is started
- Lock home screen locks only the home screen
- The home page is outlined while you edit the home screen
- Small buttons are easier to hit
- Animations have their own settings page

### 0.3.5.2 (2026-12-16)

Added:
- A dock in the app drawer, for apps, folders, shortcuts and widgets
- Custom order: arrange the app drawer by dragging, with Undo
- A style for each folder: colors, columns, rows and how it opens
- Folders can open on the row above or below, or centred
- Live preview while editing a folder
- Scaling for any widget
- Clock styles: date position and format, font, size, gradient and shadow
- Widget precision: move and resize in parts of a cell
- Swipe left, swipe right and double tap actions on single icons
- Wallpaper gradients as a fill for the dock, drawer, folders, menus and search
- Vivid gradients made from your wallpaper
- Glass as a background for search bars and the folder window
- Each search bar has its own Search the web
- Lock home screen and Lock app drawer buttons at the top of Settings
- Settings previews can fold to a strip, also by themselves as you scroll
- Your own font file in every font picker
- Icon pack icons shown beside their names when changing an icon
- Screen readers: the drawer's letter column and widget stacks are usable

Fixed:
- Calendar widget events did not open on Android 14 and later
- A tap on a widget's date opened the day the widget was last drawn
- A private app's shortcuts and notifications showed outside its lock
- Private apps showed in the Hidden apps and Badged apps lists
- Widget and Clock styles were missing from backups
- A gradient picked for dark or light mode did not show in that mode
- A Clock's shadow was missing at some sizes, and widget blur lagged its slider
- Some titles in Settings were cut off
- Menus in Settings took the popup menu's color
- The flashlight toggle lost its state when the light would not switch
- The home screen took touches while hidden for the blur capture
- A repeating crash could fill the storage with its log

Adjusted:
- Settings: related settings grouped, and one name for each kind of setting
- Settings search finds options inside dialogs, and settings by old names
- New default color scheme
- Blur better reflects what is directly behind, icons included
- One widget Style screen, with a live preview on your wallpaper
- Widget stacks can be added from the widget picker, with more settings
- Tidier popup menu, Edit sheet and settings previews
- Dock background: its own margin and padding, and corners up to a full pill
- Exported backups, icons and the crash log are named Nebula
- Smoother app drawer scrolling

### 0.3.5 (2026-12-14)

The first public release.

Added:
- Search by index: tap a letter to see its apps, hidden and private ones too
- Launcher styles (Labs): an A-Z list or Search by index as your home screen
- Material You across the whole launcher, color presets and any accent color
- Blur behind the dock, folders, drawer, menus and search bar
- Glass for icons, search bars and folders
- One Theme page, with a new color picker
- A new look for Settings, with live previews, reset and Undo
- A dock of up to three rows
- App lock with your fingerprint, face or PIN
- Clock and Calendar widgets, widget stacks and more gesture actions
- An alphabet list for scrolling the app drawer
- Search finds system settings and sets timers and alarms
- Improved onboarding, and your own label font
- Installs beside Supernova, and imports its backup or another launcher's
