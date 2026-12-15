# Maintaining Nebula

Nebula is a fork of [Supernova](https://github.com/tanujnotes/Supernova)
that keeps taking in its updates. Everything here aims at one thing: keep
the difference from Supernova small, because every line that differs can
conflict on the next merge.

## What differs from Supernova

| What | Where |
|---|---|
| App id `com.jwlei.nebula` (debug: `com.jwlei.nebula.debug`), its own version | `app/build.gradle.kts` |
| The name "Nebula" in all text, and links to this repo | `res/values*/strings.xml`, written by `nebula/rebrand-strings.ps1` |
| External actions `com.jwlei.nebula.action.*` | `gesture/ExternalActions.kt`, the manifest, `res/xml/shortcuts.xml` (main and debug) |
| The app icons: `ic_nebula*` mipmaps and drawables, `nebulaIconBackground` | Drawn by `nebula/icons/make_icons.py` from `mark.json`, which `trace_reference.py` traces out of `reference.webp` (make_icons also writes the SVGs beside it; rerun after changing the reference, a shape or a colour, never edit the drawables by hand) into `res/drawable`; `res/mipmap-anydpi`, `res/values/nebula_colors.xml`; only the manifest's icon attributes and the welcome page's logo point at them |
| Nebula's colours on the launcher action tiles and the placeholder app icon | `drawable/ic_action_*.xml`, `drawable/ic_supernova.xml`, written by `nebula/recolor-icons.ps1` |
| Upstream's icons Nebula no longer shows, kept so their changes still merge | `res/raw/nebula_keep.xml` (`tools:keep`) |
| Search by index: the `INDEX_SEARCH` action, its drawer panel and grouping | `ui/IndexSearchPanel.kt` (hooked into `DrawerController`; `refresh` redraws it wherever the drawer redraws itself, what is for `ui/IndexRefresh.kt` to say), `ui/IndexSearchViews.kt`, `data/AppIndex.kt`; one line in each action list (`GestureAction`, `ActionRunner`, `ActionIcons`, `EnumLabels`, `ActionShortcut`, `ExternalActions`), the manifest, `shortcuts.xml` and `LauncherActivity`; its look and grid in `data/IndexGrid.kt`, prefs `indexTileStyle`, `indexTileShape`, `indexTileShadow`, `indexTileSize`, `indexColumns`, `indexRows`, `indexTitle` (`IndexTileStyle`, `IndexTileShape` in `ui/DrawerConfig.kt`), set on its own page (`R.string.action_index_search` in `SettingsCatalogue`, links in `ui/settings/SearchRows.kt`) under `ui/settings/preview/IndexPreview.kt` (`PreviewKind.INDEX`); font is the drawer's, and colours, blur and border too until Override App drawer is on: `SurfaceId.INDEX`, which `follows` the drawer and keeps its blur in its style; `DrawerController.paintSheet`/`paintSearchRow` (out of `applyStyle`) repaint for it; its buttons are `SurfaceId.INDEX_TILE`, of the Windows and menus kind, told from the panel by `ui/theme/PlateContrast.kt` |
| A search bar on and off by a switch, its placement kept | `ui/SearchBarSwitch.kt`, `lastPlacement` in both configs of `SearchBarConfig`; off is still placement None or Hidden. Upstream's None choice is gone from the placement rows |
| Blur behind surfaces: a screenshot of the wallpaper (launcher hidden) through the accessibility service, blurred and drawn under each surface at its own strength | `ui/backdrop/` (`Backdrop`, `BackdropDrawable`, `BackdropStrength`, `BackdropCapture`, `BackdropStore`, `BoxBlur`); prefs `homeBgBlur`, `dockBgBlur`, `folderBgBlur`, `popupBgBlur`, `searchBarBgBlur`, `cardsBgBlur` (the drawer keeps upstream's `drawerBgBlur`); the blur set only in the Style sheet's Blur bar, under Opacity (`BackdropSettings` keeps its label, and the warning at the top of the Settings home page, `SettingsActivity.blurWarning`), sample on the wallpaper and settings colour from `ui/settings/StyleSheetBackdrop.kt` and `ui/settings/StyleStage.kt` (three lines in `StylePickerSheet`); one `Backdrop.apply` line where home, dock, folder card, menus and feed cards set their background; `SearchBarView`'s pill is a `BackdropDrawable`; the previews' blur in `SettingsPreviewView` (`blurred`, `tickBlurs`); `canTakeScreenshot` and Nebula's own consent strings in `accessibility_service_config.xml` and `PermissionPrompts` |
| The popup menu and a folder's card blur the icons, the drawer and its dim behind them too (a folder in the drawer matches the wallpaper round it), and its slab has an arrow to what it was opened from (not in the Pills style, nor with a Faded blur border); Blur what's behind off, on the Folders or Popup menu page, blurs the wallpaper alone | `ui/backdrop/BehindSurface.kt` (called by `SupernovaPopupMenu` and `FolderPopup`; `wallpaperOnly` from `StyleConfig.wallpaperBlurOnly`, set in `SurfaceGradients.follow`), `ui/settings/BehindBlurSetting.kt` (the launcher's windows over the kept wallpaper, as `BackdropDrawable.scene`), `ui/backdrop/BubbleDrawable.kt`, `ui/MenuBubble.kt`, `ui/MenuArrow.kt`; in `SupernovaPopupMenu` the slab is `bubble` in place of the scroller's background, and `show` places both |
| A tone the phone's palette left at its stock colour (OxygenOS: `system_neutral2_900`) takes its neighbours' | `ui/theme/RampMend.kt`, called in `PaletteFactory.fromSystem` |
| The first run: System colour (Material You), the Blurred finish and Blur look, finishes shown on a home screen, names up close, and a way in without the home role | `onboarding/SystemColour.kt`, `onboarding/BlurredFinish.kt`, `onboarding/FinishSampleView.kt`, `onboarding/LookSamples.kt`; in `OnboardingChoices` the `BLURRED` and `BLUR` entries, `aboutRes` and `offered`, and the colour writes take the prefs; `tryFirst` in `OnboardingActivity`, `HomePreviewView.pageBottom` |
| Label fonts read from their files where the phone draws its own in place of the system's (OxygenOS) | `ui/LabelTypefaces.kt`, called by `LabelStyler.typefaceFor` |
| A sample wallpaper in previews while no picture of the real one is kept; never on the home screen | `ui/backdrop/SampleWallpaper.kt`, `res/drawable-nodpi/preview_wallpaper.jpg`; `Backdrop.knownMissing`, and the branch for a drawable with a `stage` in `BackdropDrawable.draw` |
| Any accent colour, or the system's: `AccentColor.CUSTOM` with pref `accentCustom`, laid on through `ThemeOverlay.Supernova.Custom` | `ui/theme/AccentTheme.kt` (every screen applies its accent through it), the accent row in `SettingsCatalogue` opening `ui/settings/SolidColorSheet.kt` |
| A surface's colours picked for light or dark, the mode they are picked in; the other keeps its own | `ui/theme/ModeColors.kt` (`SurfaceStyle.night`, none for the same in both; `inMode` to read, `editedIn` to write), applied in `MaterialSurfaces.drawn`; `StylePickerSheet`, whose title names the mode, and the border colour in `BorderSettings` |
| Presets, first on the Theme page and a step of the first run | `ui/theme/ColorPreset.kt` (what each looks like: a new one goes there, with a string), `ColorPresets.kt` and `PresetStyles.kt` (written as the general styles, told apart again by them; Soft blur also sets, and takes back, the home screen's blur), `PresetSampleView.kt`, `PresetSampleIcons.kt` and `SamplePainter.kt`; `ui/settings/PresetRow.kt`, `PresetSheet.kt`, `SampleSheet.kt` and `sheet_samples.xml` (the gallery, Copy from's too); `onboarding/PresetStep.kt`, and a colour picked after one keeps it (`SystemColour.material`) |
| Launcher styles (beta, `LauncherMode` in code; Labs turns them on): Grid, List (an A-Z list) or Index (Search by index) as the home screen | `modes/`: `LauncherModes.kt` (a layout a mode, kept in `LauncherModel.mode` and `layouts`; an edit that must reach every layout, such as an uninstall, goes through `onEvery`, one for the grid alone through `onGrid`; tested), `PiecePlaces.kt` (where a mode's pieces first lie, and which side the letters are on), `HomeScreens.kt` (the mode and the list's settings, one JSON in `LauncherPrefs.homeScreens`, so a new one needs no new pref), `HomePieces.kt` (the pieces on the launcher: grid items stored as widgets with no id and the provider `nebula.piece/…`), `HomePieceFrame.kt`, `ListPieces.kt`, `ListBackgrounds.kt`, `ListScreen.kt`, `FavoritesSection.kt` and `TilePacking.kt` (the favorites in a list or a grid; tested), `FavoriteWidgets.kt` (widgets among them, kept in the pref: the orphan sweep, a restore and Android's own restore ask it for their ids; tested), `ListDock.kt` (the list's own dock; tested), `StyleGestures.kt` (a style's own gestures and Home action, put in place of the Gestures page's by `HomeScreens.onHome`; tested), `IndexPiece.kt`, `Favorites.kt` and `ListRows.kt` (tested), `LetterScroll` (one letter at a time, or a scroll through all), `ListTouches.kt`, `RowSwiper.kt`, `FavoritesSheet.kt`, `FavoriteWidgetSize.kt`; `WidgetController.addFavorite` and `Target.Favorite`; in `LauncherActivity`, everything named `homePieces`; `LauncherViewModel`'s `home` flag, which hides the dock in a mode, but for the list with one of its own; `DrawerController.IndexAppList`; `ui/settings/LauncherStyleMenu.kt` (the picker on Settings' main list while Labs' switch is on, and the picked style's card; `shownFor` for a row only one style has), `LauncherStylePage.kt` (the styles' rows on the Gestures page, which reads the style's own through `HomeScreens.onHome` and saves them through `LauncherViewModel.editGestures`), `HomeListPage.kt` and `preview/HomeListPreview.kt`; `SurfaceId.LETTERS`, `LIST_APPS` and `LIST_PANEL`; `AlphabetScrollerView.onLetter` |
| Reset all colors, last on the Theme page: every colour, opacity and blur setting, and every Override theme switched off, a snapshot taken first | `ui/theme/ColorReset.kt` (a new setting of those kinds goes in its list; `ColorResetTest` checks), `LauncherViewModel.resetColors`, `SettingsActivity.confirmResetColors` |
| Default, on a surface with Override theme on and on the Theme page's styles, is the preset picked last (kept by name in `StyleConfig.preset`), or Nebula's own look with none: the colour sheet's Default, a row's and a page's reset, and how the switch starts | `ui/theme/ThemeDefaults.kt` (tested), `ui/theme/ActingPreset.kt`, `RowReset.default`, `SurfaceRows.switched`; hook in `StylePickerSheet`'s Default |
| An opacity for a style's text and accent | `SurfaceStyle.textAlpha`/`accentAlpha`, `ui/theme/SurfaceAlpha.kt`, applied last in `SurfaceStyleResolver`; the Style sheet's Text and Accent slots show the opacity bar |
| The colour picker (saturation square, hue and opacity bars, hex, palette) | `ui/settings/color/` (`PickerRows` builds the bars with minus and plus), each opened as a full page by `Sheets.fullPage` through `StyleStage.paintSheet`; used by `ColorSheet`, `StylePickerSheet`, `SolidColorSheet` and the Blur panel |
| Blur panel widget: Nebula's own widget provider, drawn by Nebula's host view; panels lie under other items and never block them | `widget/BlurPanel*.kt`, `widget/BlurPanels.kt` (looks by widget id, in their own shared prefs), `res/xml/blur_panel_info.xml`, `data/BlurPanelItems.kt`; one line each in `SupernovaWidgetHost`, `WidgetController`, `WorkspacePagerAdapter`, `WorkspaceGeometry`, `Backdrop.wanted` and `WidgetPickerGroups` |
| What's new grouped by Supernova version | `ui/settings/ReleaseNotes.kt`, read from `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` |
| Borders on the dock, drawer, folders, popup menu and feed cards: Off, Thin or Thick, and the sides of the dock, drawer and folders | `ui/theme/SurfaceBorder.kt` (`SURFACES`, `SIDED`), `BorderSides.kt`, `SideOutlineDrawable.kt` (some sides only, as the view's foreground); Faded blur is `BorderType.FADE`, drawn by `ui/backdrop/EdgeFade.kt` in `BackdropDrawable`, its row `ui/settings/BorderTypeRow.kt`; one `SurfaceBorder.apply` line in `DrawerController`, `FolderPopup`, `FeedAdapter`, `CardViewBinder`, `SupernovaPopupMenu` and `ui/MenuPlate.kt` (the choice menu's plate, solid inside Settings); `SurfaceStyle.borderWidth`/`borderColor`/`borderSides`; rows from `ui/settings/BorderSettings.kt` |
| The dock's background as a pill, its distance from the edges, padding below 0, and its own side margin and top and bottom padding apart from its icons' (in place of Supernova's inset switch, whose pref `dockBgPadding` stays as their default) | prefs `dockBgPill`, `dockMargin`, the pill's own radius in `Spacing.pillRadius`; the background's room in `Spacing.bgMarginSide`, `bgPaddingTop`, `bgPaddingBottom`, laid out by `ui/DockFrame.kt` (which keeps the icons put, `BottomChrome.Spec.dockLift`); `ui/DockPill.kt` (radius, square bottom, padding that may be negative) wherever the dock is drawn: `LauncherActivity`, `SettingsPreviewView`, `HomePreviewView`; `BottomChrome.Spec.dockMargin`; `Pref.PADDING_MIN` on the folder and dock padding, taken from the folder card's padding in `FolderPopup.cardPadPx` |
| The drawer's fast scroller as a letter column, on either side, with its own letter colour | prefs `drawerScrollStyle`, `drawerScrollSide`, `drawerAlphabetColor`, `drawerAlphabetHeight`, `drawerAlphabetAutoHide`, `drawerAlphabetHaptic`, `drawerAlphabetBubble` (`AlphabetLook`; the list makes room for the column in `DrawerController.alphabetRoomPx`); `ui/AlphabetScrollerView.kt`, `AlphabetMath.kt`, `LabelSections.alphabet`; `FastScrollerView.onLeft`; `DrawerController.placeFastScroller` |
| Nebula's app shortcuts open in the running home screen | `ActionTrampolineActivity` (the shortcuts and `ActionShortcutActivity` point at it, so the shortcut's clear-task flag never rebuilds the home screen); `LauncherActivity` holds the first frame for a drawer action on a fresh start (`launchDrawerHold`), and on a return from another app draws nothing between `onRestart` and `onResume` (`restartHold`) |
| Folder padding, as the drawer's, and the card's margin to its content | prefs `folderPaddingH`/`folderPaddingV`/`folderMarginH`/`folderMarginV`, `ui/FolderSpacing.kt` (set on `FolderPopup.spacing` before `show`, and used by the Folders preview), four sliders in the Folders settings and their line in `detekt-baseline.xml`; padding below 0 narrows the cells (`FolderPopup.cellPadPx`, `tilePadPx`) |
| Each surface's colors on its own page, and the Theme tab (upstream's Style tab) that leads there | `ui/settings/SurfaceRows.kt`; an Appearance group per section and `styleSection` in `SettingsCatalogue`; `showSurface` and `trail` in `SettingsActivity` (`PageTrail`); renamed strings `style_tab`, `style_group_*` |
| General styles per kind of surface (panels, windows and menus, search bars), each surface following its kind's until it has its own | `ui/theme/SurfaceGroup.kt`; `StyleConfig.general`/`own`/`effective`, which `SurfaceStyleResolver`, `SurfaceOpacity` and `BackdropStrength.of` read (general blur in `SurfaceStyle.blur`); Own style rows in `ui/settings/SurfaceRows.kt`; the Theme cards in `ui/settings/ThemeCards.kt` and their preview `ui/settings/preview/ThemeSamples.kt` (`PreviewKind.THEME`); `StylePickerSheet.show(group)`; `SearchBarView` takes a styled opacity (`ResolvedSurface.styledAlpha`); the Theme preview's samples open their kind's sheet (`SettingItem.Preview.onSample`) |
| Drawer dock: a row over the tab bar (or the drawer's foot), one cell per drawer column, holding apps and drawer folders (a folder moved there leaves the list), shared or each tab its own, coloured as `DRAWER_DOCK` (follows `DOCK`) | `data/DrawerExtras.kt` (`DrawerDock`, tested; the `drawer_extras` JSON pref, the last field `LauncherPrefs` had room for: later drawer settings go in it), `ui/DrawerDockRow.kt` (placed and fed by `DrawerController.updateDock`, `placeDock`, `docked`), `ui/DrawerDockRows.kt` (rows in `showDrawerItemMenu` and `showDrawerFolderMenu`), `ui/settings/DrawerDockSettings.kt` on the Drawer page; `SurfaceId.DRAWER_DOCK` in `SurfaceStyleResolver`, `EnumLabels`, `SurfaceRows`, `SheetPreview`, `StyleCopy`, `StylePickerSheet` |
| Search by index: its apps laid out on their own (off, as the drawer's), and a button that shows the hidden ones | `ui/IndexApps.kt` (tested; stored in `Spacing.apps`, with `Spacing.findHidden`, as `LauncherPrefs` is full): `over` gives the prefs with these in the drawer's place, which `ui/IndexAppsLayout.kt` sets out in the drawer's own cells for `DrawerController.IndexAppList` and the preview. Label look is `LabelContext.INDEX` (`LabelConfig.index`). Rows in `ui/settings/IndexAppsRows.kt` and `IndexAppItems.kt`. The button is `IndexSearchPanel.Host.toggleHidden`: the drawer's Show hidden apps, or `IndexPiece`'s own until the launcher is left |
| Room in and around surfaces that no pref held: the dock's bottom padding and margin, Search by index's gaps and margins, whether a letter's apps keep its panel's size and where they start (`IndexFill`, `IndexSearchViews.CappedScroll.hold`), and whether its numbers share one # (`numbersTogether`, for `AppIndex.group`), the home search bar's sides | `ui/theme/SurfaceSpacing.kt` (`StyleConfig.spacing`, as `LauncherPrefs` is full), `ui/settings/SpacingRows.kt`; read in `LauncherActivity.applyDockChrome`, `IndexSearchPanel` and the previews |
| Copy from in the colour sheet, the surface drawn in each look there is to copy | `ui/settings/StyleCopy.kt` (tested), `StyleCopySheet.kt`, `SampleSheet.kt`, `ui/theme/SurfaceSampleView.kt`; `colorCopyFrom` in `view_color_picker.xml` |
| An on and off switch in place of None or Hidden (page indicator, drawer tab bar); Override theme first on its pages | `ui/settings/OffSwitch.kt`, `ui/settings/SurfaceRows.kt` |
| Colour sheet: the page's preview in place of the sample (home, dock, drawer, folder, popup menu, search bars, and the general styles on their sample surface), the title and slots fixed over a scrolling picker | `ui/settings/SheetPreview.kt`, `ui/settings/PagePreview.kt` (a single colour's, in `ColorSheet`), both on `PreviewFrame.kt`; `ui/settings/SheetScrollView.kt` (`sheet_style_picker.xml`) |
| Slimmer segmented buttons, choice chips and colour bars | `Widget.Supernova.Button.Segment` (32dp, corners `ShapeAppearanceOverlay.Supernova.Pill`, half its height) and `Widget.Supernova.Chip.Choice` (32dp) in `themes.xml`; `ColorBarView`'s track and knob; `view_color_picker.xml` |
| Rows with rows nested under them fold, closed until opened (Border over its sides and colour, a kind on Theme over its surfaces); every fold is remembered on its own | `SettingsAdapter` (`nests`, `FoldEnd`), `ui/settings/OpenFolds.kt` (`FoldKey`, and what `SettingsActivity` saves), `groupRowDivider`/`groupRowFold` in `item_setting_group_row.xml`, `styleTargetDivider`/`styleTargetFold` in `item_setting_style_target.xml` |
| A faint line between the rows of a settings card, short of its sides | `SettingsGroupDecoration.drawDivider`, its colour from `SettingsActivity.applySettingsSurface` |
| Opacity only in the colour sheet, blur in tenths of a dp, 0 to 32dp, shown in percent of that | the page sliders removed from `SettingsCatalogue`; `data/BlurTenths.kt` (a store migration and the backup's `BACKUP_VERSION` 2), `Pref.BG_BLUR_MAX_DP` 32, which `BG_BLUR_MAX` and the `MAX_RADIUS_DP` of `WindowBlur` and `BackdropStore` come from (was 48, 100, then 60; saved values not converted, those past the maximum read as it), `BackdropSettings.label`; `BlurPanelConfig.strength` for the panels' own percents |
| Web search can be off: search finds only what is on the phone | pref `searchWeb`; `SearchMarks.hasProviders`, `SearchController` (`providerEnabled`, `onSearchAction`), `SearchResultsAdapter` and `AppDrawerAdapter.footerTypes` (says nothing matched), `LauncherActivity.startVoiceSearch`; the switch in `ui/settings/SearchRows.kt`, on the Search page and both bars' |
| Recent searches sits under Keyboard learns from searches, Private keyboard mode said the other way round (same pref) | `keyboardLearns` and `recentSearches` in `ui/settings/SearchRows.kt`; `ui/RecentSearches.kt`, read twice in `SearchController` |
| Back in Settings returns to where the page was scrolled | `ui/settings/PagePlaces.kt`; in `SettingsActivity`, `leave` in `applyHeader` and `render`, `back` in `navigateBack` and out of search, kept in the saved state |
| A pinned preview's wallpaper covers its whole card | `PreviewPane.picture`, set through `SettingsPreviewView.pane` and `wallpaper`; `BarFill` takes the clock, icons and buttons off it and `GestureHandle` the gesture handle alone, and a picture cleaned the earlier way is taken again (`BackdropStore.BAR_FILL`, `BackdropAge.due`) |
| The backdrop blurs off the main thread: a picture is kept at about ten blurs, and every strength drawn by mixing the two nearest, so a slider moves evenly and blurs nothing anew; all of them made ahead when a blur slider opens, the surfaces' own with each new picture | `ui/backdrop/BlurLadder.kt` (which blurs, and the mix), `BlurLevels.kt` (the pictures), `Backdrop.kt` (`picture`, `warm`, `load`), `BackdropStore.sizes`/`blurAll`, two lines in `BackdropCapture.keep`; `BoxBlur` on plain ints |
| The drawer's tabs placed first and the Search by index button right beside them; a press on either fills its pill | `ui/DrawerTabsRow.kt` (tested; the row in `activity_launcher.xml`), `ui/TabPill.kt` (the Bubble type's pill too), `DrawerController.pressTabs` |
| The drawer's search bar and the Search by index button, each with a switch at the top of its own page: the button beside the tabs, or beside the search bar if that is on and its page says so; pull to search opening either | prefs `drawerSearchShow`, `drawerPullSearch` (`DrawerSearchShow`, `DrawerPullSearch` in `ui/DrawerConfig.kt`); `ui/DrawerSearchRow.kt` reads and writes the two switches as one state and says where each goes (`besideField`, `besideTabs`, `fieldPlacement`, `tabsAtBottom`), read by `DrawerController` (`placeIndexButtons`, `showTabsRow`) and the preview; the side of the tabs is pref `drawerIndexButton`, of the search bar `DrawerSearchBarConfig.indexButton`; rows in `ui/settings/SearchRows.kt` and `SettingsCatalogue`; an index button at each end of `drawerSearchRow` and `drawerTabsRow` in `activity_launcher.xml`; `data/IndexButtonMove.kt` keeps an index button that was on |
| Edit mode's Wallpapers, Lock layout and Settings chips on a plate; Lock layout shows while unlocked, and locked, upstream's padlock panel unlocks | `view_edit_mode.xml`, `bg_edit_chips.xml`, `ui/EditLockChip.kt`; four lines in `HomeEditController` (the chip's tap, `PressScale`, `show` on enter and in `lockedPanel`'s callback) |
| The dock's blur is Nebula's backdrop: upstream's One UI dock blur (same pref, `dock_bg_blur`) is left out | `applyDockChrome` in `LauncherActivity` (no `dockBlur`), no Background blur row in the Dock settings |
| Folder Glass (upstream) over Nebula's backdrop: on, it takes the card's background, so the backdrop leaves it be; its Background blur in tenths like every blur | `FolderPopup.show` (glass before `Backdrop.apply`), `SettingsPreviewView.wearGlass`, `GlassPrefs.FOLDER_ON_BLUR`; the radius slider and shadow switch stay in the Folders page's Appearance |
| A quick second drawer tab swipe hurries the settle and replays the press (`TabSettle`), in place of upstream's `settle.end()` on press, which jumped the list (#542) | `ui/TabSettle.kt`, `TabSwipeDrag.settle`, `DrawerController.holdTouch`, `LauncherActivity.holdOrGuardTouch` |
| An open setting is tinted with the rows under it, which are indented under its name; Advanced and the Icon labels too | `ui/settings/SettingsBlocks.kt` (its colour, lines and indents); `placeOf` and `textStart` in `SettingsAdapter`; drawn by `SettingsGroupDecoration`, its `accentColor` set by `SettingsActivity` |
| Settings rows open and close in one motion, the card, tint and arrow with them | `ui/settings/FoldAnimator.kt`, `FoldMotion.kt` (where each row slides), `ChevronTurn.kt`; `rebuild` in `SettingsAdapter` tells the list which rows came and went; `make` in `ui/ListAnimations.kt`, `animateRows` in `SettingsActivity` |
| The Theme page's kinds start their card without a label; Border has an icon; icons have no tile | `SettingItem.headsCard` (`leadingCard` for the Home screen and Settings card), `Toggle.withIcon`, `ic_style_border`; upstream's `bg_settings_tile_warn` is gone |
| One colour icon, the palette (`ic_tab_style`), on the Palette, Accent and Settings colors rows, the Theme page's rows and the picker's any-color button | `SettingsCatalogue`, `SettingsColorsRow`, `view_color_picker.xml`; upstream's `ic_style_accent` is gone |
| Device actions: Flashlight, Take screenshot, Power menu, Open camera, Alarms, Play or pause, Next and Previous track, Volume, Private apps | `gesture/DeviceActions.kt`, `ui/DeviceActionRunner.kt`, `ui/Torch.kt`; the entries in `GestureAction`, one branch each in `ActionRunner`, `ActionIcons` (their `ic_action_*` tiles) and `EnumLabels`, `DeviceActions.actions` on `ActionShortcut.choices`, `DeviceActions.needAccessibility` in `HomeButtonAction` and `PermissionPrompts` |
| A folder's opening and closing at the screen's full rate | `ui/FullRate.kt`, two lines in `FolderReveal.run` |
| A dock of up to three rows | `data/DockRows.kt` (ranks `page * perPage + row * dockCount + column`, `regrid` when the rows change), `ui/DockGridLayout.kt` (the `dockBar` in `activity_launcher.xml` and the Dock preview's bar); pref `dockRows`, `LauncherViewModel.setDockRows`, `LauncherRepository.regridDock`; `DockRows.slots` in `ItemMoveActions` and the view model's dock slots; `renderDock`'s rank base; the row in `LiveDragController.dockHit`; the Dock rows slider and its line in `detekt-baseline.xml` |
| Clock and Calendar widgets; the Clock's style per widget (date place, alignment, font, size, opacity, tight digits, gradient, shadow) | `widget/ClockWidgetProvider.kt` (with `WidgetIntents`), `widget/ClockStyle.kt` (`ClockStyles`, by widget id in shared prefs, tested), `widget/ClockDecor.kt` (font, spacing, its look's content colour or wallpaper gradient as the text's colour, the gradient on every line, and a shadow sized to the text, put on by `SupernovaWidgetHostView` after each update, since RemoteViews can't; `WidgetLooks` asks for an update when the look changes), `ui/ClockSection.kt` (its part of the Style screen), `widget/CalendarWidgetProvider.kt`, `CalendarWidgetService.kt`, `CalendarWidgetJob.kt`, `CalendarEvents.kt`, `CalendarPermissionActivity.kt`; `widget_clock*.xml`, `widget_calendar*.xml`, `xml/clock_widget_info.xml`, `xml/calendar_widget_info.xml`, `nebula_widget_dimens.xml`; their manifest entries |
| Search: quick actions (a timer, an alarm, an event, a web address) and the phone's settings | `search/QuickActions.kt` (what a query asks, tested), `QuickActionProvider.kt`, `PhoneSettingsProvider.kt` (its table, `values/nebula_phone_settings.xml`, tested), `OpenPages.kt`; `SearchResult.Action` with a line in `SearchOrchestrator`, `SearchResultsAdapter` and `SearchController`; switches in `SearchBarConfig.finds` (`ui/settings/SearchFindsRows.kt`), as `LauncherPrefs` is full; `SET_ALARM` |
| Widget Style screen: one hold-menu row, Style, for every widget: its own section (Clock, Widget stack, Blur panel), its Look and its Layout, full screen over the wallpaper with the home screen hidden and a live picture of the widget, pinned above the rows by default; the Padding, Scale, Clock style and Stack settings rows and a Blur panel's Widget settings row are gone into it | `ui/WidgetStyleScreen.kt` (`StyleSection`), `ui/WidgetOptionsScreen.kt` (with `WidgetSnapshotView`, background and content drawn apart a few times a second), `ui/DialogRows.kt`, `ui/LookSection.kt`, `WidgetController.layoutSection`, `Theme.Supernova.WidgetOptions` (shows the wallpaper); the pin's choice in the `nebula_widget_options` shared prefs |
| Icon gestures: swipe left, swipe right and double tap on an icon (home, dock, folder), beside upstream's swipe up and down, each with its own action and label | `data/IconGesture.kt` (`IconGesture`, the item's fields read and written in one place; `LauncherItem`'s `swipeActionLeft`, `swipeActionRight`, `doubleTapAction` and their labels, tested), `ui/IconDoubleTap.kt` (holds the tap back for the double-tap timeout, tested), `ui/GestureRows.kt` (the Edit sheets' rows), `attachIconSwipe` in `LauncherActivity`; `PageSwipeGuard.iconClaims` and the dock's page drag stay out of an icon's own sideways swipe |
| Widget look: any widget's background of colour (or the wallpaper gradient) and blurred wallpaper, corners, padding, and a tint and blur on its content (a Clock: its text's colour, a wallpaper gradient too) | `widget/WidgetLooks.kt`, `ui/LookSection.kt` (`LookWidget`; warms the blurs on opening), kept as a Blur panel's is (`BlurPanelConfig`'s `paddingDp`, `contentColor`, `contentBlur`, `gradient`, `contentGradient`, tested; no look stored, nothing changes); `SupernovaWidgetHostView` hook 8 (`contentTint`, `contentBlurPx` as a `RenderEffect` from Android 12, `lookCornerPx`), and hook 5 now calls `WidgetLooks.apply` |
| Widget scale: any widget's content zoomed 50-200 %, in its Style screen | `WidgetScale` in `data/StackStyle.kt` (`LauncherItem.widgetScale`, tested), `SupernovaWidgetHostView.contentScale`, `WidgetSizing.laidOutSize` (the widget is told the box inside its padding, divided by the zoom) |
| Wallpaper gradients as a colour: a row in the picker under the wallpaper's colours, each pair of them, the main one, each colour alone and the main one against its opposite, dark to light, made vivid, the wallpaper's colours vivid among its colours, and for the one picked a Gradient drawer with a Brightness bar and eight directions, for a surface's colour (Style sheet's Surface slot, Blur panels, widget looks) | `ui/theme/WallpaperGradient.kt` (`WallpaperGradient`, `GradientPick`, `WallpaperGradients` tested, `SurfaceGradients`), `ui/theme/GradientDirection.kt`, `ColorSpec.gradient`, `gradientIndex`, `gradientLight`, `gradientFlip` (old, read as a turn) and `gradientAngle` (tested), `ui/settings/color/GradientRow.kt` with `PaletteSwatches.offersGradient`; `Styles.resolve` notes the gradient surfaces from the styles as drawn, in the mode showing (`SurfaceGradients.noted`). Every surface sets its colour through `SurfaceGradients.fill` or `SurfaceShapes.background(..., surface)` / `fill`: the dock (`LauncherActivity`), drawer sheet (`DrawerController`), folder (`FolderPopup`), menus (`MenuPlate`, `SupernovaPopupMenu`), list panels (`ListBackgrounds`), the search window (`SearchController`), and `BackdropDrawable.setColor` for the blurred ones; new upstream code colouring a surface must too |
| Widget stacks: up to four widgets in one spot, swiped in a loop and clipped to their box; placed from the picker as Widget stack, with Stack settings (swipe direction, dots, background, padding, turning by itself) | `data/WidgetStacks.kt` (every widget id of an item, tested; `LauncherItem.stacked`), `data/StackStyle.kt` (`LauncherItem.stackStyle`, tested), `ui/WidgetStackView.kt` (swipe tested), `ui/WidgetStackMenu.kt`, `ui/StackSection.kt` (its part of the Style screen); `widget/WidgetStackProvider.kt` is only the picker entry, which `WidgetController.bind` turns into a pick of the first widget (`Target.Workspace.asStack`); in upstream's code `WidgetController`, `PendingWidget`, `RestoredWidgets`, `PackageRemoval` and `persistedWidgetIds` ask `WidgetStacks`, and `setWidgetId` takes a place in the stack. New upstream code that reads `appWidgetId` of an item must ask it too, or the orphan sweep deletes live widgets |
| New folder in the drawer (first, in the tab showing) and on the home screen, with Smart folders on or off | `data/NewFolders.kt` (tested), `ui/NewFolder.kt`; rows in `LauncherActivity`'s menus, `ui/ChecklistFilter.kt` (tested; `AppChecklist`'s choice of a tab's own apps or all), `LauncherViewModel.createGroup`; a tab no longer lists the apps its folders show (`DrawerController.tabContent`); Show folders first is always offered |
| App lists as a full page with a tray of what is picked on top, and the widget picker, both in the settings pages' colours | `ui/PickerLook.kt` (the colours, as values; `menu` for the choice menus in Settings), `ui/IconTray.kt`, `ui/AppTraySheet.kt`, `sheet_app_tray.xml`, `item_icon_tray.xml`; `ui/AppChecklist.kt` is rewritten on them (its callers pass a `PickerLook`), hooks in `WidgetPickerAdapter` (`look`, `shapeAsCard`), `WidgetPickerSheet` and `HomeEditController` |
| Every other sheet in the settings pages' colours too, and the plain list dialogs as sheets | `ui/SettingsContext.kt` (a context with the colour resources rewritten: an upstream sheet only opens and inflates with it), `ui/PickSheet.kt` and `sheet_pick.xml` (one or several from a short list, in place of `setItems` and `setMultiChoiceItems`); `OpenDialogs.ownerOf`. Hooks in the Edit, icon picker, folder, feed, action and activities sheets, New group, Motion, Icon shape and Icon pack. Confirmations and name prompts stay dialogs |
| A font file of one's own for labels | `ui/OwnFont.kt` (tested), `ui/settings/OwnFontPicker.kt`; `LabelFont.OWN`. The file is in the app's storage and not in backups |
| App shortcuts and Make private as choices in Popup menu items | `ui/LaterPopupRows.kt` (how lists saved before them read, tested); `PopupExtraRow.SHORTCUTS` and `LOCK`, `menuShortcuts` in `LauncherActivity` |
| Private apps (`lockedApps` in code), behind the phone's lock and apart from the hidden ones | `ui/AppLock.kt` (with `ConfirmCredentialActivity` for Android 9), `ui/LockedAppsCard.kt` (on `PrivateSpaceCard.host`), `ui/LockedAppsPicker.kt` (also Settings > App drawer), `search/LockedAppsSearchProvider.kt` (tested); pref `lockedApps`, left out in `LauncherViewModel.visibleApps`, `appsForPicking` and the smart folders; `lockedAppsCard`, `openLockedApps`, the guard in `launchApp`, `addLockedAppsRow` in the tabs' and the search bar's menus, and `addLockAppRow` in `LauncherActivity`; `USE_BIOMETRIC` |
| About opens on the logo, name and version, the chip in place of upstream's Version row | `ui/settings/AboutBanner.kt` (with its holder), `item_setting_about_banner.xml`, `bg_about_version_chip.xml`, string `about_tagline`; `AboutBanner()` first in the About section of `SettingsCatalogue`; in `SettingsAdapter`, `TYPE_ABOUT_BANNER` and its branches, and left out of `isGroupCard` |
| Settings pages: reset to default (a row's long press, a page's More menu, Undo), a default mark on bars, blocks that open when a change brings their rows, search hits that act, Revert in colour sheets, the picker on swatches with any colour behind the palette button, the schedule as one sheet, the preview open over the rows, folding to a strip from its chevron (`previewFold`) and, with Collapse previews on scroll (Settings look page, kept in `settings_ui_state`), on a scroll unless pinned (`previewPin`, kept per page; opened again after a scroll folded it, it pins), the Popup menu page and the regrouped Drawer, Folders, Feed, Search and Backup pages | `ui/settings/RowReset.kt` (with `SettingItem.reset`, set by `Toggle`, `Slider`, `Rows.choiceText`, `Rows.color`, `gestureRow` and `MotionChoiceSheet.Rows`), `SettingsResets.kt`, `RowLongPress.kt` (with `orphanNests`), `DefaultTick.kt`, `PageTitle.kt` (the toolbar's title and the line under it), `PageTrail.kt` (Back returns the way the pages were opened, in place of upstream's fixed parents; those, `subPageParents`, are what it climbs through from a page opened from outside Settings, the drawer's groups included), `PreviewFold.kt` (with `PreviewController.onTouched` and `PreviewPane.onMeasure`), `ThemeScheduleSheet.kt` and `sheet_theme_schedule.xml`; in `SettingsAdapter`, `onResetRow`, `defaults`, `checksNests` and `openRevealed`; in `SettingsActivity`, `resets`, `previewFold`, `holdPreviewFrame`, `hitRow` and `settingsMoreButton`; `styleRevert` in `sheet_style_picker.xml`; `colorCustom` in `view_color_picker.xml`; strings in `values/nebula_settings_strings.xml`; the popup menu's page, section `group_popup` in `SettingsCatalogue`, in the main list with `ic_settings_popup.xml` |
| Importing another launcher's backup asks what to bring: home screen, drawer tabs, app names, each drawer folder. Folders alone are added beside the drawer's own, and the names the user gave here stay | `ui/ImportChecklist.kt`, hooked into `BackupTransfer`; `data/imports/ImportPick.kt`, `DrawerImport.kt` (the drawer part, taken out of `LayoutConverter`) and `AppNames.kt`; `LauncherRepository.importLayout` takes a `PickedLayout` |
| Exported backups, icons and the crash log are named Nebula | `ui/ExportNames.kt`, used in `BackupTransfer` and `SettingsActivity` |
| An automatic backup's date, read in one place for the row and its list | `data/AutoBackupName.kt` |
| The same dark palette for everything else: dialogs, sheets, menus, and the drawer, folders and dock by default, in place of upstream's navy | `values-night/colors.xml`, `DOCK_BASE_RGB`, `raised` in `SettingsColors.resources` (Settings' own dialogs); `NebulaPaletteTest` fails if a sync brings the navy back |
| Settings light or dark in Nebula's palette, in the launcher's mode (`theme_mode`, on a card of its own on the Theme page) | `values/nebula_settings_colors.xml` and its `values-night` twin (`settingsText`, `settingsNav` and `settingsDivider` in `colors.xml` point at it) |
| Settings look: one page for Settings' own Color palette (System goes over everything else there) and style | `ui/settings/SettingsLookPage.kt`, linked from `ThemeCards.others`; `ui/theme/SettingsColors.kt` (Material 3 tones laid over the settings colour resources by `AccentTheme.applySettingsAccent`, and read by `Styles.resolve` for the Settings default; `CustomAccent.textColors` takes its text); `ui/settings/SettingsColorsRow.kt`, its Color palette row; pref `settingsColors`; the `settingsBase*` colours in `nebula_settings_colors.xml`; `SettingsActivity.recreateForAccent` recreates on a change |
| A Settings window preview, light or dark | `ui/settings/preview/SettingsWindowPreview.kt`; shown by `StyleSheetBackdrop` for the Settings style and by `SolidColorSheet` when a pick has `windowPrefs` (Settings colors); the card colour rule is `SettingsColors.cardOn`, shared with `SettingsActivity` |
| Material You, or the wallpaper's or a picked colour's tones: the Theme page's Color palette, over the colours picked before it for a surface, its border or the accent, and for the Clock and Calendar widgets; one picked while it is on wins over it | `ui/theme/MaterialSurfaces.kt`; `StyleConfig.material` (in the style config, so whatever redraws on that redraws on this), put on by `MaterialSurfaces.drawn` for `SurfaceStyleResolver`, `ResolvedStyles.widget`; the row `ui/settings/PaletteRow.kt`; `widget/WidgetTheme.kt` (its colours kept in shared prefs for the widgets), synced in two lines of `LauncherActivity`; `bg_widget_panel_solid.xml`; `MaterialSurfaces.accent`, read by `AccentTheme`; `ColorPickerPanel.colorsLocked` leaves a kind's colour sheet its opacity and blur; `ui/theme/MaterialOverrides.kt`, the colours picked over it, kept in `StyleConfig.over` and `folderIconOver`, read and written by the colour sheet, `BorderSettings` and `SettingsActivity.showFolderIconEditor` |
| Nebula's version, upstream's with a release number on it, and `-dev.<n>` on test builds (`-PnebulaDev=<n>`) | `nebula/release.properties`, read in `app/build.gradle.kts` |
| The store listing F-Droid shows: names and texts by `nebula/rebrand-strings.ps1`, `icon.png` by `make_icons.py --listing` | `fastlane/metadata/android` |
| Hidden and private apps in Search by index | `ui/IndexReveal.kt`, `ui/IndexMenu.kt` |
| The Index list and App list chips on its settings preview | `ui/settings/preview/IndexPreviewPage.kt`, `IndexPreviewChips.kt`, put in by `SettingsPreviewView.buildIndex` |
| This README | `README.md`, which always keeps Nebula's side in a merge (`.gitattributes`) |

