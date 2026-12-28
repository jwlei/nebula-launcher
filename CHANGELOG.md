# Changelog

What each Nebula release brings, newest first: its highlights, then what it
added, fixed and adjusted. A line that answers a reported issue links to it.

### 0.3.6.2 (2026-12-28)

Highlights:
- New animations for apps, the app drawer, folders, menus and search
- Folder icons: many more layouts, also for individual folders
- Home screen icons and folders can be resized like widgets
- Change icon shows an app's icon in all your icon packs at once
- Settings are easier to find, with a search that understands "make icons bigger"

Added:
- New animations to pick from on the Animations settings page
  - App drawer opening: Rows rise, Circle, Card from dock or Slide from side
  - App drawer closing: Drop away, Into the dock or Fade out
  - App opening: Icon to card, Rising card or Neighbours part (nearby icons move)
  - Shrink home screen (switch): it shrinks and darkens as an app opens
  - Returning home: Icons settle in or Rows settle upward
  - Home screen page transitions: Wheel, Columns follow or Swap in place
  - Folder opening: Apps fly out, Unfold or Fan
  - Long-press menu opening: Rows cascade or Unroll
  - Search window opening: Grow from search bar
  - Animate notification dots (switch): a dot grows in and shrinks away
  - Dropped icons and widgets settle into place with an animation
