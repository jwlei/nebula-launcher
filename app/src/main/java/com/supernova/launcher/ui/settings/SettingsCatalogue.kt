package com.supernova.launcher.ui.settings

import androidx.core.graphics.toColorInt
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.ui.theme.AccentTheme
import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaApp
import android.graphics.Color
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.data.SearchWindowMode
import kotlin.math.roundToInt
import com.supernova.launcher.ui.BadgePosition
import com.supernova.launcher.ui.BadgeStyle
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.FolderPreviewStyle
import androidx.annotation.StringRes
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.search.WebProvider
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerIndexButton
import com.supernova.launcher.ui.DrawerTabAlign
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabContent
import com.supernova.launcher.ui.DrawerTabStyle
import com.supernova.launcher.ui.FolderMode
import com.supernova.launcher.ui.FolderScroll
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DrawerBarPlacement
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.DrawerSearchBarConfig
import com.supernova.launcher.ui.SearchBarButtons
import com.supernova.launcher.ui.SearchBarChip
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.IndicatorStyle
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.OwnFont
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LaunchAnimation
import com.supernova.launcher.ui.NavBarButtons
import com.supernova.launcher.ui.StatusBarIcons
import com.supernova.launcher.ui.isShown
import com.supernova.launcher.ui.place
import com.supernova.launcher.ui.placedAt
import com.supernova.launcher.ui.withShown
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.settings.color.Preset
import com.supernova.launcher.ui.settings.color.Presets
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import com.supernova.launcher.ui.theme.ThemeMode
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.groups.GroupListBuilder
import com.supernova.launcher.ui.ScrollEffect

// The single registry of every setting, grouped into sections. Adding a
// setting means adding one entry here once its pref field and setter exist.
object SettingsCatalogue {