The code namespace stays `com.supernova.launcher` on purpose. Renaming it
would change the package line and imports of every source file, and then
nearly every upstream commit would conflict. Users never see it.
Nebula's icons are new files beside upstream's, never edits to them, so an
upstream icon change merges cleanly and simply goes unused.
`NebulaBrandingTest` fails when a merge brings back the Supernova name, its
icons, or a shortcut that opens the official app.

## Remotes and branches

| Name | What it is |
|---|---|
| `origin` | jwlei/nebula-launcher, this fork |
| `upstream` | tanujnotes/Supernova |
| `main` | Public releases only. Moves when `dev` is merged for one; every public release is tagged from it |
| `dev` | Where the work happens. Test builds are made from it: the `nebula-dev` pre-release |
| `feat/<topic>` | A larger change, off `dev`, merged back into it |
| `sync/upstream-<version>` | One upstream update, off `dev`, merged back into it |

Nebula follows `upstream/main`, Supernova's releases. Supernova merges its
`dev` into `main` with a merge commit, so `upstream/main` only ever moves
forward and its history is the same commits Nebula already has.

One-time setup in a fresh clone:

```
git remote add upstream https://github.com/tanujnotes/Supernova.git
git config merge.ours.driver true
```

The second line turns on the `merge=ours` rule in `.gitattributes`, which
keeps Nebula's README in every merge.

