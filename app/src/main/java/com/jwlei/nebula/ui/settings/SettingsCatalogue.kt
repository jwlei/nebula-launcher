package com.jwlei.nebula.ui.settings

import androidx.core.graphics.toColorInt
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.theme.AccentTheme
import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.NebulaApp
import android.graphics.Color
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.GlassPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.OwnSettings
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.SearchWindowMode
import com.jwlei.nebula.data.withBadge
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withIcons
import com.jwlei.nebula.data.withIndex
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.data.withSearch
import kotlin.math.roundToInt
import com.jwlei.nebula.ui.BadgePosition
import com.jwlei.nebula.ui.BadgeStyle
import com.jwlei.nebula.ui.DockBgStyle
import androidx.annotation.StringRes
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.search.WebProvider
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerIndexButton
import com.jwlei.nebula.ui.DrawerOpenCurve
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DrawerBarPlacement
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.DrawerSearchBarConfig
import com.jwlei.nebula.ui.SearchBarButtons
import com.jwlei.nebula.ui.SearchBarChip
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.IndicatorStyle
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.OwnFont
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.LabelStyler
import com.jwlei.nebula.ui.LaunchAnimation
import com.jwlei.nebula.ui.NavBarButtons
import com.jwlei.nebula.ui.StatusBarIcons
import com.jwlei.nebula.ui.editDrawerExtras
import com.jwlei.nebula.ui.editSearchBars
import com.jwlei.nebula.ui.isShown
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.placedAt
import com.jwlei.nebula.ui.withShown
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.HexColor
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.settings.color.Preset
import com.jwlei.nebula.ui.settings.color.Presets
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import com.jwlei.nebula.ui.theme.ThemeMode
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.settings.groups.GroupListBuilder
import com.jwlei.nebula.ui.ScrollEffect

// The single registry of every setting, grouped into sections. Adding a
// setting means adding one entry here once its pref field and setter exist.
object SettingsCatalogue {

    // Dialogs and system flows live in SettingsActivity; the catalogue only
    // needs to trigger them. Every hook defaults to a no-op so the settings
    // search index can instantiate the catalogue purely for its titles.
    // Every action a row can take; a caller names only what it handles.
    @Suppress("LongParameterList")
    class Actions(
        // Every plain single-choice setting: the catalogue builds the Choice
        // (its values, labels and setter) and the activity only shows it.
        val pickChoice: (Choice) -> Unit = {},
        // Any color and its opacity (ColorSheet): the setting as the sheet
        // opens on it, and the write.
        val pickColor: (ColorPick, (String) -> Unit) -> Unit = { _, _ -> },
        // One solid colour (SolidColorSheet): the title, the colour now,
        // named presets ahead of the palette, and the write.
        val pickSolidColor: (SolidColorPick) -> Unit = {},
        val pickIconPack: () -> Unit = {},
        val pickIconShape: () -> Unit = {},
        val resetCustomIcons: () -> Unit = {},
        val resetHiddenLabels: () -> Unit = {},
        val clearIconCache: () -> Unit = {},
        val exportIcons: () -> Unit = {},
        val managePermission: (LabsPermission) -> Unit = {},
        val pickDesktopGrid: () -> Unit = {},
        // Nebula: where a new wallpaper comes from (WallpaperSources).
        val pickWallpaper: () -> Unit = {},
        val editThemeSchedule: () -> Unit = {},
        val showLicense: () -> Unit = {},
        val showWhatsNew: () -> Unit = {},
        // Nebula: the settings off their default (ChangedPage).
        val showChanged: () -> Unit = {},
        // Nebula: an icon pack for the apps in some places (PlacedIconsSheet).
        val showPlacedIcons: () -> Unit = {},
        // Nebula: what Smart folders would make, to tick (SmartGroupsSheet).
        val showSmartGroups: () -> Unit = {},
        val editGesture: (Gesture) -> Unit = {},
        val editHomeButton: () -> Unit = {},
        // Nebula: the action picker for a gesture kept elsewhere than the
        // Gestures page (its title, what it offers, what a pick writes).
        val pickAction: (Int, List<GestureAction>, (GestureBinding) -> Unit) -> Unit = { _, _, _ -> },
        val pickLockMethod: () -> Unit = {},
        // Nebula: Root as the lock method (RootLockRow): asked for, then kept.
        val pickRootLock: () -> Unit = {},
        val editHiddenApps: () -> Unit = {},
        // Nebula: the Private apps (ui/AppLock), past the phone's lock.
        val editLockedApps: () -> Unit = {},
        // Nebula: the labels' own font file (OwnFontPicker): picked, then
        // what to do once it reads as a font, or removed.
        val changeFontFile: (remove: Boolean, then: () -> Unit) -> Unit = { _, _ -> },
        val editSearchChips: () -> Unit = {},
        val pickDrawerGrid: () -> Unit = {},
        // Show keyboard turned on while the drawer field opens global
        // search: asks to turn that off (#482).
        val editFolderIcon: () -> Unit = {},
        val editBadgedApps: () -> Unit = {},
        val postTestBadge: () -> Unit = {},
        val openPaletteDialog: () -> Unit = {},
        // The Custom engine's URL; select: Custom becomes the engine on Save.
        val editSearchUrl: (select: Boolean) -> Unit = {},
        val openStylePicker: (SurfaceId) -> Unit = {},
        // Nebula: a kind's general style, in the same sheet.
        val openGeneralPicker: (com.jwlei.nebula.ui.theme.SurfaceGroup) -> Unit = {},
        // A surface's page from the Theme page, landing on its row (the
        // page's title, the row's), with back returning to Theme.
        val showSurface: (Int, Int) -> Unit = { _, _ -> },
        val showAutoBackups: () -> Unit = {},
        val pickBackupFolder: () -> Unit = {},
        val exportBackup: () -> Unit = {},
        val importBackup: () -> Unit = {},
        // Phase 8 backup extras: ACTION_SEND a fresh export, factory-reset
        // the layout and prefs, re-run the onboarding wizard, and the
        // exit-and-relaunch process restart.
        val shareBackup: () -> Unit = {},
        val resetToDefaults: () -> Unit = {},
        // Nebula: every colour back to Nebula's own (ColorReset), asked first.
        val resetColors: () -> Unit = {},
        // Nebula: the A-Z list's favorites (FavoritesSheet).
        val editFavorites: () -> Unit = {},
        // Nebula: the drawer dock's entries (DockEntriesSheet).
        val editDrawerDock: () -> Unit = {},
        // Nebula: the presets' gallery (PresetSheet).
        val openPresets: () -> Unit = {},
        // Nebula: the user's own themes (ThemesSheet).
        val openThemes: () -> Unit = {},
        // Nebula: a screen's home screen copied from the main one again
        // (ScreenLayoutRows), asked first.
        val restartScreen: (com.jwlei.nebula.modes.ScreenKind) -> Unit = {},
        val quickStart: () -> Unit = {},
        val restartLauncher: () -> Unit = {},
        // Nebula: Language and app's rows (LauncherSettingsPage).
        val pickLanguage: () -> Unit = {},
        val openDefaultLauncher: () -> Unit = {},
        val resetPermissionAsks: () -> Unit = {},
        // About > Crash log: share the crash handler's log, or clear it.
        val showCrashLog: () -> Unit = {},
        // Fired only on a genuine user enable, so the activity can route to
        // the notification-access screen when permission is missing.
        val onBadgesEnabled: () -> Unit = {},
        // Nebula: an override switched on started from what is drawn; a bar
        // offers what it kept before (OverrideStart).
        // Nebula: a bar with Undo for a change kept outside the prefs.
        val undoBar: (CharSequence, () -> Unit) -> Unit = { _, _ -> },
        // Gestures that need the accessibility service, and the device-admin
        // lock method: why, then the system screen.
        val explainAccessibility: () -> Unit = {},
        val requestDeviceAdmin: () -> Unit = {},
        // Fired on a genuine user enable, so the activity can run the
        // READ_CONTACTS runtime request when it isn't granted yet.
        val onSearchContactsEnabled: () -> Unit = {},
        val editPopupRows: () -> Unit = {},
        // Feed page: contextual permission requests on genuine enables (the
        // contacts-search pattern), the custom-cards manager, and the
        // notification-access deep link for the media card note row.
        val onFeedCalendarEnabled: () -> Unit = {},
        val onFeedContactsEnabled: () -> Unit = {},
        val editCard: (com.jwlei.nebula.feed.FeedCard) -> Unit = {},
        // Add card: the add sheet.
        val addCard: () -> Unit = {},
        val openNotificationAccess: () -> Unit = {},
        // Opens a section by title (a built-in card's own settings page,
        // the Desktop search bar page).
        val openSection: (Int) -> Unit = {},
        // Nebula: a row on another page (the page's title, the row's), flashed
        // as a search landing is.
        val openRow: (Int, Int) -> Unit = { _, _ -> },
        // Nebula: one widget's own page, by its key (WidgetTarget).
        val openItem: (String) -> Unit = {},
        // Blur: take the wallpaper's picture now (ui/backdrop).
        val captureWallpaper: () -> Unit = {}
    )

    // Builds the rows whose tap offers one value out of a list. The pick
    // itself is the activity's (Actions.pickChoice), shown as a menu under
    // the row; what the row offers, what it shows as current and what a
    // pick writes all live here with the row.
    internal class Rows(
        private val context: Context,
        private val viewModel: LauncherViewModel,
        private val actions: Actions
    ) {
        // Under a switch that needs notification access: shown while the
        // switch is on and the access is missing, and a tap goes to grant it.
        fun needsNotificationAccess(
            @StringRes summary: Int,
            on: (LauncherPrefs) -> Boolean
        ): SettingItem.Row =
            warningRow(context, R.string.feed_media_needs_access, summary, actions.openNotificationAccess) {
                on(it) && !com.jwlei.nebula.notification.NebulaNotificationListener.isEnabled(context)
            }

        // One of `values`, each named by a string resource; the subtitle is
        // the current value's name unless given.
        fun <T> choice(
            @StringRes title: Int,
            values: List<T>,
            current: (LauncherPrefs) -> T,
            label: (T) -> Int,
            subtitle: (LauncherPrefs) -> CharSequence? = { context.getString(label(current(it))) },
            visibleIf: (LauncherPrefs) -> Boolean = { true },
            onPick: (T) -> Unit
        ): SettingItem.Row = choiceText(title, values, current, { context.getString(label(it)) }, subtitle, visibleIf, onPick)

        // As choice, for values that name themselves.
        fun <T> choiceText(
            @StringRes title: Int,
            values: List<T>,
            current: (LauncherPrefs) -> T,
            label: (T) -> CharSequence,
            subtitle: (LauncherPrefs) -> CharSequence? = { label(current(it)) },
            visibleIf: (LauncherPrefs) -> Boolean = { true },
            onPick: (T) -> Unit
        ): SettingItem.Row = SettingItem.Row(
            title,
            subtitle = subtitle,
            onClick = { pick(title, values, values.indexOf(current(viewModel.state.value.prefs)), label, onPick) },
            visibleIf = visibleIf
        ).apply { resettable(RowReset({ a, b -> current(a) != current(b) }) { onPick(current(it)) }) }

        // Any color and opacity, in the color sheet the folder plate and the
        // style surfaces use (it had nine fixed colors). The row shows the
        // color in force, its dot and its name: a curated one by name, any
        // other by hex. `default` is Default's color in the sheet.
        fun color(
            @StringRes title: Int,
            current: (LauncherPrefs) -> String,
            subtitle: (LauncherPrefs) -> CharSequence? = {
                colorLabel(context, current(it), android.graphics.Color.WHITE)
            },
            default: Int = android.graphics.Color.WHITE,
            onPick: (String) -> Unit
        ): SettingItem.Row = SettingItem.Row(
            title,
            subtitle = subtitle,
            onClick = { actions.pickColor(ColorPick(title, current(viewModel.state.value.prefs), default), onPick) },
            look = SettingItem.RowLook(swatch = { swatchOf(current(it)) })
        ).apply { resettable(RowReset({ a, b -> current(a) != current(b) }) { onPick(current(it)) }) }

        // Shows the choice now: for rows built by hand and for controls that
        // are not rows (the Label card's font).
        fun <T> pick(
            @StringRes title: Int,
            values: List<T>,
            selected: Int,
            label: (T) -> CharSequence,
            onPick: (T) -> Unit
        ) {
            actions.pickChoice(Choice(title, values.map(label), selected, { onPick(values[it]) }))
        }

        // A gesture's row: its name, what it does now (a launch shows its
        // target), and the action picker on tap.
        // Nebula: note, a line under the action (FeedSwipe).
        fun gestureRow(
            gesture: Gesture,
            note: (LauncherPrefs) -> CharSequence? = { null }
        ): SettingItem.Row = SettingItem.Row(
            GestureTitles.of(gesture),
            subtitle = { prefs ->
                // Nebula: the style's on the home screen, as the Gestures page's other rows.
                val binding = GestureDefaults.decode(HomeScreens.onHome(prefs).gestures.gestureBindings)[gesture]
                    ?: GestureBinding(GestureAction.NONE)
                listOfNotNull(bindingLabel(context, binding, viewModel), note(prefs)).joinToString("\n")
            },
            onClick = { actions.editGesture(gesture) }
        ).apply {
            fun binding(prefs: LauncherPrefs) =
                GestureDefaults.decode(HomeScreens.onHome(prefs).gestures.gestureBindings)[gesture]
                ?: GestureBinding(GestureAction.NONE)
            resettable(
                RowReset({ a, b -> binding(a) != binding(b) }) { viewModel.setGestureBinding(gesture, binding(it)) }
            )
        }

        // What a row whose value goes with another setting writes by.
        val prefs: LauncherPrefs get() = viewModel.state.value.prefs

        // Every row on a search bar's page edits one field of its slice of
        // the searchBarConfig JSON (SearchBarPrefs, editSearchBars).
        fun editDesktopBar(change: (DesktopSearchBarConfig) -> DesktopSearchBarConfig) {
            viewModel.editSearchBars { copy(desktop = change(desktop)) }
        }

        fun editDrawerBar(change: (DrawerSearchBarConfig) -> DrawerSearchBarConfig) {
            viewModel.editSearchBars { copy(drawer = change(drawer)) }
        }

        // A button on the bar. Turning one on adds it after the others, so
        // they show in the order they were turned on.
        fun barChip(chip: SearchBarChip) = SettingItem.Toggle(
            SearchBarButtons.label(chip),
            get = { prefs -> SearchBarPrefs.desktopBar(prefs).chips.any { SearchBarChip.fromName(it) == chip } },
            set = { on ->
                editDesktopBar { bar ->
                    val without = bar.chips.filterNot { SearchBarChip.fromName(it) == chip }
                    bar.copy(chips = if (on) without + chip.name else without)
                }
            }
        ).foundByOldName(chip)

        // C3: every font, Custom always among them (CustomFont).
        fun fontPick(current: LabelFont, onPick: (LabelFont) -> Unit) = pick(
            R.string.label_font, CustomFont.offered, CustomFont.offered.indexOf(current),
            { CustomFont.label(context, it) }
        ) { font -> CustomFont.pick(context, actions, font, current) { onPick(font) } }
    }

    // The accent: its dot on the row; the colour picker on a tap, with the
    // fixed accents ahead of the palette, a switch to follow the system's
    // colour (Android 12+, AccentColor.offered), and any other colour saved
    // as Custom.
    private fun accentRow(context: Context, viewModel: LauncherViewModel, actions: Actions): SettingItem.Row {
        val accents = AccentColor.curated
        val presets = Presets(
            R.string.accent_presets,
            accents.map { Preset(it.name, context.getString(EnumLabels.of(it)), context.getColor(it.colorRes)) },
            isSelected = { it == viewModel.state.value.prefs.colors.accentColor.name }
        )
        // The accent as it was: Revert's, and a reset's from the defaults.
        val restore: (LauncherPrefs) -> Unit = { p ->
            viewModel.setAll(
                listOf(
                    PrefWrite(Pref.accentCustom, p.colors.accentCustom),
                    PrefWrite(Pref.accentColor, p.colors.accentColor)
                )
            )
        }
        return SettingItem.Row(
            R.string.accent_color,
            subtitle = { prefs ->
                if (MaterialSurfaces.on(prefs)) {
                    context.getString(R.string.accent_from_palette)
                } else {
                    AccentTheme.customAccent(prefs)?.let { HexColor.format(it, withAlpha = false) }
                        ?: context.getString(EnumLabels.of(prefs.colors.accentColor))
                }
            },
            onClick = {
                val prefs = viewModel.state.value.prefs
                actions.pickSolidColor(
                    SolidColorPick(
                        R.string.accent_color, AccentTheme.color(context, prefs), presets,
                        onPreset = { pickAccent(viewModel, AccentColor.fromName(it)) },
                        follow = FollowOption(
                            R.string.accent_follow_system,
                            context.getColor(AccentColor.SYSTEM.colorRes),
                            prefs.colors.accentColor == AccentColor.SYSTEM
                        ) { pickAccent(viewModel, AccentColor.SYSTEM) }
                            .takeIf { AccentColor.SYSTEM in AccentColor.offered() },
                        onColor = { color -> pickAccent(viewModel, AccentColor.CUSTOM, color) }
                    ).apply {
                        windowPrefs = { shown -> accentShown(viewModel.state.value.prefs, shown) }
                        revert = { revertAccent(viewModel, prefs) }
                    }
                )
            },
            look = SettingItem.RowLook(
                R.drawable.ic_tab_style, swatch = { AccentTheme.color(context, it) }
            )
        ).apply {
            resettable(
                RowReset(
                    { a, b ->
                        a.colors.accentColor != b.colors.accentColor || a.colors.accentCustom != b.colors.accentCustom
                    }, apply = restore
                )
            )
        }
    }