    // Dialogs and system flows live in SettingsActivity; the catalogue only
    // needs to trigger them. Every hook defaults to a no-op so the settings
    // search index can instantiate the catalogue purely for its titles.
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
        val editThemeSchedule: () -> Unit = {},
        val showLicense: () -> Unit = {},
        val showWhatsNew: () -> Unit = {},
        val editGesture: (Gesture) -> Unit = {},
        val editHomeButton: () -> Unit = {},
        // Nebula: the action picker for a gesture kept elsewhere than the
        // Gestures page (its title, what it offers, what a pick writes).
        val pickAction: (Int, List<GestureAction>, (GestureBinding) -> Unit) -> Unit = { _, _, _ -> },
        val pickLockMethod: () -> Unit = {},
        val editHiddenApps: () -> Unit = {},
        // Nebula: the Private apps (ui/AppLock), past the phone's lock.
        val editLockedApps: () -> Unit = {},
        // Nebula: the labels' own font file (OwnFontPicker): picked, or removed.
        val changeFontFile: (remove: Boolean) -> Unit = {},
        val editSearchChips: () -> Unit = {},
        val pickDrawerGrid: () -> Unit = {},
        // Show keyboard turned on while the drawer field opens global
        // search: asks to turn that off (#482).
        val confirmDrawerKeyboard: () -> Unit = {},
        val editFolderIcon: () -> Unit = {},
        val editBadgedApps: () -> Unit = {},
        val postTestBadge: () -> Unit = {},
        val openPaletteDialog: () -> Unit = {},
        // The Custom engine's URL; select: Custom becomes the engine on Save.
        val editSearchUrl: (select: Boolean) -> Unit = {},
        val openStylePicker: (SurfaceId) -> Unit = {},
        // Nebula: a kind's general style, in the same sheet.
        val openGeneralPicker: (com.supernova.launcher.ui.theme.SurfaceGroup) -> Unit = {},
        // A surface's page from the Theme page, landing on its row (the
        // page's title, the row's), with back returning to Theme.
        val showSurface: (Int, Int) -> Unit = { _, _ -> },
        val showAutoBackups: () -> Unit = {},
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
        // Nebula: the presets' gallery (PresetSheet).
        val openPresets: () -> Unit = {},
        val quickStart: () -> Unit = {},
        val restartLauncher: () -> Unit = {},
        // About > Crash log: share the crash handler's log, or clear it.
        val showCrashLog: () -> Unit = {},
        // Fired only on a genuine user enable, so the activity can route to
        // the notification-access screen when permission is missing.
        val onBadgesEnabled: () -> Unit = {},
        val onPopupNotificationsEnabled: () -> Unit = {},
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
        val editCard: (com.supernova.launcher.feed.FeedCard) -> Unit = {},
        // Add card: the add sheet.
        val addCard: () -> Unit = {},
        val openNotificationAccess: () -> Unit = {},
        // Opens a section by title (a built-in card's own settings page,
        // the Desktop search bar page).
        val openSection: (Int) -> Unit = {},
        // Blur: take the wallpaper's picture now (ui/backdrop).
        val captureWallpaper: () -> Unit = {}
    )

    // Builds the rows whose tap offers one value out of a list. The pick
    // itself is the activity's (Actions.pickChoice), shown as a menu under
    // the row; what the row offers, what it shows as current and what a
    // pick writes all live here with the row.
    private class Rows(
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
                on(it) && !com.supernova.launcher.notification.SupernovaNotificationListener.isEnabled(context)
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
        fun gestureRow(gesture: Gesture): SettingItem.Row = SettingItem.Row(
            EnumLabels.of(gesture),
            subtitle = { prefs ->
                // Nebula: the style's on the home screen, as the Gestures page's other rows.
                val binding = GestureDefaults.decode(HomeScreens.onHome(prefs).gestureBindings)[gesture]
                    ?: GestureBinding(GestureAction.NONE)
                bindingLabel(context, binding, viewModel)
            },
            onClick = { actions.editGesture(gesture) }
        ).apply {
            fun binding(prefs: LauncherPrefs) = GestureDefaults.decode(HomeScreens.onHome(prefs).gestureBindings)[gesture]
                ?: GestureBinding(GestureAction.NONE)
            resettable(
                RowReset({ a, b -> binding(a) != binding(b) }) { viewModel.setGestureBinding(gesture, binding(it)) }
            )
        }

        // Every row on a search bar's page edits one field of its slice of
        // the searchBarConfig JSON (SearchBarPrefs), written back whole.
        fun editDesktopBar(change: (DesktopSearchBarConfig) -> DesktopSearchBarConfig) {
            viewModel.set(
                Pref.searchBarConfig,
                SearchBarPrefs.withDesktopBar(viewModel.state.value.prefs, change).searchBarConfig
            )
        }

        fun editDrawerBar(change: (DrawerSearchBarConfig) -> DrawerSearchBarConfig) {
            viewModel.set(
                Pref.searchBarConfig,
                SearchBarPrefs.withDrawerBar(viewModel.state.value.prefs, change).searchBarConfig
            )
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

        fun fontPick(current: LabelFont, onPick: (LabelFont) -> Unit) = pick(
            R.string.label_font, OwnFont.offered(), OwnFont.offered().indexOf(current),
            { context.getString(EnumLabels.of(it)) }, onPick
        )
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
            isSelected = { it == viewModel.state.value.prefs.accentColor.name }
        )
        return SettingItem.Row(
            R.string.accent_color,
            subtitle = { prefs ->
                if (MaterialSurfaces.on(prefs)) {
                    context.getString(PaletteRow.label(prefs.paletteSource))
                } else {
                    AccentTheme.customAccent(prefs)?.let { HexColor.format(it, withAlpha = false) }
                        ?: context.getString(EnumLabels.of(prefs.accentColor))
                }
            },
            onClick = {
                val prefs = viewModel.state.value.prefs
                actions.pickSolidColor(
                    SolidColorPick(
                        R.string.accent_color, AccentTheme.color(context, prefs), presets,
                        onPreset = { viewModel.set(Pref.accentColor, AccentColor.fromName(it)) },
                        // Following the system's Material You colour, where
                        // the system has one (AccentColor.offered).
                        follow = FollowOption(
                            R.string.accent_follow_system,
                            context.getColor(AccentColor.SYSTEM.colorRes),
                            prefs.accentColor == AccentColor.SYSTEM
                        ) { viewModel.set(Pref.accentColor, AccentColor.SYSTEM) }
                            .takeIf { AccentColor.SYSTEM in AccentColor.offered() },
                        onColor = { color ->
                            viewModel.setAll(
                                listOf(
                                    PrefWrite(Pref.accentCustom, HexColor.format(color, withAlpha = false)),
                                    PrefWrite(Pref.accentColor, AccentColor.CUSTOM)
                                )
                            )
                        }
                    ).apply {
                        windowPrefs = { shown -> accentShown(viewModel.state.value.prefs, shown) }
                        revert = {
                            viewModel.setAll(
                                listOf(
                                    PrefWrite(Pref.accentCustom, prefs.accentCustom),
                                    PrefWrite(Pref.accentColor, prefs.accentColor)
                                )
                            )
                        }
                    }
                )
            },
            look = SettingItem.RowLook(
                R.drawable.ic_tab_style, swatch = { AccentTheme.color(context, it) }
            )
        )
    }

    // A stored colour's curated entry; one not in the list reads as Default.
    private const val ANDROID_16 = 36

    // The reasons rows on other pages are greyed (SettingItem.blockedWhen).
    // The desktop bar under the dock holds the dock's background clear of
    // the screen's foot and sides, so the settings that let it reach them
    // say why they do nothing.
    private val barUnderDock: (LauncherPrefs) -> Int? = { prefs ->
        R.string.needs_bar_off_dock_bottom.takeIf {
            SearchBarPlacement.fromName(SearchBarPrefs.desktopBar(prefs).placement).underDock
        }
    }

    private val animationsOff: (LauncherPrefs) -> Int? = {
        R.string.needs_animations.takeIf { _ -> it.disableAnimations }
    }

    // The phone's own animations are off (#555): the launcher's are too,
    // whatever its switch says, and a row that only times or styles them
    // says why it does nothing. Read at each bind; the page binds again
    // on every return to it. With the launcher's switch on as well, the
    // row waits on that switch instead.
    private val phoneAnimationsOff: (LauncherPrefs) -> Int? = {
        R.string.needs_phone_animations.takeIf { _ ->
            !it.disableAnimations && !android.animation.ValueAnimator.areAnimatorsEnabled()
        }
    }

    // The settings rows hide behind (SettingItem.hiddenWhen), shared by
    // every row that waits on them.
    private val dockBgHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOn(R.string.dock_bg_style, it.dockBgStyle == DockBgStyle.NONE)
    }

    // A whole feature off, by its switch or its None: the rows it governs
    // stay listed, greyed, and a tap on one leads to it (SettingItem.waitsOn;
    // blockedWhen gives the reason when it is on another page). A row that
    // doesn't apply to the choice made, or only refines a switch that is
    // off, is hidden instead (hiddenWhen) (#406).
    private val noAnimations: (LauncherPrefs) -> Boolean = { it.disableAnimations }
    private val dockOff: (LauncherPrefs) -> Boolean = { !it.dockEnabled }
    private val webSearchOff: (LauncherPrefs) -> Boolean = { !it.searchWeb }

    private val feedOff: (LauncherPrefs) -> Boolean = { !it.feedEnabled }
    private val badgesOff: (LauncherPrefs) -> Boolean = { !it.badges }
    private val indicatorOff: (LauncherPrefs) -> Boolean = { !OffSwitch.INDICATOR.isOn(it) }
    private val tabsOff: (LauncherPrefs) -> Boolean = { !OffSwitch.TAB_BAR.isOn(it) }
    private val statusBarOff: (LauncherPrefs) -> Boolean = { it.hideStatusBar }
    // Home's Infinite scroll, on its own page, stands in for swipe left and right.
    // Nebula: the Home button's action in the style on the home screen.
    private val homeButton: (LauncherPrefs) -> GestureBinding = { prefs ->
        HomeScreens.onHome(prefs).let { HomeButtonAction.effective(it.homeButtonAction, it.homeSearch) }
    }

    private val infiniteScrollHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOff(R.string.infinite_scroll, it.infiniteScroll, R.string.settings_section_home)
    }
    private val desktopGlassHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOff(R.string.icon_glass, SearchBarPrefs.desktopBar(it).pane != null)
    }
    private val drawerGlassHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOff(R.string.icon_glass, SearchBarPrefs.drawerBar(it).pane != null)
    }

    // A stored color's name: Default, a curated color by name, any other by
    // hex, with its opacity when it isn't solid ("Red, 50%", "#3F51B5").
    fun colorLabel(context: Context, stored: String, default: Int): String {
        if (stored.isEmpty()) return context.getString(R.string.color_default)
        val color = com.supernova.launcher.ui.LabelStyler.parseColor(stored, default)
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
        val motionRows = MotionChoiceSheet.Rows(context, viewModel, actions.pickChoice)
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
        val drawerBarSummary = { prefs: LauncherPrefs ->
            val place = SearchBarPrefs.drawerBar(prefs).place
            drawerBarLabel(if (DrawerSearchRow.hasField(prefs)) place else DrawerBarPlacement.HIDDEN)
        }
        val drawerBarPlacement = { title: Int ->
            rows.choice(
                title, listOf(DrawerBarPlacement.TOP, DrawerBarPlacement.BOTTOM),
                { SearchBarPrefs.drawerBar(it).place },
                drawerBarLabel
            ) { placement -> rows.editDrawerBar { it.placedAt(placement) } }
        }
        // The desktop bar's placement, on its own page and on Home screen.
        val desktopBarPlacement = { title: Int ->
            rows.choice(
                title,
                listOf(
                    SearchBarPlacement.DOCK_ABOVE, SearchBarPlacement.DOCK_BELOW,
                    SearchBarPlacement.PERSISTENT, SearchBarPlacement.TOP
                ),
                { SearchBarPrefs.desktopBar(it).place }, { EnumLabels.of(it) }
            ) { placement -> rows.editDesktopBar { it.placedAt(placement) } }
        }
        // A bar's own page, opened from the Home screen or App drawer page.
        // Its summary is the bar's placement, set on that page (#242).
        val barPageLink = { page: Int, placement: (LauncherPrefs) -> Int ->
            SettingItem.Row(
                page,
                subtitle = { context.getString(placement(it)) },
                onClick = { actions.openSection(page) }
            )
        }
        val fitHint = IconFitHint(context)
        val stylePage = LauncherStylePage(context, viewModel)
        val restoreList = stylePage.restore(LauncherMode.LIST)
        val indexApps = IndexAppsRows(context, viewModel, actions.pickChoice)
        val drawerDock = DrawerDockSettings(context, viewModel, actions)
        val listPage = HomeListPage(context, viewModel, actions, restoreList) { title, current, default, onPick ->
            rows.color(title, current, default = default, onPick = onPick)
        }
        return listOf(
        // Nebula: Settings' own look, opened from the Theme page.
        SettingsLookPage.section(context, viewModel, actions),
        // Nebula: the drawer dock's page, opened from the App drawer's.
        drawerDock.section { t, c, d, p -> rows.color(t, c, default = d, onPick = p) },
        // Nebula: the List style's page, opened from the main list.
        listPage.section(),
        SettingsSection(
            R.string.settings_section_home,
            listOfNotNull(
                SettingItem.Preview(PreviewKind.HOME),
                SettingItem.Header(R.string.group_appearance),
                SurfaceRows.colors(context, actions, SurfaceId.HOME),
                SettingItem.Toggle(
                    R.string.show_scrims,
                    get = { it.showScrims },
                    set = { viewModel.set(Pref.showScrims, it) },
                    subtitle = R.string.show_scrims_summary
                ),
                SettingItem.Header(R.string.group_layout),
                // The Home screen's Layout group opens with the desktop's
                // icon size and its Label card. The dock, drawer and folders
                // follow both unless they are given their own.
                SettingItem.Slider(
                    R.string.icon_size,
                    min = 70, max = 200,
                    step = 5,
                    get = { (it.iconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.iconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(iconScale = v / 100f) },
                    note = { fitHint.desktop(it) }
                ),
                SettingItem.LabelGroup(
                    R.string.label_group,
                    shown = { it.showLabels },
                    setShown = { viewModel.set(Pref.showLabels, it) },
                    sizeMin = 9, sizeMax = 18,
                    size = { it.labelSize },
                    setSize = { viewModel.set(Pref.labelSize, it) },
                    sizeDisplay = { context.getString(R.string.label_size_value, it) },
                    font = { context.getString(EnumLabels.of(it.labelFont)) },
                    pickFont = {
                        rows.fontPick(viewModel.state.value.prefs.labelFont) {
                            viewModel.set(Pref.labelFont, it)
                        }
                    },
                    shadow = { it.labelShadow },
                    setShadow = { viewModel.set(Pref.labelShadow, it) },
                    singleLine = { it.labelSingleLine },
                    setSingleLine = { viewModel.set(Pref.labelSingleLine, it) },
                    previewSize = { p, v -> p.copy(labelSize = v) },
                    searchTitles = listOf(
                        R.string.show_labels, R.string.label_size, R.string.label_font,
                        R.string.label_shadow, R.string.label_single_line
                    )
                ),
                OwnFontPicker.row(context, actions),
                SettingItem.Row(
                    R.string.desktop_grid,
                    subtitle = { context.getString(R.string.grid_value, it.gridCols, it.gridRows) },
                    onClick = actions.pickDesktopGrid
                ),
                barPageLink(R.string.desktop_search_bar) {
                    EnumLabels.of(SearchBarPlacement.fromName(SearchBarPrefs.desktopBar(it).placement))
                },
                rows.choice(
                    R.string.wallpaper_scroll, com.supernova.launcher.ui.WallpaperScrollMode.entries,
                    { com.supernova.launcher.ui.WallpaperScrollMode.fromPrefs(it) }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.wallpaperScrollMode, it.name) },
                // Left out, not hidden, where the phone blocks the zoom call:
                // that never changes, so search shouldn't find it either.
                SettingItem.Toggle(
                    R.string.wallpaper_zoom,
                    get = { it.wallpaperZoom },
                    set = { viewModel.set(Pref.wallpaperZoom, it) }
                ).waitsOn(R.string.disable_animations, noAnimations).blockedWhen(phoneAnimationsOff)
                    .takeIf { com.supernova.launcher.ui.WallpaperZoom.supported },
                SettingItem.Toggle(
                    R.string.auto_add_apps,
                    get = { it.autoAddApps },
                    set = { viewModel.set(Pref.autoAddApps, it) }
                ),
                SettingItem.Header(R.string.group_animations),
                // The switch first, with what it turns off right under it:
                // none of the three does anything while animations are off.
                // With the phone's animations off, the scroll effect still
                // plays under the finger (Animations.pageEffects); the
                // speed and the app animation do nothing, and say so.
                SettingItem.Toggle(
                    R.string.disable_animations,
                    get = { it.disableAnimations },
                    set = { viewModel.set(Pref.disableAnimations, it) }
                ),
                rows.choice(
                    R.string.animation_speed, com.supernova.launcher.ui.AnimationSpeed.entries,
                    { it.animationSpeed }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.animationSpeed, it) }.waitsOn(R.string.disable_animations, noAnimations)
                    .blockedWhen(phoneAnimationsOff),
                motionRows.choice(
                    R.string.scroll_effect, ChoicePreview.PageEffect,
                    { it.scrollEffect }, { EnumLabels.of(it) }
                ) { viewModel.setScrollEffect(it) }.waitsOn(R.string.disable_animations, noAnimations),
                motionRows.choice(
                    R.string.launch_animation, ChoicePreview.Launch,
                    { it.launchAnimation }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.launchAnimation, it) }.waitsOn(R.string.disable_animations, noAnimations)
                    .blockedWhen(phoneAnimationsOff),
                SettingItem.Header(R.string.group_system),
                // Notification bar / system chrome group (Part E).
                SettingItem.Toggle(
                    R.string.hide_status_bar,
                    get = { it.hideStatusBar },
                    set = { viewModel.set(Pref.hideStatusBar, it) }
                ),
                rows.choice(
                    R.string.status_bar_icons, StatusBarIcons.entries,
                    { it.darkStatusIcons }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.darkStatusIcons, it) }.waitsOn(R.string.hide_status_bar) {
                    // The navigation buttons can take this color too.
                    statusBarOff(it) && it.navBarButtons != NavBarButtons.STATUS_BAR
                },
                rows.choice(
                    R.string.nav_bar_buttons, NavBarButtons.entries,
                    { it.navBarButtons }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.navBarButtons, it) },
                SettingItem.Toggle(
                    R.string.transparent_status,
                    get = { it.transparentStatus },
                    set = { viewModel.set(Pref.transparentStatus, it) }
                ).waitsOn(R.string.hide_status_bar, statusBarOff),
                SettingItem.Toggle(
                    R.string.transparent_nav,
                    get = { it.transparentNav },
                    set = { viewModel.set(Pref.transparentNav, it) }
                ),
                rows.choice(
                    R.string.home_orientation, com.supernova.launcher.ui.HomeOrientation.entries,
                    { com.supernova.launcher.ui.HomeOrientation.fromPrefs(it) },
                    // Default is portrait on a phone and rotates on a tablet.
                    { EnumLabels.of(it, com.supernova.launcher.data.DeviceProfile.isWide(context)) }
                ) { viewModel.set(Pref.homeOrientation, it.name) }.blockedWhen {
                    // Android 16 turns a large screen with the system's
                    // rotation and ignores what an app asks for.
                    R.string.orientation_system_owned.takeIf { _ ->
                        android.os.Build.VERSION.SDK_INT >= ANDROID_16 &&
                            com.supernova.launcher.data.DeviceProfile.isWide(context)
                    }
                }.searchableBy(R.string.home_orientation_keywords),
                SettingItem.Header(R.string.group_pages),
                OffSwitch.INDICATOR.row(context, viewModel, R.string.page_indicator),
                rows.choice(
                    R.string.page_indicator_look, IndicatorStyle.entries - IndicatorStyle.NONE,
                    { it.pageIndicatorStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.pageIndicatorStyle, it) }.waitsOn(R.string.page_indicator, indicatorOff)
                    .searchableBy(R.string.page_indicator),
                // Default follows the labels' color.
                rows.color(
                    R.string.page_indicator_color, { it.pageIndicatorColor }
                ) { viewModel.set(Pref.pageIndicatorColor, it) }.waitsOn(R.string.page_indicator, indicatorOff),
                SettingItem.Toggle(
                    R.string.page_indicator_auto_hide,
                    get = { it.pageIndicatorAutoHide },
                    set = { viewModel.set(Pref.pageIndicatorAutoHide, it) },
                    subtitle = R.string.page_indicator_auto_hide_summary
                ).waitsOn(R.string.page_indicator, indicatorOff),
                SettingItem.Toggle(
                    R.string.infinite_scroll,
                    get = { it.infiniteScroll },
                    set = { viewModel.set(Pref.infiniteScroll, it) },
                    subtitle = R.string.infinite_scroll_summary
                ),
                SettingItem.Toggle(
                    R.string.remove_empty_pages,
                    get = { it.removeEmptyPages },
                    set = { viewModel.set(Pref.removeEmptyPages, it) },
                    subtitle = R.string.remove_empty_pages_one_summary
                ),
                SettingItem.Slider(
                    R.string.desktop_padding_h,
                    min = 0, max = 48,
                    get = { it.desktopPaddingH },
                    set = { viewModel.setDesktopPadding(it, viewModel.state.value.prefs.desktopPaddingV) },
                    display = { context.getString(R.string.padding_dp_value, it) }
                ),
                SettingItem.Slider(
                    R.string.desktop_padding_v,
                    min = 0, max = 48,
                    get = { it.desktopPaddingV },
                    set = { viewModel.setDesktopPadding(viewModel.state.value.prefs.desktopPaddingH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) }
                ),
                // Moving and removing things on the home screen.
                SettingItem.Header(R.string.group_editing),
                // Nebula: Lock layout isn't here: it is the button in edit
                // mode (a long press on the home screen), and the padlock unlocks.
                SettingItem.Toggle(
                    R.string.drop_targets,
                    get = { it.dropTargets },
                    set = { viewModel.set(Pref.dropTargets, it) },
                    subtitle = R.string.drop_targets_summary
                ),
                SettingItem.Toggle(
                    R.string.undo_remove,
                    get = { it.undoRemove },
                    set = { viewModel.set(Pref.undoRemove, it) }
                ),
                SettingItem.Accordion(R.string.advanced),
                SettingItem.Toggle(
                    R.string.widget_overlap,
                    get = { it.widgetOverlap },
                    set = { viewModel.set(Pref.widgetOverlap, it) }
                ),
                SettingItem.Toggle(
                    R.string.overlap_when_placing,
                    get = { it.overlapWhenPlacing },
                    set = { viewModel.set(Pref.overlapWhenPlacing, it) },
                    subtitle = R.string.overlap_when_placing_summary
                ),
                SettingItem.Slider(
                    R.string.widget_padding,
                    min = 0, max = 24,
                    get = { it.widgetPadding },
                    set = { viewModel.set(Pref.widgetPadding, it) },
                    display = { context.getString(R.string.padding_dp_value, it) }
                ),
                SettingItem.Slider(
                    R.string.widget_corner_radius,
                    min = 0, max = 32,
                    step = 2,
                    get = { it.widgetCornerRadius },
                    set = { viewModel.set(Pref.widgetCornerRadius, it) },
                    display = { context.getString(R.string.padding_dp_value, it) }
                )
            )
        ),
        SettingsSection(
            R.string.settings_section_dock,
            listOf(
                SettingItem.Preview(PreviewKind.DOCK, visibleIf = { it.dockEnabled }),
                SurfaceRows.own(context, viewModel, SurfaceId.DOCK),
                SettingItem.Toggle(
                    R.string.dock_enabled,
                    get = { it.dockEnabled },
                    set = { viewModel.set(Pref.dockEnabled, it) }
                ),
                SettingItem.Header(R.string.group_appearance),
                // Colors first: the background switch opens the block under it.
                SurfaceRows.colors(context, actions, SurfaceId.DOCK).waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Toggle(
                    R.string.dock_bg_style,
                    get = { it.dockBgStyle != DockBgStyle.NONE },
                    set = { viewModel.set(Pref.dockBgStyle, if (it) DockBgStyle.ROUNDED else DockBgStyle.NONE) }
                ).waitsOn(R.string.dock_enabled, dockOff),
                // Nebula: fully round ends (DockPill), in place of the radius.
                SettingItem.Toggle(
                    R.string.dock_bg_pill,
                    get = { it.dockBgPill && it.dockBgStyle != DockBgStyle.SQUARE },
                    set = { on ->
                        viewModel.setAll(
                            listOf(
                                com.supernova.launcher.data.PrefWrite(Pref.dockBgPill, on),
                                com.supernova.launcher.data.PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED)
                            )
                        )
                    }
                ).hiddenWhen(dockBgHidden).waitsOn(R.string.dock_enabled, dockOff).nested(),
                SettingItem.Slider(
                    R.string.dock_bg_radius,
                    min = 0, max = 24,
                    get = { if (it.dockBgStyle == DockBgStyle.SQUARE) 0 else it.dockBgRadius },
                    // A square dock from before the switch becomes a rounded
                    // one at the radius picked.
                    set = {
                        viewModel.setAll(
                            listOf(
                                com.supernova.launcher.data.PrefWrite(Pref.dockBgRadius, it),
                                com.supernova.launcher.data.PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED)
                            )
                        )
                    },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.copy(dockBgRadius = v, dockBgStyle = DockBgStyle.ROUNDED) }
                ).hiddenWhen { dockBgHidden(it) ?: needsOff(R.string.dock_bg_pill, it.dockBgPill) }
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                SpacingRows(context, viewModel).dockPill()
                    .hiddenWhen { dockBgHidden(it) ?: needsOn(R.string.dock_bg_pill, !it.dockBgPill) }
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                SettingItem.Toggle(
                    R.string.dock_bg_behind_nav,
                    get = { it.dockBgBehindNav },
                    set = { viewModel.set(Pref.dockBgBehindNav, it) }
                ).hiddenWhen(dockBgHidden).blockedWhen(barUnderDock).waitsOn(R.string.dock_enabled, dockOff).nested(),
            ) + SpacingRows(context, viewModel).dockBackground().mapIndexed { index, row ->
                // Behind the navigation bar the background runs to the
                // screen's sides and bottom; its top still has room to give.
                val underNav = index != 1 // all but the top padding
                row.hiddenWhen {
                    dockBgHidden(it) ?: needsOff(R.string.dock_bg_behind_nav, underNav && it.dockBgBehindNav)
                }.waitsOn(R.string.dock_enabled, dockOff).nested()
            } + listOf(
                // Last of the background's rows, after its shape, as on the
                // other pages: the outline goes round whatever shape it has.
                BorderSettings.toggle(viewModel, SurfaceId.DOCK)
                    .ownOnly(SurfaceId.DOCK).hiddenWhen(dockBgHidden).waitsOn(R.string.dock_enabled, dockOff).nested(),
                // Hidden with the background too, as the switch and colour are:
                // with no background there is no border to have a thickness or sides.
                BorderTypeRow.row(context, viewModel, SurfaceId.DOCK, actions.pickChoice)
                    .ownOnly(SurfaceId.DOCK).hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
                BorderSettings.thickness(context, viewModel, SurfaceId.DOCK, actions.pickChoice)
                    .ownOnly(SurfaceId.DOCK).hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
                BorderSettings.sides(context, viewModel, SurfaceId.DOCK, actions.pickChoice)
                    .ownOnly(SurfaceId.DOCK).hiddenWhen(dockBgHidden)
                    .waitsOn(R.string.dock_enabled, dockOff).nested(2),
                BorderSettings.color(context, viewModel, SurfaceId.DOCK, dockBgHidden) { t, c, d, p ->
                    rows.color(t, c, default = d, onPick = p)
                }
                    .ownOnly(SurfaceId.DOCK).waitsOn(R.string.dock_enabled, dockOff).nested(2),
                SettingItem.Header(R.string.group_layout),
                SettingItem.Slider(
                    R.string.dock_count,
                    min = 3, max = com.supernova.launcher.data.GridLimits.DOCK,
                    bigGridMax = com.supernova.launcher.data.GridLimits.DOCK_BIG,
                    get = { it.dockCount },
                    set = { viewModel.set(Pref.dockCount, it) },
                    display = { it.toString() },
                    preview = { p, v -> p.copy(dockCount = v) }
                ).waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Slider(
                    R.string.dock_pages,
                    min = 1, max = Pref.DOCK_PAGES_MAX,
                    get = { it.dockPages },
                    set = { viewModel.set(Pref.dockPages, it) },
                    display = { it.toString() }
                ).waitsOn(R.string.dock_enabled, dockOff),
                // Nebula: rows of icons on each dock page (DockRows).
                SettingItem.Slider(
                    R.string.dock_rows,
                    min = 1, max = com.supernova.launcher.data.DockRows.MAX,
                    get = { com.supernova.launcher.data.DockRows.rows(it) },
                    set = { viewModel.setDockRows(it) },
                    display = { it.toString() },
                    preview = { p, v -> p.copy(dockRows = v) }
                ).waitsOn(R.string.dock_enabled, dockOff),
                // Size before labels, as the other pages have them (#269).
                SettingItem.Toggle(
                    R.string.dock_match_desktop,
                    get = { it.dockMatchDesktop },
                    set = { viewModel.set(Pref.dockMatchDesktop, it) }
                ).waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Slider(
                    R.string.dock_icon_scale,
                    min = 70, max = 200,
                    step = 5,
                    get = { (it.dockIconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.dockIconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(dockIconScale = v / 100f) }
                ).hiddenWhen { needsOff(R.string.dock_match_desktop, it.dockMatchDesktop) }
                    .waitsOn(R.string.dock_enabled, dockOff).nested(),
                SettingItem.Toggle(
                    R.string.dock_labels,
                    get = { it.dockLabels },
                    set = { viewModel.set(Pref.dockLabels, it) },
                    // Not tied to the desktop's labels: the dock shows its
                    // own whatever those are, and hiding the switch with
                    // them left no way to turn the dock's off.
                ).waitsOn(R.string.dock_enabled, dockOff),
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.DOCK) {
                    needsOn(R.string.dock_labels, !it.dockLabels)
                }.map { it.waitsOn(R.string.dock_enabled, dockOff) } + listOf(
                SettingItem.Slider(
                    R.string.dock_padding_h,
                    min = 0, max = 48,
                    step = 2,
                    get = { it.dockPaddingH },
                    set = { viewModel.set(Pref.dockPaddingH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) }
                ).waitsOn(R.string.dock_enabled, dockOff)
            ) + SpacingRows(context, viewModel).dock().map { it.waitsOn(R.string.dock_enabled, dockOff) } + listOf(
                SettingItem.Accordion(R.string.advanced),
                SettingItem.Toggle(
                    R.string.dock_infinite_scroll,
                    get = { it.dockInfiniteScroll },
                    set = { viewModel.set(Pref.dockInfiniteScroll, it) }
                ).hiddenWhen { dependsOn(R.string.dock_pages, it.dockPages <= 1) }
                    .waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Toggle(
                    R.string.dock_remember_position,
                    get = { it.dockRememberPosition },
                    set = { viewModel.set(Pref.dockRememberPosition, it) }
                ).hiddenWhen { dependsOn(R.string.dock_pages, it.dockPages <= 1) }
                    .waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Toggle(
                    R.string.dock_overlay,
                    get = { it.dockOverlay },
                    set = { viewModel.set(Pref.dockOverlay, it) },
                    subtitle = R.string.dock_overlay_summary
                ).waitsOn(R.string.dock_enabled, dockOff),
                SettingItem.Toggle(
                    R.string.dock_auto_close,
                    get = { it.dockAutoClose },
                    set = { viewModel.set(Pref.dockAutoClose, it) }
                ).hiddenWhen { needsOn(R.string.dock_overlay, !it.dockOverlay) }
                    .waitsOn(R.string.dock_enabled, dockOff).nested()
            )
        ),
        SettingsSection(
            R.string.settings_section_drawer,
            listOf(
                SettingItem.Preview(PreviewKind.DRAWER),
                SurfaceRows.own(context, viewModel, SurfaceId.DRAWER),
                SettingItem.Header(R.string.group_appearance),
                // Nebula: the drawer's blur is in its colour sheet, as every
                // surface's is (B3); the old slider's name still finds it.
                SurfaceRows.colors(context, actions, SurfaceId.DRAWER).searchableBy(R.string.drawer_bg_blur),
                BorderSettings.toggle(viewModel, SurfaceId.DRAWER).ownOnly(SurfaceId.DRAWER),
                BorderSettings.thickness(context, viewModel, SurfaceId.DRAWER, actions.pickChoice)
                    .ownOnly(SurfaceId.DRAWER).nested(),
                BorderSettings.sides(context, viewModel, SurfaceId.DRAWER, actions.pickChoice)
                    .ownOnly(SurfaceId.DRAWER).nested(),
                BorderSettings.color(context, viewModel, SurfaceId.DRAWER) { t, c, d, p ->
                    rows.color(t, c, default = d, onPick = p)
                }.ownOnly(SurfaceId.DRAWER).nested(),
                // Nebula: the old Layout group, 33 rows, is four (P1): what the
                // drawer is, how it opens, its icons and labels, and scrolling.
                SettingItem.Header(R.string.group_layout),
                rows.choice(
                    R.string.drawer_style, DrawerStyle.entries,
                    { it.drawerStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerStyle, it) },
                rows.choice(
                    R.string.drawer_sort, DrawerSort.entries,
                    { it.drawerSort }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerSort, it) },
                SettingItem.Toggle(
                    R.string.drawer_sort_buttons,
                    get = { it.drawerSortButtons },
                    set = { viewModel.set(Pref.drawerSortButtons, it) },
                    subtitle = R.string.drawer_sort_buttons_summary
                ),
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
                        val portrait = grid(prefs.drawerRows, prefs.drawerColumns)
                        // The landscape grid (#472) shows once it is set.
                        if (prefs.drawerRowsLand > 0 || prefs.drawerColumnsLand > 0) {
                            context.getString(
                                R.string.drawer_grid_value_land,
                                portrait,
                                grid(prefs.drawerRowsLand, prefs.drawerColumnsLand)
                            )
                        } else {
                            portrait
                        }
                    },
                    onClick = actions.pickDrawerGrid
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.VERTICAL_LIST) },
                SettingItem.Toggle(
                    R.string.drawer_frequent_row,
                    get = { it.drawerFrequentRow },
                    set = { viewModel.set(Pref.drawerFrequentRow, it) },
                    subtitle = R.string.drawer_frequent_row_summary
                ),
                // Nebula: the drawer dock's page (DrawerDockSettings).
                drawerDock.link(),
                // How the drawer opens, and searching from it.
                SettingItem.Header(R.string.group_drawer_opening),
                motionRows.choice(
                    R.string.drawer_transition, ChoicePreview.Drawer,
                    { it.drawerTransition }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerTransition, it) }
                    .blockedWhen { animationsOff(it) ?: phoneAnimationsOff(it) },
                // A field that hands its taps to global search takes no
                // typing, so no keyboard comes with the drawer: the switch
                // reads off then. Turning it on asks to make the field the
                // drawer's own again (#482).
                SettingItem.Toggle(
                    R.string.drawer_auto_keyboard,
                    get = { it.drawerAutoKeyboard && !SearchBarPrefs.drawerBar(it).globalOnTap },
                    set = { on ->
                        val global = SearchBarPrefs.drawerBar(viewModel.state.value.prefs).globalOnTap
                        if (on && global) {
                            actions.confirmDrawerKeyboard()
                        } else {
                            viewModel.set(Pref.drawerAutoKeyboard, on)
                        }
                    }
                ).blockedWhen {
                    R.string.needs_drawer_search_bar.takeUnless { _ -> DrawerSearchRow.hasField(it) }
                },
                // Open App Drawer options, live only while a swipe opens the
                // drawer (and, for the arrow, a dock to draw it on).
                SettingItem.Toggle(
                    R.string.drawer_swipe_indicator,
                    get = { it.drawerSwipeIndicator },
                    set = { viewModel.set(Pref.drawerSwipeIndicator, it) },
                    subtitle = R.string.drawer_swipe_indicator_summary
                ).blockedWhen {
                    when {
                        !GestureDefaults.swipeUpOpensDrawer(it.gestureBindings) -> R.string.needs_swipe_up_drawer
                        !it.dockEnabled -> R.string.needs_dock
                        else -> null
                    }
                },
                SettingItem.Toggle(
                    R.string.drawer_swipe_haptic,
                    get = { it.drawerSwipeHaptic },
                    set = { viewModel.set(Pref.drawerSwipeHaptic, it) },
                    subtitle = R.string.drawer_swipe_haptic_summary
                ).blockedWhen {
                    R.string.needs_swipe_up_drawer.takeUnless { _ ->
                        GestureDefaults.swipeUpOpensDrawer(it.gestureBindings)
                    }
                },
                // Off, or what the pull opens: search to type in, or Search by index.
                rows.choiceText(
                    R.string.drawer_pull_to_search, PULL_OPTIONS,
                    { prefs -> prefs.drawerPullSearch.takeIf { prefs.drawerPullToSearch } },
                    { context.getString(PULL_LABELS.getValue(it)) }
                ) { pick ->
                    viewModel.setAll(
                        listOfNotNull(
                            com.supernova.launcher.data.PrefWrite(Pref.drawerPullToSearch, pick != null),
                            pick?.let { com.supernova.launcher.data.PrefWrite(Pref.drawerPullSearch, it) }
                        )
                    )
                },
                barPageLink(R.string.drawer_search_bar) {
                    drawerBarSummary(it)
                },
                SearchRows.indexLink(context, actions),
                // The icons, their room, and their labels.
                SettingItem.Header(R.string.group_icons_labels),
                SettingItem.Toggle(
                    R.string.dock_match_desktop,
                    get = { it.drawerMatchDesktop },
                    set = { viewModel.set(Pref.drawerMatchDesktop, it) }
                ),
                SettingItem.Slider(
                    R.string.drawer_icon_scale,
                    min = 70, max = 200,
                    step = 5,
                    get = { (it.drawerIconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.drawerIconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(drawerIconScale = v / 100f) },
                    note = { fitHint.drawer(it) }
                ).hiddenWhen { needsOff(R.string.dock_match_desktop, it.drawerMatchDesktop) }.nested(),
                SettingItem.Slider(
                    R.string.drawer_padding_h,
                    min = 0, max = 48,
                    step = 2,
                    get = { it.drawerPaddingH },
                    set = { viewModel.set(Pref.drawerPaddingH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.copy(drawerPaddingH = v) }
                ),
                SettingItem.Slider(
                    R.string.drawer_padding_v,
                    min = 0, max = 48,
                    step = 2,
                    get = { it.drawerPaddingV },
                    set = { viewModel.set(Pref.drawerPaddingV, it) },
                    display = { context.getString(R.string.padding_dp_value, it) }
                ),
                SettingItem.Toggle(
                    R.string.drawer_labels,
                    get = { it.drawerLabels },
                    set = { viewModel.set(Pref.drawerLabels, it) }
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.VERTICAL_LIST) },
                // The list style always shows its labels, and has no grid rows.
            ) + labelOverrideItems(context, viewModel, actions, LabelContext.DRAWER) {
                    needsOn(
                        R.string.drawer_labels, !it.drawerLabels && it.drawerStyle != DrawerStyle.VERTICAL_LIST
                    )
                } + listOf(
                evenRowsItem(viewModel, LabelContext.DRAWER) {
                    dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.VERTICAL_LIST)
                        ?: needsOn(R.string.drawer_labels, !it.drawerLabels)
                },
                // The paged style's pages, or the list's fast scroller.
                SettingItem.Header(R.string.group_scrolling),
                // Horizontal Scroll group: paged style only.
                SettingItem.Toggle(
                    R.string.drawer_infinite_scroll,
                    get = { it.drawerInfiniteScroll },
                    set = { viewModel.set(Pref.drawerInfiniteScroll, it) }
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle != DrawerStyle.PAGED_GRID) },
                motionRows.choice(
                    R.string.drawer_page_effect, ChoicePreview.PageEffect,
                    { it.drawerPageEffect }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerPageEffect, it) }.blockedWhen(animationsOff).hiddenWhen {
                    dependsOn(R.string.drawer_style, it.drawerStyle != DrawerStyle.PAGED_GRID)
                },
                SettingItem.Toggle(
                    R.string.drawer_fast_scroller,
                    get = { it.drawerFastScroller },
                    set = { viewModel.set(Pref.drawerFastScroller, it) }
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID) },
                rows.color(
                    R.string.drawer_scrubber_color, { it.drawerScrubberColor },
                    // As the scroller's own switch, none in the paged style.
                ) { viewModel.set(Pref.drawerScrubberColor, it) }.hiddenWhen {
                    dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID)
                        ?: needsOn(R.string.drawer_fast_scroller, !it.drawerFastScroller)
                }.searchableBy(R.string.drawer_fast_scroller).nested(),
                // Nebula: the scrollbar or the letter column, and its side.
                rows.choice(
                    R.string.drawer_scroll_style, com.supernova.launcher.ui.DrawerScrollStyle.entries,
                    { it.drawerScrollStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerScrollStyle, it) }.hiddenWhen {
                    dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID)
                        ?: needsOn(R.string.drawer_fast_scroller, !it.drawerFastScroller)
                }.searchableBy(R.string.drawer_fast_scroller).nested(),
                rows.color(
                    R.string.drawer_alphabet_color, { it.drawerAlphabetColor },
                ) { viewModel.set(Pref.drawerAlphabetColor, it) }.hiddenWhen {
                    dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID)
                        ?: needsOn(R.string.drawer_fast_scroller, !it.drawerFastScroller)
                        ?: dependsOn(
                            R.string.drawer_scroll_style,
                            it.drawerScrollStyle != com.supernova.launcher.ui.DrawerScrollStyle.ALPHABET
                        )
                }.searchableBy(R.string.drawer_fast_scroller).nested(2),
                SettingItem.Slider(
                    R.string.drawer_alphabet_height,
                    min = Pref.ALPHABET_HEIGHT_MIN, max = Pref.ALPHABET_HEIGHT_MAX,
                    step = 5,
                    get = { it.drawerAlphabetHeight },
                    set = { viewModel.set(Pref.drawerAlphabetHeight, it) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(drawerAlphabetHeight = v) }
                ).hiddenWhen(alphabetHidden).searchableBy(R.string.drawer_fast_scroller).nested(2),
                SettingItem.Toggle(
                    R.string.drawer_alphabet_auto_hide,
                    get = { it.drawerAlphabetAutoHide },
                    set = { viewModel.set(Pref.drawerAlphabetAutoHide, it) }
                ).hiddenWhen(alphabetHidden).nested(2),
                SettingItem.Toggle(
                    R.string.drawer_alphabet_haptic,
                    get = { it.drawerAlphabetHaptic },
                    set = { viewModel.set(Pref.drawerAlphabetHaptic, it) }
                ).hiddenWhen(alphabetHidden).nested(2),
                SettingItem.Toggle(
                    R.string.drawer_alphabet_bubble,
                    get = { it.drawerAlphabetBubble },
                    set = { viewModel.set(Pref.drawerAlphabetBubble, it) }
                ).hiddenWhen(alphabetHidden).nested(2),
                rows.choice(
                    R.string.drawer_scroll_side, com.supernova.launcher.ui.DrawerScrollSide.entries,
                    { it.drawerScrollSide }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.drawerScrollSide, it) }.hiddenWhen {
                    dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID)
                        ?: needsOn(R.string.drawer_fast_scroller, !it.drawerFastScroller)
                }.searchableBy(R.string.drawer_fast_scroller).nested(),
                SettingItem.Header(R.string.group_tabs),
                OffSwitch.TAB_BAR.row(context, viewModel, R.string.drawer_tab_bar_shown) { prefs ->
                    context.getString(R.string.drawer_tab_bar_hidden_note).takeIf { tabsOff(prefs) }
                },
                rows.choice(
                    R.string.drawer_tab_bar, DrawerTabBar.entries - DrawerTabBar.NONE,
                    { it.drawerTabBar }, { EnumLabels.of(it) },
                    // Always listed, as the bar's place can be set before any
                    // tab exists; until one does, the row says where tabs
                    // come from.
                    subtitle = { prefs ->
                        val bar = context.getString(EnumLabels.of(prefs.drawerTabBar))
                        if (viewModel.drawerTabGroups().isEmpty() && !viewModel.hasWorkApps()) {
                            context.getString(R.string.drawer_tab_bar_no_tabs, bar)
                        } else {
                            bar
                        }
                    }
                ) { viewModel.set(Pref.drawerTabBar, it) }.waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                rows.choice(
                    R.string.drawer_tab_style, DrawerTabStyle.entries,
                    { it.drawerTabStyle }, { EnumLabels.of(it) },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() || viewModel.hasWorkApps() }
                ) { viewModel.set(Pref.drawerTabStyle, it) }.waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                rows.choice(
                    R.string.drawer_tab_content, DrawerTabContent.entries,
                    { it.drawerTabContent }, { EnumLabels.of(it) },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() || viewModel.hasWorkApps() }
                ) { viewModel.set(Pref.drawerTabContent, it) }.waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                rows.choice(
                    R.string.drawer_tab_align, DrawerTabAlign.entries,
                    { it.drawerTabAlign }, { EnumLabels.of(it) },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() || viewModel.hasWorkApps() }
                ) { viewModel.set(Pref.drawerTabAlign, it) }.waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                SettingItem.Toggle(
                    R.string.drawer_work_tab,
                    get = { it.drawerWorkTab },
                    set = { viewModel.set(Pref.drawerWorkTab, it) },
                    // Only the work profile decides: a pref clause here showed the switch
                    // on phones without one, where turning it off hid it for good.
                    visibleIf = { viewModel.hasWorkApps() }
                ),
                SettingItem.Row(
                    R.string.drawer_default_tab,
                    // Stored by the tab's group id; shown by its name.
                    subtitle = { prefs ->
                        viewModel.drawerTabGroups().firstOrNull { it.id == prefs.drawerDefaultTab }?.name
                            ?: context.getString(R.string.drawer_all)
                    },
                    onClick = {
                        // FOLDER-type groups have no tab to default to.
                        val tabs = viewModel.drawerTabGroups()
                        val ids = listOf("") + tabs.map { it.id }
                        val names = tabs.associate { it.id to it.name }
                        rows.pick(
                            R.string.drawer_default_tab, ids,
                            ids.indexOf(viewModel.state.value.prefs.drawerDefaultTab).coerceAtLeast(0),
                            { names[it] ?: context.getString(R.string.drawer_all) }
                        ) { viewModel.set(Pref.drawerDefaultTab, it) }
                    },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() }
                ).waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                SettingItem.Toggle(
                    R.string.drawer_hide_all_tab,
                    get = { it.drawerHideAllTab },
                    set = { viewModel.set(Pref.drawerHideAllTab, it) },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() }
                ).waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                SettingItem.Row(
                    R.string.hidden_apps,
                    subtitle = { _ ->
                        val count = viewModel.state.value.apps.count(viewModel::isAppHidden)
                        if (count == 0) {
                            context.getString(R.string.option_none)
                        } else {
                            context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
                        }
                    },
                    onClick = actions.editHiddenApps
                ),
                SettingItem.Row(
                    R.string.locked_apps,
                    subtitle = { _ -> context.getString(R.string.locked_apps_summary) },
                    onClick = actions.editLockedApps
                ),
                // A page of its own (ui/settings/groups); the row counts
                // what it holds.
                SettingItem.Row(
                    R.string.drawer_groups,
                    subtitle = { GroupListBuilder(context, viewModel).summary() },
                    onClick = { actions.openSection(R.string.drawer_groups) }
                ),
                // Isolate tabs. Whether a group's apps also stay in
                // All is the group's own choice now (Keep apps in main app
                // tab); the old switch of that name only still decides it
                // for tabs made before, which never chose.
                SettingItem.Toggle(
                    R.string.drawer_isolate_tabs,
                    get = { it.drawerTabsNoSwipe },
                    set = { viewModel.set(Pref.drawerTabsNoSwipe, it) },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() || viewModel.hasWorkApps() },
                    subtitle = R.string.drawer_isolate_tabs_summary
                    // Sideways swipes turn the paged style's pages.
                ).hiddenWhen { dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID) }
                    .waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                // Swiping past the last tab lands on the first (#234). Tab
                // swipes are off with Isolate tabs and in the paged style.
                SettingItem.Toggle(
                    R.string.drawer_tabs_loop,
                    get = { it.drawerTabsLoop },
                    set = { viewModel.set(Pref.drawerTabsLoop, it) },
                    visibleIf = { viewModel.drawerTabGroups().isNotEmpty() || viewModel.hasWorkApps() },
                    subtitle = R.string.drawer_tabs_loop_summary
                ).hiddenWhen {
                    dependsOn(R.string.drawer_style, it.drawerStyle == DrawerStyle.PAGED_GRID)
                        ?: needsOff(R.string.drawer_isolate_tabs, it.drawerTabsNoSwipe)
                }.waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
                SettingItem.Toggle(
                    R.string.smart_folders,
                    get = { it.smartFolders },
                    set = { viewModel.setSmartFolders(it) },
                    subtitle = R.string.smart_folders_summary
                ),
                SettingItem.Toggle(
                    R.string.drawer_folders_first,
                    get = { it.drawerFoldersFirst },
                    set = { viewModel.set(Pref.drawerFoldersFirst, it) }
                ),
                // Last, as on the other pages: an accordion's rows run to the
                // next header, and in the middle it held only these two.
                SettingItem.Accordion(R.string.advanced),
                SettingItem.Toggle(
                    R.string.drawer_remember_position,
                    get = { it.drawerRememberPosition },
                    set = { viewModel.set(Pref.drawerRememberPosition, it) }
                ),
                SettingItem.Toggle(
                    R.string.drawer_auto_close,
                    get = { it.drawerAutoClose },
                    set = { viewModel.set(Pref.drawerAutoClose, it) }
                )
            )
        ),
        SettingsSection(
            R.string.settings_section_search,
            listOf(
                SettingItem.Preview(PreviewKind.SEARCH),
                // Nebula: both search bars' pages, from where people look for
                // them (P7); Home screen and App drawer still lead there too.
                SettingItem.Header(R.string.group_search_bars),
                barPageLink(R.string.desktop_search_bar) {
                    EnumLabels.of(SearchBarPlacement.fromName(SearchBarPrefs.desktopBar(it).placement))
                },
                barPageLink(R.string.drawer_search_bar) {
                    drawerBarSummary(it)
                },
                SearchRows.indexLink(context, actions),
                SettingItem.Header(R.string.group_providers),
                SearchRows.web(viewModel),
                // Custom asks for its URL first, and stays as it was on Cancel.
                rows.choiceText(
                    R.string.search_web_provider, WebProvider.entries,
                    { it.searchWebProvider },
                    { if (it == WebProvider.CUSTOM) context.getString(R.string.search_web_custom) else it.displayName }
                ) {
                    if (it == WebProvider.CUSTOM) {
                        actions.editSearchUrl(true)
                    } else {
                        viewModel.set(Pref.searchWebProvider, it)
                    }
                }.waitsOn(R.string.search_web, webSearchOff),
                SettingItem.Row(
                    R.string.search_web_custom_url,
                    subtitle = { it.searchWebCustomUrl },
                    onClick = { actions.editSearchUrl(false) }
                ).hiddenWhen {
                    dependsOn(R.string.search_web_provider, it.searchWebProvider != WebProvider.CUSTOM)
                }.waitsOn(R.string.search_web, webSearchOff),
                SettingItem.Toggle(
                    R.string.search_contacts,
                    get = { it.searchContacts },
                    set = { enabled ->
                        viewModel.set(Pref.searchContacts, enabled)
                        if (enabled) actions.onSearchContactsEnabled()
                    }
                ),
                SettingItem.Toggle(
                    R.string.search_shortcuts,
                    get = { it.searchShortcuts },
                    set = { viewModel.set(Pref.searchShortcuts, it) }
                ),
                SettingItem.Toggle(
                    R.string.search_folders,
                    get = { it.searchFolders },
                    set = { viewModel.set(Pref.searchFolders, it) }
                ),
                SettingItem.Toggle(
                    R.string.search_cards,
                    get = { it.searchCards },
                    set = { viewModel.set(Pref.searchCards, it) }
                ),
                SettingItem.Toggle(
                    R.string.search_calculator,
                    get = { it.searchCalculator },
                    set = { viewModel.set(Pref.searchCalculator, it) }
                ),
                SearchFindsRows.quickActions(viewModel),
                SearchFindsRows.phoneSettings(viewModel),
                SettingItem.Toggle(
                    R.string.search_hidden_apps,
                    get = { it.searchHiddenApps },
                    set = { viewModel.set(Pref.searchHiddenApps, it) },
                    subtitle = R.string.search_hidden_apps_summary
                ),
                SettingItem.Row(
                    R.string.search_chips,
                    subtitle = {
                        val chips = com.supernova.launcher.search.SearchChip.decode(it.searchChips)
                        if (chips.isEmpty()) {
                            context.getString(R.string.option_none)
                        } else {
                            chips.joinToString(", ") { chip -> context.getString(EnumLabels.of(chip)) }
                        }
                    },
                    onClick = actions.editSearchChips
                ).waitsOn(R.string.search_web, webSearchOff),
                // How the window looks and behaves, apart from what it finds.
                SettingItem.Header(R.string.group_search_window),
                rows.choice(
                    R.string.search_window_mode, SearchWindowMode.entries,
                    { it.searchWindowMode },
                    {
                        if (it == SearchWindowMode.WINDOW) {
                            R.string.search_window_window
                        } else {
                            R.string.search_window_immersive
                        }
                    }
                ) { viewModel.set(Pref.searchWindowMode, it) },
                SettingItem.Toggle(
                    R.string.search_apps_one_row,
                    get = { it.searchAppsOneRow },
                    set = { viewModel.set(Pref.searchAppsOneRow, it) },
                    subtitle = R.string.search_apps_one_row_summary
                ),
                SettingItem.Toggle(
                    R.string.search_window_hint_text,
                    get = { it.searchWindowHint },
                    set = { viewModel.set(Pref.searchWindowHint, it) }
                ),
                SettingItem.Toggle(
                    R.string.search_recent_apps,
                    get = { it.searchRecentApps },
                    set = { viewModel.set(Pref.searchRecentApps, it) }
                ),
                SettingItem.Toggle(
                    R.string.search_contact_cards,
                    get = { it.searchContactCards },
                    set = { viewModel.set(Pref.searchContactCards, it) }
                ).hiddenWhen { needsOn(R.string.search_contacts, !it.searchContacts) },
                SearchRows.keyboardLearns(viewModel),
                SearchRows.recentSearches(viewModel)
            )
        ),
        // The Drawer groups page, opened from the App drawer page's row;
        // back returns there. It has no rows of its own: SettingsActivity
        // shows DrawerGroupsPane in the list's place.
        SettingsSection(R.string.drawer_groups, emptyList()),
        // The Desktop search bar's own page, opened from the Home screen
        // page (and the bar's long-press menu); back returns there.
        SettingsSection(
            R.string.desktop_search_bar,
            listOf(
                SettingItem.Preview(PreviewKind.SEARCH_BAR),
                SearchRows.shown({ SearchBarPrefs.desktopBar(it).isShown }) { on ->
                    rows.editDesktopBar { it.withShown(on) }
                },
                SurfaceRows.own(context, viewModel, SurfaceId.SEARCH_BAR),
                desktopBarPlacement(R.string.search_bar_placement).waitsOnDesktopBar(),
                SearchRows.web(viewModel),
                SettingItem.Header(R.string.group_appearance),
                SurfaceRows.colors(context, actions, SurfaceId.SEARCH_BAR).waitsOnDesktopBar(),
                SettingItem.Slider(
                    R.string.style_corner_radius, min = 0, max = DesktopSearchBarConfig.MAX_RADIUS, step = 2,
                    get = { SearchBarPrefs.desktopBar(it).radius.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS) },
                    set = { v -> rows.editDesktopBar { it.copy(radius = v) } },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { it.copy(radius = v) } }
                ).waitsOnDesktopBar(),
                SpacingRows(context, viewModel).homeBar().waitsOnDesktopBar()
            ) + glassRows.rows(
                    GlassRows.Pane(
                        stored = { SearchBarPrefs.desktopBar(it).glassStored },
                        write = { glass -> rows.editDesktopBar { it.withGlass(glass) } },
                        prefs = { viewModel.state.value.prefs },
                        preview = { p, glass -> SearchBarPrefs.withDesktopBar(p) { it.withGlass(glass) } }
                    )
                ).map { it.waitsOnDesktopBar() } + listOf(
                // Glass takes the place of wireframe and shadow; they keep
                // their settings, out of sight, while it is on.
                SettingItem.Toggle(
                    R.string.search_bar_wireframe,
                    get = { SearchBarPrefs.desktopBar(it).wireframe },
                    set = { on -> rows.editDesktopBar { it.copy(wireframe = on) } },
                    subtitle = R.string.search_bar_wireframe_summary
                ).hiddenWhen(desktopGlassHidden).waitsOnDesktopBar(),
                SettingItem.Toggle(
                    R.string.search_bar_shadow,
                    get = { SearchBarPrefs.desktopBar(it).shadow },
                    set = { on -> rows.editDesktopBar { it.copy(shadow = on) } }
                ).hiddenWhen(desktopGlassHidden).waitsOnDesktopBar(),
                SettingItem.Toggle(
                    R.string.search_bar_hint_text,
                    get = { SearchBarPrefs.desktopBar(it).hint },
                    set = { on -> rows.editDesktopBar { it.copy(hint = on) } }
                ).waitsOnDesktopBar(),
                SettingItem.Header(R.string.search_bar_chips)
                // The same buttons as the drawer field's, in the same order.
            ) + SearchBarButtons.ROWS.map { rows.barChip(it).waitsOnDesktopBar() }
        ),
        // The drawer field's own page, opened from the App drawer page.
        SettingsSection(
            R.string.drawer_search_bar,
            listOf(
                // Nebula: the whole drawer, with the field in its place on it.
                SettingItem.Preview(PreviewKind.DRAWER),
                SearchRows.drawerBar(viewModel),
                SurfaceRows.own(context, viewModel, SurfaceId.DRAWER_SEARCH_BAR),
                drawerBarPlacement(R.string.search_bar_placement).waitsOnDrawerField(),
                // Nebula: Search by index's button beside the bar, in place
                // of beside the tabs.
                rows.choice(
                    R.string.index_button_side, DrawerIndexButton.entries,
                    { SearchBarPrefs.drawerBar(it).indexButton },
                    { if (it == DrawerIndexButton.OFF) R.string.index_button_by_tabs else EnumLabels.of(it) }
                ) { side -> rows.editDrawerBar { it.copy(indexButton = side) } }
                    .blockedWhen { R.string.index_button_off.takeUnless { _ -> DrawerSearchRow.hasIndex(it) } }
                    .waitsOnDrawerField(),
                SearchRows.web(viewModel),
                SettingItem.Toggle(
                    R.string.drawer_search_global,
                    get = { SearchBarPrefs.drawerBar(it).globalOnTap },
                    set = { on -> rows.editDrawerBar { it.copy(globalOnTap = on) } }
                ).waitsOnDrawerField(),
                SettingItem.Header(R.string.group_appearance),
                SurfaceRows.colors(context, actions, SurfaceId.DRAWER_SEARCH_BAR).waitsOnDrawerField()
            ) + glassRows.rows(
                    GlassRows.Pane(
                        stored = { SearchBarPrefs.drawerBar(it).glassStored },
                        write = { glass -> rows.editDrawerBar { it.withGlass(glass) } },
                        prefs = { viewModel.state.value.prefs },
                        preview = { p, glass -> SearchBarPrefs.withDrawerBar(p) { it.withGlass(glass) } }
                    )
                ).map { it.waitsOnDrawerField() } + listOf(
                // Glass takes the place of the filled box and the outline.
                SettingItem.Toggle(
                    R.string.drawer_bar_filled,
                    get = { SearchBarPrefs.drawerBar(it).filled },
                    set = { on -> rows.editDrawerBar { it.copy(filled = on) } }
                ).hiddenWhen(drawerGlassHidden).waitsOnDrawerField(),
                // An unset radius draws as the full pill, so it reads as one.
                SettingItem.Slider(
                    R.string.style_corner_radius, min = 0, max = DrawerSearchBarConfig.MAX_RADIUS, step = 2,
                    get = {
                        (SearchBarPrefs.drawerBar(it).radius ?: DrawerSearchBarConfig.MAX_RADIUS)
                            .coerceIn(0, DrawerSearchBarConfig.MAX_RADIUS)
                    },
                    set = { v -> rows.editDrawerBar { it.copy(radius = v) } },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> SearchBarPrefs.withDrawerBar(p) { it.copy(radius = v) } }
                ).waitsOnDrawerField(),
                SettingItem.Toggle(
                    R.string.drawer_bar_hint_text,
                    get = { SearchBarPrefs.drawerBar(it).hint },
                    set = { on -> rows.editDrawerBar { it.copy(hint = on) } }
                ).waitsOnDrawerField(),
                // The buttons inside the field, at its right end; gone with it.
                SettingItem.Header(R.string.search_bar_chips),
            ) + SearchBarButtons.ROWS.map { drawerButton(viewModel, it) }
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
                // Its side of the tab bar, unless the search bar has it.
                rows.choice(
                    R.string.index_button_side, INDEX_SIDES,
                    { it.drawerIndexButton.side },
                    {
                        if (it == DrawerIndexButton.START) {
                            R.string.index_button_tabs_start
                        } else {
                            R.string.index_button_tabs_end
                        }
                    }
                ) { viewModel.set(Pref.drawerIndexButton, it) }
                    .blockedWhen {
                        R.string.index_button_in_bar.takeIf { _ ->
                            DrawerSearchRow.besideField(it) != DrawerIndexButton.OFF
                        }
                    }.waitsOnIndex(),
                SurfaceRows.own(context, viewModel, SurfaceId.INDEX),
                SettingItem.Header(R.string.group_appearance),
                SurfaceRows.colors(context, actions, SurfaceId.INDEX),
                BorderSettings.toggle(viewModel, SurfaceId.INDEX).ownOnly(SurfaceId.INDEX),
                BorderSettings.thickness(context, viewModel, SurfaceId.INDEX, actions.pickChoice)
                    .ownOnly(SurfaceId.INDEX).nested(),
                BorderSettings.sides(context, viewModel, SurfaceId.INDEX, actions.pickChoice)
                    .ownOnly(SurfaceId.INDEX).nested(),
                BorderSettings.color(context, viewModel, SurfaceId.INDEX) { t, c, d, p ->
                    rows.color(t, c, default = d, onPick = p)
                }.ownOnly(SurfaceId.INDEX).nested(),
                SettingItem.Toggle(
                    R.string.index_show_title,
                    get = { it.indexTitle },
                    set = { viewModel.set(Pref.indexTitle, it) }
                ),
                // The letters' buttons: coloured as Windows and menus until
                // they have a style of their own.
                SettingItem.Header(R.string.index_tiles),
                SurfaceRows.own(context, viewModel, SurfaceId.INDEX_TILE),
                SurfaceRows.colors(context, actions, SurfaceId.INDEX_TILE, R.string.index_tile_colors)
                    .waitsOn(R.string.index_tile_style) {
                        it.indexTileStyle != com.supernova.launcher.ui.IndexTileStyle.FILLED
                    },
                rows.choice(
                    R.string.index_tile_style, com.supernova.launcher.ui.IndexTileStyle.entries,
                    { it.indexTileStyle }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.indexTileStyle, it) },
                rows.choice(
                    R.string.index_tile_shape, com.supernova.launcher.ui.IndexTileShape.entries,
                    { it.indexTileShape }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.indexTileShape, it) }.hiddenWhen { prefs ->
                    dependsOn(
                        R.string.index_tile_style,
                        prefs.indexTileStyle == com.supernova.launcher.ui.IndexTileStyle.PLAIN
                    )
                },
                SettingItem.Toggle(
                    R.string.search_bar_shadow,
                    get = { it.indexTileShadow },
                    set = { viewModel.set(Pref.indexTileShadow, it) }
                ),
                SettingItem.Toggle(
                    R.string.index_numbers_together,
                    subtitle = R.string.index_numbers_together_summary,
                    get = { SurfaceSpacing.numbersTogether(it) },
                    set = { on -> viewModel.editIndexRoom { it.copy(numbersTogether = on) } }
                ),
                indexApps.alwaysHidden(),
                SettingItem.Header(R.string.group_layout),
                SettingItem.Slider(
                    R.string.index_tile_size,
                    min = com.supernova.launcher.data.IndexGrid.SIZE_MIN,
                    max = com.supernova.launcher.data.IndexGrid.SIZE_MAX,
                    step = 5,
                    get = { it.indexTileSize },
                    set = { viewModel.set(Pref.indexTileSize, it) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(indexTileSize = v) }
                ),
                SettingItem.Slider(
                    R.string.folder_columns,
                    min = 0, max = com.supernova.launcher.data.IndexGrid.COLUMNS_MAX,
                    get = { it.indexColumns },
                    set = { viewModel.set(Pref.indexColumns, it) },
                    display = { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() },
                    preview = { p, v -> p.copy(indexColumns = v) }
                ),
                SettingItem.Slider(
                    R.string.index_rows,
                    min = 0, max = com.supernova.launcher.data.IndexGrid.ROWS_MAX,
                    get = { it.indexRows },
                    set = { viewModel.set(Pref.indexRows, it) },
                    display = { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() },
                    preview = { p, v -> p.copy(indexRows = v) },
                    note = { context.getString(R.string.index_rows_summary) }
                )
            ) + SpacingRows(context, viewModel).index() + listOf(
                // A letter's apps: their room, then how they are set out.
                SettingItem.Header(R.string.index_apps),
                SettingItem.Toggle(
                    R.string.index_fixed_size,
                    subtitle = R.string.index_fixed_size_summary,
                    get = { SurfaceSpacing.index(it).fixedSize },
                    set = { on -> viewModel.editIndexRoom { it.copy(fixedSize = on) } }
                ),
                rows.choice(
                    R.string.index_fill, com.supernova.launcher.ui.IndexFill.entries,
                    { SurfaceSpacing.index(it).fill }, { EnumLabels.of(it) }
                ) { fill -> viewModel.editIndexRoom { it.copy(fill = fill) } }
                    .waitsOn(R.string.index_fixed_size) { !SurfaceSpacing.index(it).fixedSize }
            ) + indexApps.rows(
                labelOverrideItems(context, viewModel, actions, LabelContext.INDEX, indexApps::labelsHidden)
            ) + SettingItem.Header(R.string.mode_pieces) + stylePage.restore(LauncherMode.INDEX)
        ),
        // Feed: the page and how it opens, the search bar, then every card
        // (the user's and the ready-made ones) with a switch each; a tap on
        // one of the user's opens its editor. Rebuilt by SettingsActivity
        // whenever the card list changes, since those rows are the cards.
        SettingsSection(
            R.string.settings_section_feed,
            buildList {
                add(SurfaceRows.own(context, viewModel, SurfaceId.CARDS))
                add(
                    SettingItem.Toggle(
                        R.string.feed_enabled,
                        subtitle = R.string.feed_enabled_subtitle,
                        get = { it.feedEnabled },
                        set = { viewModel.set(Pref.feedEnabled, it) }
                    )
                )
                add(
                    SettingItem.Toggle(
                        R.string.feed_edge_swipe,
                        get = { it.feedEdgeSwipe },
                        set = { viewModel.set(Pref.feedEdgeSwipe, it) }
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                add(
                    SettingItem.Toggle(
                        R.string.feed_show_search,
                        get = { it.feedShowSearch },
                        set = { viewModel.set(Pref.feedShowSearch, it) }
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                // Nebula: one Appearance group (P4), as the other screen pages
                // have: the shade and blur over the wallpaper, then the cards'.
                add(SettingItem.Header(R.string.group_appearance))
                // The shade over the wallpaper, its opacity in the same sheet,
                // in fives as the drawer's Background opacity.
                add(
                    SettingItem.Row(
                        R.string.feed_shade_color,
                        subtitle = { colorLabel(context, it.feedShadeColor, Pref.FEED_SHADE_DEFAULT) },
                        onClick = {
                            actions.pickColor(
                                ColorPick(
                                    R.string.feed_shade_color,
                                    viewModel.state.value.prefs.feedShadeColor,
                                    Pref.FEED_SHADE_DEFAULT,
                                    Pref.FEED_SHADE_STEP
                                )
                            ) { viewModel.set(Pref.feedShadeColor, it) }
                        },
                        look = SettingItem.RowLook(swatch = { swatchOf(it.feedShadeColor) })
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                // As the drawer's: only where the phone blurs behind a window.
                // The page is always a see-through dim, so nothing else gates it.
                add(
                    SettingItem.Slider(
                        R.string.feed_bg_blur,
                        min = 0, max = BackdropSettings.FULL_PERCENT,
                        get = { BackdropSettings.percent(it.feedBgBlur) },
                        set = { viewModel.set(Pref.feedBgBlur, BackdropSettings.strength(it)) },
                        display = { BackdropSettings.label(context, BackdropSettings.strength(it)) },
                        visibleIf = { com.supernova.launcher.ui.WindowBlur.isSupported(context) }
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                // The cards' own colours and opacity, then their border, while
                // they don't follow the general style (the page's first row).
                add(
                    SurfaceRows.colors(context, actions, SurfaceId.CARDS, R.string.feed_card_colors)
                        .waitsOn(R.string.feed_enabled, feedOff)
                )
                add(
                    BorderSettings.toggle(viewModel, SurfaceId.CARDS)
                        .ownOnly(SurfaceId.CARDS).waitsOn(R.string.feed_enabled, feedOff)
                )
                add(
                    BorderTypeRow.row(context, viewModel, SurfaceId.CARDS, actions.pickChoice)
                        .ownOnly(SurfaceId.CARDS).waitsOn(R.string.feed_enabled, feedOff).nested()
                )
                add(
                    BorderSettings.thickness(context, viewModel, SurfaceId.CARDS, actions.pickChoice)
                        .ownOnly(SurfaceId.CARDS).waitsOn(R.string.feed_enabled, feedOff).nested()
                )
                add(
                    BorderSettings.color(context, viewModel, SurfaceId.CARDS) { t, c, d, p ->
                        rows.color(t, c, default = d, onPick = p)
                    }.ownOnly(SurfaceId.CARDS).waitsOn(R.string.feed_enabled, feedOff).nested()
                )
                // The feed bar's own buttons; gone with the bar.
                add(SettingItem.Header(R.string.search_bar_chips))
                SearchBarButtons.ROWS.forEach { add(feedBarButton(viewModel, it)) }
                add(SettingItem.Header(R.string.settings_section_cards))
                viewModel.feedCards().forEach { card ->
                    add(
                        SettingItem.Toggle(
                            0,
                            get = { viewModel.feedCards().firstOrNull { it.id == card.id }?.enabled ?: false },
                            set = { on -> viewModel.upsertFeedCard(card.copy(enabled = on)) },
                            titleText = card.name.ifBlank { cardFallbackName(context, card) },
                            subtitleText = { cardSummary(context, card) },
                            onOpen = { actions.editCard(card) }
                        ).waitsOn(R.string.feed_enabled, feedOff)
                    )
                }
                add(
                    SettingItem.Toggle(
                        R.string.cards_media_title,
                        subtitle = R.string.feed_show_media,
                        get = { it.feedShowMedia },
                        set = { viewModel.set(Pref.feedShowMedia, it) }
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                // Honest note when the media card can't work: notification
                // access gates getActiveSessions, same as badges.
                add(
                    rows.needsNotificationAccess(R.string.feed_media_needs_access_summary) {
                        it.feedEnabled && it.feedShowMedia
                    }
                )
                add(
                    SettingItem.Toggle(
                        R.string.feed_calendar_title,
                        subtitle = R.string.feed_show_calendar,
                        get = { it.feedShowCalendar },
                        set = { enabled ->
                            viewModel.set(Pref.feedShowCalendar, enabled)
                            if (enabled) actions.onFeedCalendarEnabled()
                        }
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                add(
                    SettingItem.Toggle(
                        R.string.feed_contacts_title,
                        subtitle = R.string.feed_show_contacts,
                        get = { it.feedShowContacts },
                        set = { enabled ->
                            viewModel.set(Pref.feedShowContacts, enabled)
                            if (enabled) actions.onFeedContactsEnabled()
                        }
                    ).waitsOn(R.string.feed_enabled, feedOff)
                )
                add(SettingItem.Row(R.string.cards_add, onClick = actions.addCard)
                    .waitsOn(R.string.feed_enabled, feedOff))
            }
        ),
        SettingsSection(
            R.string.settings_section_folders,
            listOf(
                SettingItem.Preview(PreviewKind.FOLDER),
                SurfaceRows.own(context, viewModel, SurfaceId.FOLDER),
                SettingItem.Header(R.string.group_appearance),
                SurfaceRows.colors(context, actions, SurfaceId.FOLDER),
                SettingItem.Slider(
                    R.string.folder_window_radius,
                    min = 0, max = 32,
                    step = 2,
                    get = {
                        com.supernova.launcher.ui.theme.StyleConfig.decode(it.styleConfig)
                            .styleFor(com.supernova.launcher.ui.theme.SurfaceId.FOLDER)
                            .cornerRadii?.firstOrNull()?.roundToInt() ?: 24
                    },
                    set = { v ->
                        val prefs = viewModel.state.value.prefs
                        val config = com.supernova.launcher.ui.theme.StyleConfig.decode(prefs.styleConfig)
                        val style = config.styleFor(com.supernova.launcher.ui.theme.SurfaceId.FOLDER)
                        viewModel.set(
                            Pref.styleConfig,
                            config.with(
                                com.supernova.launcher.ui.theme.SurfaceId.FOLDER,
                                style.copy(cornerRadii = List(4) { v.toFloat() })
                            ).encode()
                        )
                    },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v ->
                        val config = com.supernova.launcher.ui.theme.StyleConfig.decode(p.styleConfig)
                        val folder = com.supernova.launcher.ui.theme.SurfaceId.FOLDER
                        p.copy(
                            styleConfig = config.with(
                                folder, config.styleFor(folder).copy(cornerRadii = List(4) { v.toFloat() })
                            ).encode()
                        )
                    }
                ),
                // Glass has no shadow (FolderPopup).
                SettingItem.Toggle(
                    R.string.folder_shadow,
                    get = { it.folderShadow },
                    set = { viewModel.set(Pref.folderShadow, it) }
                ).hiddenWhen { needsOff(R.string.icon_glass, it.folderGlass != IconGlass.OFF) },
                BehindBlurSetting.toggle(viewModel, SurfaceId.FOLDER),
                // After the window's shape and shadow, as on the other pages.
                BorderSettings.toggle(viewModel, SurfaceId.FOLDER).ownOnly(SurfaceId.FOLDER),
                BorderTypeRow.row(context, viewModel, SurfaceId.FOLDER, actions.pickChoice)
                    .ownOnly(SurfaceId.FOLDER).nested(),
                BorderSettings.thickness(context, viewModel, SurfaceId.FOLDER, actions.pickChoice)
                    .ownOnly(SurfaceId.FOLDER).nested(),
                BorderSettings.sides(context, viewModel, SurfaceId.FOLDER, actions.pickChoice)
                    .ownOnly(SurfaceId.FOLDER).nested(),
                BorderSettings.color(context, viewModel, SurfaceId.FOLDER) { t, c, d, p ->
                    rows.color(t, c, default = d, onPick = p)
                }.ownOnly(SurfaceId.FOLDER).nested()
            ) +
                // Nebula: in Appearance (P3), as glass is how the window looks.
                // The window as glass in place of its colour and shadow, and
                // (where the phone blurs behind a window, as the drawer's)
                // what lies behind it blurred.
                glassRows.rows(
                    GlassRows.Pane(
                        stored = GlassPrefs::folderStored,
                        write = {
                            val prefs = viewModel.state.value.prefs
                            val blurs = com.supernova.launcher.ui.WindowBlur.isSupported(context)
                            viewModel.setAll(GlassPrefs.folderEditWrites(prefs, it, blurs))
                        },
                        prefs = { viewModel.state.value.prefs },
                        preview = { p, glass -> LauncherPreferences.applied(p, GlassPrefs.folderWrites(glass)) }
                    ),
                    between = listOf(
                        SettingItem.Slider(
                            R.string.folder_glass_blur_title,
                            // Nebula: kept in tenths (BlurTenths), moved by the percent it reads.
                            min = 0, max = BackdropSettings.FULL_PERCENT,
                            get = { BackdropSettings.percent(it.folderGlassBlur) },
                            set = { viewModel.set(Pref.folderGlassBlur, BackdropSettings.strength(it)) },
                            display = { BackdropSettings.label(context, BackdropSettings.strength(it)) },
                            visibleIf = { com.supernova.launcher.ui.WindowBlur.isSupported(context) },
                            note = { context.getString(R.string.folder_glass_blur_note) }
                        ).searchableBy(R.string.folder_glass_blur)
                    )
                ) + listOf(
                // The open folder.
                SettingItem.Header(R.string.group_folder_window),
                SettingItem.Slider(
                    R.string.folder_columns,
                    min = 0, max = com.supernova.launcher.data.GridLimits.FOLDER_COLUMNS,
                    bigGridMax = com.supernova.launcher.data.GridLimits.FOLDER_COLUMNS_BIG,
                    get = { it.folderColumns },
                    set = { viewModel.set(Pref.folderColumns, it) },
                    display = { if (it == 0) context.getString(R.string.folder_columns_auto) else it.toString() }
                ),
                SettingItem.Slider(
                    R.string.drawer_padding_h,
                    // Below 0 draws the card in closer to the icons.
                    min = Pref.PADDING_MIN, max = 48,
                    step = 2,
                    get = { it.folderPaddingH },
                    set = { viewModel.set(Pref.folderPaddingH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.copy(folderPaddingH = v) }
                ),
                SettingItem.Slider(
                    R.string.drawer_padding_v,
                    min = Pref.PADDING_MIN, max = 48,
                    step = 2,
                    get = { it.folderPaddingV },
                    set = { viewModel.set(Pref.folderPaddingV, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.copy(folderPaddingV = v) }
                ),
                // Nebula: the card's edge to its content, apart from the gap
                // between icons that the padding sets.
                SettingItem.Slider(
                    R.string.folder_margin_h,
                    min = 0, max = com.supernova.launcher.ui.FolderSpacing.MARGIN_MAX,
                    step = 2,
                    get = { it.folderMarginH },
                    set = { viewModel.set(Pref.folderMarginH, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.copy(folderMarginH = v) }
                ),
                SettingItem.Slider(
                    R.string.folder_margin_v,
                    min = 0, max = com.supernova.launcher.ui.FolderSpacing.MARGIN_MAX,
                    step = 2,
                    get = { it.folderMarginV },
                    set = { viewModel.set(Pref.folderMarginV, it) },
                    display = { context.getString(R.string.padding_dp_value, it) },
                    preview = { p, v -> p.copy(folderMarginV = v) }
                ),
                SettingItem.Toggle(
                    R.string.dock_match_desktop,
                    get = { it.folderMatchDesktop },
                    set = { viewModel.set(Pref.folderMatchDesktop, it) }
                ),
                SettingItem.Slider(
                    R.string.folder_icon_scale,
                    min = 70, max = 200,
                    step = 5,
                    get = { (it.folderIconScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.folderIconScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(folderIconScale = v / 100f) }
                ).hiddenWhen { needsOff(R.string.dock_match_desktop, it.folderMatchDesktop) }.nested(),
                SettingItem.Toggle(
                    R.string.folder_labels,
                    get = { it.folderLabels },
                    set = { viewModel.set(Pref.folderLabels, it) }
                ),
                *labelOverrideItems(context, viewModel, actions, LabelContext.FOLDER) {
                    needsOn(R.string.folder_labels, !it.folderLabels)
                }.toTypedArray(),
                evenRowsItem(viewModel, LabelContext.FOLDER) { needsOn(R.string.folder_labels, !it.folderLabels) },
                SettingItem.Toggle(
                    R.string.folder_close_on_launch,
                    get = { it.folderCloseOnLaunch },
                    set = { viewModel.set(Pref.folderCloseOnLaunch, it) }
                ),
                SettingItem.Toggle(
                    R.string.folder_show_name,
                    get = { it.folderShowName },
                    set = { viewModel.set(Pref.folderShowName, it) }
                ),
                // It sits in the name's row, which goes with the name.
                SettingItem.Toggle(
                    R.string.folder_show_count,
                    get = { it.folderShowCount },
                    set = { viewModel.setFolderShowCount(it) }
                ).hiddenWhen { needsOn(R.string.folder_show_name, !it.folderShowName) }.nested(),
                rows.choice(
                    R.string.folder_mode, FolderMode.entries,
                    { it.folderMode }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.folderMode, it) },
                // Window only: the card on the row above or below, centred
                // on the screen rather than on its icon.
                SettingItem.Toggle(
                    R.string.folder_centred,
                    get = { com.supernova.launcher.data.DrawerExtras.of(it).folderCentred },
                    set = { on ->
                        val extras = com.supernova.launcher.data.DrawerExtras.of(viewModel.state.value.prefs)
                        viewModel.set(Pref.drawerExtras, extras.copy(folderCentred = on).encode())
                    },
                    subtitle = R.string.folder_centred_summary
                ).hiddenWhen { dependsOn(R.string.folder_mode, it.folderMode != FolderMode.WINDOW) }.nested(),
                rows.choice(
                    R.string.folder_scroll, FolderScroll.entries,
                    { it.folderScroll }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.folderScroll, it) },
                SettingItem.Header(R.string.group_folder_icon),
                // The switch first: its own arrangement takes every style's
                // place, so the style goes while it is on.
                SettingItem.Toggle(
                    R.string.folder_prioritize_first,
                    get = { it.folderPrioritizeFirst },
                    set = { viewModel.set(Pref.folderPrioritizeFirst, it) },
                    subtitle = R.string.folder_prioritize_first_summary
                ),
                rows.choice(
                    R.string.folder_preview_style, FolderPreviewStyle.entries,
                    { it.folderPreviewStyle }, { EnumLabels.of(it) },
                    onPick = { viewModel.set(Pref.folderPreviewStyle, it) }
                ).hiddenWhen { needsOff(R.string.folder_prioritize_first, it.folderPrioritizeFirst) },
                SettingItem.Row(
                    R.string.folder_icon_appearance,
                    onClick = actions.editFolderIcon
                ),
                SettingItem.Toggle(
                    R.string.folder_badges,
                    get = { it.folderBadges },
                    set = { viewModel.set(Pref.folderBadges, it) }
                ).blockedWhen { R.string.needs_badges.takeUnless { _ -> it.badges } }
            )
        ),
        SettingsSection(
            R.string.settings_section_icons,
            listOf(
                SettingItem.Preview(PreviewKind.ICON_ROW),
                // The desktop's icon size and label look are the Home screen
                // page's; this page holds what applies
                // to every icon wherever it is.
                SettingItem.Header(R.string.group_icons),
                rows.choice(
                    R.string.reshape_legacy, com.supernova.launcher.data.ReshapeLegacy.entries,
                    { com.supernova.launcher.data.ReshapeLegacy.fromPrefs(it) }, { EnumLabels.of(it) },
                    onPick = { viewModel.set(Pref.reshapeLegacy, it.name) }
                ),
                // Reshape legacy's own resizing stands in for it otherwise.
                SettingItem.Toggle(
                    R.string.normalize_icon_size,
                    get = { it.iconNormalization },
                    set = { viewModel.set(Pref.iconNormalization, it) },
                    subtitle = R.string.normalize_icon_size_summary
                ).hiddenWhen {
                    val reshape = com.supernova.launcher.data.ReshapeLegacy.fromPrefs(it)
                    dependsOn(R.string.reshape_legacy, reshape != com.supernova.launcher.data.ReshapeLegacy.OFF)
                },
                SettingItem.Toggle(
                    R.string.icon_shadow,
                    get = { it.iconShadow },
                    set = { viewModel.set(Pref.iconShadow, it) }
                ),
                SettingItem.Toggle(
                    R.string.icon_swipe_indicator,
                    get = { it.iconSwipeIndicator },
                    set = { viewModel.set(Pref.iconSwipeIndicator, it) }
                ),
                SettingItem.Toggle(
                    R.string.themed_icons,
                    get = { it.themedIcons },
                    set = { viewModel.set(Pref.themedIcons, it) },
                    // System monochrome layers exist only on Android 13+.
                    visibleIf = { android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU }
                ),
                SettingItem.Toggle(
                    R.string.themed_icons_autogen,
                    get = { it.themedIconsAutogen },
                    set = { viewModel.set(Pref.themedIconsAutogen, it) },
                    visibleIf = { android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU }
                ).hiddenWhen { needsOn(R.string.themed_icons, !it.themedIcons) }.nested(),
                SettingItem.Row(
                    R.string.icon_pack,
                    // The pack's own label, not the package name the pref
                    // stores - "Simply Minimal Icons", not
                    // "com.italiano.simplyminimal".
                    subtitle = { prefs ->
                        prefs.iconPack.ifEmpty { null }
                            ?.let { viewModel.appCatalog().iconPackLabel(it) }
                            ?: context.getString(R.string.icon_pack_system)
                    },
                    onClick = actions.pickIconPack
                ),
                SettingItem.Row(
                    R.string.icon_shape,
                    subtitle = { context.getString(EnumLabels.of(it.iconShape)) },
                    onClick = actions.pickIconShape
                )
            ) +
                // Each icon's background as glass.
                glassRows.rows(
                    GlassRows.Pane(
                        stored = GlassPrefs::iconStored,
                        write = { viewModel.setAll(GlassPrefs.iconWrites(it)) },
                        prefs = { viewModel.state.value.prefs }
                    )
                ) + listOf(
                // Bulk undo for per-app and per-folder icon picks.
                SettingItem.Row(
                    R.string.reset_custom_icons,
                    subtitle = { _ ->
                        val count = viewModel.customIcons()
                        if (count.total == 0) {
                            context.getString(R.string.reset_custom_icons_none)
                        } else {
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
                            ).joinToString(", ")
                        }
                    },
                    onClick = actions.resetCustomIcons
                ),
                SettingItem.Header(R.string.group_label_rows),
                rows.color(R.string.label_color, { it.labelColor }) { viewModel.set(Pref.labelColor, it) },
                // Bulk undo for labels hidden one app, folder or shortcut at a time.
                SettingItem.Row(
                    R.string.reset_hidden_labels,
                    subtitle = { _ ->
                        val count = viewModel.hiddenLabels()
                        if (count.total == 0) {
                            context.getString(R.string.reset_hidden_labels_none)
                        } else {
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
                            ).joinToString(", ")
                        }
                    },
                    onClick = actions.resetHiddenLabels
                ),
                SettingItem.Header(R.string.group_badges),
                SettingItem.Toggle(
                    R.string.badges,
                    get = { it.badges },
                    set = { enabled ->
                        viewModel.set(Pref.badges, enabled)
                        if (enabled) actions.onBadgesEnabled()
                    }
                ),
                rows.needsNotificationAccess(R.string.badges_need_access_summary) { it.badges },
                rows.choice(
                    R.string.badge_style, listOf(BadgeStyle.DYNAMIC, BadgeStyle.DOTS, BadgeStyle.NUMERIC),
                    { BadgeStyle.effective(it) }, { EnumLabels.of(it) }
                ) { style ->
                    viewModel.set(Pref.badgeStyle, style.name)
                    // Keep the legacy pref in sync so old builds and backups still
                    // derive the same style.
                    viewModel.set(Pref.badgeCounts, style == BadgeStyle.NUMERIC)
                }.waitsOn(R.string.badges, badgesOff),
                SettingItem.Row(
                    R.string.badged_apps,
                    // An empty store means every app.
                    subtitle = { prefs ->
                        val count = prefs.badgeApps.size
                        if (count == 0) {
                            context.getString(R.string.badged_apps_all)
                        } else {
                            context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
                        }
                    },
                    onClick = actions.editBadgedApps
                ).waitsOn(R.string.badges, badgesOff),
                rows.color(
                    R.string.badge_color, { it.badgeColor },
                    // Unset, Dots take the app icon's color.
                    subtitle = { prefs ->
                        if (prefs.badgeColor.isBlank() && BadgeStyle.effective(prefs) == BadgeStyle.DOTS) {
                            context.getString(R.string.badge_color_icon)
                        } else {
                            colorLabel(
                                context, prefs.badgeColor, com.supernova.launcher.ui.BadgeDrawable.DEFAULT_BADGE_COLOR
                            )
                        }
                    },
                    default = com.supernova.launcher.ui.BadgeDrawable.DEFAULT_BADGE_COLOR
                ) { viewModel.set(Pref.badgeColor, it) }.hiddenWhen {
                    dependsOn(R.string.badge_style, BadgeStyle.effective(it) == BadgeStyle.DYNAMIC)
                }.waitsOn(R.string.badges, badgesOff),
                // Numeric dots' own look, laid out under the style.
                rows.color(
                    R.string.badge_text_color, { it.badgeTextColor }
                ) { viewModel.set(Pref.badgeTextColor, it) }.hiddenWhen {
                    dependsOn(R.string.badge_style, BadgeStyle.effective(it) != BadgeStyle.NUMERIC)
                }.waitsOn(R.string.badges, badgesOff),
                SettingItem.Slider(
                    R.string.badge_corner_radius,
                    min = 0, max = com.supernova.launcher.data.BadgeLimits.CORNER_ROUND,
                    step = 5,
                    get = { it.badgeCornerRadius },
                    set = { viewModel.set(Pref.badgeCornerRadius, it) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { prefs, value -> prefs.copy(badgeCornerRadius = value) }
                ).hiddenWhen {
                    dependsOn(R.string.badge_style, BadgeStyle.effective(it) != BadgeStyle.NUMERIC)
                }.waitsOn(R.string.badges, badgesOff),
                SettingItem.Toggle(
                    R.string.badge_outline,
                    get = { it.badgeOutline },
                    set = { viewModel.set(Pref.badgeOutline, it) }
                ).waitsOn(R.string.badges, badgesOff),
                rows.choice(
                    R.string.badge_position, BadgePosition.entries,
                    { it.badgePosition }, { EnumLabels.of(it) }
                ) { viewModel.set(Pref.badgePosition, it) }.waitsOn(R.string.badges, badgesOff),
                SettingItem.Toggle(
                    R.string.badge_on_corner,
                    get = { it.badgeOnCorner },
                    set = { viewModel.set(Pref.badgeOnCorner, it) },
                    subtitle = R.string.badge_on_corner_summary
                ).waitsOn(R.string.badges, badgesOff),
                SettingItem.Slider(
                    R.string.badge_size,
                    min = 60, max = 160,
                    step = 5,
                    get = { (it.badgeScale * 100f).roundToInt() },
                    set = { viewModel.set(Pref.badgeScale, it / 100f) },
                    display = { context.getString(R.string.opacity_percent, it) },
                    preview = { p, v -> p.copy(badgeScale = v / 100f) }
                ).waitsOn(R.string.badges, badgesOff),
                // Test notification badge: a badge to look at without
                // waiting for a message.
                SettingItem.Row(
                    R.string.badge_test,
                    subtitle = { context.getString(R.string.badge_test_summary) },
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
                SurfaceRows.own(context, viewModel, SurfaceId.POPUP),
                SettingItem.Header(R.string.group_appearance),
                SurfaceRows.colors(context, actions, SurfaceId.POPUP),
                BehindBlurSetting.toggle(viewModel, SurfaceId.POPUP),
                BorderSettings.toggle(viewModel, SurfaceId.POPUP).ownOnly(SurfaceId.POPUP),
                BorderTypeRow.row(context, viewModel, SurfaceId.POPUP, actions.pickChoice)
                    .ownOnly(SurfaceId.POPUP).nested(),
                BorderSettings.thickness(context, viewModel, SurfaceId.POPUP, actions.pickChoice)
                    .ownOnly(SurfaceId.POPUP).nested(),
                BorderSettings.color(context, viewModel, SurfaceId.POPUP) { t, c, d, p ->
                    rows.color(t, c, default = d, onPick = p)
                }.ownOnly(SurfaceId.POPUP).nested(),
                SettingItem.Header(R.string.group_popup_menu),
                SettingItem.Row(
                    R.string.popup_menu_rows,
                    subtitle = { prefs ->
                        val popupRows = com.supernova.launcher.ui.PopupRows
                        context.getString(
                            R.string.popup_rows_summary,
                            popupRows.decode(prefs.popupItemsHome, popupRows.homeDefaults).size,
                            popupRows.decode(prefs.popupItemsDrawer, popupRows.drawerDefaults).size
                        )
                    },
                    onClick = actions.editPopupRows
                ),
                SettingItem.Toggle(
                    R.string.popup_action_icons,
                    get = { it.popupActionIcons },
                    set = { viewModel.setPopupActionIcons(it) },
                    subtitle = R.string.popup_action_icons_summary
                ),
                SettingItem.Toggle(
                    R.string.popup_notifications,
                    get = { it.popupNotifications },
                    set = { enabled ->
                        viewModel.set(Pref.popupNotifications, enabled)
                        if (enabled) actions.onPopupNotificationsEnabled()
                    }
                ),
                rows.needsNotificationAccess(R.string.popup_needs_access_summary) { it.popupNotifications },
                rows.choice(
                    R.string.popup_style, com.supernova.launcher.ui.PopupMenuStyle.entries,
                    { it.popupStyle }, { EnumLabels.of(it) },
                    onPick = { viewModel.set(Pref.popupStyle, it) }
                ),
                SettingItem.Toggle(
                    R.string.popup_group_shortcuts,
                    get = { it.popupGroupShortcuts },
                    set = { viewModel.set(Pref.popupGroupShortcuts, it) },
                    subtitle = R.string.popup_group_shortcuts_summary
                ).hiddenWhen { dependsOn(R.string.popup_style, !it.popupStyle.canGroup) },
                SettingItem.Toggle(
                    R.string.popup_card_bg,
                    get = { it.popupCardBg },
                    set = { viewModel.set(Pref.popupCardBg, it) },
                    // Grouping draws the shortcuts on tiles of their own.
                ).hiddenWhen {
                    needsOff(R.string.popup_group_shortcuts, it.popupGroupShortcuts && it.popupStyle.canGroup)
                }
            )
        ),
        SettingsSection(
            R.string.gestures,
            listOf(
                stylePage.ownGestures(),
                // One row per gesture, its action as the subtitle: a
                // single "Gestures" row opening a list of
                // "gesture - action" lines read as a menu, not settings.
                warningRow(
                    context,
                    R.string.gestures_need_accessibility,
                    R.string.gestures_need_accessibility_summary,
                    actions.explainAccessibility
                ) {
                    com.supernova.launcher.ui.PermissionPrompts
                        .gesturesNeedAccessibility(HomeScreens.onHome(it)) &&
                        !com.supernova.launcher.SupernovaAccessibilityService.isEnabled(context)
                },
                SettingItem.Header(R.string.group_one_finger),
                rows.gestureRow(Gesture.SWIPE_UP),
                rows.gestureRow(Gesture.SWIPE_DOWN),
                // Gear by Swipe down: shown while it opens the shade.
                SettingItem.Toggle(
                    R.string.swipe_down_haptic,
                    get = { it.swipeDownHaptic },
                    set = { viewModel.set(Pref.swipeDownHaptic, it) },
                    subtitle = R.string.swipe_down_haptic_summary
                ).hiddenWhen {
                    val bound = GestureDefaults.decode(HomeScreens.onHome(it).gestureBindings)
                    val down = bound[Gesture.SWIPE_DOWN]?.action
                    dependsOn(R.string.gesture_swipe_down, down != GestureAction.EXPAND_NOTIFICATIONS)
                },
                // Every sideways swipe turns the page with infinite scroll
                // on, so these never fire: one notice stands in for both
                // rows (#122). Their bindings stay for when it's off.
                rows.gestureRow(Gesture.SWIPE_LEFT).hiddenWhen(infiniteScrollHidden),
                rows.gestureRow(Gesture.SWIPE_RIGHT).hiddenWhen(infiniteScrollHidden),
                SettingItem.Row(
                    0,
                    subtitle = { context.getString(R.string.gesture_left_right_conflict_summary) },
                    onClick = {},
                    visibleIf = { it.infiniteScroll },
                    titleText = context.getString(R.string.gesture_left_right_conflict),
                    look = SettingItem.RowLook(tappable = false)
                ),
                rows.gestureRow(Gesture.DOUBLE_TAP),
                rows.gestureRow(Gesture.DOUBLE_TAP_SWIPE_UP),
                rows.gestureRow(Gesture.DOUBLE_TAP_SWIPE_DOWN),
                SettingItem.Header(R.string.group_two_fingers),
                rows.gestureRow(Gesture.PINCH_IN),
                rows.gestureRow(Gesture.PINCH_OUT),
                rows.gestureRow(Gesture.TWO_FINGER_SWIPE_UP),
                rows.gestureRow(Gesture.TWO_FINGER_SWIPE_DOWN),
                rows.gestureRow(Gesture.TWO_FINGER_ROTATE_CW),
                rows.gestureRow(Gesture.TWO_FINGER_ROTATE_CCW),
                // The Home button pressed while home shows.
                SettingItem.Header(R.string.group_home_button),
                // Supersedes the legacy homeSearch toggle; the pref remains
                // underneath as the "" fallback.
                SettingItem.Row(
                    R.string.home_button_action,
                    subtitle = {
                        bindingLabel(context, homeButton(it), viewModel)
                    },
                    onClick = { actions.editHomeButton() }
                )
            ) + stylePage.homeOnMain().map { row ->
                row.waitsOn(R.string.home_button_action) { homeButton(it).action == GestureAction.NONE }
            } + stylePage.returnHome() + listOf(
                SettingItem.Header(R.string.action_lock_screen),
                SettingItem.Row(
                    R.string.lock_method,
                    subtitle = {
                        context.getString(
                            if (it.lockMethod == LockMethod.DEVICE_ADMIN)
                                R.string.lock_method_device_admin
                            else R.string.lock_method_accessibility
                        )
                    },
                    onClick = actions.pickLockMethod
                ),
                warningRow(
                    context,
                    R.string.device_admin_inactive,
                    R.string.device_admin_inactive_summary,
                    actions.requestDeviceAdmin
                ) {
                    it.lockMethod == LockMethod.DEVICE_ADMIN &&
                        !com.supernova.launcher.SupernovaDeviceAdmin.isActive(context)
                }
            )
        ),
        SettingsSection(
            R.string.settings_section_backup,
            listOf(
                // Nebula: what each row is for, in three groups (P5). Restart
                // is the main list's row alone now; it was here twice.
                SettingItem.Header(R.string.group_backup_save),
                SettingItem.Row(R.string.export_backup, onClick = actions.exportBackup),
                SettingItem.Row(R.string.share_backup, onClick = actions.shareBackup),
                SettingItem.Row(
                    R.string.auto_backups,
                    // The newest one's date, as the list names them.
                    subtitle = { _ ->
                        viewModel.autoBackups().firstOrNull()
                            ?.let { com.supernova.launcher.data.AutoBackupName.time(it.name) }
                            ?.let {
                                context.getString(
                                    R.string.auto_backups_latest,
                                    com.supernova.launcher.AppFormat.dateTime(context, it)
                                )
                            }
                            ?: context.getString(R.string.no_auto_backups)
                    },
                    onClick = actions.showAutoBackups
                ),
                SettingItem.Header(R.string.group_backup_restore),
                SettingItem.Row(
                    R.string.import_backup,
                    subtitle = { context.getString(R.string.import_backup_subtitle) },
                    onClick = actions.importBackup
                ).describedBy(R.string.import_backup_subtitle),
                SettingItem.Header(R.string.group_backup_start_over),
                SettingItem.Row(
                    R.string.quick_start,
                    subtitle = { context.getString(R.string.quick_start_subtitle) },
                    onClick = actions.quickStart
                ).describedBy(R.string.quick_start_subtitle),
                SettingItem.Row(
                    R.string.reset_to_default,
                    subtitle = { context.getString(R.string.reset_to_default_subtitle) },
                    onClick = actions.resetToDefaults,
                    // It clears everything: the warning look says so.
                    look = SettingItem.RowLook(R.drawable.ic_settings_warn, warn = true)
                ).describedBy(R.string.reset_to_default_subtitle)
            )
        ),
        SettingsSection(
            R.string.about,
            listOf(
                // Nebula: the logo, name and version (AboutBanner), whose
                // chip copies the version and the phone's details for a
                // report started on GitHub (#279), as the Version row did.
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
                        val count = SupernovaApp.crashCount(context)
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
            stylePage.labs() + listOf(
                SettingItem.Header(R.string.labs_tools),
                SettingItem.Toggle(
                    R.string.labs_show_component,
                    get = { it.labsShowComponent },
                    set = { viewModel.set(Pref.labsShowComponent, it) },
                    subtitle = R.string.labs_show_component_summary
                ),
                SettingItem.Toggle(
                    R.string.labs_big_grid,
                    get = { it.labsBigGrid },
                    set = { viewModel.set(Pref.labsBigGrid, it) },
                    subtitle = R.string.labs_big_grid_summary
                ),
                SettingItem.Toggle(
                    R.string.labs_export_png,
                    get = { it.labsExportPng },
                    set = { viewModel.set(Pref.labsExportPng, it) },
                    subtitle = R.string.labs_export_png_summary
                ),
                // Both run on the tap, so neither leads anywhere.
                SettingItem.Row(
                    R.string.labs_export_icons,
                    subtitle = { context.getString(R.string.labs_export_icons_summary) },
                    onClick = actions.exportIcons,
                    look = SettingItem.RowLook(end = 0)
                ).describedBy(R.string.labs_export_icons_summary),
                SettingItem.Row(
                    R.string.labs_clear_icon_cache,
                    subtitle = { context.getString(R.string.labs_clear_icon_cache_summary) },
                    onClick = actions.clearIconCache,
                    look = SettingItem.RowLook(end = 0)
                ).describedBy(R.string.labs_clear_icon_cache_summary)
            )
        ),
        // Every access Supernova can ask for, each with its state; a tap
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
            }
        )
    )
    }

    // The Theme bottom tab: what colours the whole launcher (light or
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
                { it.themeMode }, { EnumLabels.of(it) }
            ) { viewModel.set(Pref.themeMode, it) }
                .withLook(SettingItem.RowLook(R.drawable.ic_style_theme)).leadingCard(),
            SettingItem.Row(
                R.string.theme_schedule_times,
                subtitle = {
                    context.getString(
                        R.string.theme_schedule_range,
                        formatMinute(context, it.themeScheduleStart), formatMinute(context, it.themeScheduleEnd)
                    )
                },
                onClick = actions.editThemeSchedule,
                look = SettingItem.RowLook(R.drawable.ic_style_schedule)
            ).hiddenWhen { dependsOn(R.string.theme_mode, it.themeMode != ThemeMode.SCHEDULE) }
        )
        val launcher = listOf(
            SettingItem.Header(R.string.style_group_theme),
            PaletteRow.row(context, viewModel, actions.openPaletteDialog),
            accentRow(context, viewModel, actions).waitsOn(R.string.color_palette, MaterialSurfaces::on)
        )
        return SettingsSection(
            R.string.style_tab,
            // A grouped page: the general samples on the wallpaper (a tap on
            // one opens its kind's style), the presets, light or dark, the launcher's
            // colours, which the cards under them start from, a card per
            // kind of surface, then the home screen and Settings.
            listOf(SettingItem.Preview(PreviewKind.THEME, onSample = actions.openGeneralPicker)) +
                PresetRow.row(context, actions.openPresets) + mode + launcher + cards.general() + cards.others() +
                SettingItem.Row(
                    R.string.reset_colors,
                    subtitle = { context.getString(R.string.reset_colors_summary) },
                    onClick = actions.resetColors,
                    look = SettingItem.RowLook(R.drawable.ic_settings_warn, warn = true)
                ).describedBy(R.string.reset_colors_summary).leadingCard()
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
        return com.supernova.launcher.AppFormat.time(context, time.timeInMillis)
    }

    // The per-context label block (B3/B4): a customize toggle plus the four
    // override fields, spliced into the Dock / App drawer / Folders sections.
    // Enabling seeds the override from the current desktop values so nothing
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
            LabelConfig.decode(prefs.labelConfig).stored(labelContext)

        fun customized(prefs: LauncherPrefs): Boolean = override(prefs).active()
        val rows = Rows(context, viewModel, actions)

        return listOf(
            SettingItem.Toggle(
                R.string.label_customize,
                get = ::customized,
                set = { on ->
                    // Off keeps the values for the next time it goes on (#254).
                    viewModel.updateLabelOverride(labelContext) {
                        when {
                            !on -> it.copy(off = true)
                            !it.isEmpty() -> it.copy(off = false)
                            else -> {
                                val p = viewModel.state.value.prefs
                                LabelOverride(p.labelSize, p.labelFont.name, p.labelShadow, p.labelSingleLine)
                            }
                        }
                    }
                }
            ).hiddenWhen(sectionHidden).nested(),
            SettingItem.Slider(
                R.string.label_size,
                min = 9, max = 18,
                get = { override(it).size ?: it.labelSize },
                set = { v -> viewModel.updateLabelOverride(labelContext) { it.copy(size = v) } },
                display = { context.getString(R.string.label_size_value, it) }
            ).hiddenWhen { sectionHidden(it) ?: needsOn(R.string.label_customize, !customized(it)) }.nested(2),
            SettingItem.Row(
                R.string.label_font,
                subtitle = {
                    context.getString(EnumLabels.of(override(it).font?.let(LabelFont::fromName) ?: it.labelFont))
                },
                onClick = {
                    val prefs = viewModel.state.value.prefs
                    rows.fontPick(override(prefs).font?.let(LabelFont::fromName) ?: prefs.labelFont) { font ->
                        viewModel.updateLabelOverride(labelContext) { it.copy(font = font.name) }
                    }
                }
            ).hiddenWhen { sectionHidden(it) ?: needsOn(R.string.label_customize, !customized(it)) }.nested(2),
            SettingItem.Toggle(
                R.string.label_shadow,
                get = { override(it).shadow ?: it.labelShadow },
                set = { v -> viewModel.updateLabelOverride(labelContext) { it.copy(shadow = v) } }
            ).hiddenWhen { sectionHidden(it) ?: needsOn(R.string.label_customize, !customized(it)) }.nested(2),
            SettingItem.Toggle(
                R.string.label_single_line,
                get = { LabelStyler.singleLineFor(labelContext, it) },
                set = { v -> viewModel.updateLabelOverride(labelContext) { it.copy(singleLine = v) } }
            ).hiddenWhen { sectionHidden(it) ?: needsOn(R.string.label_customize, !customized(it)) }.nested(2)
        )
    }

    // One-line description of a custom card for its settings row: what it
    // holds, then whether it is pinned.
    fun cardSummary(context: Context, card: com.supernova.launcher.feed.FeedCard): CharSequence {
        val parts = ArrayList<String>()
        val widget = com.supernova.launcher.feed.CardItems.isWidget(card)
        parts.add(
            when {
                widget && card.fillPage -> context.getString(R.string.card_summary_fills)
                widget -> context.getString(R.string.card_summary_widget)
                else -> com.supernova.launcher.feed.CardItems.of(card).size.let {
                    context.resources.getQuantityString(R.plurals.card_items_summary, it, it)
                }
            }
        )
        return parts.joinToString(" \u00b7 ")
    }

    // An unnamed card's row: its featured app or widget, else "Card".
    private fun cardFallbackName(context: Context, card: com.supernova.launcher.feed.FeedCard): String {
        val widgetId = card.appWidgetId
        val label = if (com.supernova.launcher.feed.CardItems.isWidget(card) && widgetId != null) {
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
private fun needsOn(@StringRes setting: Int, missing: Boolean, @StringRes page: Int = 0) =
    SettingItem.HiddenBy(setting, SettingItem.HiddenBy.Needs.ON, page).takeIf { missing }

private fun needsOff(@StringRes setting: Int, set: Boolean, @StringRes page: Int = 0) =
    SettingItem.HiddenBy(setting, SettingItem.HiddenBy.Needs.OFF, page).takeIf { set }

private fun dependsOn(@StringRes setting: Int, unmet: Boolean) =
    SettingItem.HiddenBy(setting, SettingItem.HiddenBy.Needs.OTHER).takeIf { unmet }

// Nebula: Pull to search's choices, Off (null) first.
private val PULL_OPTIONS: List<com.supernova.launcher.ui.DrawerPullSearch?> =
    listOf(null) + com.supernova.launcher.ui.DrawerPullSearch.entries

private val PULL_LABELS: Map<com.supernova.launcher.ui.DrawerPullSearch?, Int> = mapOf(
    null to R.string.mode_off,
    com.supernova.launcher.ui.DrawerPullSearch.TYPE to R.string.pull_search_type,
    com.supernova.launcher.ui.DrawerPullSearch.INDEX to R.string.action_index_search
)

// Nebula: the Search by index button's sides of the tab bar.
private val INDEX_SIDES = listOf(DrawerIndexButton.START, DrawerIndexButton.END)

// Nebula: the letter column's own rows, there only with that style.
private val alphabetHidden: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
    dependsOn(R.string.drawer_style, prefs.drawerStyle == DrawerStyle.PAGED_GRID)
        ?: needsOn(R.string.drawer_fast_scroller, !prefs.drawerFastScroller)
        ?: dependsOn(
            R.string.drawer_scroll_style,
            prefs.drawerScrollStyle != com.supernova.launcher.ui.DrawerScrollStyle.ALPHABET
        )
}

// A bar's own rows grey out while it is off, and a tap on one leads to its
// switch (#323).
private val drawerFieldOff: (LauncherPrefs) -> Boolean = { !DrawerSearchRow.hasField(it) }
private val desktopBarOff: (LauncherPrefs) -> Boolean = { !SearchBarPrefs.desktopBar(it).isShown }

// The page's even row spacing (#347), under its labels: it only does
// something where labels may take two lines, so it greys while they are
// single-line - led to this page's own switch when its labels are
// customized, else told it's the Home screen's.
private fun evenRowsItem(
    viewModel: LauncherViewModel,
    labelContext: LabelContext,
    sectionHidden: (LauncherPrefs) -> SettingItem.HiddenBy?
): SettingItem {
    fun customized(prefs: LauncherPrefs) = LabelConfig.decode(prefs.labelConfig).stored(labelContext).active()
    return SettingItem.Toggle(
        R.string.label_even_rows,
        get = { LabelStyler.evenRows(labelContext, it) },
        set = { on ->
            viewModel.setAll(LabelStyler.evenRowsWrites(labelContext, on, viewModel.state.value.prefs))
        },
        subtitle = R.string.label_even_rows_summary
    ).hiddenWhen(sectionHidden).nested().waitsOn(R.string.label_single_line) {
        customized(it) && LabelStyler.singleLineFor(labelContext, it)
    }.blockedWhen {
        R.string.needs_two_line_labels.takeIf { _ ->
            !customized(it) && LabelStyler.singleLineFor(labelContext, it)
        }
    }
}

private fun SettingItem.waitsOnDrawerField() = waitsOn(R.string.search_bar_shown, drawerFieldOff)

private fun SettingItem.waitsOnDesktopBar() = waitsOn(R.string.search_bar_shown, desktopBarOff)

// One of the drawer field's buttons (drawerActionButtons), on and off. As on
// the home bar, turning one on adds it after the others.
private fun feedBarButton(viewModel: LauncherViewModel, button: SearchBarChip) = SettingItem.Toggle(
    SearchBarButtons.label(button),
    get = { button in SearchBarButtons.decode(it.feedBarButtons) },
    set = { on ->
        val now = SearchBarButtons.decode(viewModel.state.value.prefs.feedBarButtons)
        viewModel.set(Pref.feedBarButtons, SearchBarButtons.encode(SearchBarButtons.toggled(now, button, on)))
    },
    // Gone with the feed's bar; greyed with the feed.
).hiddenWhen { needsOn(R.string.feed_show_search, !it.feedShowSearch) }
    .waitsOn(R.string.feed_enabled) { !it.feedEnabled }
    .foundByOldName(button)

private fun drawerButton(viewModel: LauncherViewModel, button: SearchBarChip) = SettingItem.Toggle(
    SearchBarButtons.label(button),
    get = { button in SearchBarButtons.decode(it.drawerActionButtons) },
    set = { on ->
        val now = SearchBarButtons.decode(viewModel.state.value.prefs.drawerActionButtons)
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
        SearchBarConfig.decode(prefs.searchBarConfig).desktop

    fun withDesktopBar(
        prefs: LauncherPrefs,
        change: (DesktopSearchBarConfig) -> DesktopSearchBarConfig
    ): LauncherPrefs {
        val full = SearchBarConfig.decode(prefs.searchBarConfig)
        return prefs.copy(searchBarConfig = full.copy(desktop = change(full.desktop)).encode())
    }

    fun drawerBar(prefs: LauncherPrefs): DrawerSearchBarConfig =
        SearchBarConfig.decode(prefs.searchBarConfig).drawer

    fun withDrawerBar(
        prefs: LauncherPrefs,
        change: (DrawerSearchBarConfig) -> DrawerSearchBarConfig
    ): LauncherPrefs {
        val full = SearchBarConfig.decode(prefs.searchBarConfig)
        return prefs.copy(searchBarConfig = full.copy(drawer = change(full.drawer)).encode())
    }
}

// The app, shortcut or page a binding opens, else its action.
// Nebula: with [viewModel], an app or shortcut's icon goes before its name.
internal fun bindingLabel(
    context: Context,
    binding: GestureBinding,
    viewModel: com.supernova.launcher.ui.LauncherViewModel? = null
): CharSequence {
    val label = binding.label ?: context.getString(EnumLabels.of(binding.action))
    val opensApp = binding.action == GestureAction.LAUNCH_APP || binding.action == GestureAction.LAUNCH_SHORTCUT
    val icon = viewModel?.takeIf { opensApp }?.let { com.supernova.launcher.ui.TargetIcon.of(it, binding.payload) }
    val size = com.supernova.launcher.ui.TargetIcon.sizeFor(context.resources.getDimension(R.dimen.text_secondary))
    return com.supernova.launcher.ui.TargetIcon.prefixed(icon, label, size)
}
