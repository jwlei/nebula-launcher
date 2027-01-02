# Changelog

What is new in each release of Nebula Launcher, newest first. Changes are
sorted by where in the app you will notice them. Tap an older release to open
its list. A number such as #13 links to the request or bug report behind a change.

### 0.5.0.1 (2026-12-31)

#### Gestures and menus

- Fixed: The long-press menu is now only as wide as its longest row ([#53](https://github.com/jwlei/nebula-launcher/issues/53), [#59](https://github.com/jwlei/nebula-launcher/issues/59))

### 0.5.0 (2026-12-31)

<details>
<summary>Show what was new</summary>

#### To do after updating

- Android resets Nebula's permissions with this update. Follow the Finish updating page to restore them. Your layout and settings are kept.
- Add Nebula's widgets and shortcuts again if you use them in another launcher

#### Home screen

- You can now arrange the search bar, icons and dock by dragging them in a list
- You can now set the space between the search bar, dock and icons
- You can now pick a wallpaper from your photo albums
- You can now let items overlap in the docks too
- You can now darken only the top or only the bottom edge of the screen ([#36](https://github.com/jwlei/nebula-launcher/issues/36))
- Improved automatic relock: the home screen also locks when you leave Nebula without opening an app ([#42](https://github.com/jwlei/nebula-launcher/issues/42))
- Improved Lock home: other apps can't add widgets while it is on
- Renamed Lock layout to Lock home
- Fixed: The page turned even if you swiped the other way before letting go
- Fixed: A page could stay blank after you pressed Home
- Fixed: Icons could be out of line with the grid after you changed its size
- Fixed: Nebula could crash while the phone was very busy

#### Dock

- You can now add widgets to the dock ([#48](https://github.com/jwlei/nebula-launcher/issues/48))
- Added Expandable dock: swipe up on the dock to see up to five rows of apps ([#37](https://github.com/jwlei/nebula-launcher/issues/37), [#47](https://github.com/jwlei/nebula-launcher/issues/47))
- You can now set the space between the dock's rows ([#46](https://github.com/jwlei/nebula-launcher/issues/46))
- You can now hold an empty spot in the dock to open its settings
- Changed the dock's size to one slider for width and one for height
- Fixed: Show dock in Settings now brings back a dock hidden by a gesture

#### App drawer

- You can now drag apps to any place on the app drawer's pages ([#33](https://github.com/jwlei/nebula-launcher/issues/33))
- You can now add shortcuts and websites to the app drawer ([#34](https://github.com/jwlei/nebula-launcher/issues/34))
- You can now use smart folders as tabs in the app drawer
- You can now arrange the search bar, tab bar, apps and dock by dragging them in a list
- You can now return to the app drawer with Home after opening an app from it
- You can now mark the open tab with a line, a dot or an outline
- You can now set the space around the search bar and tab bar ([#49](https://github.com/jwlei/nebula-launcher/issues/49))
- Added Favorites row: your pinned apps, followed by recent apps
- Added a dot on newly installed apps, shown with notification badges on
- Added automatic relock of the app drawer when you leave Nebula or the screen turns off ([#42](https://github.com/jwlei/nebula-launcher/issues/42))
- Renamed Lock app drawer to Lock drawer
- Renamed Smart folders to Smart folders and tabs
- Fixed: Centered tabs stood a little to one side ([#35](https://github.com/jwlei/nebula-launcher/issues/35))

#### Folders

- You can now choose if an open folder scrolls or turns pages, up and down or sideways ([#41](https://github.com/jwlei/nebula-launcher/issues/41))
- Added signs that a folder has more apps: a soft edge, an arrow, a scrollbar or dots
- Changed the folder icon settings to one page that saves as you go
- Fixed: Folders set to stay open now stay open when you press Home in an app
- Fixed: Folders with a set number of rows could show a piece of the next row ([#40](https://github.com/jwlei/nebula-launcher/issues/40))

#### Widgets

- Improved widget stacks: a shorter swipe shows the next widget
- Improved the Open folder widget: it has the same settings as other folders
- Removed Content blur, which blurred the widget itself
- Fixed: Widgets behind the status bar were cut off when the app drawer opened
- Fixed: Widgets added from inside another app now arrive on the home screen
- Fixed: The Media player's buttons now work with more music apps

#### Search

- You can now search any website from Nebula
- You can now darken or blur the home screen behind the search window
- You can now set the width and height of each search bar
- Added a Google Lens button for the search bar

#### Gestures and menus

- You can now show or hide more rows in the long-press menu, such as App info and Share app ([#42](https://github.com/jwlei/nebula-launcher/issues/42))
- You can now put an app's shortcuts at the top or bottom of its long-press menu ([#51](https://github.com/jwlei/nebula-launcher/issues/51))
- You can now see all of an app's shortcuts in its menu
- You can now run your Swipe right action with the feed on, by swiping right twice
- Added notifications to a folder's menu ([#39](https://github.com/jwlei/nebula-launcher/issues/39))
- Changed the long-press menu to leave out the Widgets row. Turn the row on with Long-press menu → Long-press menu items.
- Moved New folder to Add to in the long-press menu
- Fixed: Several icons in the long-press menu were the same plus sign

#### Look and animations

- You can now blur the wallpaper without the accessibility permission
- Added a message when blur can't work ([#44](https://github.com/jwlei/nebula-launcher/issues/44))
- Fixed: Status bar icons could keep colors from your previous wallpaper

#### Settings and backups

- You can now reset one setting from the list of changed settings
- Improved previews: they mark the size or space you are changing
- Changed Settings to have smaller titles, with Settings and Theme as tabs at the top
- Fixed: A setting changed just before you closed Settings could be lost
- Fixed: Restoring a backup could open the first setup again
- Fixed: Widgets could lose their look when you restored a backup

#### Languages and accessibility

- You can now move widgets into the dock and apps on the drawer's pages with a screen reader
- Added new languages: Czech, Hungarian, Dutch and Traditional Chinese
- Improved Japanese: lines break between phrases, and search finds apps by kana, kanji reading or romaji
- Fixed: Longer texts were cut off in some languages and with large text ([#38](https://github.com/jwlei/nebula-launcher/issues/38))

#### Other

- Reduced battery use while you are in other apps

</details>

### 0.3.6.2 (2026-12-28)

<details>
<summary>Show what was new</summary>

#### Home screen

- You can now resize icons and folders ([#19](https://github.com/jwlei/nebula-launcher/issues/19))
- You can now give a resized icon or folder a background
- You can now reorder the buttons in edit mode, and hide their names, the title and Done ([#11](https://github.com/jwlei/nebula-launcher/issues/11), [#14](https://github.com/jwlei/nebula-launcher/issues/14))
- You can now let Nebula remove all empty pages. Before, one was always kept. ([#22](https://github.com/jwlei/nebula-launcher/issues/22))
- Added a house icon for the home page among the page dots
- Improved dragging and resizing: dots, lines and a frame show every free place ([#30](https://github.com/jwlei/nebula-launcher/issues/30), [#31](https://github.com/jwlei/nebula-launcher/issues/31))
- Fixed: Pages slid into place even with animations turned off ([#29](https://github.com/jwlei/nebula-launcher/issues/29))
- Fixed: A quick second swipe sometimes did not turn the page
- Fixed: The page dots and plus button in edit mode are now centered ([#10](https://github.com/jwlei/nebula-launcher/issues/10))
- Fixed: App names were cut off too early on grids with many columns

#### Dock

- Fixed: The shadows of the dock and search bar could turn into dark boxes ([#16](https://github.com/jwlei/nebula-launcher/issues/16))

#### App drawer

- You can now show the app drawer's tabs in several rows ([#24](https://github.com/jwlei/nebula-launcher/issues/24))
- You can now use different settings for the All tab and your own tabs
- You can now choose which tab new apps go to
- You can now fade the apps under other letters while you slide along the alphabet ([#17](https://github.com/jwlei/nebula-launcher/issues/17))
- You can now move the Sort and Search by index buttons beside the tab bar or search bar
- Increased the limit for recent apps to five rows
- Improved Lock app drawer: it also keeps tabs, folders and the drawer's dock in place
- Renamed Lock app order to Lock app drawer
- Fixed: The Sort button left an empty row above the apps ([#32](https://github.com/jwlei/nebula-launcher/issues/32))
- Fixed: The first search results were cut off with the search bar at the bottom
- Fixed: The Home screen target covered the top row while you dragged an app

#### Folders

- You can now tap a folder to open its first app, and double tap to open the folder
- You can now set the size of the apps in a folder's icon and turn off its background
- You can now set the darkness and blur behind folders separately for the home screen and app drawer
- Added more layouts for folder icons, for all folders or just one ([#13](https://github.com/jwlei/nebula-launcher/issues/13))
- Fixed: The background flashed when you opened a folder inside another folder

#### Widgets

- Added a list of your widgets in Settings, where you can change how each one looks
- Fixed: A widget moved behind the status bar can now be dragged back

#### Search

- You can now message contacts from search in WhatsApp, Signal and similar apps ([#27](https://github.com/jwlei/nebula-launcher/issues/27))
- You can now turn off the large card for the top result
- You can now have the best results at the bottom, near your thumb
- Improved recent searches: they also work when Keyboard learns from searches is off
- Fixed: The cursor disappeared when you kept pressing Delete in the home screen's search ([#26](https://github.com/jwlei/nebula-launcher/issues/26))

#### Gestures and menus

- Added signs that a menu has more: a soft edge, an arrow or a scrollbar
- Improved double tap: it also works on empty parts of widgets, KWGT widgets too ([#25](https://github.com/jwlei/nebula-launcher/issues/25))
- Improved picking a gesture's action: swipe between actions, apps and shortcuts ([#23](https://github.com/jwlei/nebula-launcher/issues/23))
- Fixed: Holding the home screen to edit it sometimes turned the page

#### Look and animations

- You can now choose how apps, the app drawer, folders, menus and search open and close
- You can now compare an app's icon in all your icon packs ([#18](https://github.com/jwlei/nebula-launcher/issues/18))
- You can now use another icon pack for the home screen, dock and folders
- You can now set the size, font and shadow of app names on the home screen
- You can now turn off animations in the app drawer alone
- Added invisible icons: pick Transparent in Change icon ([#20](https://github.com/jwlei/nebula-launcher/issues/20), [#21](https://github.com/jwlei/nebula-launcher/issues/21))
- Removed the app opening animation Blink
- Fixed: App icons sometimes became tiny until Nebula was restarted ([#12](https://github.com/jwlei/nebula-launcher/issues/12))
- Fixed: Some animations played even when they were turned off
- Fixed: Blurred backgrounds were sometimes stretched after you left an app in landscape

#### Settings and backups

- You can now search settings in your own words, such as "make icons bigger"
- Added a picture of the home screen and a list of changes to each automatic backup
- Changed the order of settings: looks come before layout
- Changed the settings previews to be smaller. Tap one to enlarge it.
- Changed What's new to a full page
- Moved all tab bar settings to one page, and all animation settings to another
- Fixed: Settings sometimes crashed when you rotated the phone
- Fixed: Changing two settings quickly sometimes undid the first one
- Fixed: The Language setting did nothing on some phones

</details>

### 0.3.6.1 (2026-12-24)

<details>
<summary>Show what was new</summary>

Happy holidays, and thank you for using Nebula!

#### Home screen

- You can now swipe between widgets and shortcuts in edit mode's list ([#9](https://github.com/jwlei/nebula-launcher/issues/9))
- Fixed: The page dots and plus button in edit mode were left of the middle ([#10](https://github.com/jwlei/nebula-launcher/issues/10))

#### Dock

- You can now choose if the dock's lower corners are round

#### App drawer

- You can now place a tab's apps at the bottom of the screen when there are only a few ([#7](https://github.com/jwlei/nebula-launcher/issues/7))
- You can now move and rename the All tab, or change its icon
- Added Undo for apps dropped on a folder or another app
- Improved app opening: the home screen no longer shows in between ([#4](https://github.com/jwlei/nebula-launcher/issues/4))

#### Folders

- You can now choose where an open folder's name stands
- Added page dots to open folders with more apps than fit
- Fixed: Open folders cut off the last row or showed too few apps in landscape

#### Widgets

- Fixed: Lists in widgets stopped reacting to taps after you went to another page and back

#### Search

- Increased the letters on each row of Search by index on wide screens
- Fixed: The full screen search froze as it opened on phones with many apps

#### Gestures and menus

- Added haptic feedback for home screen gestures ([#6](https://github.com/jwlei/nebula-launcher/issues/6))
- Fixed: A gesture could open the wrong page after pages were moved
- Fixed: Holding an app sometimes opened no menu

#### Look and animations

- Fixed: Borders had a gap at rounded corners ([#5](https://github.com/jwlei/nebula-launcher/issues/5))
- Fixed: Live wallpapers kept sending notifications or made the screen blink
- Fixed: Blur was out of place after you turned or unfolded the phone
- Fixed: Icons kept their old look after you switched themed icons or dark mode

#### Settings and backups

- Improved importing from another launcher: hidden apps, nested folders, dock widgets and page order come too
- Fixed: Nebula could crash at every start when the phone's storage was full
- Fixed: Resetting colors or choosing a saved theme left some colors as they were

#### Languages and accessibility

- Added full translations in eleven languages, made with the help of AI
- Fixed: Many smaller faults with screen readers

</details>

### 0.3.6 (2026-12-23)

<details>
<summary>Show what was new</summary>

#### Home screen

- You can now drag pages into another order in the page overview
- You can now pinch the home screen to open the page overview
- Changed edit mode to show whole pages
- Changed removing a page to take a second tap to confirm
- Fixed: Swiping over some widgets did not open the app drawer or run your gesture ([#3](https://github.com/jwlei/nebula-launcher/issues/3))

#### App drawer

- You can now group apps by letter
- You can now arrange apps inside a drawer folder
- You can now let each tab remember how far you had scrolled
- You can now set how dark the wallpaper gets behind the app drawer
- You can now add, move and remove the drawer dock's apps in Settings
- Fixed: The app drawer can now be made fully see-through
- Fixed: Picking a letter at the side could take you to the wrong place

#### Folders

- You can now let an open folder fill the screen
- Changed Back in a folder inside another folder to return to the outer one

#### Widgets

- Added Open folder: a widget that keeps a folder open on the home screen ([#2](https://github.com/jwlei/nebula-launcher/issues/2))
- Added soft edges for widgets with a blurred background
- Fixed: Changing a widget's text color colored the whole widget
- Fixed: Firefox's and some other search widgets can now replace Nebula's search bar

#### Search

- You can now call or text a number you type in search
- You can now drag a contact from search to the home screen
- You can now scroll the results with the keyboard open
- Added tabs with frequent, recent, new and updated apps to the search window
- Fixed: The search window sometimes opened without the keyboard
- Fixed: The calculator got percentages and long decimals wrong
- Fixed: Folders and shortcuts were not found without their accents

#### Gestures and menus

- You can now search actions, apps and shortcuts together when you pick a gesture's action
- Added locking the screen with root as a gesture action

#### Look and animations

- Added new app opening animation: Open from icon
- Fixed: Text was hard to read on some background colors
- Fixed: Slightly long app names lost their last letter
- Fixed: The number on a folder's notification badge could be too high

#### Settings and backups

- You can now keep copies of your automatic backups in a folder you pick
- Added Check for updates, which opens the latest release on GitHub
- Added a reason to gray settings that can't be used
- Improved settings search: small typing mistakes are forgiven
- Improved the names, groups and order of settings
- Improved restoring a backup: you see which apps were skipped, and apps still installing keep their place
- Fixed: Restoring or importing a backup lost the dock, web links and work apps

#### Privacy

- Fixed: Private apps could show up in widgets, shortcuts and the drawer's dock
- Fixed: The list of private apps was still open when you came back to it

#### Languages and accessibility

- You can now move dock icons and widgets with a screen reader
- Added new languages: Greek, Japanese and Turkish
- Improved screen readers: they say which page or folder you are in

</details>

### 0.3.5.7 (2026-12-21)

<details>
<summary>Show what was new</summary>

#### Home screen

- You can now place and resize the search bar like a widget
- You can now uninstall an app from the home screen
- Fixed: Icons on the home screen were sometimes empty

#### App drawer

- You can now drag an app to another tab
- You can now choose the app drawer's own page animation
- You can now use swipes and a double tap on icons in the drawer's dock

#### Widgets

- You can now move a widget in tiny steps, even a little past the edge of the grid
- You can now share one style between several widgets
- Added new widget: Clock line
- Fixed: Widgets at the top of the home screen were cut off

#### Search

- You can now open the search window right above the keyboard
- Improved full screen search: recent apps and searches stay in place while you scroll
- Fixed: Search results slid over the search field

#### Look and animations

- You can now pick more colors for themed icons, or remove the circle behind the symbol
- Added shadows for the dock, search bars and long-press menu
- Fixed: Strong shadows were cut off

#### Settings and backups

- Improved previews: they match your phone more closely
- Improved the settings pages and the icon edit page: they have less on them

</details>

### 0.3.5.6 (2026-12-19)

<details>
<summary>Show what was new</summary>

#### Dock

- You can now make both docks narrower and fit them closer around their icons

#### App drawer

- Changed dragging an app to the home screen to need a short hold at the top of the drawer
- Fixed: The drawer's dock could stay for a moment on a tab without one

#### Folders

- You can now add an app to a folder from its menu
- Improved choosing apps for a folder: apps from the same drawer tab are listed together
- Fixed: The arrow from an open folder appeared late and missed the folder's icon

#### Languages and accessibility

- You can now open menus, run gestures and move items with a screen reader
- Added the number of search results and notifications to what a screen reader says

</details>

### 0.3.5.5 (2026-12-18)

<details>
<summary>Show what was new</summary>

This release has the same features and fixes as 0.3.5.3, below.

#### Other

- Added support for F-Droid, the app store for open-source apps

</details>

### 0.3.5.3 (2026-12-18)

<details>
<summary>Show what was new</summary>

#### Home screen

- Added Screen layouts (beta): a separate home screen when a foldable is unfolded, and one for landscape
- Added a line that shows where a page ends in edit mode
- Fixed: Icons did not always land where you dropped them

#### Folders

- You can now darken or blur what is behind an open folder
- Added an arrow from an open folder to its icon
- Fixed: Open folders could run off the screen
- Fixed: Open folders could show apps you had removed

#### Widgets

- You can now give widgets shadows and your theme's colors
- Added new widgets: Media player, Battery, At a glance, Photo frame, Screen time and List launcher
- Improved the widget list: each widget is shown as it really looks
- Fixed: Widgets in the drawer's dock disappeared when Nebula started
- Fixed: Widget stacks did not react to swipes

#### Search

- You can now find apps without typing accents
- You can now find Chinese and Japanese app names by how they sound
- You can now open web addresses from search
- Fixed: Results jumped or were out of date while you typed

#### Look and animations

- You can now save your look as a theme and share it as a file
- You can now give one part the look of another with Same look as
- Changed the seven presets to be shown as small home screens
- Changed the Material presets to take their colors from your wallpaper
- Fixed: Text, switches and icons were hard to read in some looks

#### Settings and backups

- You can now undo a preset, a theme or a reset
- Added Changed settings: a list of every setting that is different from a new install
- Improved automatic backups: one is made before every big change, with the reason noted
- Changed Settings to open on the page you used last
- Fixed: Nebula could crash on Android 9
- Fixed: The first setup started over if it was interrupted
- Fixed: Backups from a newer version of Nebula can now be restored

#### Privacy

- Fixed: Private apps could be opened without unlocking from search, widgets or links

#### Languages and accessibility

- Added new language: Norwegian (Bokmål)
- Fixed: Many faults with screen readers and right-to-left languages

</details>

### 0.3.5.2 (2026-12-16)

<details>
<summary>Show what was new</summary>

#### Home screen

- Added Lock home: keeps everything on the home screen in place

#### Dock

- You can now set the size of the dock's background and round it to a pill

#### App drawer

- You can now drag apps into your own order
- Added Drawer dock: a dock inside the app drawer
- Added Undo for apps dragged in the app drawer
- Added Lock drawer: keeps the apps in the app drawer in place
- Improved scrolling in the app drawer

#### Folders

- You can now give each folder its own colors, columns and rows

#### Widgets

- You can now make what is inside a widget larger or smaller
- You can now move and resize widgets in finer steps
- You can now style the clock's date, font, size, gradient and shadow
- You can now add a widget stack from the widget list, and let it turn by itself
- Fixed: Events in the Calendar widget did not open on Android 14 and newer
- Fixed: Tapping the date in the Calendar widget could open an earlier day

#### Search

- You can now turn web search on or off for each search bar

#### Gestures and menus

- You can now give each icon an action for Swipe left, Swipe right and Double tap
- Fixed: If the flashlight could not turn on, the next try did nothing

#### Look and animations

- You can now use your own font file wherever a font can be picked
- Added gradients from your wallpaper for the dock, app drawer, folders, menus and search
- Improved blur: it shows what is really behind it, icons included
- Fixed: Gradients picked for only dark or light mode did not show in that mode

#### Settings and backups

- You can now fold away a settings preview
- Improved the order of settings and the settings search
- Fixed: Backups did not include the style of your widgets and clock
- Fixed: A crash that kept repeating could fill the phone's storage

#### Privacy

- Fixed: Private apps showed their shortcuts and notifications without being unlocked

</details>

### 0.3.5 (2026-12-14)

<details>
<summary>Show what was new</summary>

The first public release.

#### Home screen

- Added Launcher styles (beta): a list from A to Z or a grid of letters as the home screen

#### Dock

- You can now have up to three rows in the dock

#### App drawer

- You can now slide along the alphabet to scroll through your apps
- Added Search by index: tap a letter to see the apps that start with it

#### Widgets

- Added new widgets: Clock and Calendar
- Added widget stacks: several widgets in one spot that you swipe between

#### Search

- You can now find phone settings and set timers and alarms from search

#### Gestures and menus

- Added new gesture actions: flashlight, camera, music and screenshot

#### Look and animations

- You can now pick an accent color and use your own font for app names
- Added Material You: your phone's own colors in the whole launcher
- Added presets: looks to start from
- Added blur and glass for the dock, folders, app drawer, menus and search bar

#### Settings and backups

- You can now import a backup from Supernova or another launcher
- Added previews to Settings, with undo and reset
- Improved the first setup: it shows each look before you pick it

#### Privacy

- Added private apps: lock apps behind your fingerprint, face or PIN

</details>