## Taking in a Supernova release

```
git fetch upstream
git switch -c sync/upstream-v0.3.4 dev
git merge upstream/main
```

If `strings.xml` conflicts, resolve each conflicted block, not the whole
file: Nebula has strings of its own, which `git checkout --theirs` would drop.
A block that only differs by the name takes upstream's side. Then re-apply the
name:

```
powershell -File nebula/rebrand-strings.ps1
git add app/src/main/res
```

Then run the checks, push, and open a pull request into `dev`:

```
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:detekt
```

To take only some upstream commits, cherry-pick them onto a `sync/` branch
instead: `git cherry-pick -x <sha>` (`-x` records where each one came from).
A cherry-picked commit is a copy, so when the full release is merged later,
git may show the same change twice. Prefer whole merges.

## Releasing

Nebula's version is upstream's: Nebula 0.3.5 is built on Supernova 0.3.5.
`nebula/release.properties` holds its two lines written out whole, because
F-Droid reads them with a regex and can't run Gradle; the build fails if they
don't follow upstream's version in `app/build.gradle.kts`:

| Release | versionName | versionCode |
|---|---|---|
| Dev releases on 0.3.5 | `0.3.5-dev.1`, `0.3.5-dev.2`, ... | 3500 |
| Nebula 0.3.5 | `0.3.5` | 3500 |
| Nebula 0.3.6 | `0.3.6` | 3600 |

