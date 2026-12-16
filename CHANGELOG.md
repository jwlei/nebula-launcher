# Changelog

What each Nebula release brings, newest first, grouped by the Supernova
version it is built on: what it added, what it fixed and what it adjusted.

## Unreleased

## 0.3.5 (built on Supernova v0.3.5)

### 0.3.5.3 (2026-12-16)

Added:
- Five new widgets, each set from its own Style screen: Media player, Battery, At a glance, Photo frame and Screen time
- My themes: save your look under a name, switch between themes, update one to your current look, share it or bring one in from a file
- Screen layouts (beta, in Labs): the unfolded screen and landscape each get a home screen of their own
- Norwegian (Bokmål): every text in the app, and a Norwegian store listing
- A folder's own border color, for both light and dark mode, or copied from another surface's border
- Undo after a preset, a theme or Reset all colors
- Changed settings: every setting you have changed from its default, in one list
- Search offers to open a web address in the installed app that handles it
- Search finds Chinese and Japanese app names by their pinyin or romaji (Android 10 and later)
- Arrow keys and a D-pad move through search results, and Enter opens the one in focus
- The Media widget resumes the app that last played, and shows a progress bar
- A +n button in the drawer dock lists the entries its columns can't show
- Private apps show a padlock while unlocked, and the Private apps card has Lock now
- The page overview shows a live thumbnail of every page
- One-time tips for the swipe up, swipe down and feed gestures
- Saving a theme under a name that is taken warns before it replaces it

Fixed:
- Private apps lock again when the screen turns off or you leave Nebula, and App info and widget settings stay behind the lock
- Widgets in the drawer dock are no longer removed at start-up
- Drawer dock entries that don't fit its columns are kept, not lost
- A theme or backup made by a newer version no longer loses the themes this version can read, and an unreadable themes file is kept aside
- Moving a slider with TalkBack or the keyboard is saved once it rests
- Folders keep their border color in dark mode and under Material You
- Event times in the Calendar and At a glance widgets and alarm times in search follow the language picked in Nebula
- The At a glance, Photo frame and Screen time widgets change over at your local midnight and on their own schedule each
- Calendar events show on the right day in every time zone, and At a glance says Tomorrow for tomorrow's
- Restoring a large backup or many themes is bounded, and a broken one stops cleanly
- Search results no longer jump while slow results arrive, and a fast typist no longer sees stale ones
- Dragging in the drawer's custom order follows the right app after the list changes
- Uninstalled apps are removed from every screen layout, and the dock regrids on every screen
- Hex colors, percentages and the color picker's pending pick survive a screen rotation
- Only Nebula itself can ask the home screen to change the wallpaper or add a feed widget

Adjusted:
- Screen readers announce the app drawer, search, feed, folders and edit mode as they open
- Badge counts are read out on home and dock icons, and play and pause buttons say which they are
- The color picker's hue bar and color square can be used with a screen reader
- Right-to-left languages: the feed slides in from the right and the letter column keeps clear of the list
- The widget list, icon picker and onboarding fit small phones, landscape and tablets
- Label shadows scale with the screen, and appear by themselves for light labels on a light wallpaper
- Animations share one set of speeds, and have their own settings page
- My themes and the first run's Pick a theme show each look large, in a carousel to swipe through
- The Widgets sheets and icon picker share one header and search field
- Nebula's own widgets take the system's colors when placed in another launcher
- Languages still being translated are marked partial in the language picker
- Undo bars sit above the settings tabs
- Unused cached icons are cleared after 30 days
- The README and store listing name the launchers a backup can be imported from: Supernova, Nova Launcher, Lawnchair and Smart Launcher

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