- Folder icons
  - Added more layouts for the small apps inside the icon ([#13](https://github.com/jwlei/nebula-launcher/issues/13))
  - The size of the small apps can be adjusted
  - Background can be turned off
  - Individual folders can have a different icon layout, app size and background
- Icons
  - Change icon page: every icon pack's icon for the app, recently used packs on top ([#18](https://github.com/jwlei/nebula-launcher/issues/18))
  - Transparent, a new choice in Change icon: an invisible icon you can still tap ([#21](https://github.com/jwlei/nebula-launcher/issues/21))
  - Show transparent icons, a switch that marks where they are with a checkerboard ([#20](https://github.com/jwlei/nebula-launcher/issues/20))
  - Icon pack settings: a separate icon pack for the home screen, dock or folder apps
- Home screen icons and folders
  - Resize in their long-press menu: from one grid cell up to the whole page ([#19](https://github.com/jwlei/nebula-launcher/issues/19))
  - Resize offers sizes at a tap: one cell (reset), 2 × 2 or 4 × 4 cells
  - Grid precision, on the Widgets settings page: resize in steps down to 1/8 of a cell
  - Tile background: a background behind a resized icon or folder, set on its Edit page
- App drawer
  - Tab bar setting "Tabs that don't fit": Swipe sideways or Several rows ([#24](https://github.com/jwlei/nebula-launcher/issues/24))
  - Tabs other than All can have a different sort order, A-Z letters and scrollbar than All
  - "New apps go to": the All tab, a tab named New, or a tab you pick
  - A-Z scrollbar: "Fade the other letters' apps" (switch) after you slide along it ([#17](https://github.com/jwlei/nebula-launcher/issues/17))
  - Sort button: Button placement by the tab bar, by the search bar or in it
  - Search by index (letter grid) button: can also be placed right of the search bar
- Search
  - Contacts: buttons that open a chat in WhatsApp, Signal and similar apps ([#27](https://github.com/jwlei/nebula-launcher/issues/27))
  - Contacts: calls in those apps are in the contact's long-press menu
  - App drawer search bar at the bottom: best results at the Top or Bottom of the list
  - Search settings page: Custom labels, so search results can differ from the app drawer
  - Search settings: the larger card for the top result and its shortcuts can be turned off
- New options for the home screen's edit mode
  - Button labels can be turned off ([#11](https://github.com/jwlei/nebula-launcher/issues/11))
  - Buttons can be reordered
  - The edit mode title and Done button can be hidden ([#14](https://github.com/jwlei/nebula-launcher/issues/14))
  - Page numbers show where a page will land while you drag it
- "Remove empty pages" can remove every one: turn off "Keep one empty page" ([#22](https://github.com/jwlei/nebula-launcher/issues/22))
- Home screen double tap also works on empty areas of widgets, including KWGT ([#25](https://github.com/jwlei/nebula-launcher/issues/25))
- Choosing a gesture's action: swipe sideways between Actions, Apps and Shortcuts ([#23](https://github.com/jwlei/nebula-launcher/issues/23))
- Custom labels for the home screen: a different label size, font and shadow there
- Label shadow, on the Icons and labels settings page: color and strength
- Folder gestures: a tap can open the first app, and a double tap can open the folder
- Folders opened by a swipe (tap opens the first app): the icon can show all apps inside
- Long-press menu scroll hint (soft edge, arrow or scrollbar) when the menu must scroll
- Page dots: the home page can be marked with a house icon
- Widgets page in Settings: a list of the widgets on your home screen, to open and style
- Widget pages in Settings: Fine positioning, to move back a widget pushed off its page

Fixed:
- App icons sometimes became tiny until Nebula was restarted ([#12](https://github.com/jwlei/nebula-launcher/issues/12))
- Dock and search bar shadows became dark boxes while the app drawer or feed opened ([#16](https://github.com/jwlei/nebula-launcher/issues/16))
- Home screen search: the cursor was lost when you kept pressing Delete ([#26](https://github.com/jwlei/nebula-launcher/issues/26))
- Home screen pages still slid into place with animations turned off ([#29](https://github.com/jwlei/nebula-launcher/issues/29))
- A quick second swipe between home screen pages sometimes stayed on the same page
- App drawer: the Sort button left an empty row above the apps ([#32](https://github.com/jwlei/nebula-launcher/issues/32))
- Edit mode: the page dots and the plus button for a new page were not centered ([#10](https://github.com/jwlei/nebula-launcher/issues/10))
- Holding the home screen to edit it sometimes turned the page when you let go
- Settings sometimes crashed when the phone was rotated while a page was closing
- Blurred backgrounds were sometimes stretched after leaving an app in landscape
- Changing two app drawer or label settings quickly sometimes undid the first one
- The background flashed when you opened a folder inside another folder
- Home screen: app names were cut off too early on grids with many columns
- Home screen widgets moved up behind the status bar could not be dragged back
- App drawer search bar at the bottom: the first results were cut off at the top
- Dragging an app in the app drawer: the "Home screen" target covered the top row of apps
- Some app and app drawer animations still played with animations turned off
- The Language setting did nothing on phones without a language screen for apps
- Smaller faults in folder icons, the app drawer, search and with screen readers

Adjusted:
- Improved the grid shown while you drag or resize on the home screen ([#30](https://github.com/jwlei/nebula-launcher/issues/30))
  - Dots mark the cell corners across the whole page, brightest near your finger
  - Lines across the whole screen show every place the item can land
  - Dark on a light wallpaper and light on a dark one, so it shows on both ([#31](https://github.com/jwlei/nebula-launcher/issues/31))
  - A frame shows where the item will land, or that it makes a folder or does not fit
  - Widgets and resized icons: guide lines show what they line up with
  - Green lines confirm when a widget has equal space on both sides
- Improved settings search
  - Finds whole phrases and pages, and says why a row is greyed
  - Ignores small words: "hide the dock" finds Show dock
  - Lists a switch before the settings that depend on it
- Settings pages in a new order, so that settings are easier to find
  - Home screen, app drawer, dock and folders: Appearance comes before Layout
  - Custom style (colors and blur for that part alone): now right under Appearance
  - Tab bar page: new, with all settings for the app drawer's tab bar
  - Folders page: settings for the folder icon first, then for the open folder
  - The "Changed settings" list is now on the Backup page
  - Launcher style (a list as home screen, beta) shows only when turned on in Labs
- Even row spacing (rows keep room for two-line labels): now one switch for all screens
- Custom labels (switch) on the App drawer, Folders and Search pages can change it there
- Icons and labels settings page: lists every screen with labels, with a link to each
- Improved automatic backups: each has a picture and a list of what a restore changes
- Improved readability of What's new, which now opens as a full page
- Improved settings previews: smaller, showing what you change, and tap to enlarge
- Improved Animations settings page, now sorted into sections
- Darken and blur behind folders: separate sliders for home screen and app drawer
- App drawer: its animations can be turned off while other animations stay on
- App drawer: recent apps at the top can now fill up to five rows
- "Lock app order" is now "Lock app drawer": tabs, folders and its dock stay put too
- Page overview (all home pages): can be set to always open as a grid or a carousel
- "Large icon" in the home screen long-press menu was replaced by "Resize"
- "Prioritize first icon" is now the folder icon layout "First app larger"
- App opening animation Blink was removed: if you used it, you now get System default
- Recent searches also works with "Keyboard learns from searches" turned off

### 0.3.6.1 (2026-12-24)

Happy holidays, and thank you for using Nebula!

Highlights:
- App drawer: move and rename the All tab, and keep the apps within reach of your thumb
- Opening an app from the app drawer no longer shows the home screen in between
- Import from another launcher brings more of your setup along
- Eleven languages are now fully translated, with the help of AI
- Fixes for borders, blur, live wallpapers and phones with many apps

Added:
- App drawer
  - The All tab can be moved, renamed and given a different icon
  - Position of the apps while they don't fill the drawer: Top or Bottom ([#7](https://github.com/jwlei/nebula-launcher/issues/7))
  - Undo after dropping an app on a folder or on another app
- Open folders: position of the folder name (top or bottom, on the left, middle or right)
- Open folders: page dots when there are more apps than fit
- Dock: Round bottom corners can be turned on or off, at any corner radius
- Widgets and shortcuts list in edit mode: swipe sideways to switch between its tabs ([#9](https://github.com/jwlei/nebula-launcher/issues/9))

Fixed:
- Borders had a gap, a sliver of background or blur outside them at rounded corners ([#5](https://github.com/jwlei/nebula-launcher/issues/5))
- The full-screen search window froze while opening on phones with many apps
- Live wallpapers kept causing New wallpaper notifications or made the screen blink
- Blur showed the wallpaper out of place after turning or unfolding the phone
- The gesture action Jump to page opened the wrong page after pages were moved or removed
- List widgets ignored taps on their rows after you left the page and came back
- Icons kept their old look after Themed icons or dark mode was switched on or off
- Icons of uninstalled apps, deleted folders and removed work profiles were left behind
- Open folders on a phone held sideways cut off their last row or showed too few apps
- Nebula could crash at every start while the phone's storage was full
- Holding an app sometimes opened no menu when a notification came in or an app updated
- Edit mode: the page dots and the plus button were left of the middle ([#10](https://github.com/jwlei/nebula-launcher/issues/10))
- Resetting colors or applying a preset or saved theme left some colors as they were
- The blur settings disappeared while battery saver was on
- Many smaller faults with screen readers, settings, widgets and the feed

Adjusted:
- The app drawer stays behind an app while it opens, and closes once the app is open ([#4](https://github.com/jwlei/nebula-launcher/issues/4))
- Home screen gestures now vibrate when they do something, which can be turned off ([#6](https://github.com/jwlei/nebula-launcher/issues/6))
- Improved import from other launchers, which now also brings
  - Hidden apps
  - Folders inside folders
  - Widgets in the dock
  - The order of home screen pages
- Eleven languages now cover all of Nebula, translated with AI
- App drawer: Swipe between tabs can also be used in the drawer style Horizontal pages
- Search by index, the grid of letters: more letters in a row on wide screens
- Notification badges on folders now also show in the List launcher style
- Settings: rows that fold open show how many options they hold
- Improved Undo bar after removing something: smaller and centered
- Permissions page in Settings: phone and usage access are now listed too

### 0.3.6 (2026-12-23)

Highlights:
- Folders can stay open on the home screen or fill the whole screen when opened
- App drawer: apps can be grouped by letter, and arranged by hand inside folders
- The search window shows your frequent, recent and new apps before you type
- Improved settings: clearer names, a tidier order and a better search
- Improved edit mode and page overview, which show whole home screen pages

Added:
- Open folder widget: a folder that stays open on the home screen ([#2](https://github.com/jwlei/nebula-launcher/issues/2))
- Folder opening style: Full screen, edge to edge
- App drawer
  - Apps can be grouped by letter, each group sorted by most opened, newest or name
  - Apps inside a drawer folder can be reordered by dragging
  - Each tab can remember its scroll position
  - Wallpaper dim: how dark the wallpaper behind the drawer is, from none to black
  - Page dots, in the drawer style Horizontal pages
  - Letter column width: the strip of letters at the edge that you slide a finger along
  - Corners can follow the roundness of the screen's corners while the drawer opens
- App animation Open from icon: apps open out of the icon you tap and close back onto it
- Search
  - Search window tabs with apps to pick before you type: Frequent, Recent and New/Updated
  - A phone number you type can be called or sent a message
  - Contacts can be dragged to the home screen
- Automatic backups can be copied to a folder you pick, and stay if Nebula is removed
- Lock with root: another way for the Lock screen gesture to work, on rooted phones
- Languages: Greek, Japanese and Turkish
- Check for updates in Settings, which opens the latest release on GitHub

Fixed:
- Swipes over some widgets did not open the app drawer or run their gesture ([#3](https://github.com/jwlei/nebula-launcher/issues/3))
- The search window sometimes opened without the keyboard
- The app drawer could not be made fully transparent
- Notification badges in the corner of an icon were cut off in open folders
- Notification badges on folders counted the same app more than once
- Private apps could show in widgets, shortcuts, the feed and the app drawer's dock
- The Private apps list was still open when you came back to it
- Restoring or importing a backup lost the dock, links, work apps and drawer dock widgets
- Text was hard to read on some background colors picked on the Theme page
- A widget's text color tinted the whole widget, not only its text
- Nebula could crash because of another app or a damaged file of app usage
- Search: the calculator got percentages and long decimals wrong
- Search: folders and shortcuts were not found when typed without their accents
- Some search widgets, such as Firefox's, could not be picked to replace the search bar
- App names slightly too wide for their space lost their last letter
- Picking a letter beside an app list could land in the wrong place or leave it lit
- Many smaller faults with widgets, gestures, icons and the feed

Adjusted:
- Settings
  - Improved every page, with clearer names, groups and order
  - Rows that are greyed out now say why
  - Swipe sideways to switch between Settings and Theme
  - Improved search: results grouped by page, small typos forgiven and old names found
  - Widget previews update while you drag a slider or pick a color
  - Wallpaper can now be picked on the Home screen page too
- Improved home screen edit mode, with whole pages in view and all actions in one bar
- Improved overview of home screen pages: a grid, drag to reorder and pinch to open
- Removing a home screen page takes a second tap to confirm
- Improved action picker for gestures: one search finds actions, apps and shortcuts
- Individual widgets can have a Faded blur border
- Search results can be scrolled while the keyboard is open
- Folders inside folders: Back returns to the outer folder
- Restoring a backup: apps still being installed keep their place
- Restoring a backup: apps that had to be skipped are listed by name
- App drawer dock: apps can be added, moved and removed in Settings
- App drawer dock: with One dock per tab, each tab starts with the apps already in it
- Screen readers: pages and folders are announced, and dock icons and widgets can be moved

### 0.3.5.7 (2026-12-21)

Highlights:
- Widgets can be placed exactly where you want them and styled one by one
- The search bar can be placed anywhere on a page, at the size you like
- More control over shadows and the colors of themed icons
- Improved settings previews, which look more like the real thing

Added:
- Shadows, with color and strength, for dock, search bars, drawer dock and long-press menu
- Widgets
  - Fine positioning: move a widget in tiny steps, also past the edge of the grid
  - Widgets look: one style that widgets can share
  - Individual widgets have a style page in Settings
  - Clock line widget: the time and date in one slim row
- Themed icons: added more color choices
- Themed icons: the background plate behind the symbol can be turned off
- Search bar placement: Placed freely, on one page, where it can be moved and resized
- Search window style: Window above the keyboard, which grows upward
- App drawer: hold an app over a tab to move it there
- App drawer: the page transition animation can differ from the home screen's
- Long-press menu of apps on the home screen: Uninstall

Fixed:
- Home screen icons were sometimes left empty
- Widgets were cut off at the top of the home screen
- Search results scrolled over the search field
- Strong shadows were cut off

Adjusted:
- Widget shadows can now fall to any side or corner, or all around
- Improved accuracy of settings previews: home, dock, drawer, folders, widgets and search
- Improved folding of settings previews as you scroll, which is now smoother
- App drawer dock: icons can have swipe and double tap gestures, as on the home screen
- Improved settings pages and the Edit sheet of icons, now simpler and tidier
- Full-screen search: recent apps and searches stay in place while the app list scrolls
- Full-screen search: the app list fades out at its edges
- Simpler search bar placement: Top, Above dock, Bottom or Placed freely

### 0.3.5.6 (2026-12-19)

Highlights:
- Screen readers: menus, gestures and moving items work without swiping or dragging
- Apps can be put in a folder you already have, straight from their menu
- The dock and the dock in the app drawer can be made narrower and slimmer

Added:
- Screen readers
  - The long-press menu is read in full
  - Items can be moved with Move earlier and Move later, without dragging
  - Swipes and other gestures can be run as actions
  - Search result counts, paused apps and notification counts are read aloud
- App drawer: an app's long-press menu can add it to an existing folder

Fixed:
- App drawer: a tab without a dock briefly showed the fade of the previous tab's dock
- Open folders: the arrow to the folder's icon appeared late and did not point at it

Adjusted:
- Dock and drawer dock (in the app drawer): padding below zero, to hug the icons
- Dock: larger side margins, for a much narrower dock
- Drawer dock: side padding can be adjusted
- Choosing apps for a folder: apps in the same drawer tab are listed together
- App drawer: dragging an app to the home screen now takes a short hold at the top
- App drawer: the "Home screen" drop area is shorter and see-through
- App drawer: the tab highlight now moves halfway through a swipe, not at the end
- Accessibility permission text also names the Power menu and screenshot gestures

### 0.3.5.5 (2026-12-18)

Highlights:
- Seven ready-made looks, and your own can be saved, switched between and shared
- Five new widgets, and shadows and theme colors for every widget
- Open folders can darken or blur what is behind them and point at their icon
- Foldables and landscape can have a separate home screen (beta)
- Private apps now ask for your phone's lock however they are opened

Added:
- My themes: save your look, switch between looks, and share or import one as a file
- New widgets
  - Media player: what is playing, with play, previous and next
  - Battery: shown as a ring, a bar or a number
  - At a glance: the date, and your next event, alarm or what is playing
  - Photo frame: one photo, or a few that take turns
  - Screen time: today's time in apps, and the apps it went to
- Widget style: text shadow, background shadow and colors that follow the theme
- Folders
  - The background behind an open folder can be darkened and blurred
  - Folder opening position: on the folder's row or one row away
  - An arrow from the open folder to its icon can be turned on
- "Same look as": the dock, folders or another part can follow the look of a different one
- List launcher widget: the A-Z app list on any home screen, movable and resizable
- Screen layouts (beta, in Labs): separate home screens for unfolded and landscape
- Colors of the Settings pages: Follow the theme, Default, Black in dark mode or System
- Settings reopen on the page where you left off
- Changed settings: a list of every setting that differs from its default
- Search
  - Apps are found when you leave out accents, so "musica" finds Música
  - Chinese and Japanese app names are found by how they sound
  - Web addresses can be opened in their app
  - Results can be picked with the arrow keys of a keyboard
- Undo after a preset, theme or reset, and in the lists of private and hidden apps
- Private apps: Add to home and App info in their long-press menu, once unlocked
- Norwegian (Bokmål) translation

Fixed:
- Nebula crashed on Android 9
- Settings could not be read on Android 9 with a dark preset
- Private apps opened without the lock from search, widgets or links
- Panels, glass icons, switches and dialogs were hard to read in some looks
- Status bar icons and app labels stayed light on a pale wallpaper
- First-time setup did not continue where it stopped if it was interrupted
- Open folders could run off the screen or show apps that were gone
- Search results jumped or were out of date while typing
- Drawer dock (the dock in the app drawer): widgets were lost when Nebula started
- Widget stacks ignored swipes
- Dragged icons did not always land where they were dropped
- Backups from a newer version of Nebula could not be restored
- Many faults with screen readers and right-to-left languages

Adjusted:
- Improved presets (ready-made looks): now seven, each shown as a small home screen
- Improved automatic backups: one before every big change, saying why it was taken
- Improved widget picker: each widget is shown as it really looks
- Improved Settings search: finds single words, synonyms and parts that are turned off
- New installs start with the Nebula preset and your phone's accent color
- First-time setup now begins with picking a preset
- "Reset to default" now brings back a new install's home screen, not an empty one
- Material presets take their colors from your wallpaper
- Search works the same from every bar and gesture, with one setting for web search
- Locking the home screen layout no longer locks the app drawer too
- Edit mode: an outline shows where the home screen page ends
- Small buttons are easier to hit
- Animation settings are now on a page called Animations
- Built so that F-Droid, the app store for open-source apps, can verify and offer Nebula

### 0.3.5.3 (2026-12-18)

Highlights:
- Seven ready-made looks, and your own can be saved, switched between and shared
- Five new widgets, and shadows and theme colors for every widget
- Open folders can darken or blur what is behind them and point at their icon
- Foldables and landscape can have a separate home screen (beta)
- Private apps now ask for your phone's lock however they are opened

Added:
- My themes: save your look, switch between looks, and share or import one as a file
- New widgets
  - Media player: what is playing, with play, previous and next
  - Battery: shown as a ring, a bar or a number
  - At a glance: the date, and your next event, alarm or what is playing
  - Photo frame: one photo, or a few that take turns
  - Screen time: today's time in apps, and the apps it went to
- Widget style: text shadow, background shadow and colors that follow the theme
- Folders
  - The background behind an open folder can be darkened and blurred
  - Folder opening position: on the folder's row or one row away
  - An arrow from the open folder to its icon can be turned on
- "Same look as": the dock, folders or another part can follow the look of a different one
- List launcher widget: the A-Z app list on any home screen, movable and resizable
- Screen layouts (beta, in Labs): separate home screens for unfolded and landscape
- Colors of the Settings pages: Follow the theme, Default, Black in dark mode or System
- Settings reopen on the page where you left off
- Changed settings: a list of every setting that differs from its default
- Search
  - Apps are found when you leave out accents, so "musica" finds Música
  - Chinese and Japanese app names are found by how they sound
  - Web addresses can be opened in their app
  - Results can be picked with the arrow keys of a keyboard
- Undo after a preset, theme or reset, and in the lists of private and hidden apps
- Private apps: Add to home and App info in their long-press menu, once unlocked
- Norwegian (Bokmål) translation

Fixed:
- Nebula crashed on Android 9
- Settings could not be read on Android 9 with a dark preset
- Private apps opened without the lock from search, widgets or links
- Panels, glass icons, switches and dialogs were hard to read in some looks
- Status bar icons and app labels stayed light on a pale wallpaper
- First-time setup did not continue where it stopped if it was interrupted
- Open folders could run off the screen or show apps that were gone
- Search results jumped or were out of date while typing
- Drawer dock (the dock in the app drawer): widgets were lost when Nebula started
- Widget stacks ignored swipes
- Dragged icons did not always land where they were dropped
- Backups from a newer version of Nebula could not be restored
- Many faults with screen readers and right-to-left languages

Adjusted:
- Improved presets (ready-made looks): now seven, each shown as a small home screen
- Improved automatic backups: one before every big change, saying why it was taken
- Improved widget picker: each widget is shown as it really looks
- Improved Settings search: finds single words, synonyms and parts that are turned off
- New installs start with the Nebula preset and your phone's accent color
- First-time setup now begins with picking a preset
- "Reset to default" now brings back a new install's home screen, not an empty one
- Material presets take their colors from your wallpaper
- Search works the same from every bar and gesture, with one setting for web search
- Locking the home screen layout no longer locks the app drawer too
- Edit mode: an outline shows where the home screen page ends
- Small buttons are easier to hit
- Animation settings are now on a page called Animations

### 0.3.5.2 (2026-12-16)

Highlights:
- The app drawer can have a dock, and its apps can be put in any order you like
- Individual folders can have a different look, and every widget can be styled
- Gradients made from your wallpaper can color most parts of the launcher
- Settings are better grouped and easier to search

Added:
- Drawer dock: a dock in the app drawer, for apps, folders, shortcuts and widgets
- App drawer custom order: arrange the apps by dragging, with Undo
- Folders
  - Individual folders can have different colors, columns, rows and way of opening
  - Folder opening position: on the row above or below, or centered on the screen
  - Live preview while editing a folder
- Widgets
  - Widget scale: the content of any widget can be made larger or smaller
  - Widget precision: move and resize in steps smaller than a grid cell
  - Clock style: date position and format, font, size, gradient and shadow
- Gestures on individual icons: Swipe left, Swipe right and Double tap
- Colors
  - Wallpaper gradients for the dock, app drawer, folders, menus and search window
  - Vivid gradients made from your wallpaper, in the color picker
- Web search can be turned on or off for individual search bars
- "Lock home" and "Lock drawer" buttons at the top of Settings, to keep apps in place
- Settings previews can be folded to a strip, or fold by themselves as you scroll
- Fonts: a font file of yours can be used everywhere a font can be picked
- Changing an icon: icon pack icons are shown beside their names
- Screen readers: the app drawer's letter column and widget stacks can be used

Fixed:
- Calendar widget: events did not open on Android 14 and later
- Clock and Calendar widgets: tapping the date could open an earlier day
- Private apps: shortcuts and notifications showed without unlocking
- Private apps were listed under Hidden apps and Badged apps
- Backups did not include widget styles and Clock styles
- Gradients picked for only dark or light mode did not show in that mode
- Clock widget: the shadow was missing at some sizes
- Widget style: the blur lagged behind its slider
- Settings: some titles were cut off
- Settings: menus took the color picked for the long-press menu
- Flashlight gesture: if the light could not turn on, the next try did nothing
- Taps reached the home screen while it was hidden for a moment to update the blur
- A crash that kept repeating could fill the phone's storage with its log

Adjusted:
- Improved Settings layout: related settings are together and named alike
- Improved Settings search: finds options inside dialogs, and settings by old names
- Improved blur: closer to what is directly behind, icons included
- Improved widget settings: one Style screen, with a live preview on your wallpaper
- Improved look of the long-press menu, the Edit sheet and settings previews
- Widget stacks (several widgets in one spot) can be added from the widget picker
- Widget stacks: added settings for swiping, dots, background and turning by itself
- Search bars and folders: glass is now picked with the background color
- Dock background: margin and padding can be set apart from the icons
- Dock background: corners can be rounded all the way to a pill shape
- New default colors for dialogs, menus, the app drawer, folders and dock
- Exported backups, icons and the crash log now have Nebula in their file names
- Smoother scrolling in the app drawer

### 0.3.5 (2026-12-14)

The first public release.

Highlights:
- Find apps by their first letter, in the app drawer or right on the home screen
- Colors from your wallpaper, blur and glass across the whole launcher
- Private apps stay behind your fingerprint, face or PIN
- Settings show a live preview of what you change, with Undo

Added:
- Search by index, in the app drawer: tap a letter to see the apps that start with it
- Search by index can also show hidden and private apps
- Launcher styles (beta, in Labs): an A-Z list or Search by index as your home screen
- Colors and looks
  - Theme page: the colors of the whole launcher in one place
  - Material You: your phone's colors across the whole launcher
  - Color presets: ready-made looks to start from
  - Accent color: any color you like, from a new color picker
  - Blur behind the dock, folders, app drawer, menus and search bar
  - Glass background for icons, search bars and folders
  - App labels can use a font file of yours
- Settings have a new look, with live previews, reset and Undo
- Dock rows: up to three
- Private apps: lock apps with your fingerprint, face or PIN
- New widgets: Clock and Calendar
- Widget stacks: several widgets in one spot, which you swipe between
- Gestures: added more actions, for the flashlight, screenshots, camera and media
- Alphabet list: slide along the letters to scroll the app drawer
- Search finds your phone's settings, and sets timers and alarms
- Improved first-time setup, with previews of the looks you can pick
- Nebula can be installed beside Supernova
- Import a backup from Supernova or another launcher