Tags and APK names are made from versionName (`nebula-v0.3.5`,
`nebula-0.3.5.apk`): F-Droid's recipe finds the APK by it.

There are two kinds. A **public release** is built from `main`, once `dev` is
merged into it: this is what GitHub shows as latest, and what F-Droid and Play
would carry. A **dev release** is a test build from `dev`, built with
`-PnebulaDev=<n>`. There is only ever one on GitHub: the pre-release
`nebula-dev`, which each new build replaces, so the release page's link stays
the same. The title and the APK's name have the version
(`nebula-0.3.5-dev.3.apk`), so a downloaded file says which build it is. n starts at 1 for each
upstream version and only goes up, also after that version's public release; the
tag of each build (`nebula-v0.3.5-dev.2`) stays on the PC that made it.

Every build on one upstream version has the same app id, key and versionCode,
so each installs over the last, dev or public (Android refuses only a lower
code). A store offers only a higher one, so a phone on a dev build gets the
public release by hand.

versionCode is upstream's x 100, so the next upstream version is always higher;
a sync sets both lines to it. The two digits left over are for a public fix that
can't wait for upstream (3501 and `0.3.5.1`), or for a count of Nebula's own if
it parts from upstream. Nothing else uses them.

The count was started over on 2026-12-14 with Nebula 0.3.5 (3500). Builds before
it went up to 3537, and have to be uninstalled before anything lower installs.