    // A stored colour's curated entry; one not in the list reads as Default.
    private const val ANDROID_16 = 36

    // The reasons rows on other pages are greyed (SettingItem.blockedWhen).
    // The desktop bar under the dock holds the dock's background clear of
    // the screen's foot and sides, so the settings that let it reach them
    // say why they do nothing. Nebula: the bar as the home screen has it,
    // which is none in the A-Z list, whose dock the Dock page sets too.
    private val barByDock: (LauncherPrefs) -> SearchBarPlacement = {
        SearchBarPlacement.onHome(it, SearchBarPrefs.desktopBar(it))
    }
    private val barUnderDock: (LauncherPrefs) -> Int? = { prefs ->
        R.string.needs_bar_off_dock_bottom.takeIf { barByDock(prefs).underDock }
    }

    // Nebula: the animations have a page of their own (LauncherSettingsPage).
    private val animationsOff = LauncherSettingsPage.animationsOff
    private val phoneAnimationsOff = LauncherSettingsPage.phoneAnimationsOff

    // The settings rows hide behind (SettingItem.hiddenWhen), shared by
    // every row that waits on them.
    private val dockBgHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOn(R.string.dock_bg_style, it.dock.dockBgStyle == DockBgStyle.NONE)
    }

    // A whole feature off, by its switch or its None: the rows it governs
    // stay listed, greyed, and a tap on one leads to it (SettingItem.waitsOn;
    // blockedWhen gives the reason when it is on another page). A row that
    // doesn't apply to the choice made, or only refines a switch that is
    // off, is hidden instead (hiddenWhen) (#406).
    // Nebula: the dock of the home screen showing. The List style keeps a
    // dock switch of its own (HomeList.dock), and the Dock page is that
    // dock's too, so its rows go by that switch while the list is on.
    private val dockOn: (LauncherPrefs) -> Boolean = { HomeScreens.onHome(it).dock.dockEnabled }
    private val dockOff: (LauncherPrefs) -> Boolean = { !dockOn(it) }
    // The engine and its chips matter while search reaches the web.
    private val webSearchOff: (LauncherPrefs) -> Boolean = { !it.search.searchWeb }

    private val feedOff: (LauncherPrefs) -> Boolean = { !it.feed.feedEnabled }
    private val badgesOff: (LauncherPrefs) -> Boolean = { !it.badge.badges }
    private val indicatorOff: (LauncherPrefs) -> Boolean = { !OffSwitch.INDICATOR.isOn(it) }
    private val statusBarOff: (LauncherPrefs) -> Boolean = { it.screen.hideStatusBar }
    // Nebula: the Home button's action in the style on the home screen.
    private val homeButton: (LauncherPrefs) -> GestureBinding = HomeButtonReset::current

    private val desktopGlassHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        dependsOn(R.string.surface_colors, SearchBarPrefs.desktopBar(it).pane != null)
    }
    private val drawerGlassHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        dependsOn(R.string.surface_colors, SearchBarPrefs.drawerBar(it).pane != null)
    }

    // Nebula: a bar's border is drawn round its fill only: none on the
    // home bar's wireframe or round the drawer field's outline.
    private val desktopWireframeHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOff(R.string.search_bar_wireframe, SearchBarPrefs.desktopBar(it).wireframe)
    }
    private val drawerOutlineHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOn(R.string.drawer_bar_filled, !SearchBarPrefs.drawerBar(it).filled)
    }

    // A stored color's name: Default, a curated color by name, any other by
    // hex, with its opacity when it isn't solid ("Red, 50%", "#3F51B5").
    fun colorLabel(context: Context, stored: String, default: Int): String {
        if (stored.isEmpty()) return context.getString(R.string.color_default)
        val color = com.jwlei.nebula.ui.LabelStyler.parseColor(stored, default)
        val rgb = color or OPAQUE
        val named = CURATED_COLORS.firstOrNull { it.second.isNotEmpty() && it.second.toColorInt() == rgb }
        val name = named?.let { context.getString(it.first) }
            ?: String.format(java.util.Locale.ROOT, "#%06X", rgb and RGB)
        val opacity = ColorSheet.percent(color)
        return if (color == rgb) name else context.getString(R.string.color_with_opacity, name, opacity)
    }

    private const val OPAQUE = 0xFF000000.toInt()
    private const val RGB = 0xFFFFFF

    // Its dot; none for Default.
    private fun swatchOf(hex: String): Int? =
        hex.takeIf { it.isNotEmpty() }?.let { runCatching { it.toColorInt() }.getOrNull() }

    val CURATED_COLORS = listOf(
        R.string.color_default to "",
        R.string.color_white to "#FFFFFFFF",
        R.string.color_black to "#FF000000",
        R.string.color_red to "#FFE53935",
        R.string.color_orange to "#FFFB8C00",
        R.string.color_yellow to "#FFFDD835",
        R.string.color_green to "#FF43A047",
        R.string.color_cyan to "#FF00ACC1",
        R.string.color_blue to "#FF1E88E5",
        R.string.color_purple to "#FF8E24AA"
    )

    fun sections(
        context: Context,
        viewModel: LauncherViewModel,
        actions: Actions
    ): List<SettingsSection> {
        val rows = Rows(context, viewModel, actions)
        val glassRows = GlassRows(context, actions)
        // The drawer field's Top or Bottom, on its own page and on the
        // App drawer page.
        val drawerBarLabel = { placement: DrawerBarPlacement ->
            when (placement) {
                DrawerBarPlacement.TOP -> R.string.tab_bar_top
                DrawerBarPlacement.BOTTOM -> R.string.tab_bar_bottom
                DrawerBarPlacement.HIDDEN -> R.string.mode_off
            }
        }
        val drawerBarPlacement = { title: Int ->
            rows.choice(
                title, listOf(DrawerBarPlacement.TOP, DrawerBarPlacement.BOTTOM),
                { SearchBarPrefs.drawerBar(it).place },
                drawerBarLabel
            ) { placement -> rows.editDrawerBar { it.placedAt(placement) } }
        }
        // The desktop bar's placement. Not Home screen widget while a widget
        // stands in for the bar: the piece on the page is the bar itself.
        // The choice already shown writes nothing: a bar still stored as
        // Below dock stays so until another place is picked.
        val desktopBarPlacement = { title: Int ->
            val replaced = viewModel.state.value.prefs.search.searchBarWidgetId != 0
            rows.choice(
                title, SearchBarPlacement.OFFERED.filterNot { it == SearchBarPlacement.WIDGET && replaced },
                { SearchBarPrefs.desktopBar(it).place.offered }, { EnumLabels.offered(it) }
            ) { placement ->
                val free = placement == SearchBarPlacement.WIDGET
                val stands = viewModel.state.value.prefs.search.searchBarWidgetId != 0
                rows.editDesktopBar {
                    if (it.place.offered == placement || free && stands) it else it.placedAt(placement)
                }
                // It lands on the home screen, out of sight from here.
                if (free && !stands) {
                    val hint = R.string.search_bar_free_hint
                    android.widget.Toast.makeText(context, hint, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
        val fitHint = IconFitHint(context)
        // Nebula: a pack's own icons are finished as they are: a theme or
        // glass reaches only the apps it has none for (AppCatalog.drawEdited).
        val packCovers: (LauncherPrefs) -> CharSequence? = { prefs ->
            context.getString(R.string.icon_pack_covers).takeIf { prefs.icons.iconPack.isNotEmpty() }
        }
        val stylePage = LauncherStylePage(viewModel)
        val homePages = { viewModel.state.value.model.pageCount }
        val indexApps = IndexAppsRows(context, viewModel, actions)
        // Nebula: hidden and private apps' own page, linked from App
        // drawer and Search.
        val hiddenApps = HiddenAppsPage(context, viewModel, actions, indexApps)
        val subPages = SubPageLinks(context, viewModel, actions)
        val seeAlso = SeeAlso(context, actions)
        val animations = AnimationRows(context, viewModel, actions)
        // Nebula: the rows every surface page has, and the colour row its
        // border's colour is picked on.
        val template = SurfaceTemplate(context, viewModel, actions)
        val letterRows = DrawerLetterSettings(context, viewModel, actions)
        val tabRows = DrawerTabRows(context, viewModel)
        val tabOrder = DrawerTabOrderRows(context, viewModel, rows, tabRows.noTabs)
        val tabBar = TabBarPage(context, viewModel, actions, rows, tabRows)
        val borderColor = BorderSettings.ColorRow { t, c, d, p -> rows.color(t, c, default = d, onPick = p) }
        val widgetsPage = WidgetsPage(context, viewModel, rows, template, actions)
        val editMode = EditModePage(context, viewModel, rows)
        val searchBars = SearchBarRooms(context, rows)
        val folderWindow = FolderWindowRows(context, viewModel)
        // Nebula: the long-press menu has no corner or margins of its own on
        // the template; its padding, each side its style's until set, and
        // its shadow.
        val popupRoom = SurfaceTemplate.Own(
            room = com.jwlei.nebula.ui.PopupRoom::unset,
            paddingMin = 0,
            parts = SurfaceTemplate.Part.PADDINGS.toSet() + SurfaceTemplate.Part.SHADOW
        )
        val drawerDock = DrawerDockSettings(context, viewModel, template, actions.editDrawerDock)
        // Nebula: Search by index on the template: no corner of its own (it
        // fills the drawer), its side and bottom margins in from the drawer's
        // edges as they were, and the gap between its letters.
        val indexRoom = SurfaceTemplate.Own(
            room = { SurfaceSpacing.INDEX_UNSET },
            parts = setOf(SurfaceTemplate.Part.MARGIN_SIDE, SurfaceTemplate.Part.MARGIN_BOTTOM),
            roomRows = listOf(SpacingRows(context, viewModel).indexGap())
        )
        val listPage = HomeListPage(context, viewModel, actions) { title, current, default, onPick ->
            rows.color(title, current, default = default, onPick = onPick)
        }
        return listOf(
        // Nebula: the launcher as a whole (LauncherSettingsPage).
        LauncherSettingsPage.section(context, viewModel, actions),
        LauncherSettingsPage.animationsSection(context, viewModel, actions),
        hiddenApps.section(),
        widgetsPage.section { t, c, d, p -> rows.color(t, c, default = d, onPick = p) },
        // Nebula: edit mode's page, opened from Home screen's.
        editMode.section(),
        // Nebula: the drawer dock's page, opened from the App drawer's.
        drawerDock.section(
            borderColor, seeAlso.row(DropOverlap.row(context, rows, viewModel), R.string.settings_section_home)
        ),
        SettingsSection(
            R.string.settings_section_home,
            listOfNotNull(
                SettingItem.Preview(PreviewKind.HOME),
                // Nebula: its pages, first (A3): those about a part of it. What
                // else leads away stands in the group it belongs to.
                subPages.desktopBar(),
                subPages.widgets(widgetsPage::summary),
                SettingItem.Header(R.string.group_layout),
                SettingItem.Row(
                    R.string.desktop_grid,
                    subtitle = { context.getString(R.string.grid_value, it.home.gridCols, it.home.gridRows) },
                    onClick = actions.pickDesktopGrid
                ).findsInside(R.string.grid_rows, R.string.grid_cols, R.string.icons_between_cells).resettable(
                    RowReset({ a, b ->
                        a.home.gridCols != b.home.gridCols || a.home.gridRows != b.home.gridRows ||
                        a.home.subgrid != b.home.subgrid
                    }) {
                        viewModel.setAll(
                            listOf(
                                PrefWrite(Pref.gridRows, it.home.gridRows),
                                PrefWrite(Pref.gridCols, it.home.gridCols),
                                PrefWrite(Pref.subgrid, it.home.subgrid)
                            )
                        )
                    }
                ),
                // Nebula (I1): the page's room, folded; its summary as every
                // surface page's ("Padding 8 × 4", across by down).
                SettingsFold.head(R.string.padding_margins) {
                    SettingsFold.pair(context, R.string.padding, it.home.desktopPaddingH, it.home.desktopPaddingV)
                },
                SettingItem.Slider(
                    R.string.home_room_sides,
                    min = 0, max = 48,
                    get = { it.home.desktopPaddingH },
                    set = { viewModel.setDesktopPadding(it, viewModel.state.value.prefs.home.desktopPaddingV) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.withHome { copy(desktopPaddingH = v) } }
                ).nested(),
                SettingItem.Slider(
                    R.string.home_room_ends,
                    min = 0, max = 48,
                    get = { it.home.desktopPaddingV },
                    set = { viewModel.setDesktopPadding(viewModel.state.value.prefs.home.desktopPaddingH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.withHome { copy(desktopPaddingV = v) } }
                ).nested(),
                // Nebula: which home screen it is, while Labs has the styles on.
                LauncherStyleMenu(context, viewModel, actions).picker(),
                SettingItem.Header(R.string.group_icons_labels),
                // The icons' size and the default labels, on their page.
                SettingItem.SectionLink(
                    R.string.settings_section_icons,
                    icon = R.drawable.ic_settings_icons,
                    subtitle = {
                        context.getString(R.string.icons_link_state, (it.icons.iconScale * 100f).roundToInt())
                    },
                    onClick = { actions.openSection(R.string.settings_section_icons) }
                ),
                // Nebula: its labels, and their own look, as the dock, drawer
                // and folders have them.
                SettingItem.Toggle(
                    R.string.home_labels,
                    get = { it.labels.showLabels },
                    set = { viewModel.set(Pref.showLabels, it) }
                )
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.DESKTOP) {
                needsOn(R.string.home_labels, !it.labels.showLabels)
            } + listOfNotNull(
                // Nebula: over the wallpaper's effects, the same choices as edit
                // mode's Wallpapers (WallpaperSources).
                SettingItem.Header(R.string.group_wallpaper),
                SettingItem.Row(
                    R.string.wallpaper_change,
                    subtitle = { context.getString(R.string.wallpaper_change_summary) },
                    onClick = actions.pickWallpaper
                ).describedBy(R.string.wallpaper_change_summary),
                // Nebula: named for what it does here: the home screen has no
                // surface of its own, only the wallpaper.
                SurfaceRows.colors(context, actions, SurfaceId.HOME, R.string.home_tint)
                    .resettable(ColorResets.surface(viewModel, SurfaceId.HOME))
                    .searchableBy(R.string.surface_colors),
                // Nebula: which edges, over the switch it was (EdgeShade).
                rows.choice(
                    R.string.status_dock_shade, com.jwlei.nebula.ui.EdgeShade.entries,
                    { com.jwlei.nebula.ui.EdgeShade.of(it) }, { EnumLabels.of(it) }
                ) { pick ->
                    val on = pick != com.jwlei.nebula.ui.EdgeShade.NONE
                    if (on) viewModel.editDrawerExtras { copy(edgeShade = pick) }
                    viewModel.set(Pref.showScrims, on)
                }.describedBy(R.string.status_dock_shade_summary),
                rows.choice(
                    R.string.wallpaper_scroll, com.jwlei.nebula.ui.WallpaperScrollMode.entries,
                    { com.jwlei.nebula.ui.WallpaperScrollMode.fromPrefs(it) }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.wallpaperScrollMode, it.name) },
                // Left out, not hidden, where the phone blocks the zoom call:
                // that never changes, so search shouldn't find it either.
                SettingItem.Toggle(
                    R.string.wallpaper_zoom,
                    get = { it.home.wallpaperZoom },
                    set = { viewModel.set(Pref.wallpaperZoom, it) }
                ).blockedWhen { animationsOff(it) ?: phoneAnimationsOff(it) }
                    .takeIf { com.jwlei.nebula.ui.WallpaperZoom.supported },
                SettingItem.Header(R.string.group_pages),
                OffSwitch.INDICATOR.row(context, viewModel, R.string.page_indicator) { prefs ->
                    context.getString(R.string.page_indicator_drawer_note)
                        .takeIf { prefs.drawer.drawerStyle == DrawerStyle.PAGED_GRID }
                },
                rows.choice(
                    R.string.page_indicator_look, IndicatorStyle.entries - IndicatorStyle.NONE,
                    { it.home.pageIndicatorStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.pageIndicatorStyle, it) }.waitsOn(R.string.page_indicator, indicatorOff)
                    .searchableBy(R.string.page_indicator).nested(),
                // Default follows the labels' color.
                rows.color(
                    R.string.page_indicator_color, { it.home.pageIndicatorColor }
                ) { viewModel.set(Pref.pageIndicatorColor, it) }
                    .waitsOn(R.string.page_indicator, indicatorOff).nested(),
                // Nebula: only dots have one to mark; the line is one mark for
                // all the pages. Kept in DrawerExtras, as LauncherPrefs is full.
                SettingItem.Toggle(
                    R.string.page_indicator_home,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).indicatorHome },
                    set = { on -> viewModel.editDrawerExtras { copy(indicatorHome = on) } },
                    subtitle = R.string.page_indicator_home_summary
                ).waitsOn(R.string.page_indicator_look) { it.home.pageIndicatorStyle == IndicatorStyle.LINE }
                    .waitsOn(R.string.page_indicator, indicatorOff).nested(),
                SettingItem.Toggle(
                    R.string.page_indicator_auto_hide,
                    get = { it.home.pageIndicatorAutoHide },
                    set = { viewModel.set(Pref.pageIndicatorAutoHide, it) },
                    subtitle = R.string.page_indicator_auto_hide_summary
                ).waitsOn(R.string.page_indicator, indicatorOff).nested(),
                // Nebula: how one turns to the next: what is set about it on
                // another page stands here too.
                seeAlso.row(animations.homePageTransition(), R.string.group_animations),
                SettingItem.Toggle(
                    R.string.home_infinite_scroll,
                    get = { it.home.infiniteScroll },
                    set = { viewModel.set(Pref.infiniteScroll, it) },
                    subtitle = R.string.home_infinite_scroll_summary
                ),
                // Nebula: which page is the home page is picked in edit mode.
                HowToRow.row(context, HowToRow.HowTo.HOME_PAGE)
            ) + stylePage.returnHome().map { seeAlso.row(it, R.string.gestures) } + listOfNotNull(
                SettingItem.Toggle(
                    R.string.remove_empty_pages,
                    get = { it.home.removeEmptyPages },
                    set = { viewModel.set(Pref.removeEmptyPages, it) },
                    subtitle = R.string.remove_empty_pages_summary_short
                ),
                SettingItem.Toggle(
                    R.string.keep_empty_page,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).keepEmptyPage },
                    set = { on -> viewModel.editDrawerExtras { copy(keepEmptyPage = on) } },
                    subtitle = R.string.keep_empty_page_summary
                ).waitsOn(R.string.remove_empty_pages) { !it.home.removeEmptyPages }.nested(),
                // Moving and removing things on the home screen: edit mode and the
                // lock first, then what may land where.
                SettingItem.Header(R.string.group_editing),
                editMode.link(actions),
                // Nebula (K1): the layout's lock, as edit mode's button and
                // the main list's Lock layout have it, and its relock.
                LockRows.home(viewModel),
                LockRows.relock(viewModel),
                SettingItem.Toggle(
                    R.string.auto_add_apps,
                    get = { it.home.autoAddApps },
                    set = { viewModel.set(Pref.autoAddApps, it) }
                ),
                // Nebula: with the Widgets page's switch, which was the narrower
                // of the two, as one choice. Nothing is dropped on a locked layout.
                DropOverlap.row(context, rows, viewModel).waitsOn(R.string.lock_home_layout) { it.home.desktopLocked },
                SettingItem.Toggle(
                    R.string.drag_actions,
                    get = { it.home.dropTargets },
                    set = { viewModel.set(Pref.dropTargets, it) },
                    subtitle = R.string.drop_targets_summary
                ),
                seeAlso.row(LauncherSettingsPage.undo(viewModel), R.string.launcher_settings),
                LockRows.blankIcons(viewModel),
                // Nebula: which way up the home screen is, then the phone's bars
                // (Part E), each row in view.
                SettingItem.Header(R.string.group_system),
                rows.choice(
                    R.string.home_orientation, com.jwlei.nebula.ui.HomeOrientation.entries,
                    { com.jwlei.nebula.ui.HomeOrientation.fromPrefs(it) },
                    // Default is portrait on a phone and rotates on a tablet.
                    { EnumLabels.of(it, com.jwlei.nebula.data.DeviceProfile.isWide(context)) }
                ) { viewModel.set(Pref.homeOrientation, it.name) }.blockedWhen {
                    // Android 16 turns a large screen with the system's
                    // rotation and ignores what an app asks for.
                    R.string.orientation_system_owned.takeIf { _ ->
                        android.os.Build.VERSION.SDK_INT >= ANDROID_16 &&
                            com.jwlei.nebula.data.DeviceProfile.isWide(context)
                    }
                }.searchableBy(R.string.home_orientation_keywords),
                SettingItem.Toggle(
                    R.string.hide_status_bar,
                    get = { it.screen.hideStatusBar },
                    set = { viewModel.set(Pref.hideStatusBar, it) }
                ),
                SettingItem.Toggle(
                    R.string.transparent_status,
                    get = { it.screen.transparentStatus },
                    set = { viewModel.set(Pref.transparentStatus, it) },
                    subtitle = R.string.bar_black_when_off
                ).waitsOn(R.string.hide_status_bar, statusBarOff),
                rows.choice(
                    R.string.status_bar_icons, StatusBarIcons.entries,
                    { it.screen.darkStatusIcons }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.darkStatusIcons, it) }
                    // The navigation buttons can take this color too.
                    .waitsOn(R.string.transparent_status, SystemBarWaits::statusOpaque)
                    .waitsOn(R.string.hide_status_bar, SystemBarWaits::statusHidden).nested(),
                SettingItem.Toggle(
                    R.string.transparent_nav,
                    get = { it.screen.transparentNav },
                    set = { viewModel.set(Pref.transparentNav, it) },
                    subtitle = R.string.bar_black_when_off
                ),
                rows.choice(
                    R.string.nav_bar_buttons, NavBarButtons.entries,
                    { it.screen.navBarButtons }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.navBarButtons, it) }
                    .waitsOn(R.string.transparent_nav, SystemBarWaits::navOpaque).nested()
            )
        ),
        SettingsSection(
            R.string.settings_section_dock,
            listOf(
                SettingItem.Preview(PreviewKind.DOCK, visibleIf = dockOn),
                SettingItem.Toggle(
                    R.string.dock_enabled,
                    get = dockOn,
                    set = { on ->
                        val list = HomeScreens.mode(viewModel.state.value.prefs) == LauncherMode.LIST
                        if (list) viewModel.setListDock(on) else viewModel.set(Pref.dockEnabled, on)
                    },
                    // Nebula: a bar Above dock has no place without one (DockShape.slot).
                    subtitleText = { prefs ->
                        context.getString(R.string.dock_bar_above_hides)
                            .takeIf { barByDock(prefs) == SearchBarPlacement.DOCK_ABOVE }
                    }
                ),
                SettingItem.Header(R.string.group_appearance),
                // Nebula: the background's switch first, as on the Drawer dock
                // page: its colours, the text's too, show only with one.
                SettingItem.Toggle(
                    R.string.dock_bg_style,
                    get = { it.dock.dockBgStyle != DockBgStyle.NONE },
                    set = { viewModel.set(Pref.dockBgStyle, if (it) DockBgStyle.ROUNDED else DockBgStyle.NONE) }
                ).waitsOn(R.string.dock_enabled, dockOff)
                // Nebula: whose style it wears, with what wears it: the
                // background, and not without one.
            ) + template.whose(SurfaceId.DOCK).map {
                it.hiddenWhen(dockBgHidden).waitsOn(R.string.dock_enabled, dockOff).nested()
            } + listOf(
                SurfaceRows.colors(context, actions, SurfaceId.DOCK).hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                // Nebula (H1): one Corner radius, ending at Full, and whether
                // the bottom corners take it at the bottom edge.
                DockCornerRow.row(context, viewModel).hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                DockCornerRow.bottom(viewModel, dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                SettingItem.Toggle(
                    R.string.dock_bg_behind_nav,
                    get = { it.dock.dockBgBehindNav },
                    set = { viewModel.set(Pref.dockBgBehindNav, it) }
                ).hiddenWhen(dockBgHidden).blockedWhen(barUnderDock).waitsOn(R.string.dock_enabled, dockOff).nested(),
            ) + listOf(
                // Last of the background's rows, after its shape, as on the
                // other pages: the outline goes round whatever shape it has.
                BorderSettings.toggle(context, viewModel, SurfaceId.DOCK)
                    .hiddenWhen(dockBgHidden).waitsOn(R.string.dock_enabled, dockOff).nested(),
                // With no background there is no border to have a thickness or sides.
                BorderTypeRow.row(context, viewModel, SurfaceId.DOCK, actions.pickChoice)
                    .hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
                BorderSettings.thickness(context, viewModel, SurfaceId.DOCK, actions.pickChoice)
                    .hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
                BorderSettings.sides(context, viewModel, SurfaceId.DOCK, actions.pickChoice)
                    .hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
                BorderSettings.color(context, viewModel, SurfaceId.DOCK, dockBgHidden) { t, c, d, p ->
                    rows.color(t, c, default = d, onPick = p)
                }
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
            ) + template.shadow.rows(SurfaceId.DOCK, borderColor, dockBgHidden).map {
                // Under the background, as the border is: it is the background's shadow.
                it.waitsOn(R.string.dock_enabled, dockOff).nested(it.nestLevel + 1)
            } + SettingItem.Header(R.string.group_layout) +
                // Nebula: its places and pages, then the room around them.
                (
                    DockGridRows.rows(context, viewModel) +
                        DockSpacingFold.rows(context, viewModel, dockBgHidden, barUnderDock)
                    ).map { it.waitsOn(R.string.dock_enabled, dockOff) } + listOf(
                // Whether it takes room from the home screen at all.
                SettingItem.Toggle(
                    R.string.dock_overlay,
                    get = { it.dock.dockOverlay },
                    set = { viewModel.set(Pref.dockOverlay, it) },
                    subtitle = R.string.dock_overlay_room
                ).waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Toggle(
                    R.string.dock_hide_on_launch,
                    get = { it.dock.dockAutoClose },
                    set = { viewModel.set(Pref.dockAutoClose, it) },
                    subtitle = R.string.dock_hide_on_launch_summary
                ).hiddenWhen { needsOn(R.string.dock_overlay, !it.dock.dockOverlay) }
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                // Nebula: one choice for pages and both docks, on the page of the first.
                seeAlso.row(DropOverlap.row(context, rows, viewModel), R.string.settings_section_home)
                    .waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Header(R.string.group_icons_labels),
                // Size before labels, as the other pages have them (#269).
                SettingItem.Toggle(
                    R.string.icon_size_own,
                    get = { !it.dock.dockMatchDesktop },
                    set = { OverrideStart.matchScale(viewModel, OverrideStart.Scale.DOCK, !it) },
                    subtitleText = { SurfaceRows.followsIcons(context, own = !it.dock.dockMatchDesktop) }
                ).waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Slider(
                    R.string.dock_icon_scale,
                    min = Pref.ICON_PERCENT_MIN, max = 200,
                    get = { (it.dock.dockIconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.dockIconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.withDock { copy(dockIconScale = v / 100f) } }
                ).waitsOn(R.string.icon_size_own) { it.dock.dockMatchDesktop }
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                SettingItem.Toggle(
                    R.string.dock_labels,
                    get = { it.dock.dockLabels },
                    set = { viewModel.set(Pref.dockLabels, it) },
                    // Not tied to the desktop's labels: the dock shows its
                    // own whatever those are, and hiding the switch with
                    // them left no way to turn the dock's off.
                ).waitsOn(R.string.dock_enabled, dockOff),
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.DOCK) {
                    needsOn(R.string.dock_labels, !it.dock.dockLabels)
                }.map { it.waitsOn(R.string.dock_enabled, dockOff) }
        ),
        SettingsSection(
            R.string.settings_section_drawer,
            listOf(
                SettingItem.Preview(PreviewKind.DRAWER),
                // Nebula: its pages, first (A3).
                subPages.drawerGroups(),
                tabBar.link(),
                subPages.drawerBar(),
                hiddenApps.link(),
                subPages.drawerDock(),
                subPages.index()
            ) + SettingItem.Header(R.string.group_appearance) + template.whose(SurfaceId.DRAWER) +
                // Nebula: the drawer's blur is in its colour sheet, as every
                // surface's is (B3); the old slider's name still finds it. It
                // fills the screen: no corner or room rows on the template;
                // its padding rows are the room around its apps.
                template.look(
                    SurfaceId.DRAWER, borderColor, SurfaceTemplate.Own(parts = emptySet()),
                    SurfaceRows.colors(context, actions, SurfaceId.DRAWER).searchableBy(R.string.drawer_bg_blur)
                ) + listOf(
                // Nebula: how dark the wallpaper is behind the open drawer.
                SettingItem.Slider(
                    R.string.drawer_bg_dim,
                    min = 0, max = DrawerOpenCurve.DIM_MAX,
                    get = { it.drawer.drawerBgDim },
                    set = { viewModel.set(Pref.drawerBgDim, it) },
                    display = { offOrPercent(context, it) },
                    preview = { p, v -> p.withDrawer { copy(drawerBgDim = v) } },
                    // Behind a solid drawer only its opening shows it.
                    note = { prefs ->
                        context.getString(R.string.drawer_bg_dim_note)
                            .takeIf { SurfaceOpacity.isOpaque(prefs, SurfaceId.DRAWER) }
                    }
                ).searchableBy(R.string.drawer_bg_dim_keywords),
                DrawerCornersRow.row(viewModel),
                // Nebula: after its look, what it is (P1), its icons and labels, its
                // order, what scrolls it or its pages, and how it opens.
                SettingItem.Header(R.string.group_layout),
                rows.choice(
                    R.string.drawer_style, DrawerStyle.entries,
                    { it.drawer.drawerStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerStyle, it) },
                SettingItem.Row(
                    R.string.drawer_grid,
                    subtitle = { prefs ->
                        val auto = context.getString(R.string.drawer_columns_auto)
                        // Columns by rows, as every grid in Nebula is written.
                        fun grid(rows: Int, cols: Int) = context.getString(
                            R.string.drawer_grid_value,
                            cols.takeIf { it > 0 }?.toString() ?: auto,
                            rows.takeIf { it > 0 }?.toString() ?: auto
                        )
                        val portrait = grid(prefs.drawer.drawerRows, prefs.drawer.drawerColumns)
                        // The landscape grid (#472) shows once it is set.
                        if (prefs.drawer.drawerRowsLand > 0 || prefs.drawer.drawerColumnsLand > 0) {
                            context.getString(
                                R.string.drawer_grid_value_land,
                                portrait,
                                grid(prefs.drawer.drawerRowsLand, prefs.drawer.drawerColumnsLand)
                            )
                        } else {
                            portrait
                        }
                    },
                    onClick = actions.pickDrawerGrid
                ).findsInside(
                    R.string.grid_rows, R.string.grid_cols, R.string.grid_portrait, R.string.grid_landscape
                ).resettable(
                    RowReset({ a, b ->
                        a.drawer.drawerRows != b.drawer.drawerRows ||
                        a.drawer.drawerColumns != b.drawer.drawerColumns ||
                            a.drawer.drawerRowsLand != b.drawer.drawerRowsLand ||
                            a.drawer.drawerColumnsLand != b.drawer.drawerColumnsLand
                    }) {
                        viewModel.setAll(
                            listOf(
                                PrefWrite(Pref.drawerRows, it.drawer.drawerRows),
                                PrefWrite(Pref.drawerColumns, it.drawer.drawerColumns),
                                PrefWrite(Pref.drawerRowsLand, it.drawer.drawerRowsLand),
                                PrefWrite(Pref.drawerColumnsLand, it.drawer.drawerColumnsLand)
                            )
                        )
                    }
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) },
                // Nebula: at the top or the bottom while they leave room.
                DrawerGrowRow.row(context, viewModel, rows),
                SettingItem.Toggle(
                    R.string.drawer_favorites_row,
                    get = { it.drawer.drawerFrequentRow },
                    set = { viewModel.set(Pref.drawerFrequentRow, it) },
                    subtitle = R.string.drawer_top_row_about
                ),
                DrawerTopRowPinsRows.showOn(context, viewModel, rows),
                DrawerTopRowPinsRows.place(context, viewModel, rows),
                DrawerTopRowsRow.row(context, viewModel),
                DrawerTopRowPinsRows.keep(viewModel),
                DrawerTopRowPinsRows.fill(viewModel),
                DrawerTopRowPinsRows.excluded(context, viewModel),
                SettingItem.Toggle(
                    R.string.smart_folders,
                    get = { it.drawer.smartFolders },
                    // Nebula: On shows what it would make first, and so
                    // does a tap on the row; a Reset or an Undo asks nothing.
                    set = { if (it) actions.showSmartGroups() else viewModel.setSmartFolders(false) },
                    subtitle = R.string.smart_folders_about,
                    onOpen = actions.showSmartGroups
                ).resettable(RowReset.of({ it.drawer.smartFolders }) { viewModel.setSmartFolders(it) }),
                // Nebula (I1): the drawer's room, folded. Named as Search by
                // index names the same room round a letter's apps.
                SettingsFold.head(R.string.padding_margins) {
                    SettingsFold.pair(context, R.string.padding, it.drawer.drawerPaddingH, it.drawer.drawerPaddingV)
                },
                SettingItem.Slider(
                    R.string.index_apps_padding_h,
                    min = 0, max = 48,
                    get = { it.drawer.drawerPaddingH },
                    set = { viewModel.set(Pref.drawerPaddingH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.withDrawer { copy(drawerPaddingH = v) } }
                ).nested(),
                SettingItem.Slider(
                    R.string.index_apps_padding_v,
                    min = 0, max = 48,
                    get = { it.drawer.drawerPaddingV },
                    set = { viewModel.set(Pref.drawerPaddingV, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.withDrawer { copy(drawerPaddingV = v) } }
                ).nested(),
                SettingItem.Header(R.string.group_icons_labels),
                SettingItem.Toggle(
                    R.string.icon_size_own,
                    get = { !it.drawer.drawerMatchDesktop },
                    set = { OverrideStart.matchScale(viewModel, OverrideStart.Scale.DRAWER, !it) },
                    subtitleText = { SurfaceRows.followsIcons(context, own = !it.drawer.drawerMatchDesktop) }
                ),
                SettingItem.Slider(
                    R.string.drawer_icon_scale,
                    min = Pref.ICON_PERCENT_MIN, max = 200,
                    get = { (it.drawer.drawerIconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.drawerIconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.withDrawer { copy(drawerIconScale = v / 100f) } },
                    note = { fitHint.drawer(it) }
                ).waitsOn(R.string.icon_size_own) { it.drawer.drawerMatchDesktop }.nested(),
                SettingItem.Toggle(
                    R.string.drawer_labels,
                    get = { it.drawer.drawerLabels },
                    set = { viewModel.set(Pref.drawerLabels, it) }
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) },
                // The list style always shows its labels, and has no grid rows.
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.DRAWER) {
                    needsOn(
                        R.string.drawer_labels,
                        !it.drawer.drawerLabels && it.drawer.drawerStyle != DrawerStyle.VERTICAL_LIST
                    )
                } + listOf(
                // Nebula: what the list goes by, the button that changes it
                // from the drawer, the letters and the folders, for All and
                // then for the other tabs.
                SettingItem.Header(R.string.group_drawer_order),
                rows.choice(
                    R.string.drawer_sort, DrawerSort.entries,
                    { it.drawer.drawerSort }, { EnumLabels.of(it) },
                    subtitle = { context.getString(DrawerRowValues.sort(it)) }
                ) { viewModel.set(Pref.drawerSort, it) },
                SettingItem.Toggle(
                    R.string.drawer_sort_button,
                    get = { it.drawer.drawerSortButtons },
                    set = { viewModel.set(Pref.drawerSortButtons, it) },
                    subtitle = R.string.drawer_sort_buttons_summary
                ),
                // Nebula: with the same places as Search by index's (#32).
                IndexPlaceRow.sort(context, viewModel, actions.pickChoice)
            ) + letterRows.order() + tabOrder.order() +
                // Nebula: beside the order it scrolls through, and in its shape.
                // Pages have none: the label goes too, over the lock it would
                // have been left with.
                SettingItem.Header(
                    R.string.drawer_scrollbar, visibleIf = { it.drawer.drawerStyle != DrawerStyle.PAGED_GRID }
                ) +
                DrawerScrollbarRows(context, viewModel, rows, letterRows).items() + tabOrder.scrollbar() + listOf(
                // Pages in the scrollbar's place, for the style that has them.
                SettingItem.Header(
                    R.string.group_pages, visibleIf = { it.drawer.drawerStyle == DrawerStyle.PAGED_GRID }
                ),
                SettingItem.Toggle(
                    R.string.drawer_infinite,
                    get = { it.drawer.drawerInfiniteScroll },
                    set = { viewModel.set(Pref.drawerInfiniteScroll, it) }
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawer.drawerStyle != DrawerStyle.PAGED_GRID) }
                    // Nebula: a page swipe that goes on to the next tab wins.
                    .blockedWhen(tabRows.noPageLoop),
                // Nebula (K1): as the main list's Lock app drawer.
                LockRows.drawer(viewModel).leadingCard(),
                SettingItem.Header(R.string.group_drawer_opening),
                seeAlso.row(animations.drawerOpening(), R.string.group_animations),
                // Nebula: the tab, and under it each tab's scroll (DrawerMemory).
                SettingItem.Toggle(
                    R.string.drawer_remember_position,
                    get = { it.drawer.drawerRememberPosition },
                    set = { viewModel.set(Pref.drawerRememberPosition, it) },
                    subtitle = R.string.drawer_remember_tab_summary
                ),
                SettingItem.Toggle(
                    R.string.drawer_remember_scroll,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).drawerRememberScroll },
                    set = { on -> viewModel.editDrawerExtras { copy(drawerRememberScroll = on) } },
                    subtitle = R.string.drawer_remember_scroll_summary
                ).hiddenWhen {
                    dependsOn(R.string.drawer_remember_position, !it.drawer.drawerRememberPosition)
                }.nested(),
                SettingItem.Toggle(
                    R.string.drawer_remember_every_tab,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).drawerRememberEveryTab },
                    set = { on -> viewModel.editDrawerExtras { copy(drawerRememberEveryTab = on) } },
                    subtitle = R.string.drawer_remember_every_tab_summary
                ).hiddenWhen {
                    val scroll = com.jwlei.nebula.data.DrawerExtras.of(it).drawerRememberScroll
                    dependsOn(R.string.drawer_remember_position, !it.drawer.drawerRememberPosition)
                        ?: dependsOn(R.string.drawer_remember_scroll, !scroll)
                }.nested(2),
                SettingItem.Toggle(
                    R.string.drawer_close_on_launch,
                    get = { it.drawer.drawerAutoClose },
                    set = { viewModel.set(Pref.drawerAutoClose, it) },
                    subtitle = R.string.drawer_close_on_launch_summary
                ),
                SettingItem.Toggle(
                    R.string.drawer_home_closes,
                    get = { it.drawer.drawerHomeCloses },
                    set = { viewModel.set(Pref.drawerHomeCloses, it) },
                    subtitle = R.string.drawer_home_closes_summary
                ).hiddenWhen { needsOff(R.string.drawer_close_on_launch, it.drawer.drawerAutoClose) }.nested(),
                SettingItem.Toggle(
                    R.string.drawer_auto_keyboard,
                    get = { it.drawer.drawerAutoKeyboard },
                    set = { viewModel.set(Pref.drawerAutoKeyboard, it) }
                ).blockedWhen {
                    R.string.needs_drawer_search_bar.takeUnless { _ -> DrawerSearchRow.hasField(it) }
                },
                // Open App Drawer options, live only while a swipe opens the
                // drawer (and, for the arrow, a dock to draw it on).
                SettingItem.Toggle(
                    R.string.drawer_swipe_indicator,
                    get = { it.drawer.drawerSwipeIndicator },
                    set = { viewModel.set(Pref.drawerSwipeIndicator, it) },
                    subtitle = R.string.drawer_swipe_indicator_summary
                ).blockedWhen {
                    when {
                        // Nebula: the style's own gestures, where it has them.
                        !GestureDefaults.swipeUpOpensDrawer(HomeScreens.onHome(it).gestures.gestureBindings) ->
                            R.string.needs_swipe_up_drawer
                        dockOff(it) -> R.string.needs_dock
                        else -> null
                    }
                },
                SettingItem.Toggle(
                    R.string.drawer_swipe_vibrate,
                    get = { it.drawer.drawerSwipeHaptic },
                    set = { viewModel.set(Pref.drawerSwipeHaptic, it) },
                    subtitle = R.string.drawer_swipe_haptic_summary
                ).blockedWhen {
                    R.string.needs_swipe_up_drawer.takeUnless { _ ->
                        GestureDefaults.swipeUpOpensDrawer(HomeScreens.onHome(it).gestures.gestureBindings)
                    }
                },
                // Off, or what the pull opens: search to type in, or Search by index.
                rows.choiceText(
                    R.string.drawer_pull_to_search, com.jwlei.nebula.ui.DrawerPullSearch.entries,
                    { it.drawer.drawerPullSearch },
                    { context.getString(PULL_LABELS.getValue(it)) },
                    // Nebula: the pull is up from the list's end, where most
                    // apps' is down from the top.
                    subtitle = {
                        context.getString(PULL_LABELS.getValue(it.drawer.drawerPullSearch)) +
                            context.getString(R.string.separator) + context.getString(R.string.drawer_pull_how)
                    }
                ) { viewModel.set(Pref.drawerPullSearch, it) }.describedBy(R.string.drawer_pull_how)
            )
        ),
        // Nebula: the drawer's tab bar, opened from the App drawer's page and
        // from the tabs'.
        tabBar.section(subPages.drawerGroups()),
        SettingsSection(
            R.string.settings_section_search,
            listOf(
                SettingItem.Preview(PreviewKind.SEARCH),
                // Nebula: both search bars' pages, from where people look for
                // them (P7); Home screen and App drawer still lead there too.
                SettingItem.Header(R.string.group_search_bars),
                subPages.desktopBar(),
                subPages.drawerBar(),
                subPages.feedBar(),
                subPages.index(),
                SettingItem.Header(R.string.group_search_finds),
                SearchRows.web(viewModel),
                // Custom asks for its URL first, and stays as it was on Cancel.
                rows.choiceText(
                    R.string.search_web_provider, WebProvider.entries,
                    { it.search.searchWebProvider },
                    { if (it == WebProvider.CUSTOM) context.getString(R.string.search_web_custom) else it.displayName }
                ) {
                    if (it == WebProvider.CUSTOM) {
                        actions.editSearchUrl(true)
                    } else {
                        viewModel.set(Pref.searchWebProvider, it)
                    }
                }.waitsOn(R.string.search_web_bar, webSearchOff),
                SettingItem.Row(
                    R.string.search_web_custom_url,
                    subtitle = { it.search.searchWebCustomUrl },
                    onClick = { actions.editSearchUrl(false) }
                ).hiddenWhen {
                    dependsOn(R.string.search_web_provider, it.search.searchWebProvider != WebProvider.CUSTOM)
                }.waitsOn(R.string.search_web_bar, webSearchOff),
                SettingItem.Row(
                    R.string.search_with_sites,
                    subtitle = {
                        val chips = com.jwlei.nebula.search.SearchTarget.configured(it)
                        if (chips.isEmpty()) {
                            context.getString(R.string.option_none)
                        } else {
                            // Nebula: joined as the language joins a list.
                            com.jwlei.nebula.ui.ListWords.join(
                                context,
                                chips.map { chip -> com.jwlei.nebula.ui.SearchMarks.label(context, chip) }
                            )
                        }
                    },
                    onClick = actions.editSearchChips
                ).resettable(SearchRows.sitesReset(viewModel)).waitsOn(R.string.search_web_bar, webSearchOff),
                // Nebula: in view, as people expect a phone's search to find
                // them and it is off until asked for.
                SettingItem.Toggle(
                    R.string.search_contacts,
                    get = { it.search.searchContacts },
                    set = { enabled ->
                        viewModel.set(Pref.searchContacts, enabled)
                        if (enabled) actions.onSearchContactsEnabled()
                    },
                    subtitle = R.string.search_contacts_note
                ),
                SettingItem.Toggle(
                    R.string.search_contact_cards,
                    get = { it.search.searchContactCards },
                    set = { viewModel.set(Pref.searchContactCards, it) }
                ).hiddenWhen { needsOn(R.string.search_contacts, !it.search.searchContacts) }.nested(),
                // Nebula (I2): what else a search finds, folded; the web's
                // rows and contacts stay in view.
                SettingsFold.head(R.string.search_also_finds) { prefs -> SearchFindsRows.summary(context, prefs) },
                SettingItem.Toggle(
                    R.string.search_shortcuts,
                    get = { it.search.searchShortcuts },
                    set = { viewModel.set(Pref.searchShortcuts, it) },
                    subtitle = R.string.search_shortcuts_note
                ).nested(),
                SearchFindsRows.topShortcuts(viewModel).nested(2),
                SettingItem.Toggle(
                    R.string.search_folders,
                    get = { it.search.searchFolders },
                    set = { viewModel.set(Pref.searchFolders, it) }
                ).nested(),
                SettingItem.Toggle(
                    R.string.search_cards,
                    get = { it.search.searchCards },
                    set = { viewModel.set(Pref.searchCards, it) },
                    subtitle = R.string.search_cards_note
                ).nested(),
                SettingItem.Toggle(
                    R.string.search_calculator,
                    get = { it.search.searchCalculator },
                    set = { viewModel.set(Pref.searchCalculator, it) }
                ).nested(),
                SearchFindsRows.quickActions(viewModel).nested(),
                SearchFindsRows.phoneSettings(viewModel).nested(),
                hiddenApps.link(),
                // How the window looks and behaves, apart from what it finds.
                SettingItem.Header(R.string.group_search_window),
                HomeBarNotes.opensDrawer(context)
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.SEARCH) { null } + listOf(
                rows.choice(
                    R.string.search_window_mode, com.jwlei.nebula.ui.SearchWindowLook.modes(),
                    { com.jwlei.nebula.ui.SearchWindowLook.mode(it) },
                    {
                        when (it) {
                            SearchWindowMode.IMMERSIVE -> R.string.search_window_immersive
                            SearchWindowMode.WINDOW -> R.string.search_window_window
                            SearchWindowMode.WINDOW_LOW -> R.string.search_window_low
                        }
                    }
                ) { viewModel.set(Pref.searchWindowMode, it) },
                SearchFindsRows.topCard(viewModel),
                SettingItem.Toggle(
                    R.string.search_apps_one_row,
                    get = { it.search.searchAppsOneRow },
                    set = { viewModel.set(Pref.searchAppsOneRow, it) },
                    subtitle = R.string.search_apps_one_row_note
                ),
                SettingItem.Toggle(
                    R.string.search_window_hint,
                    get = { it.search.searchWindowHint },
                    set = { viewModel.set(Pref.searchWindowHint, it) }
                ),
                // Kept under its old key and field: the recent apps row, and
                // in WINDOW mode the tabs that took its place (#590).
                SettingItem.Toggle(
                    R.string.search_suggested_apps,
                    get = { it.search.searchRecentApps },
                    set = { viewModel.set(Pref.searchRecentApps, it) },
                    subtitle = R.string.search_suggested_apps_note
                ),
                SearchRows.recentSearches(viewModel),
                SearchRows.keyboardLearns(viewModel)
            )
        ),
        // The Drawer groups page, opened from the App drawer page's row;
        // back returns there. It has no rows of its own: SettingsActivity
        // shows DrawerGroupsPane in the list's place.
        SettingsSection(R.string.drawer_tabs_folders, emptyList()),
        // The Desktop search bar's own page, opened from the Home screen
        // page (and the bar's long-press menu); back returns there.
        SettingsSection(
            R.string.desktop_search_bar,
            listOf(
                SettingItem.Preview(PreviewKind.SEARCH_BAR),
                // Nebula: whether the bar is on the home screen, and where, go
                // with a style that has none; its look stays (HomeBarNotes).
                SearchRows.shown({ SearchBarPrefs.desktopBar(it).isShown }) { on ->
                    rows.editDesktopBar { it.withShown(on) }
                }.shownFor(LauncherMode.GRID),
                HomeBarNotes.replaced(context),
                HomeBarNotes.noPlace(context),
                desktopBarPlacement(R.string.search_bar_place).waitsOnDesktopBar().shownFor(LauncherMode.GRID)
            ) + searchBars.gaps.map { it.shownFor(LauncherMode.GRID).nested() } + listOf(
                // Nebula: what is in it, before how it looks.
                SettingItem.Header(R.string.group_bar_contents),
                SettingItem.Toggle(
                    R.string.search_bar_hint,
                    get = { SearchBarPrefs.desktopBar(it).hint },
                    set = { on -> rows.editDesktopBar { it.copy(hint = on) } }
                ).waitsOnDesktopBar()
                // The same buttons as the drawer field's, in the same order,
                // folded (I2).
            ) + SettingsFold.ofSwitches(
                context, R.string.search_bar_chips,
                SearchBarButtons.ROWS.map { rows.barChip(it).waitsOnDesktopBar().needsBuiltInBar() }
            ).map { it.shownFor(LauncherMode.GRID) } +
                SettingItem.Header(R.string.group_appearance) + template.whose(SurfaceId.SEARCH_BAR) + listOf(
                SurfaceRows.colors(context, actions, SurfaceId.SEARCH_BAR).waitsOnDesktopBar(),
                // Before the border and shadow, which it hides. Glass takes
                // the place of the wireframe, which keeps its setting, out of
                // sight, while it is on.
                SettingItem.Toggle(
                    R.string.search_bar_wireframe,
                    get = { SearchBarPrefs.desktopBar(it).wireframe },
                    set = { on -> rows.editDesktopBar { it.copy(wireframe = on) } },
                    subtitle = R.string.search_bar_wireframe_summary
                ).hiddenWhen(desktopGlassHidden).waitsOnDesktopBar(),
                searchBars.home.waitsOnDesktopBar(),
                // A launcher style has no home bar to be any height.
                searchBars.homeHeight.waitsOnDesktopBar().shownFor(LauncherMode.GRID)
                // Glass and the wireframe draw no border of their own.
            ) + template.border(SurfaceId.SEARCH_BAR, borderColor).map {
                it.hiddenWhen(desktopGlassHidden).hiddenWhen(desktopWireframeHidden).waitsOnDesktopBar()
            } + template.shadow.rows(SurfaceId.SEARCH_BAR, borderColor) {
                // Nebula: a shadow round the fill only, as the border: none
                // under glass or round the wireframe.
                desktopGlassHidden(it) ?: desktopWireframeHidden(it)
            }.map { it.waitsOnDesktopBar() } +
                template.spacing(SurfaceId.SEARCH_BAR, searchBars.homeRoom)
                    .map { it.waitsOnDesktopBar().shownFor(LauncherMode.GRID) }
        ),
        // The drawer field's own page, opened from the App drawer page.
        SettingsSection(
            R.string.drawer_search_bar,
            listOf(
                // Nebula: the whole drawer, with the field in its place on it.
                SettingItem.Preview(PreviewKind.DRAWER),
                SearchRows.drawerBar(viewModel),
                drawerBarPlacement(R.string.search_bar_place).waitsOnDrawerField()
            ) + searchBars.drawerGaps.map { it.nested() } + listOf(
                // Nebula: the end the results start from, the best one first (#27):
                // only over a bar at the bottom are there two.
                rows.choice(
                    R.string.drawer_bar_results, listOf(false, true),
                    { SearchBarPrefs.drawerBar(it).resultsUp },
                    { up -> if (up) R.string.tab_bar_bottom else R.string.tab_bar_top }
                ) { up -> rows.editDrawerBar { it.copy(resultsUp = up) } }.hiddenWhen {
                    val bottom = SearchBarPrefs.drawerBar(it).place == DrawerBarPlacement.BOTTOM
                    dependsOn(R.string.search_bar_place, !bottom)
                }.waitsOnDrawerField().searchableBy(R.string.drawer_bar_results_keywords),
                SettingItem.Header(R.string.group_bar_contents),
                SettingItem.Toggle(
                    R.string.drawer_bar_hint,
                    get = { SearchBarPrefs.drawerBar(it).hint },
                    set = { on -> rows.editDrawerBar { it.copy(hint = on) } }
                ).waitsOnDrawerField(),
                // The buttons inside the field, at its right end; gone with
                // it. Folded (I2).
            ) + SettingsFold.ofSwitches(
                context, R.string.search_bar_chips,
                SearchBarButtons.ROWS.map { drawerButton(viewModel, it) }
            ) + SettingItem.Header(R.string.group_appearance) + template.whose(SurfaceId.DRAWER_SEARCH_BAR) + listOf(
                SurfaceRows.colors(context, actions, SurfaceId.DRAWER_SEARCH_BAR).waitsOnDrawerField(),
                // Glass takes the place of the filled box and the outline.
                SettingItem.Toggle(
                    R.string.drawer_bar_filled,
                    get = { SearchBarPrefs.drawerBar(it).filled },
                    set = { on -> rows.editDrawerBar { it.copy(filled = on) } }
                ).hiddenWhen(drawerGlassHidden).waitsOnDrawerField(),
                searchBars.drawer.waitsOnDrawerField(),
                searchBars.drawerHeight.waitsOnDrawerField()
                // Only a filled field, not glass, draws a border.
            ) + template.border(SurfaceId.DRAWER_SEARCH_BAR, borderColor).map {
                it.hiddenWhen(drawerGlassHidden).hiddenWhen(drawerOutlineHidden).waitsOnDrawerField()
            } + template.shadow.rows(SurfaceId.DRAWER_SEARCH_BAR, borderColor) {
                drawerGlassHidden(it) ?: drawerOutlineHidden(it)
            }.map { it.waitsOnDrawerField() } + searchBars.drawerLayout.map { it.waitsOnDrawerField() }
        ),
        // Nebula: Search by index's own page, opened from the App drawer and
        // Search pages: its button in the drawer, and the panel however it
        // opens (that button, a gesture, pull to search), so how the panel
        // looks doesn't wait on the button's switch.
        SettingsSection(
            R.string.action_index_search,
            listOf(
                SettingItem.Preview(PreviewKind.INDEX),
                SearchRows.index(viewModel),
                // Nebula (H3): one placement, by the tab bar or the search bar.
                IndexPlaceRow.row(context, viewModel, actions.pickChoice),
                // The letters' buttons: coloured as Windows and menus until
                // they have a style of their own.
                SettingItem.Header(R.string.index_tiles_look),
                rows.choice(
                    R.string.index_tile_style, com.jwlei.nebula.ui.IndexTileStyle.entries,
                    { it.index.indexTileStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.indexTileStyle, it) },
                rows.choice(
                    R.string.index_tile_shape, com.jwlei.nebula.ui.IndexTileShape.entries,
                    { it.index.indexTileShape }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.indexTileShape, it) }.hiddenWhen { prefs ->
                    dependsOn(
                        R.string.index_tile_style,
                        prefs.index.indexTileStyle == com.jwlei.nebula.ui.IndexTileStyle.PLAIN
                    )
                },
                SettingItem.Toggle(
                    R.string.index_button_shadow,
                    get = { it.index.indexTileShadow },
                    set = { viewModel.set(Pref.indexTileShadow, it) }
                )
            ) + (
                template.whose(SurfaceId.INDEX_TILE, R.string.surface_same_as_index_tiles) + template.look(
                    SurfaceId.INDEX_TILE, borderColor, SurfaceTemplate.Own(parts = emptySet()),
                    SurfaceRows.colors(context, actions, SurfaceId.INDEX_TILE, R.string.index_tile_colors)
                )
                ).map {
                // Only a filled button has a colour and a border of its own.
                it.waitsOn(R.string.index_tile_style) { prefs ->
                    prefs.index.indexTileStyle != com.jwlei.nebula.ui.IndexTileStyle.FILLED
                }
                // Then how many there are, and how large.
            } + SettingItem.Header(R.string.index_tiles) + listOf(
                SettingItem.Slider(
                    R.string.index_tile_size,
                    min = com.jwlei.nebula.data.IndexGrid.SIZE_MIN,
                    max = com.jwlei.nebula.data.IndexGrid.SIZE_MAX,
                    get = { it.index.indexTileSize },
                    set = { viewModel.set(Pref.indexTileSize, it) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.withIndex { copy(indexTileSize = v) } }
                ),
                SettingItem.Slider(
                    R.string.index_columns,
                    min = 0, max = com.jwlei.nebula.data.IndexGrid.COLUMNS_MAX,
                    get = { it.index.indexColumns },
                    set = { viewModel.set(Pref.indexColumns, it) },
                    display = { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() },
                    preview = { p, v -> p.withIndex { copy(indexColumns = v) } }
                ),
                SettingItem.Slider(
                    R.string.index_rows,
                    min = 0, max = com.jwlei.nebula.data.IndexGrid.ROWS_MAX,
                    get = { it.index.indexRows },
                    set = { viewModel.set(Pref.indexRows, it) },
                    display = { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() },
                    preview = { p, v -> p.withIndex { copy(indexRows = v) } },
                    note = { context.getString(R.string.index_rows_summary) }
                ),
                SettingItem.Toggle(
                    R.string.index_numbers_together,
                    subtitle = R.string.index_numbers_together_summary,
                    get = { SurfaceSpacing.numbersTogether(it) },
                    set = { on -> viewModel.editIndexRoom { it.copy(numbersTogether = on) } }
                )
                // What a tap on a letter brings: the order of its apps, the
                // room they have, then how they are set out.
            ) + SettingItem.Header(R.string.index_apps) + indexApps.letterOrder() + listOf(
                SettingItem.Toggle(
                    R.string.index_fixed_size,
                    subtitle = R.string.index_fixed_size_summary,
                    get = { SurfaceSpacing.index(it).fixedSize },
                    set = { on -> viewModel.editIndexRoom { it.copy(fixedSize = on) } }
                ),
                rows.choice(
                    R.string.index_fill, com.jwlei.nebula.ui.IndexFill.entries,
                    { SurfaceSpacing.index(it).fill }, { EnumLabels.of(it) }
                ) { fill -> viewModel.editIndexRoom { it.copy(fill = fill) } }
                    .waitsOn(R.string.index_fixed_size) { !SurfaceSpacing.index(it).fixedSize }.nested()
            ) + indexApps.layout(
                labelOverrideItems(context, viewModel, actions, LabelContext.INDEX, indexApps::labelsHidden)
                // The panel all of it is on, last: it is the drawer's until
                // changed.
            ) + SettingItem.Header(R.string.group_appearance) + template.whose(SurfaceId.INDEX) +
                template.look(SurfaceId.INDEX, borderColor, indexRoom) + listOf(
                SettingItem.Toggle(
                    R.string.index_show_title,
                    get = { it.index.indexTitle },
                    set = { viewModel.set(Pref.indexTitle, it) }
                )
            ) + SettingItem.Header(R.string.group_layout) + template.room(SurfaceId.INDEX, indexRoom)
        ),
        // Feed: the page and how it opens, the search bar, every card
        // (the user's and the ready-made ones) with a switch each, in the
        // feed's order (FeedCardRows), then its look. Rebuilt by
        // SettingsActivity whenever the cards or their order change, since
        // those rows are the cards.
        SettingsSection(
            R.string.settings_section_feed,
            buildList {
                // Nebula: the feed in miniature: its shade, bar and cards.
                add(SettingItem.Preview(PreviewKind.FEED))
                add(
                    SettingItem.Toggle(
                        R.string.feed_show,
                        subtitle = R.string.feed_show_summary,
                        get = { it.feed.feedEnabled },
                        set = { viewModel.set(Pref.feedEnabled, it) }
                    )
                )
                add(
                    SettingItem.Toggle(
                        R.string.feed_open_every_page,
                        get = { it.feed.feedEdgeSwipe },
                        set = { viewModel.set(Pref.feedEdgeSwipe, it) },
                        subtitle = R.string.feed_edge_swipe_summary
                    ).waitsOn(R.string.feed_show, feedOff)
                )
                add(
                    SettingItem.Toggle(
                        R.string.feed_search_show,
                        subtitle = R.string.feed_search_show_summary,
                        get = { it.feed.feedShowSearch },
                        set = { viewModel.set(Pref.feedShowSearch, it) }
                    ).waitsOn(R.string.feed_show, feedOff)
                )
                // The bar's own buttons, under its switch and gone with it,
                // the fold's head too.
                addAll(
                    SettingsFold.ofSwitches(
                        context, R.string.search_bar_chips,
                        SearchBarButtons.ROWS.map { feedBarButton(viewModel, it) }
                    ).map { it.underFeedBar().nested(it.nestLevel + 1) }
                )
                // Nebula: what is in it, which people come for, before its look.
                add(SettingItem.Header(R.string.settings_section_cards))
                addAll(FeedCardRows(context, viewModel, actions, rows).all())
                // Nebula: one Appearance group (P4), as the other screen pages
                // have: the shade and blur over the wallpaper, then the cards'.
                add(SettingItem.Header(R.string.group_appearance))
                // Nebula (G4): the page's background as a surface's is set:
                // its colour and opacity (the shade over the wallpaper, in
                // fives as the drawer's) and, where the phone blurs behind a
                // window, its blur, in one sheet.
                add(FeedBackground.row(context, viewModel, actions).waitsOn(R.string.feed_show, feedOff))
                // Whose style the cards have, theirs alone: the page's
                // background has none. Never greyed, as on the other pages:
                // the cards search finds wear it with the feed off too.
                addAll(template.whose(SurfaceId.CARDS))
                // The cards' own colours and opacity, while they don't follow
                // the general style (the row above), then their border,
                // theirs either way (BorderLayer), on the template. No corner
                // or room rows: each kind of card keeps its own (CardViewBinder,
                // the ready-made cards' layouts).
                addAll(
                    template.look(
                        SurfaceId.CARDS, borderColor, SurfaceTemplate.Own(parts = emptySet()),
                        SurfaceRows.colors(context, actions, SurfaceId.CARDS, R.string.feed_card_colors)
                    ).map { it.waitsOn(R.string.feed_show, feedOff) }
                )
            }
        ),
        SettingsSection(
            R.string.settings_section_folders,
            listOf(
                SettingItem.Preview(PreviewKind.FOLDER),
                // Nebula: what is seen all day first, the closed folder's icon;
                // then the open one, in the groups one folder's own page has
                // them in (FolderStylePage), each named for which it is about.
                SettingItem.Header(R.string.group_folder_icon),
                FolderIconRows.page(context, viewModel, actions.pickChoice),
                FolderAppSizeRow.row(context, viewModel),
                FolderPlateRow.row(viewModel),
                SettingItem.Row(
                    R.string.folder_icon_appearance,
                    onClick = actions.editFolderIcon
                ).findsInside(
                    R.string.folder_icon_shape, R.string.folder_icon_outline,
                    R.string.folder_match_window_color, R.string.folder_plate_color
                ).resettable(
                    RowReset({ a, b ->
                        a.folders.folderIconShape != b.folders.folderIconShape ||
                        a.folders.folderIconOutline != b.folders.folderIconOutline ||
                            a.folders.folderMatchWindowColor != b.folders.folderMatchWindowColor ||
                            a.folders.folderPlateColor != b.folders.folderPlateColor
                    }) {
                        viewModel.setAll(
                            listOf(
                                PrefWrite(Pref.folderIconShape, it.folders.folderIconShape),
                                PrefWrite(Pref.folderIconOutline, it.folders.folderIconOutline),
                                PrefWrite(Pref.folderMatchWindowColor, it.folders.folderMatchWindowColor),
                                PrefWrite(Pref.folderPlateColor, it.folders.folderPlateColor)
                            )
                        )
                    }
                ).hiddenWhen {
                    // Nebula: a style with no plate has none to shape or color.
                    dependsOn(R.string.folder_icon_apps, com.jwlei.nebula.ui.FolderAppSize.plateless(it))
                }.waitsOn(R.string.folder_icon_plate) { !com.jwlei.nebula.ui.FolderPlate.shown(it, null) },
                SwipeIconRows.page(viewModel, rows),
                SettingItem.Toggle(
                    R.string.folder_badges,
                    get = { it.folders.folderBadges },
                    set = { viewModel.set(Pref.folderBadges, it) }
                ).blockedWhen { R.string.needs_badges.takeUnless { _ -> it.badge.badges } },
                // How it opens first, as that decides which of the rows after
                // it there are.
                SettingItem.Header(R.string.group_open_folder)
            ) + FolderOpenRows.page(
                viewModel, rows,
                animation = FolderAnimationRow.of(context, viewModel, actions.pickChoice)
                    .blockedWhen { animationsOff(it) ?: phoneAnimationsOff(it) }
            ) + listOf(
                SettingItem.Toggle(
                    R.string.folder_close_on_launch,
                    get = { it.folders.folderCloseOnLaunch },
                    set = { viewModel.set(Pref.folderCloseOnLaunch, it) },
                    subtitle = R.string.folder_close_on_launch_summary
                )
            ) + FolderBehindRows(context, viewModel, rows).all() +
                SettingItem.Header(R.string.group_open_folder_look) + template.whose(SurfaceId.FOLDER) + listOf(
                SurfaceRows.colors(context, actions, SurfaceId.FOLDER),
                folderWindow.corner
                // After the window's shape, then its shadow, as on the other
                // pages (SurfaceTemplate.look).
            ) + template.border(SurfaceId.FOLDER, borderColor) + listOf(
                // Glass has no shadow (FolderPopup).
                SettingItem.Toggle(
                    R.string.folder_shadow,
                    get = { it.folders.folderShadow },
                    set = { viewModel.set(Pref.folderShadow, it) }
                ).hiddenWhen { dependsOn(R.string.surface_colors, it.folders.folderGlass != IconGlass.OFF) }
            ) + SettingItem.Header(R.string.group_open_folder_layout) + listOf(
                SettingItem.Slider(
                    R.string.folder_columns_named,
                    min = 0, max = com.jwlei.nebula.data.GridLimits.FOLDER_COLUMNS,
                    bigGridMax = com.jwlei.nebula.data.GridLimits.FOLDER_COLUMNS_BIG,
                    get = { it.folders.folderColumns },
                    set = { viewModel.set(Pref.folderColumns, it) },
                    display = { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() },
                    preview = { p, v -> p.withFolders { copy(folderColumns = v) } }
                ),
                FolderGridRows.rows(context, viewModel),
                rows.choice(
                    R.string.folder_scroll, FolderScroll.entries,
                    { it.folders.folderScroll }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.folderScroll, it) },
                // Nebula: in the long-press menu's words, with the two of its
                // looks a folder has. Pages have their dots.
                SettingItem.Toggle(
                    R.string.widget_folder_hint,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).folderScrollHint },
                    set = { on -> viewModel.editDrawerExtras { copy(folderScrollHint = on) } }
                ).hiddenWhen { dependsOn(R.string.folder_scroll, it.folders.folderScroll != FolderScroll.VERTICAL) }
                    .nested(),
                rows.choice(
                    R.string.menu_hint_look, com.jwlei.nebula.ui.FolderScrollHint.looks,
                    { com.jwlei.nebula.data.DrawerExtras.of(it).folderHintLook }, { EnumLabels.of(it) }
                ) { look -> viewModel.editDrawerExtras { copy(folderHintLook = look) } }
                    .hiddenWhen {
                        dependsOn(R.string.folder_scroll, it.folders.folderScroll != FolderScroll.VERTICAL)
                            ?: needsOn(
                                R.string.widget_folder_hint,
                                !com.jwlei.nebula.data.DrawerExtras.of(it).folderScrollHint
                            )
                    }.nested(),
                SettingItem.Toggle(
                    R.string.folder_show_name,
                    get = { it.folders.folderShowName },
                    set = { viewModel.set(Pref.folderShowName, it) },
                    subtitle = R.string.folder_show_name_summary
                ),
                FolderOpenRows.largeTitle(viewModel),
                // Nebula: in the places a Folder widget's header has.
                rows.choice(
                    R.string.folder_name_at, com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt.entries,
                    { com.jwlei.nebula.data.DrawerExtras.of(it).folderNameAt }, { EnumLabels.of(it) }
                ) { at -> viewModel.editDrawerExtras { copy(folderNameAt = at) } }
                    .hiddenWhen { needsOn(R.string.folder_show_name, !it.folders.folderShowName) }.nested(),
                // It sits in the name's row, which goes with the name.
                SettingItem.Toggle(
                    R.string.folder_show_count,
                    get = { it.folders.folderShowCount },
                    set = { viewModel.setFolderShowCount(it) }
                ).hiddenWhen { needsOn(R.string.folder_show_name, !it.folders.folderShowName) }.nested()
                // Nebula (I1): the card's room, folded: its padding on the
                // template, then the gap between its icons.
            ) + template.room(SurfaceId.FOLDER, folderWindow.own) + listOf(
                SettingItem.Header(R.string.group_open_folder_apps),
                SettingItem.Toggle(
                    R.string.icon_size_own,
                    get = { !it.folders.folderMatchDesktop },
                    set = { OverrideStart.matchScale(viewModel, OverrideStart.Scale.FOLDER, !it) },
                    subtitleText = { SurfaceRows.followsIcons(context, own = !it.folders.folderMatchDesktop) }
                ),
                SettingItem.Slider(
                    R.string.folder_icon_scale,
                    min = Pref.ICON_PERCENT_MIN, max = 200,
                    get = { (it.folders.folderIconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.folderIconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.withFolders { copy(folderIconScale = v / 100f) } }
                ).waitsOn(R.string.icon_size_own) { it.folders.folderMatchDesktop }.nested(),
                SettingItem.Toggle(
                    R.string.folder_labels,
                    get = { it.folders.folderLabels },
                    set = { viewModel.set(Pref.folderLabels, it) },
                    subtitle = R.string.folder_labels_summary
                )
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.FOLDER) {
                needsOn(R.string.folder_labels, !it.folders.folderLabels)
            } + listOf(
                FolderOpenRows.ownStyles(context, viewModel, actions)
            )
        ),
        SettingsSection(
            R.string.settings_section_icons,
            listOf(
                SettingItem.Preview(PreviewKind.ICONS),
                // What applies to every icon wherever it is: what it is drawn
                // from first (a pack, a shape), its size, which every place
                // follows unless given its own (B1), then how it is finished.
                SettingItem.Header(R.string.group_icons),
                SettingItem.Row(
                    R.string.icon_pack,
                    // The pack's own label, not the package name the pref
                    // stores - "Simply Minimal Icons", not
                    // "com.italiano.simplyminimal".
                    subtitle = { prefs ->
                        prefs.icons.iconPack.ifEmpty { null }
                            ?.let { viewModel.appCatalog().iconPackLabel(it) }
                            ?: context.getString(R.string.icon_pack_system)
                    },
                    onClick = actions.pickIconPack
                ).resettable(
                    RowReset({ a, b -> a.icons.iconPack != b.icons.iconPack }) {
                        viewModel.set(Pref.iconPack, it.icons.iconPack)
                    }
                ),
                SettingItem.Row(
                    R.string.icon_shape,
                    subtitle = { context.getString(EnumLabels.of(it.icons.iconShape)) },
                    onClick = actions.pickIconShape
                ).resettable(
                    RowReset({ a, b -> a.icons.iconShape != b.icons.iconShape }) {
                        viewModel.setIconShape(it.icons.iconShape)
                    }
                ),
                SettingItem.Slider(
                    R.string.icon_size,
                    min = Pref.ICON_PERCENT_MIN, max = 200,
                    get = { (it.icons.iconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.iconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.withIcons { copy(iconScale = v / 100f) } },
                    note = { fitHint.desktop(it) ?: fitHint.ownSizes(it) }
                ),
                SettingItem.Toggle(
                    R.string.themed_icons,
                    get = { it.icons.themedIcons },
                    set = { viewModel.set(Pref.themedIcons, it) },
                    // System monochrome layers exist only on Android 13+.
                    visibleIf = { android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU },
                    subtitleText = {
                        packCovers(it) ?: context.getString(R.string.themed_icons_summary)
                    }
                ).describedBy(R.string.themed_icons_summary),
                SettingItem.Toggle(
                    R.string.themed_icons_all,
                    get = { it.icons.themedIconsAutogen },
                    set = { viewModel.set(Pref.themedIconsAutogen, it) },
                    visibleIf = { android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU },
                    subtitle = R.string.themed_icons_all_summary
                ).hiddenWhen { needsOn(R.string.themed_icons, !it.icons.themedIcons) }.nested(),
                // Nebula: the themed icons' colours and background.
                ThemedIconRows.colors(context, viewModel, actions),
                ThemedIconRows.plate(viewModel)
            ) +
                // Each icon's background as glass.
                glassRows.rows(
                    GlassRows.Pane(
                        stored = GlassPrefs::iconStored,
                        write = { viewModel.setAll(GlassPrefs.iconWrites(it)) },
                        prefs = { viewModel.state.value.prefs },
                        note = packCovers
                    )
                ) + listOf(
                SettingItem.Toggle(
                    R.string.icon_shadow,
                    get = { it.icons.iconShadow },
                    set = { viewModel.set(Pref.iconShadow, it) }
                ),
                SettingItem.Toggle(
                    R.string.icon_swipe_indicator,
                    get = { it.icons.iconSwipeIndicator },
                    set = { viewModel.set(Pref.iconSwipeIndicator, it) },
                    subtitle = R.string.icon_swipe_mark_summary
                ).searchableBy(R.string.icon_swipe_indicator_keywords),
                // Nebula: then what is about some of them alone.
                // Nebula: another pack for the apps in some places alone.
                SettingItem.Row(
                    R.string.placed_icons,
                    subtitle = { context.getString(R.string.placed_icons_summary) },
                    onClick = actions.showPlacedIcons
                ).describedBy(R.string.placed_icons_summary),
                // Nebula: and one app's alone, which is not set in Settings.
                HowToRow.row(context, HowToRow.HowTo.APP),
                OldStyleIcons.row(viewModel, rows),
                OldStyleIcons.fit(viewModel),
                // Bulk undo for per-app and per-folder icon picks.
                SettingItem.Row(
                    R.string.reset_custom_icons,
                    subtitle = { _ ->
                        val count = viewModel.customIcons()
                        if (count.total == 0) {
                            context.getString(R.string.reset_custom_icons_none)
                        } else {
                            // Nebula: joined as the language joins a list (ListWords).
                            listOfNotNull(
                                // The drawer's and those given to home screen copies.
                                (count.apps + count.placedApps).takeIf { it > 0 }?.let {
                                    context.resources.getQuantityString(R.plurals.custom_icon_apps, it, it)
                                },
                                count.folders.takeIf { it > 0 }?.let {
                                    context.resources.getQuantityString(R.plurals.custom_icon_folders, it, it)
                                },
                                count.shortcuts.takeIf { it > 0 }?.let {
                                    context.resources.getQuantityString(R.plurals.custom_icon_shortcuts, it, it)
                                }
                            ).let { com.jwlei.nebula.ui.ListWords.join(context, it) }
                        }
                    },
                    onClick = actions.resetCustomIcons,
                    // Nebula: it runs on the tap (after a question), so no chevron.
                    look = SettingItem.RowLook(end = 0)
                ),
                // Nebula: what to try when an icon looks wrong. It runs on the tap too.
                SettingItem.Row(
                    R.string.redraw_icons,
                    subtitle = { context.getString(R.string.redraw_icons_summary) },
                    onClick = actions.clearIconCache,
                    look = SettingItem.RowLook(end = 0)
                ).describedBy(R.string.redraw_icons_summary),
                // Nebula: the default labels, for every place without its own.
                SettingItem.Header(R.string.group_label_rows),
                SettingItem.Slider(
                    R.string.label_size,
                    min = 9, max = 18,
                    get = { it.labels.labelSize },
                    set = { viewModel.set(Pref.labelSize, it) },
                    display = { context.getString(R.string.label_size_value, it) },
                    preview = { p, v -> p.withLabels { copy(labelSize = v) } }
                ),
                SettingItem.Row(
                    R.string.label_font,
                    subtitle = { CustomFont.label(context, it.labels.labelFont) },
                    onClick = {
                        rows.fontPick(
                            viewModel.state.value.prefs.labels.labelFont
                        ) { viewModel.set(Pref.labelFont, it) }
                    }
                ).resettable(RowReset.of({ it.labels.labelFont }) { viewModel.set(Pref.labelFont, it) }),
                rows.color(R.string.label_color, { it.labels.labelColor }) { viewModel.set(Pref.labelColor, it) }
            ) + LabelShadowRows(context, viewModel, rows).default() + listOf(
                SettingItem.Toggle(
                    R.string.label_single_line,
                    get = { it.labels.labelSingleLine },
                    set = { viewModel.set(Pref.labelSingleLine, it) }
                ),
                // Nebula: for every page with rows, as Single-line labels is
                // for every page; a page's Custom labels can set it otherwise.
                SettingItem.Toggle(
                    R.string.label_even_rows,
                    get = { it.labels.labelEvenRows },
                    set = { viewModel.set(Pref.labelEvenRows, it) },
                    subtitle = R.string.label_even_rows_all_summary
                ).waitsOn(R.string.label_single_line) { it.labels.labelSingleLine },
                // Bulk undo for labels hidden one app, folder or shortcut at a time.
                SettingItem.Row(
                    R.string.reset_hidden_labels,
                    subtitle = { _ ->
                        val count = viewModel.hiddenLabels()
                        if (count.total == 0) {
                            context.getString(R.string.reset_hidden_labels_none)
                        } else {
                            // Nebula: joined as the language joins a list (ListWords).
                            listOfNotNull(
                                count.apps.takeIf { it > 0 }?.let {
                                    context.resources.getQuantityString(R.plurals.custom_icon_apps, it, it)
                                },
                                count.folders.takeIf { it > 0 }?.let {
                                    context.resources.getQuantityString(R.plurals.custom_icon_folders, it, it)
                                },
                                count.shortcuts.takeIf { it > 0 }?.let {
                                    context.resources.getQuantityString(R.plurals.custom_icon_shortcuts, it, it)
                                }
                            ).let { com.jwlei.nebula.ui.ListWords.join(context, it) }
                        }
                    },
                    onClick = actions.resetHiddenLabels,
                    look = SettingItem.RowLook(end = 0)
                )
                // Nebula: where the labels are turned on or off, and which pages go
                // by the rows above.
            ) + EachPageRows(context, actions).rows() + listOf(
                SettingItem.Header(R.string.group_badges),
                SettingItem.Toggle(
                    R.string.badges,
                    get = { it.badge.badges },
                    set = { enabled ->
                        viewModel.set(Pref.badges, enabled)
                        if (enabled) actions.onBadgesEnabled()
                    },
                    subtitle = R.string.badges_new_apps
                ),
                rows.needsNotificationAccess(R.string.badges_need_access_summary) { it.badge.badges }.nested(),
                rows.choice(
                    R.string.badge_style, listOf(BadgeStyle.DYNAMIC, BadgeStyle.DOTS, BadgeStyle.NUMERIC),
                    { BadgeStyle.effective(it) }, { EnumLabels.of(it) }
                ) { style ->
                    viewModel.set(Pref.badgeStyle, style.name)
                }.waitsOn(R.string.badges, badgesOff).nested(),
                // Nebula: kept in DrawerExtras, as LauncherPrefs has no room.
                SettingItem.Toggle(
                    R.string.badge_pops,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).badgePops },
                    set = { on -> viewModel.editDrawerExtras { copy(badgePops = on) } },
                    subtitle = R.string.badge_pops_summary
                ).waitsOn(R.string.badges, badgesOff)
                    .blockedWhen { animationsOff(it) ?: phoneAnimationsOff(it) }.nested(),
                SettingItem.Row(
                    R.string.badged_apps,
                    // An empty store means every app.
                    subtitle = { prefs ->
                        val count = prefs.badge.badgeApps.size
                        if (count == 0) {
                            context.getString(R.string.badged_apps_all)
                        } else {
                            context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
                        }
                    },
                    onClick = actions.editBadgedApps
                ).resettable(
                    RowReset.of({ it.badge.badgeApps }) { viewModel.set(Pref.badgeApps, it) }
                ).waitsOn(R.string.badges, badgesOff).nested(),
                rows.color(
                    R.string.badge_color, { it.badge.badgeColor },
                    // Unset, Dots take the app icon's color.
                    subtitle = { prefs ->
                        if (prefs.badge.badgeColor.isBlank() && BadgeStyle.effective(prefs) == BadgeStyle.DOTS) {
                            context.getString(R.string.badge_color_icon)
                        } else {
                            colorLabel(
                                context, prefs.badge.badgeColor, com.jwlei.nebula.ui.BadgeDrawable.DEFAULT_BADGE_COLOR
                            )
                        }
                    },
                    default = com.jwlei.nebula.ui.BadgeDrawable.DEFAULT_BADGE_COLOR
                ) { viewModel.set(Pref.badgeColor, it) }.hiddenWhen {
                    dependsOn(R.string.badge_style, BadgeStyle.effective(it) == BadgeStyle.DYNAMIC)
                }.waitsOn(R.string.badges, badgesOff).nested(),
                // The number's own look, laid out under the style.
                rows.color(
                    R.string.badge_number_color, { it.badge.badgeTextColor }
                ) { viewModel.set(Pref.badgeTextColor, it) }.hiddenWhen {
                    dependsOn(R.string.badge_style, BadgeStyle.effective(it) != BadgeStyle.NUMERIC)
                }.waitsOn(R.string.badges, badgesOff).nested(),
                SettingItem.Slider(
                    R.string.badge_corner,
                    min = 0, max = com.jwlei.nebula.data.BadgeLimits.CORNER_ROUND,
                    get = { it.badge.badgeCornerRadius },
                    set = { viewModel.set(Pref.badgeCornerRadius, it) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { prefs, value -> prefs.withBadge { copy(badgeCornerRadius = value) } }
                ).hiddenWhen {
                    dependsOn(R.string.badge_style, BadgeStyle.effective(it) != BadgeStyle.NUMERIC)
                }.waitsOn(R.string.badges, badgesOff).nested(),
                SettingItem.Toggle(
                    R.string.badge_outline_named,
                    get = { it.badge.badgeOutline },
                    set = { viewModel.set(Pref.badgeOutline, it) }
                ).waitsOn(R.string.badges, badgesOff).nested(),
                rows.choice(
                    R.string.badge_position, BadgePosition.entries,
                    { it.badge.badgePosition }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.badgePosition, it) }.waitsOn(R.string.badges, badgesOff).nested(),
                SettingItem.Toggle(
                    R.string.badge_on_corner,
                    get = { it.badge.badgeOnCorner },
                    set = { viewModel.set(Pref.badgeOnCorner, it) },
                    subtitle = R.string.badge_on_corner_summary
                ).waitsOn(R.string.badges, badgesOff).nested(),
                SettingItem.Slider(
                    R.string.badge_size,
                    min = 60, max = 160,
                    get = { (it.badge.badgeScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.badgeScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.withBadge { copy(badgeScale = v / 100f) } }
                ).waitsOn(R.string.badges, badgesOff).nested(),
                // Test notification badge: a badge to look at without
                // waiting for a message.
                SettingItem.Row(
                    R.string.badge_test,
                    // Nebula: the test badges one app's icon, which Badged apps
                    // may leave out: it says so, or badges look broken.
                    subtitle = { prefs ->
                        val settings = OwnSettings.key(context, viewModel.appCatalog().ownSerial)
                        val badged = com.jwlei.nebula.ui.BadgedApps.shows(prefs.badge.badgeApps, settings)
                        context.getString(if (badged) R.string.badge_test_summary else R.string.badge_test_not_badged)
                    },
                    onClick = actions.postTestBadge
                ).describedBy(R.string.badge_test_summary).waitsOn(R.string.badges, badgesOff),
            )
        ),
        // Nebula: the popup menu's look and behaviour on one page (P2), in
        // the main list; Theme's Popup menu row opens it too.
        SettingsSection(
            R.string.group_popup,
            listOf(
                SettingItem.Preview(PreviewKind.ICON_ROW),
                // Nebula: what the page is opened for, first: what is in it.
                SettingItem.Header(R.string.group_menu_items),
                SettingItem.Row(
                    R.string.popup_menu_rows,
                    subtitle = { prefs ->
                        val popupRows = com.jwlei.nebula.ui.PopupRows
                        context.getString(
                            R.string.popup_items_summary, popupRows.homeCount(prefs), popupRows.drawerCount(prefs)
                        )
                    },
                    onClick = actions.editPopupRows
                ).resettable(
                    RowReset({ a, b -> com.jwlei.nebula.ui.PopupRows.differ(a, b) }) {
                        viewModel.setAll(
                            listOf(
                                PrefWrite(Pref.popupNotifications, it.menu.popupNotifications),
                                PrefWrite(Pref.popupItemsHome, it.menu.popupItemsHome),
                                PrefWrite(Pref.popupItemsDrawer, it.menu.popupItemsDrawer)
                            )
                        )
                    }
                ),
                // Nebula: Notifications is one of the items above, no row of its own.
                rows.needsNotificationAccess(R.string.popup_needs_access_summary) { it.menu.popupNotifications },
                SettingItem.Toggle(
                    R.string.popup_action_icons,
                    get = { it.menu.popupActionIcons },
                    set = { viewModel.setPopupActionIcons(it) },
                    subtitle = R.string.popup_action_icons_summary
                ),
                SettingItem.Header(R.string.group_appearance)
            ) + template.whose(SurfaceId.POPUP) + template.look(SurfaceId.POPUP, borderColor, popupRoom) + listOf(
                SettingItem.Header(R.string.group_layout),
                // Nebula: first, as it decides which of the rows under it apply.
                rows.choice(
                    R.string.popup_shape, com.jwlei.nebula.ui.PopupMenuStyle.entries,
                    { it.menu.popupStyle }, { EnumLabels.of(it) },
                    onPick = { viewModel.set(Pref.popupStyle, it) }
                ),
                // Nebula: the slab's arrow, as a folder's window has one
                // (Show arrow). A pill is no slab and never had it. Kept in
                // DrawerExtras, as LauncherPrefs has no room.
                SettingItem.Toggle(
                    R.string.popup_arrow,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).menuArrow },
                    set = { on -> viewModel.editDrawerExtras { copy(menuArrow = on) } },
                    subtitle = R.string.popup_arrow_summary
                ).hiddenWhen {
                    dependsOn(R.string.popup_shape, it.menu.popupStyle == com.jwlei.nebula.ui.PopupMenuStyle.PILLS)
                }.hiddenWhen {
                    // Nor has a faded border an edge for it to stand on (MenuBubble).
                    val style = StyleConfig.decode(it.colors.styleConfig).effective(SurfaceId.POPUP)
                    dependsOn(R.string.border_type, SurfaceBorder.fades(SurfaceId.POPUP, style))
                },
                // The shape decides whether there is either of these.
                SettingItem.Toggle(
                    R.string.popup_group_shortcuts,
                    get = { it.menu.popupGroupShortcuts },
                    set = { viewModel.set(Pref.popupGroupShortcuts, it) },
                    subtitle = R.string.popup_group_shortcuts_summary
                ).hiddenWhen { dependsOn(R.string.popup_shape, !it.menu.popupStyle.canGroup) }
                    .waitsOn(R.string.popup_menu_rows, PopupLookWaits::noTiles),
                SettingItem.Toggle(
                    R.string.popup_card_bg,
                    get = { it.menu.popupCardBg },
                    set = { viewModel.set(Pref.popupCardBg, it) },
                    // Grouping draws the shortcuts on tiles of their own.
                ).hiddenWhen {
                    // Pills are apart already: they have no card.
                    dependsOn(R.string.popup_shape, it.menu.popupStyle == com.jwlei.nebula.ui.PopupMenuStyle.PILLS)
                }.hiddenWhen {
                    needsOff(R.string.popup_group_shortcuts, it.menu.popupGroupShortcuts && it.menu.popupStyle.canGroup)
                }.waitsOn(R.string.popup_menu_rows, PopupLookWaits::noShortcuts)
            ) + template.room(SurfaceId.POPUP, popupRoom) +
                SettingItem.Header(R.string.group_menu_opening) +
                MenuHintRows.of(context, viewModel, rows) +
                MenuAnimationRow.onMenuPage(context, viewModel, rows)
        ),
        SettingsSection(
            R.string.gestures,
            stylePage.ownGestures() + listOf(
                // One row per gesture, its action as the subtitle: a
                // single "Gestures" row opening a list of
                // "gesture - action" lines read as a menu, not settings.
                GestureServiceRow.of(context, homePages, actions.explainAccessibility),
                SettingItem.Header(R.string.group_one_finger),
                rows.gestureRow(Gesture.SWIPE_UP),
                rows.gestureRow(Gesture.SWIPE_DOWN),
                rows.gestureRow(Gesture.DOUBLE_TAP),
                // Nebula: greyed, with the reason, while Loop home pages turns
                // the page with every sideways swipe (#122). What they are
                // set to stays. The one the feed opens with says where it runs.
                rows.gestureRow(Gesture.SWIPE_LEFT, FeedSwipe.note(context, Gesture.SWIPE_LEFT, homePages))
                    .blockedWhen { FeedSwipe.looping(it, homePages()) },
                rows.gestureRow(Gesture.SWIPE_RIGHT, FeedSwipe.note(context, Gesture.SWIPE_RIGHT, homePages))
                    .blockedWhen { FeedSwipe.looping(it, homePages()) },
                rows.gestureRow(Gesture.DOUBLE_TAP_SWIPE_UP),
                rows.gestureRow(Gesture.DOUBLE_TAP_SWIPE_DOWN),
                // Nebula: an icon's own, set in its Edit.
                HowToRow.row(context, HowToRow.HowTo.ICON_GESTURES),
                // The Home button pressed while home shows.
                SettingItem.Header(R.string.group_home_button),
                SettingItem.Row(
                    R.string.home_press_action,
                    subtitle = {
                        bindingLabel(context, homeButton(it), viewModel)
                    },
                    onClick = { actions.editHomeButton() }
                ).resettable(HomeButtonReset.of { viewModel.setHomeButton(it) })
            ) + stylePage.homeOnMain().map { row ->
                // Nebula: going to the home page is what a press does anyway.
                row.waitsOn(R.string.home_press_action) {
                    homeButton(it).action in setOf(GestureAction.NONE, GestureAction.DEFAULT_PAGE)
                }.nested()
            } + stylePage.returnHome() + listOf(
                // Nebula: the two-finger gestures, a group in view as One
                // finger is: folded, pinch went unfound.
                SettingItem.Header(R.string.group_two_fingers),
                rows.gestureRow(Gesture.PINCH_IN),
                rows.gestureRow(Gesture.PINCH_OUT),
                rows.gestureRow(Gesture.TWO_FINGER_SWIPE_UP),
                rows.gestureRow(Gesture.TWO_FINGER_SWIPE_DOWN),
                rows.gestureRow(Gesture.TWO_FINGER_ROTATE_CW),
                rows.gestureRow(Gesture.TWO_FINGER_ROTATE_CCW),
                // Nebula: what ticks, after the gestures that do.
                SettingItem.Header(R.string.group_vibration),
                // Nebula: the tick of a gesture that runs its action, on the
                // home screen or on an icon (GestureTick, #6). The swipe up
                // to the drawer and the swipe down to the notifications keep
                // the switches they had. Kept in DrawerExtras, as
                // LauncherPrefs has no room.
                SettingItem.Toggle(
                    R.string.gestures_vibrate,
                    get = { com.jwlei.nebula.data.DrawerExtras.of(it).gestureHaptic },
                    set = { on -> viewModel.editDrawerExtras { copy(gestureHaptic = on) } },
                    subtitle = R.string.gestures_vibrate_summary
                ),
                // Gear by Swipe down: shown while it opens the shade.
                SettingItem.Toggle(
                    R.string.swipe_down_vibrate,
                    get = { it.gestures.swipeDownHaptic },
                    set = { viewModel.set(Pref.swipeDownHaptic, it) },
                    subtitle = R.string.swipe_down_haptic_summary
                ).hiddenWhen {
                    val bound = GestureDefaults.decode(HomeScreens.onHome(it).gestures.gestureBindings)
                    val down = bound[Gesture.SWIPE_DOWN]?.action
                    dependsOn(R.string.gesture_swipe_down, down != GestureAction.EXPAND_NOTIFICATIONS)
                },
                SettingItem.Header(R.string.action_lock_screen),
                SettingItem.Row(
                    R.string.lock_how,
                    subtitle = {
                        context.getString(
                            when (it.gestures.lockMethod) {
                                LockMethod.DEVICE_ADMIN -> R.string.lock_method_device_admin
                                LockMethod.ROOT -> R.string.lock_method_root
                                LockMethod.ACCESSIBILITY -> R.string.lock_method_accessibility
                            }
                        )
                    },
                    onClick = actions.pickLockMethod
                ).resettable(RowReset.of({ it.gestures.lockMethod }) { viewModel.set(Pref.lockMethod, it) }),
                warningRow(
                    context,
                    R.string.device_admin_inactive,
                    R.string.device_admin_inactive_summary,
                    actions.requestDeviceAdmin
                ) {
                    it.gestures.lockMethod == LockMethod.DEVICE_ADMIN &&
                        !com.jwlei.nebula.NebulaDeviceAdmin.isActive(context)
                }
            ) + RootLockRow.section(context, viewModel, actions.pickRootLock)
        ),
        SettingsSection(
            R.string.settings_section_backup,
            listOf(
                // Nebula: three groups, by what a row is for (P5). Restart is the main list's alone.
                SettingItem.Header(R.string.group_backup_save),
                SettingItem.Row(
                    R.string.export_backup,
                    subtitle = { context.getString(R.string.export_backup_summary) },
                    onClick = actions.exportBackup
                ).describedBy(R.string.export_backup_summary),
                SettingItem.Row(
                    R.string.share_backup,
                    subtitle = { context.getString(R.string.share_backup_summary) },
                    onClick = actions.shareBackup
                ).describedBy(R.string.share_backup_summary),
                // Nebula: the automatic ones go when Nebula is uninstalled.
                SettingItem.Row(
                    R.string.backup_folder,
                    subtitle = { com.jwlei.nebula.ui.BackupFolderPicker.summary(context) },
                    onClick = actions.pickBackupFolder
                ).describedBy(R.string.backup_folder_off),
                SettingItem.Header(R.string.group_backup_restore),
                // Nebula: a tap picks one to go back to, so it is here and
                // not with the rows that save one.
                SettingItem.Row(
                    R.string.auto_backups,
                    // The newest one's date, as the list names them.
                    subtitle = { _ ->
                        viewModel.autoBackups().firstOrNull()
                            ?.let { com.jwlei.nebula.data.AutoBackupName.time(it.name) }
                            ?.let {
                                context.getString(
                                    R.string.auto_backups_back_latest,
                                    com.jwlei.nebula.AppFormat.dateTime(context, it)
                                )
                            }
                            ?: context.getString(R.string.no_auto_backups)
                    },
                    onClick = actions.showAutoBackups
                ).describedBy(R.string.auto_backups_back),
                SettingItem.Row(
                    R.string.import_backup,
                    subtitle = { context.getString(R.string.import_backup_subtitle) },
                    onClick = actions.importBackup
                ).describedBy(R.string.import_backup_subtitle),
                SettingItem.Header(R.string.group_backup_start_over),
                // Nebula: what there is to start over from: every setting off
                // its default. A list of its own (SettingsActivity.showChanged),
                // which the settings search leads to by itself.
                SettingItem.Row(
                    R.string.changed_settings,
                    subtitle = { context.getString(R.string.changed_settings_summary) },
                    onClick = actions.showChanged
                ).apply { elsewhere = true },
                SettingItem.Row(
                    R.string.quick_start,
                    subtitle = { context.getString(R.string.quick_start_summary) },
                    onClick = actions.quickStart
                ).describedBy(R.string.quick_start_summary),
                SettingItem.Row(
                    R.string.reset_to_default,
                    subtitle = { context.getString(R.string.nebula_reset_to_default_subtitle) },
                    onClick = actions.resetToDefaults,
                    // It clears everything: the warning look says so. It runs
                    // on the tap (after a question), so no chevron.
                    look = SettingItem.RowLook(R.drawable.ic_settings_warn, end = 0, warn = true)
                ).describedBy(R.string.nebula_reset_to_default_subtitle)
            )
        ),
        SettingsSection(
            R.string.about,
            listOf(
                // Nebula: the logo, name and version (AboutBanner), whose chip copies
                // the version and the phone's details for a GitHub report (#279).
                AboutBanner(),
                SettingItem.Row(
                    R.string.about_whats_new,
                    subtitle = { context.getString(R.string.about_whats_new_summary) },
                    onClick = actions.showWhatsNew
                ).describedBy(R.string.about_whats_new_summary),
                SettingItem.Row(
                    R.string.about_license,
                    subtitle = { context.getString(R.string.about_license_name) },
                    onClick = actions.showLicense
                ),
                SettingItem.Row(
                    R.string.about_source,
                    subtitle = { context.getString(R.string.about_source_url).removePrefix("https://") },
                    onClick = { AboutLinks.open(context, context.getString(R.string.about_source_url)) }
                ),
                SettingItem.Row(
                    R.string.about_privacy,
                    subtitle = { context.getString(R.string.about_privacy_summary) },
                    onClick = { AboutLinks.open(context, context.getString(R.string.about_privacy_url)) }
                ).describedBy(R.string.about_privacy_summary),
                SettingItem.Row(
                    R.string.about_report_issue,
                    subtitle = { context.getString(R.string.about_report_issue_summary) },
                    onClick = { AboutLinks.open(context, AboutLinks.newIssueUrl(context)) }
                ).describedBy(R.string.about_report_issue_summary),
                SettingItem.Row(
                    R.string.crash_log,
                    subtitle = {
                        val count = NebulaApp.crashCount(context)
                        if (count == 0) {
                            context.getString(R.string.crash_log_none)
                        } else {
                            context.resources.getQuantityString(R.plurals.crash_log_count, count, count)
                        }
                    },
                    onClick = actions.showCrashLog
                )
            )
        ),
        // Labs: switches for unusual setups and icon theme makers.
        SettingsSection(
            R.string.labs,
            stylePage.labs() + ScreenLayoutRows(context, viewModel, actions.restartScreen).labs() + listOf(
                SettingItem.Header(R.string.labs_tools),
                SettingItem.Toggle(
                    R.string.labs_show_component,
                    get = { it.labs.labsShowComponent },
                    set = { viewModel.set(Pref.labsShowComponent, it) },
                    subtitle = R.string.labs_show_component_summary
                ),
                SettingItem.Toggle(
                    R.string.labs_big_grid,
                    get = { it.labs.labsBigGrid },
                    set = { viewModel.set(Pref.labsBigGrid, it) },
                    subtitle = R.string.labs_big_grid_summary
                ),
                SettingItem.Toggle(
                    R.string.labs_export_png,
                    get = { it.labs.labsExportPng },
                    set = { viewModel.set(Pref.labsExportPng, it) },
                    subtitle = R.string.labs_export_png_summary
                ),
                // It runs on the tap, so it leads nowhere.
                SettingItem.Row(
                    R.string.labs_export_icons,
                    subtitle = { context.getString(R.string.labs_export_icons_summary) },
                    onClick = actions.exportIcons,
                    look = SettingItem.RowLook(end = 0)
                ).describedBy(R.string.labs_export_icons_summary)
            )
        ),
        // Every access Nebula can ask for, each with its state; a tap
        // grants it or opens the system screen that does.
        SettingsSection(
            R.string.permissions,
            LabsPermission.entries.filter { it.applies }.flatMap { permission ->
                val row = SettingItem.Row(
                    permission.title,
                    subtitle = { permission.status(context) },
                    onClick = { actions.managePermission(permission) },
                    look = SettingItem.RowLook(positive = { permission.granted(context) })
                )
                // The accessibility service's one use that keeps something:
                // the wallpaper's picture, listed under it.
                if (permission == LabsPermission.ACCESSIBILITY) {
                    listOf(row, BackdropSettings.captureRow(context, actions.captureWallpaper))
                } else {
                    listOf(row)
                }
            } +
                // Nebula: the explanations Nebula gives before Android asks. A card
                // of its own: it is no permission.
                SettingItem.Row(
                    R.string.permission_asks_reset,
                    subtitle = { context.getString(R.string.permission_asks_reset_summary) },
                    onClick = actions.resetPermissionAsks,
                    look = SettingItem.RowLook(end = 0)
                ).describedBy(R.string.permission_asks_reset_summary).leadingCard()
        )
        // Nebula: the List style's pages, opened from the main list.
    ) + listPage.sections()
    }

    // The Theme tab: what colours the whole launcher (light or
    // dark, palette, accent), then a row per surface leading to its
    // page, where its colours sit with the rest of its appearance.
    fun styleSection(
        context: Context,
        viewModel: LauncherViewModel,
        actions: Actions
    ): SettingsSection {
        val rows = Rows(context, viewModel, actions)
        val cards = ThemeCards(context, viewModel, actions) { t, c, d, p -> rows.color(t, c, default = d, onPick = p) }
        // Nebula: light or dark is for everything, Settings too, so it has a
        // card of its own over the colours.
        val mode = listOf(
            rows.choice(
                R.string.theme_mode, ThemeMode.entries,
                { it.colors.themeMode }, { EnumLabels.of(it) }
            ) { viewModel.set(Pref.themeMode, it) }
                .withLook(SettingItem.RowLook(R.drawable.ic_style_theme)).leadingCard(),
            SettingItem.Row(
                R.string.theme_schedule_times,
                subtitle = {
                    context.getString(
                        R.string.theme_schedule_range,
                        formatMinute(context, it.colors.themeScheduleStart),
                        formatMinute(context, it.colors.themeScheduleEnd)
                    )
                },
                onClick = actions.editThemeSchedule,
                look = SettingItem.RowLook(R.drawable.ic_style_schedule)
            ).resettable(
                RowReset.of({ it.colors.themeScheduleStart to it.colors.themeScheduleEnd }) { (start, end) ->
                    viewModel.setThemeSchedule(start, end)
                }
            ).hiddenWhen { dependsOn(R.string.theme_mode, it.colors.themeMode != ThemeMode.SCHEDULE) }
        )
        val launcher = listOf(
            SettingItem.Header(R.string.style_group_theme),
            PaletteRow.row(context, viewModel, actions.openPaletteDialog),
            accentRow(context, viewModel, actions).waitsOn(R.string.launcher_palette, MaterialSurfaces::on)
        )
        return SettingsSection(
            R.string.style_tab,
            // A grouped page: the general samples on the wallpaper (a tap on
            // one opens its kind's style), the presets, light or dark, the launcher's
            // colours, which the cards under them start from, a card per
            // kind of surface, then the home screen and Settings.
            listOf(SettingItem.Preview(PreviewKind.THEME, onSample = actions.openGeneralPicker)) +
                PresetRow.rows(context, actions.openPresets, actions.openThemes) +
                mode + launcher + cards.general() + cards.others() +
                // Nebula: Settings' own colors, looked for among the others.
                SeeAlso(context, actions).row(
                    SettingsColorsRow.row(viewModel, rows), R.string.launcher_settings, R.string.settings_look,
                    R.drawable.ic_settings_launcher
                ) +
                SettingItem.Row(
                    R.string.reset_colors,
                    subtitle = { context.getString(R.string.reset_colors_own_summary) },
                    onClick = actions.resetColors,
                    look = SettingItem.RowLook(R.drawable.ic_settings_warn, end = 0, warn = true)
                ).describedBy(R.string.reset_colors_own_summary).leadingCard()
        )
    }

    // A row saying what a setting still needs (a permission, a service):
    // shown while it is missing, and a tap goes to grant it.
    private fun warningRow(
        context: Context,
        @StringRes title: Int,
        @StringRes summary: Int,
        onClick: () -> Unit,
        visibleIf: (LauncherPrefs) -> Boolean
    ): SettingItem.Row = SettingItem.Row(
        title,
        subtitle = { context.getString(summary) },
        onClick = onClick,
        look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
        visibleIf = visibleIf
    ).apply { describedBy(summary) }

    // In the phone's 12- or 24-hour style.
    private fun formatMinute(context: Context, minute: Int): String {
        val time = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, minute / 60)
            set(java.util.Calendar.MINUTE, minute % 60)
        }
        return com.jwlei.nebula.AppFormat.time(context, time.timeInMillis)
    }

    // The per-context label block (B3/B4): a customize toggle plus the four
    // override fields, spliced into the Home screen / Dock / App drawer /
    // Folders sections.
    // Enabling seeds the override from the current default values so nothing
    // visibly changes until a field is edited; disabling goes back to inherit
    // but keeps the values, which the next enable brings back.
    // It follows each page's labels switch, so it nests a level under it.
    private fun labelOverrideItems(
        context: Context,
        viewModel: LauncherViewModel,
        actions: Actions,
        labelContext: LabelContext,
        sectionHidden: (LauncherPrefs) -> SettingItem.HiddenBy?
    ): List<SettingItem> {
        fun override(prefs: LauncherPrefs): LabelOverride =
            LabelConfig.decode(prefs.labels.labelConfig).stored(labelContext)

        fun customized(prefs: LauncherPrefs): Boolean = override(prefs).active()
        val rows = Rows(context, viewModel, actions)

        // Under the switch: nothing to reset while the page has none of its own.
        fun SettingItem.ofOwnLabels(): SettingItem = apply { reset?.let { resettable(it.whileOwn(::customized)) } }
            .hiddenWhen(sectionHidden).waitsOn(R.string.labels_own) { !customized(it) }.nested(OWN_LABELS_DEPTH)

        return listOf(
            SettingItem.Toggle(
                R.string.labels_own,
                get = ::customized,
                set = { on ->
                    // Off keeps the values, which it has again once it goes
                    // on again (OverrideStart).
                    if (on) {
                        viewModel.setAll(OverrideStart.labels(viewModel.state.value.prefs, labelContext).writes)
                    } else {
                        viewModel.updateLabelOverride(labelContext) { it.copy(off = true) }
                    }
                },
                subtitleText = { SurfaceRows.followsIcons(context, own = customized(it), labels = labelContext) }
            ).hiddenWhen(sectionHidden).nested(),
            SettingItem.Slider(
                R.string.label_size,
                min = 9, max = 18,
                get = { override(it).size ?: it.labels.labelSize },
                set = { v -> viewModel.updateLabelOverride(labelContext) { it.copy(size = v) } },
                display = { context.getString(R.string.label_size_value, it) },
                // Nebula: the page's preview follows the bar as it moves.
                preview = { p, v ->
                    val config = LabelConfig.decode(p.labels.labelConfig)
                    p.withLabels {
                        copy(
                            labelConfig = config.with(labelContext, config.stored(labelContext).copy(size = v)).encode()
                        )
                    }
                }
            ).ofOwnLabels(),
            SettingItem.Row(
                R.string.label_font,
                subtitle = {
                    CustomFont.label(context, override(it).font?.let(LabelFont::fromName) ?: it.labels.labelFont)
                },
                onClick = {
                    val prefs = viewModel.state.value.prefs
                    rows.fontPick(override(prefs).font?.let(LabelFont::fromName) ?: prefs.labels.labelFont) { font ->
                        viewModel.updateLabelOverride(labelContext) { it.copy(font = font.name) }
                    }
                }
            ).resettable(
                // Nebula: reset with the page, as the size and switches beside it are.
                RowReset({ a, b -> override(a).font != override(b).font }) { then ->
                    viewModel.updateLabelOverride(labelContext) { it.copy(font = override(then).font) }
                }
            ).ofOwnLabels()
        ) + LabelShadowRows(context, viewModel, rows).own(labelContext).map { row ->
            val depth = row.nestLevel
            row.ofOwnLabels().nested(OWN_LABELS_DEPTH + depth)
        } + LabelLineRows.of(viewModel, labelContext).map { row ->
            row.ofOwnLabels().takeIf { row.title == R.string.label_single_line }
                ?: row.ofOwnLabels().hiddenWhen { sectionHidden(it) ?: LabelLineRows.inList(labelContext, it) }
        }
    }

    private const val OWN_LABELS_DEPTH = 2

    // One-line description of a custom card for its settings row: what it
    // holds, then whether it is pinned.
    fun cardSummary(context: Context, card: com.jwlei.nebula.feed.FeedCard): CharSequence {
        val parts = ArrayList<String>()
        val widget = com.jwlei.nebula.feed.CardItems.isWidget(card)
        parts.add(
            when {
                widget && card.fillPage -> context.getString(R.string.card_summary_fills)
                widget -> context.getString(R.string.card_summary_widget)
                else -> com.jwlei.nebula.feed.CardItems.of(card).size.let {
                    context.resources.getQuantityString(R.plurals.card_items_summary, it, it)
                }
            }
        )
        return parts.joinToString(" \u00b7 ")
    }

    // An unnamed card's row: its featured app or widget, else "Card".
    internal fun cardFallbackName(context: Context, card: com.jwlei.nebula.feed.FeedCard): String {
        val widgetId = card.appWidgetId
        val label = if (com.jwlei.nebula.feed.CardItems.isWidget(card) && widgetId != null) {
            runCatching {
                android.appwidget.AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)
                    ?.loadLabel(context.packageManager)
            }.getOrNull()
        } else {
            null
        }
        return label ?: context.getString(R.string.card_untitled)
    }
}

