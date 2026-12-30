# Changelog

What is new in each release of Nebula Launcher, newest first. Changes are
sorted by where in the app you will notice them. Tap an older release to open
its list. A number such as #13 links to the request or bug report behind a change.

### 0.3.6.2 (2026-12-28)

#### Home screen

- **New: Resize icons and folders.** Hold an app or folder and tap Resize to make it larger, from one cell of the grid up to the whole page. You can also give it a background, called Tile background, on its Edit page ([#19](https://github.com/jwlei/nebula-launcher/issues/19)).
- **New: Make edit mode simpler.** Edit mode is what you see when you hold an empty spot. You can change the order of its buttons, and hide their names, the title and the Done button ([#11](https://github.com/jwlei/nebula-launcher/issues/11), [#14](https://github.com/jwlei/nebula-launcher/issues/14)).
- **New: A house marks your home page.** Among the dots that show which page you are on, the one for your home page can be a small house.
- **Improved: See where an item will land.** Dots, lines and a frame show every free place while you drag or resize. They are dark on a light wallpaper and light on a dark one ([#30](https://github.com/jwlei/nebula-launcher/issues/30), [#31](https://github.com/jwlei/nebula-launcher/issues/31)).
- **Improved: Empty pages can all go.** Nebula can now remove every empty page by itself. Before, it always kept one ([#22](https://github.com/jwlei/nebula-launcher/issues/22)).
- **Fixed:** Pages slid into place even with animations turned off ([#29](https://github.com/jwlei/nebula-launcher/issues/29)). A quick second swipe sometimes did not turn the page. The page dots and the plus button in edit mode were not centered ([#10](https://github.com/jwlei/nebula-launcher/issues/10)). App names were cut off too early on grids with many columns.

#### Dock

- **Fixed:** The shadows of the dock and the search bar turned into dark boxes while the app drawer or feed opened ([#16](https://github.com/jwlei/nebula-launcher/issues/16)).

#### App drawer

- **New: Tabs in several rows.** If your tabs don't fit on one line, they can stand in several rows instead of scrolling sideways ([#24](https://github.com/jwlei/nebula-launcher/issues/24)).
- **New: Different settings for the All tab and your own tabs.** The All tab can be a long list from A to Z, while your own tabs have another order and no letters.
- **New: Choose where new apps go.** They can go to the All tab, to a tab named New, or to a tab you pick.
- **New: Keep the picked letter in focus.** Slide along the letters at the side, and the apps under the other letters can fade ([#17](https://github.com/jwlei/nebula-launcher/issues/17)).
- **New: Move the Sort and Search by index buttons.** They can stand beside the tab bar or beside the search bar.
- **Improved: More recent apps.** The recent apps at the top can fill up to five rows.
- **Improved: Lock app drawer.** This was called Lock app order. It now also keeps tabs, folders and the drawer's dock in place.
- **Fixed:** The Sort button left an empty row above the apps ([#32](https://github.com/jwlei/nebula-launcher/issues/32)). With the search bar at the bottom, the first results were cut off. While you dragged an app, the "Home screen" target covered the top row.

#### Folders

- **New: More looks for folder icons.** There are many more ways to arrange the small apps in a folder's icon. You can set their size, turn off the background, and make one folder different from the rest ([#13](https://github.com/jwlei/nebula-launcher/issues/13)).
- **New: Tap or double tap a folder.** A tap can open the first app in the folder, and a double tap the folder itself.
- **Improved: Darken and blur behind folders.** The home screen and the app drawer now have a slider each.
- **Fixed:** The background flashed when you opened a folder inside another folder.

#### Widgets

- **New: A list of your widgets.** The Widgets page in Settings lists the widgets on your home screen, so you can change how each one looks.
- **Fixed:** A widget moved up behind the status bar could not be dragged back.

#### Search

- **New: Message people from search.** Contacts have buttons that open a chat with them in WhatsApp, Signal and similar apps ([#27](https://github.com/jwlei/nebula-launcher/issues/27)).
- **New: A smaller top result.** You can turn off the large card that shows the best match.
- **Improved: Best results near your thumb.** With the search bar at the bottom of the app drawer, the best results can be at the bottom too.
- **Improved: Recent searches.** They now also work with "Keyboard learns from searches" turned off.
- **Fixed:** In the home screen's search, the cursor disappeared when you kept pressing Delete ([#26](https://github.com/jwlei/nebula-launcher/issues/26)).

#### Gestures and menus

- **Improved: Double tap in more places.** Double tapping the home screen now also works on empty parts of a widget, also in widgets made with the app KWGT ([#25](https://github.com/jwlei/nebula-launcher/issues/25)).
- **Improved: Pick a gesture's action faster.** When you choose what a gesture does, swipe sideways between things to do, apps to open and shortcuts ([#23](https://github.com/jwlei/nebula-launcher/issues/23)).
- **Improved: Long menus show that there is more.** A menu that has to scroll can have a soft edge, an arrow or a scrollbar.
- **Fixed:** Holding the home screen to edit it sometimes turned the page when you let go.

#### Look and animations

- **New: Animations.** Choose how the app drawer, apps, folders, menus, home pages and the search window open and close. They are all on the Animations page in Settings.
- **New: Compare an app's icon in all your icon packs.** The Change icon page shows them together, with the packs you used last on top ([#18](https://github.com/jwlei/nebula-launcher/issues/18)).
- **New: Invisible icons.** Pick Transparent in Change icon for an icon you can't see but can still tap, for example over a picture in your wallpaper. A switch shows where they are ([#21](https://github.com/jwlei/nebula-launcher/issues/21), [#20](https://github.com/jwlei/nebula-launcher/issues/20)).
- **New: Icon packs for one place.** The home screen, dock and folders can each use another icon pack than the app drawer.
- **New: Label settings for the home screen.** App names there can have another size, font and shadow. You can also choose the shadow's color and strength.
- **Improved: Animations in the drawer.** They can be turned off while the others stay on. The app opening animation Blink is gone; if you used it, you now have System default.
- **Fixed:** App icons sometimes became tiny until Nebula was restarted ([#12](https://github.com/jwlei/nebula-launcher/issues/12)). Some animations played even when they were turned off. Blurred backgrounds were sometimes stretched after you left an app in landscape.

#### Settings and backups

- **Improved: Search settings in your own words.** Type "make icons bigger" or "hide the dock" to find the right setting.
- **Improved: A clearer order.** Settings for looks come before settings for layout, all tab bar settings are on one page, and so are all animations.
- **Improved: See what a backup holds.** Each automatic backup shows a picture of its home screen and lists what would change if you restore it.
- **Improved: Previews and What's new.** Previews are smaller and can be tapped to enlarge. What's new opens as a full page.
- **Fixed:** Settings sometimes crashed when you rotated the phone. Changing two settings quickly sometimes undid the first one. The Language setting did nothing on some phones.

### 0.3.6.1 (2026-12-24)

<details>
<summary>Show what was new</summary>

Happy holidays, and thank you for using Nebula!

#### Home screen

- **Improved: Find widgets and shortcuts faster.** Edit mode is what you see when you hold an empty spot on the home screen. In its list of widgets and shortcuts, swipe sideways to switch between them ([#9](https://github.com/jwlei/nebula-launcher/issues/9)).
- **Fixed:** The page dots and the plus button in edit mode were left of the middle ([#10](https://github.com/jwlei/nebula-launcher/issues/10)).

#### Dock

- **New: Round bottom corners.** Choose if the dock's lower corners are round like the upper ones.

#### App drawer

- **New: Apps within reach of your thumb.** When a tab has only a few apps, they can stand at the bottom of the screen instead of the top ([#7](https://github.com/jwlei/nebula-launcher/issues/7)).
- **New: Make the All tab yours.** Move it, rename it or give it another icon.
- **New: Undo.** Tap Undo if you dropped an app on a folder or another app by mistake.
- **Improved: Smoother app opening.** The app drawer stays in view until the app is open, so the home screen no longer shows in between ([#4](https://github.com/jwlei/nebula-launcher/issues/4)).

#### Folders

- **New: Place the folder's name.** It can stand at the top or bottom of an open folder, to the left, in the middle or to the right.
- **New: Page dots.** An open folder shows dots when it has more apps than fit.
- **Fixed:** With the phone held sideways, open folders cut off the last row or showed too few apps.

#### Widgets

- **Fixed:** Lists in widgets stopped reacting to taps after you left the page and came back.

#### Search

- **Improved: Search by index on wide screens.** More letters fit on each row.
- **Fixed:** The full screen search froze as it opened on phones with many apps.

#### Gestures and menus

- **Improved: Feel that a gesture worked.** The phone vibrates when a home screen gesture does something. You can turn this off ([#6](https://github.com/jwlei/nebula-launcher/issues/6)).
- **Fixed:** A gesture that jumps to a certain page opened the wrong page after pages were moved. Holding an app sometimes opened no menu.

#### Look and animations

- **Fixed:** Borders had a gap at rounded corners ([#5](https://github.com/jwlei/nebula-launcher/issues/5)). Live wallpapers kept sending "New wallpaper" notifications or made the screen blink. Blur was out of place after you turned or unfolded the phone. Icons kept their old look after you switched themed icons or dark mode.

#### Settings and backups

- **Improved: More comes along from another launcher.** Importing a backup now also brings hidden apps, folders inside folders, widgets in the dock and the order of your pages.
- **Fixed:** Nebula could crash every time it started if the phone's storage was full. Resetting colors or choosing a saved theme left some colors as they were.

#### Languages and accessibility

- **Improved: Eleven complete languages.** All of Nebula is now translated into them, with the help of AI.
- **Fixed:** Many smaller faults for people whose phone reads the screen aloud.

</details>

### 0.3.6 (2026-12-23)

<details>
<summary>Show what was new</summary>

#### Home screen

- **Improved: Easier to arrange your pages.** Hold an empty spot to edit the home screen, and you now see whole pages. The page overview shows all of them at once, and you can drag a page to another place. Pinch the home screen to open it.
- **Improved: No page removed by accident.** Removing a page takes a second tap to confirm.
- **Fixed:** Swiping over some widgets did not open the app drawer or run your gesture ([#3](https://github.com/jwlei/nebula-launcher/issues/3)).

#### App drawer

- **New: Group apps by letter.** Apps stand under the letter they start with. Inside each letter they can be sorted by name, by how often you use them or by age.
- **New: Arrange apps inside a drawer folder.** Drag them into the order you want.
- **New: Continue where you left off.** Each tab can remember how far you had scrolled.
- **New: Wallpaper dim.** Set how dark the wallpaper gets behind the app drawer, from not at all to black.
- **Improved: Drawer dock.** Its apps can now also be added, moved and removed in Settings.
- **Fixed:** The app drawer could not be made fully see-through. Picking a letter at the side could take you to the wrong place.

#### Folders

- **New: Folders that fill the screen.** An open folder can go from edge to edge.
- **Improved: Back goes one step.** In a folder inside another folder, Back returns to the outer one.

#### Widgets

- **New: Open folder.** A widget that is a folder which always stays open on your home screen, so its apps are one tap away ([#2](https://github.com/jwlei/nebula-launcher/issues/2)).
- **Improved: Softer widget edges.** If a widget has a blurred background, the blur can fade out toward its edge.
- **Fixed:** Changing a widget's text color colored the whole widget. Some search widgets, such as Firefox's, could not replace Nebula's search bar.

#### Search

- **New: Apps before you type.** The search window has tabs with the apps you use often, your recent ones, and those that are new or updated.
- **New: Call or text a number.** Type a phone number to call it or send it a message.
- **New: Contacts on the home screen.** Drag a contact there from the search results.
- **Improved: Scroll with the keyboard open.** The results no longer need the keyboard closed.
- **Fixed:** The search window sometimes opened without the keyboard. The calculator got percentages and long decimals wrong. Folders and shortcuts were not found if you left out an accent.

#### Gestures and menus

- **New: Lock the screen with root.** On a phone that has been rooted (unlocked by its owner for full control), this is another way for a gesture to lock the screen.
- **Improved: One search for gesture actions.** It finds actions, apps and shortcuts together.

#### Look and animations

- **New: Open from icon.** Apps grow out of the icon you tap, and shrink back into it when you leave them.
- **Fixed:** Text was hard to read on some background colors. App names slightly too long for their space lost the last letter. The number on a folder's notification badge could be too high.

#### Settings and backups

- **New: Copies of your backups.** Pick a folder for copies of the automatic backups. They stay there even if you uninstall Nebula.
- **New: Check for updates.** This row in Settings opens the latest release on GitHub.
- **Improved: Easier to find your way.** Names, groups and order are clearer, and gray rows say why they can't be used. The settings search forgives small typing mistakes.
- **Improved: Restoring a backup.** Apps still being installed keep their place, and you see which apps were skipped.
- **Fixed:** Restoring or importing a backup lost the dock, web links and work apps.

#### Privacy

- **Fixed:** Private apps could show up in widgets, shortcuts and the drawer's dock. The list of private apps was still open when you came back to it.

#### Languages and accessibility

- **New: Greek, Japanese and Turkish.** Nebula can now be used in these languages.
- **Improved: Screen readers.** When your phone reads the screen aloud, it also says which page or folder you are in, and you can move dock icons and widgets without dragging.

</details>

### 0.3.5.7 (2026-12-21)

<details>
<summary>Show what was new</summary>

#### Home screen

- **New: A search bar you can place anywhere.** Choose Placed freely, then move and resize the search bar like a widget.
- **New: Uninstall from the home screen.** Hold an app and tap Uninstall.
- **Fixed:** Icons on the home screen were sometimes empty.

#### App drawer

- **New: Move an app to another tab by dragging.** Hold it over the name of the tab.
- **New: Page animations for the drawer.** The movement when you swipe between its pages can be another one than on the home screen.
- **Improved: Gestures in the drawer's dock.** Its icons can have swipes and a double tap, as on the home screen.

#### Widgets

- **New: Fine positioning.** Move a widget in tiny steps, even a little past the edge of the grid.
- **New: Clock line.** A slim widget with the time and date in one row.
- **New: One look for several widgets.** Set the style once and let the widgets you pick share it. You can still style each widget by itself.
- **Fixed:** Widgets at the top of the home screen were cut off.

#### Search

- **New: Search window above the keyboard.** It opens right above the keyboard, and the results grow upward from your thumb.
- **Improved: Calmer full screen search.** Recent apps and searches stay in place while the list scrolls.
- **Fixed:** Results slid over the search field.

#### Look and animations

- **New: Shadows.** The dock, search bars and long-press menu can cast a shadow. You choose its color and strength.
- **New: More colors for themed icons.** You can also remove the colored circle behind the symbol.
- **Fixed:** Strong shadows were cut off.

#### Settings and backups

- **Improved: Previews that look like the real thing.** The pictures at the top of the settings pages match your phone more closely.
- **Improved: Simpler pages.** Settings pages and the page where you edit an icon have less on them.

</details>

### 0.3.5.6 (2026-12-19)

<details>
<summary>Show what was new</summary>

#### Dock

- **Improved: A slimmer dock.** The dock can be much narrower, and it can fit closer around its icons. The drawer's dock can too.

#### App drawer

- **Improved: No more accidental drags.** To put an app on the home screen, hold it at the top of the drawer for a moment.
- **Fixed:** If only some tabs have a dock, it could linger for a moment on a tab without one.

#### Folders

- **New: Add an app to a folder from its menu.** Hold an app in the app drawer and pick one of your folders.
- **Improved: Choosing apps for a folder.** Apps from the same drawer tab are listed together.
- **Fixed:** The arrow from an open folder appeared late and did not point at the folder's icon.

#### Languages and accessibility

- **New: Everything works with a screen reader.** If your phone reads the screen aloud to you, with TalkBack for example, you can open menus, run gestures and move items without swiping or dragging. It also says how many search results and notifications there are.

</details>

### 0.3.5.5 (2026-12-18)

<details>
<summary>Show what was new</summary>

This release has the same features and fixes as 0.3.5.3, below.

#### Other

- **Improved: Ready for F-Droid.** Nebula is now built so that F-Droid, the app store for open-source apps, can check it and offer it.

</details>

### 0.3.5.3 (2026-12-18)

<details>
<summary>Show what was new</summary>

#### Home screen

- **New: Screen layouts (beta).** A foldable phone can have a separate home screen when unfolded, and any phone can have one for when you hold it sideways. Turn it on in Settings, under Labs, the page for features still being tried out.
- **Improved: See where a page ends.** When you hold an empty spot to edit the home screen, a line shows where the page ends.
- **Fixed:** Icons did not always land where you dropped them.

#### Folders

- **New: Make an open folder stand out.** What is behind it can be darkened or blurred, and an arrow can point at the folder's icon.
- **Fixed:** Open folders could run off the screen or show apps you had removed.

#### Widgets

- **New: Media player.** It shows what is playing, with buttons for play, previous and next.
- **New: Battery.** Shown as a ring, a bar or a number.
- **New: At a glance.** It shows the date with your next event, your next alarm or what is playing.
- **New: Photo frame.** It shows one photo, or a few that take turns.
- **New: Screen time.** See how long you have used your phone today, and which apps took the time.
- **New: List launcher.** A list of all your apps from A to Z, right on the home screen.
- **Improved: Choosing a widget.** The list shows each widget as it really looks, and widgets can have shadows and your theme's colors.
- **Fixed:** Widgets in the drawer's dock disappeared when Nebula started. Widget stacks (several widgets in one spot) did not react to swipes.

#### Search

- **Improved: Forgiving search.** Apps are found if you leave out accents, so "musica" finds Música. Chinese and Japanese names are found by how they sound.
- **Improved: Open web addresses.** Type a web address, and it can open in the app that belongs to it, such as YouTube.
- **Fixed:** Results jumped or were out of date while you typed.

#### Look and animations

- **New: My themes.** Save your look under a name, switch between looks, and share one as a file.
- **New: Copy a look.** "Same look as" gives the dock, folders or another part the look of a different one.
- **Improved: Seven ready-made looks.** Each preset is shown as a small home screen. The Material presets take their colors from your wallpaper.
- **Fixed:** Text, switches and icons were hard to read in some looks and on pale wallpapers.

#### Settings and backups

- **New: Changed settings.** One list shows every setting that is different from a new install.
- **New: More Undo.** You can undo after choosing a preset or theme, and after a reset.
- **Improved: A backup before every big change.** Nebula saves it by itself, and notes why.
- **Improved: Continue where you left off.** Settings opens on the page you used last.
- **Fixed:** Nebula crashed on Android 9. The first setup started over if it was interrupted. Backups from a newer version of Nebula could not be restored.

#### Privacy

- **Fixed:** Private apps could be opened without unlocking, from search, widgets or links. They now always ask.

#### Languages and accessibility

- **New: Norwegian.** Nebula can now be used in Norwegian (Bokmål).
- **Fixed:** Many faults when the phone reads the screen aloud, or in a language written from right to left.

</details>

### 0.3.5.2 (2026-12-16)

<details>
<summary>Show what was new</summary>

#### Home screen

- **New: Lock home.** This button at the top of Settings keeps everything on the home screen in place.

#### Dock

- **Improved: The dock's background.** It can have a different size than the icons need, and be rounded all the way to a pill.

#### App drawer

- **New: Drawer dock.** A dock inside the app drawer, for the apps, folders, shortcuts and widgets you use most.
- **New: Your own order.** Drag apps to where you want them. There is an Undo.
- **New: Lock drawer.** This button at the top of Settings keeps the apps in the drawer in place.
- **Improved: Smoother scrolling.** The list moves more evenly.

#### Folders

- **New: Folders that look different from each other.** One folder can have other colors, columns and rows than the rest, and open in another way. You see the result while you edit.

#### Widgets

- **New: Widget scale.** Make what is inside a widget larger or smaller, without changing the space it takes.
- **New: Move and resize in finer steps.** A widget no longer has to fill whole cells of the grid.
- **New: Style the clock.** Choose how the date is written and the font, size, gradient and shadow.
- **Improved: Widget stacks.** A stack is several widgets in one spot. You can add one from the widget list, and it can turn by itself.
- **Fixed:** Events in the Calendar widget did not open on Android 14 and newer. Tapping the date could open an earlier day.

#### Search

- **New: Web search for one bar.** Turn web search on or off for each search bar.

#### Gestures and menus

- **New: Swipe or double tap an icon.** Each icon can do something extra on Swipe left, Swipe right and Double tap.
- **Fixed:** If the flashlight could not turn on, the next try did nothing.

#### Look and animations

- **New: Wallpaper gradients.** The dock, app drawer, folders, menus and search window can fade between two colors from your wallpaper.
- **New: Your own font everywhere.** A font file can be used wherever a font can be picked.
- **Improved: More lifelike blur.** What you see through a blurred menu or folder is now what is really behind it, icons included.
- **Fixed:** Gradients picked for only dark or light mode did not show in that mode.

#### Settings and backups

- **Improved: Easier to find.** Settings that belong together stand together, and the search finds more of them. A preview can be folded away.
- **Fixed:** Backups did not include the style of your widgets and clock. A crash that kept repeating could fill the phone's storage.

#### Privacy

- **Fixed:** Private apps showed their shortcuts and notifications without being unlocked.

</details>

### 0.3.5 (2026-12-14)

<details>
<summary>Show what was new</summary>

The first public release.

#### Home screen

- **New: Launcher styles (beta).** Use a list from A to Z, or a grid of letters, as your home screen. Turn it on in Settings, under Labs, the page for features still being tried out.

#### Dock

- **New: Up to three rows.** The dock can hold more apps.

#### App drawer

- **New: Search by index.** Tap a letter to see only the apps that start with it. It can also show hidden and private apps.
- **New: Slide along the alphabet.** Run your finger along the letters to scroll through your apps.

#### Widgets

- **New: Clock and Calendar.** Two widgets made for Nebula.
- **New: Widget stacks.** Put several widgets in one spot, and swipe between them.

#### Search

- **New: More than apps.** Search finds your phone's settings, and sets timers and alarms.

#### Gestures and menus

- **New: More gesture actions.** A gesture can control the flashlight, camera and music, or take a screenshot.

#### Look and animations

- **New: Material You.** The whole launcher can take your phone's own colors.
- **New: Presets.** Ready-made looks to start from.
- **New: Blur and glass.** Blur what is behind the dock, folders, app drawer, menus and search bar, or make them look like glass.
- **New: Any color you like.** Pick an accent color for switches and small details, and use your own font for app names.

#### Settings and backups

- **New: Settings that show what they do.** A preview follows every change, and you can undo or reset it.
- **New: Bring your setup.** Import a backup from Supernova or another launcher.
- **Improved: A better first setup.** It shows each look before you pick it.

#### Privacy

- **New: Private apps.** Lock apps behind your fingerprint, face or PIN.

</details>
