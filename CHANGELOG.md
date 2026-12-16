# Changelog

What each Nebula release brings, newest first, grouped by the Supernova
version it is built on: what it added, what it fixed and what it adjusted.

## Unreleased

## 0.3.5 (built on Supernova v0.3.5)

### 0.3.5.1 (2026-12-16)

Added:
- A dock in the app drawer, shared by every tab or one per tab, for apps, folders, shortcuts and widgets
- Support for screen readers: the drawer's letter column and widget stacks can be used with one
- A style for each folder: colors, columns, rows and which way it opens
- Swipe left, swipe right and double tap actions on single icons
- Wallpaper gradients on every surface, in any direction, with vivid ones made from your wallpaper
- Clock styles: where the date sits and how it is written, alignment, font, size, gradient and shadow
- Widget precision: widgets move and resize in parts of a cell
- Arrange the app drawer by drag: into folders, the dock or your own order
- Each search bar has its own Search the web
- Glass as a background for search bars and the folder window

Fixed:
- Calendar widget events open again on Android 14 and later
- A tap on the Clock or Calendar widget's date opens today, not the day the widget was last drawn
- A private app's shortcuts and notifications stay behind its lock
- Widget styles and Clock styles are kept in backups and on a new phone, and go when their widget does
- The flashlight toggle keeps its state when the phone refuses to switch the light
- The home screen takes no touch for the moment it is hidden while the wallpaper is captured for blur
- A crash that repeats can no longer fill the storage with its log

Adjusted:
- Improved settings layout, with previews that fold away
- New default color scheme
- Improved blur to better reflect what's directly behind
- Improved widget settings screen with live preview
- The dock's background has its own margin and padding
- The Lock home screen and Lock app drawer buttons scroll with the settings list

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