// What brings back a row its page hides, for the settings search's hint
// (SettingItem.hiddenWhen, #133): the setting, which way it needs to go, and
// null while nothing hides the row.
internal fun needsOn(@StringRes setting: Int, missing: Boolean, @StringRes page: Int = 0) =
    SettingItem.HiddenBy(setting, SettingItem.HiddenBy.Needs.ON, page).takeIf { missing }

internal fun needsOff(@StringRes setting: Int, set: Boolean, @StringRes page: Int = 0) =
    SettingItem.HiddenBy(setting, SettingItem.HiddenBy.Needs.OFF, page).takeIf { set }

internal fun dependsOn(@StringRes setting: Int, unmet: Boolean) =
    SettingItem.HiddenBy(setting, SettingItem.HiddenBy.Needs.OTHER).takeIf { unmet }

private val PULL_LABELS: Map<com.jwlei.nebula.ui.DrawerPullSearch, Int> = mapOf(
    com.jwlei.nebula.ui.DrawerPullSearch.OFF to R.string.mode_off,
    com.jwlei.nebula.ui.DrawerPullSearch.TYPE to R.string.pull_search_type,
    com.jwlei.nebula.ui.DrawerPullSearch.INDEX to R.string.action_index_search
)

// Nebula: a bar's own rows grey out while it is off, and a tap on one leads
// to its switch (#323).
private val drawerFieldOff: (LauncherPrefs) -> Boolean = { !DrawerSearchRow.hasField(it) }
// Nebula: a launcher style without the home bar has no switch for it either.
private val desktopBarOff: (LauncherPrefs) -> Boolean = {
    HomeBarNotes.hasPlace(it) && !SearchBarPrefs.desktopBar(it).isShown
}