For a dev release, steps 1 to 3 on `dev`. For a public one, step 1 on `dev`,
then merge `dev` into `main` (`git merge --no-ff dev`) and push it, steps 2 and
3 on `main`, and merge `main` back into `dev`.

1. Update the documents, in the release's own commit. The first two are for
   public releases only: a dev release writes no changelog, and the public
   one's covers everything since the last public release, in place of any
   entries and note files dev releases on that version left.
   - `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`: the
     release's notes, which the APK carries: its features, up to five `- `
     lines of a few words, no numbers or where a setting moved. Everything
     else is the one line "Smaller improvements and fixes."
     (`ReleaseNotesTest` checks it). Settings > About > What's new
     lists every release on the installed Supernova version together
     (`ReleaseNotes`), so each file holds only its own release's changes.
   - `CHANGELOG.md`: the release under its Supernova version's heading
     (0.x.x), with the date and its features in the same style, more than five
     if there are; "Unreleased" is kept as short.
   - `README.md` ("What's different from Supernova") for a feature people should know of.
   - This file's "What differs from Supernova" for any new file or hook.
   - `PRIVACY.md` when the release reads, stores or asks for anything new.
2. `./gradlew --no-daemon :app:assembleRelease -x :app:lintVitalRelease`, with
   `-PnebulaDev=<n>` for a dev release (`lintDebug`, run before, covers
   the lint left out). The release key
   is read from `local/keystore.properties` (not in git).
3. Tag `nebula-v<version>`, push the tag, and attach
   `app/build/outputs/apk/release/app-release.apk` to a GitHub release
   "Nebula <version>" as `nebula-<version>.apk`. A dev release replaces the
   `nebula-dev` pre-release instead, with the APK as `nebula-<version>-dev.<n>.apk`; its own
   tag stays local (so never `git push --tags`).

Every Nebula APK must carry the same key, or it can't update the installed one.