private fun SettingItem.waitsOnDrawerField() = waitsOn(R.string.search_bar_show, drawerFieldOff)

private fun SettingItem.waitsOnDesktopBar() = waitsOn(R.string.search_bar_show, desktopBarOff)

// One of the drawer field's buttons (drawerActionButtons), on and off. As on
// the home bar, turning one on adds it after the others.
private fun feedBarButton(viewModel: LauncherViewModel, button: SearchBarChip) = SettingItem.Toggle(
    SearchBarButtons.label(button),
    get = { button in SearchBarButtons.decode(it.feed.feedBarButtons) },
    set = { on ->
        val now = SearchBarButtons.decode(viewModel.state.value.prefs.feed.feedBarButtons)
        viewModel.set(Pref.feedBarButtons, SearchBarButtons.encode(SearchBarButtons.toggled(now, button, on)))
    },
).foundByOldName(button)

private fun drawerButton(viewModel: LauncherViewModel, button: SearchBarChip) = SettingItem.Toggle(
    SearchBarButtons.label(button),
    get = { button in SearchBarButtons.decode(it.drawer.drawerActionButtons) },
    set = { on ->
        val now = SearchBarButtons.decode(viewModel.state.value.prefs.drawer.drawerActionButtons)
        viewModel.set(Pref.drawerActionButtons, SearchBarButtons.encode(SearchBarButtons.toggled(now, button, on)))
    }
).waitsOnDrawerField().foundByOldName(button)

// The store button was "Play Store" until #357; search still finds it so.
internal fun SettingItem.foundByOldName(button: SearchBarChip): SettingItem =
    if (button == SearchBarChip.PLAY_STORE) searchableBy(R.string.chip_play_store) else this

// The two bars' slices of the searchBarConfig JSON, for their pages' rows
// and previews: read one, or a prefs snapshot with one changed.
internal object SearchBarPrefs {
    fun desktopBar(prefs: LauncherPrefs): DesktopSearchBarConfig =
        SearchBarConfig.decode(prefs.search.searchBarConfig).desktop

    fun withDesktopBar(
        prefs: LauncherPrefs,
        change: (DesktopSearchBarConfig) -> DesktopSearchBarConfig
    ): LauncherPrefs {
        val full = SearchBarConfig.decode(prefs.search.searchBarConfig)
        return prefs.withSearch { copy(searchBarConfig = full.copy(desktop = change(full.desktop)).encode()) }
    }

    fun drawerBar(prefs: LauncherPrefs): DrawerSearchBarConfig =
        SearchBarConfig.decode(prefs.search.searchBarConfig).drawer

    fun withDrawerBar(
        prefs: LauncherPrefs,
        change: (DrawerSearchBarConfig) -> DrawerSearchBarConfig
    ): LauncherPrefs {
        val full = SearchBarConfig.decode(prefs.search.searchBarConfig)
        return prefs.withSearch { copy(searchBarConfig = full.copy(drawer = change(full.drawer)).encode()) }
    }
}

// The app, shortcut or page a binding opens, else its action.
// Nebula: with [viewModel], an app or shortcut's icon goes before its name.
internal fun bindingLabel(
    context: Context,
    binding: GestureBinding,
    viewModel: com.jwlei.nebula.ui.LauncherViewModel? = null
): CharSequence {
    val label = binding.label ?: context.getString(EnumLabels.of(binding.action))
    val opensApp = binding.action == GestureAction.LAUNCH_APP || binding.action == GestureAction.LAUNCH_SHORTCUT
    val icon = viewModel?.takeIf { opensApp }?.let { com.jwlei.nebula.ui.TargetIcon.of(it, binding.payload) }
    val size = com.jwlei.nebula.ui.TargetIcon.sizeFor(context.resources.getDimension(R.dimen.text_secondary))
    return com.jwlei.nebula.ui.TargetIcon.prefixed(icon, label, size)
}
