package com.jwlei.nebula.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.search.WebProvider
import com.jwlei.nebula.ui.AnimationSpeed
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerClosing
import com.jwlei.nebula.ui.DrawerSortSide
import com.jwlei.nebula.ui.DrawerTabFit
import com.jwlei.nebula.ui.DrawerTransition
import com.jwlei.nebula.ui.FolderAnimation
import com.jwlei.nebula.ui.FolderLooks
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderPreviewStyle
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.LaunchAnimation
import com.jwlei.nebula.ui.MenuAnimation
import com.jwlei.nebula.ui.MenuHintLook
import com.jwlei.nebula.ui.PopupMenuStyle
import com.jwlei.nebula.ui.ReturningHome
import com.jwlei.nebula.ui.ScrollEffect
import com.jwlei.nebula.ui.NavBarButtons
import com.jwlei.nebula.ui.StatusBarIcons
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

// Guards the bug class where a preference exists but silently falls out of
// backup/restore: the payload must round-trip every field, and writeAll must
// persist one key per LauncherPrefs property.
class BackupRoundTripTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Every field deliberately non-default so a dropped field can't hide
    // behind a default value.
    private fun nonDefaultPrefs() = LauncherPrefs(
        home = HomePrefs(
            gridRows = 7,
            gridCols = 6,
            wallpaperScrollMode = "REVERSE",
            scrollEffect = ScrollEffect.CUBE,
            subgrid = true,
            pageIndicatorColor = "#FF1E88E5",
            showScrims = true,
            wallpaperZoom = false,
            autoAddApps = false,
            dropTargets = true,
            undoRemove = false,
            overlapWhenPlacing = true
        ),
        dock = DockPrefs(
            dockCount = 4,
            dockInfiniteScroll = true,
            dockMatchDesktop = true,
            dockOverlay = true,
            dockAutoClose = true,
            dockRememberPosition = true,
            dockPaddingH = 8,
            dockPaddingV = 4,
            dockBgBehindNav = true
        ),
        icons = IconPrefs(
            iconScale = 1.25f,
            iconPack = "com.example.iconpack",
            iconShape = IconShape.HEXAGON,
            iconShapeCustom = """{"radii":[10,20,30,40],"cuts":["ROUND","CUT","SQUIRCLE","ROUND"]}""",
            iconShadow = true,
            iconGlass = IconGlass.SMOKED,
            iconSwipeIndicator = false,
            themedIcons = true,
            themedIconsAutogen = false,
            themedIconLook = ThemedIconLook(ThemedIconLook.Source.OWN, seed = "#3366CC", plate = false).encode(),
            reshapeLegacy = "ON"
        ),
        labels = LabelPrefs(
            showLabels = false,
            labelFont = LabelFont.SERIF,
            labelConfig = """{"dock":{"size":10},"folder":{"shadow":true}}""",
            labelSingleLine = false,
            labelEvenRows = true
        ),
        widgets = WidgetPrefs(
            widgetPrecision = 4,
            widgetCornerRadius = 8
        ),
        privacy = PrivacyPrefs(
            privateAppsInSearch = true,
            unlockLasts = UnlockLasts.FIVE_MINUTES,
            hiddenApps = setOf("0/com.a/com.a.Main"),
            shortcutMenus = ShortcutMenus().with(
                0, "com.a", ShortcutMenu(listOf(HiddenShortcut("chat/1", "Ada")), listOf("b", "a"), true, listOf("a"))
            ).encode()
        ),
        badge = BadgePrefs(
            badges = true,
            badgeStyle = "DYNAMIC",
            badgeApps = setOf("0/com.a/com.a.Main"),
            newAppDot = false,
            newAppDotFades = NewAppDot.WEEK
        ),
        gestures = GesturePrefs(
            lockMethod = LockMethod.DEVICE_ADMIN,
            gestureBindings = setOf("SWIPE_UP:OPEN_SETTINGS", "DOUBLE_TAP:LOCK_SCREEN"),
            homeButtonAction = "EXPAND_NOTIFICATIONS"
        ),
        drawer = DrawerPrefs(
            drawerGroups = setOf("Games|0/com.a/com.a.Main"),
            drawerRows = 4,
            drawerAutoKeyboard = true,
            drawerTabBar = DrawerTabBar.BOTTOM,
            drawerFrequentRow = true,
            drawerSort = DrawerSort.RECENTLY_USED,
            drawerSortButtons = true,
            drawerRememberPosition = true,
            drawerAutoClose = false,
            drawerHomeCloses = false,
            drawerTransition = DrawerTransition.NONE,
            drawerFoldersFirst = false,
            smartFolders = true,
            smartFoldersDismissed = setOf("Games"),
            // F3: the Folders page opens static, three rows; a drawer folder its own card.
            drawerExtras = DrawerExtras(
                folderPage = FolderLook(open = FolderOpen.STATIC, rows = 3, swipeIcon = SwipeIcon.PREVIEW),
                folderNameAt = HeaderAt.TOP_CENTER,
                folderScrollHint = false,
                captureMethod = com.jwlei.nebula.ui.backdrop.CaptureMethod.SERVICE,
                folderHintScroll = com.jwlei.nebula.ui.FolderHint.SCROLLBAR,
                folderHintPages = com.jwlei.nebula.ui.FolderHint.SOFT_ARROW,
                menuScrollHint = false,
                homeStepsBack = true,
                returningHome = ReturningHome.ROWS_RISE,
                returningOnlyUnlocked = true,
                relock = false,
                menuHintLook = MenuHintLook.ARROW_STRIP,
                drawerClosing = DrawerClosing.INTO_DOCK,
                tabFit = DrawerTabFit.ROWS,
                bars = listOf(DrawerPiece.TABS, DrawerPiece.SEARCH, DrawerPiece.DOCK),
                sortSide = DrawerSortSide.BAR_BESIDE_END,
                menuAnimation = MenuAnimation.UNROLL,
                menuContextAt = com.jwlei.nebula.ui.MenuZone.BOTTOM,
                menuContextDivider = false,
                folderAppSize = 130,
                folderIconPlate = false,
                folderDimBeside = FolderBehindBeside(drawer = 0, drawerWas = 35),
                folderBlurBeside = FolderBehindBeside(drawer = 60, homeWas = 45),
                folderAnimation = FolderAnimation.UNFOLD,
                badgePops = true,
                folderLooks = mapOf(
                    "g1" to FolderLook(
                        open = FolderOpen.WINDOW, showName = false,
                        iconApps = FolderArrangement(FolderPreviewStyle.GRID_NESTED), iconAppSize = 125,
                        iconPlate = true
                    )
                )
            ).encode(),
            drawerPaddingH = 16,
            drawerPaddingV = 10,
            drawerPaddingBottom = 24,
            drawerTabGap = 6,
            drawerPullSearch = com.jwlei.nebula.ui.DrawerPullSearch.INDEX,
            drawerSwipeIndicator = true,
            drawerSwipeHaptic = false,
            drawerScrubberColor = "#FF00FF00",
            drawerActionButtons = "DATE,SETTINGS",
            drawerMatchDesktop = true
        ),
        folders = FolderPrefs(
            folderMode = FolderMode.IMMERSIVE,
            folderDim = 100,
            folderScroll = FolderScroll.HORIZONTAL,
            folderLabelAt = com.jwlei.nebula.ui.FolderLabelAt.RIGHT,
            folderPreviewStyle = FolderPreviewStyle.CAROUSEL,
            folderIconShape = "CIRCLE",
            folderIconOutline = true,
            folderMatchWindowColor = true,
            folderBadges = true,
            folderPrioritizeFirst = true,
            folderIconScale = 1.3f,
            folderMatchDesktop = true,
            folderShowName = false
        ),
        colors = ColorPrefs(
            paletteSource = PaletteSourceMode.WALLPAPER,
            paletteSeed = "#336699",
            styleConfig = """{"surfaces":{"DRAWER":{"alpha":0.8}}}""",
            themeScheduleStart = 1200,
            themeScheduleEnd = 360
        ),
        search = SearchPrefs(
            searchWeb = false,
            searchWebProvider = WebProvider.DUCKDUCKGO,
            searchContacts = true,
            searchShortcuts = false,
            searchFolders = false,
            searchWindowMode = SearchWindowMode.WINDOW,
            searchAppsOneRow = true,
            searchContactCards = true,
            searchCards = false,
            searchCalculator = false,
            searchHiddenApps = true,
            searchHiddenBadge = false,
            searchHistory = false,
            searchRecentApps = false,
            searchPrivateKeyboard = true,
            searchWindowHint = false,
            searchBarConfig = """{"desktop":{"placement":"DOCK_ABOVE","chips":["VOICE","DATE"]},"windowAnimation":"BAR",
                "drawer":{"indexPlace":"BAR_BESIDE_END"},
                "providers":[{"name":"Books","template":"https://example.org/?q=%s","enabled":false}]}"""
        ),
        menu = MenuPrefs(
            popupNotifications = false,
            popupCardBg = true,
            popupGroupShortcuts = true,
            lockedLook = com.jwlei.nebula.ui.LockedLook.BOTH,
            padlockPlace = com.jwlei.nebula.ui.PadlockPlace.CENTER,
            popupStyle = PopupMenuStyle.PILLS,
            popupItemsHome = "PLAY_STORE,CLOSE_APP",
            popupItemsDrawer = "NONE"
        ),
        screen = ScreenPrefs(
            disableAnimations = true,
            animationSpeed = AnimationSpeed.FAST,
            launchAnimation = LaunchAnimation.SLIDE_UP,
            hideStatusBar = true,
            darkStatusIcons = StatusBarIcons.LIGHT,
            navBarButtons = NavBarButtons.DARK,
            transparentNav = false,
            homeOrientation = "LANDSCAPE"
        ),
        feed = FeedPrefs(
            feedBarButtons = "VOICE",
            feedEnabled = true,
            feedEdgeSwipe = false,
            feedShowSearch = false,
            feedShowMedia = false,
            feedShowCalendar = true,
            feedShowContacts = true
        ),
        labs = LabsPrefs(
            labsShowComponent = true,
            labsExportPng = true,
            labsBigGrid = true
        ),
        app = AppPrefs(
            lockButtonsOnTop = false,
            oneLock = true,
            holdToReset = true
        )
    )

    // A pinned app shortcut with its own Edit: hidden label and a picked
    // icon ride along with its own picture.
    private val editedShortcut = LauncherItem(
        id = "pinned",
        itemType = ItemType.SHORTCUT,
        container = ContainerType.FOLDER,
        folderId = "folder",
        label = "Call Mum",
        packageName = "com.d",
        className = "com.d.Main",
        shortcutId = "contact-7",
        iconBase64 = "BBBB",
        shortcutEdit = AppOverride(
            hideLabel = true, iconShape = "CIRCLE", iconPackPackage = "com.pack", iconDrawableName = "phone",
            iconVariant = "THEMED"
        )
    )

    // F2: a folder with settings of its own besides its opening.
    private val ownFolderLook = FolderLook(
        open = FolderOpen.STATIC, grow = FolderGrow.TOP, paddingH = 6, iconScale = 1.2f,
        labelStyle = com.jwlei.nebula.ui.LabelOverride(size = 14),
        scroll = com.jwlei.nebula.ui.FolderScroll.VERTICAL, nameAt = HeaderAt.TOP_END,
        style = com.jwlei.nebula.ui.theme.SurfaceStyle(cornerRadii = List(4) { 8f }),
        iconApps = FolderArrangement.FIRST_LARGER, iconAppSize = 85, iconPlate = false
    )

    private fun sampleModel() = LauncherModel(
        version = CURRENT_MODEL_VERSION,
        items = listOf(
            LauncherItem(
                id = "app",
                itemType = ItemType.APP,
                page = 1,
                cellX = 2,
                cellY = 3,
                label = "App",
                packageName = "com.a",
                className = "com.a.Main",
                userSerial = 10L,
                swipeAction = "com.b/com.b.Main",
                swipeLabel = "B",
                swipeActionDown = "com.c/com.c.Main",
                swipeLabelDown = "C"
            ),
            LauncherItem(
                id = "folder",
                itemType = ItemType.FOLDER,
                page = 1,
                cellX = 0,
                cellY = 0,
                label = "Games",
                swipeToOpen = true, folderLook = ownFolderLook, tileBackground = true, tileStyle = ownFolderLook.style
            ),
            LauncherItem(
                id = "widget",
                itemType = ItemType.WIDGET,
                spanX = 2,
                spanY = 2,
                appWidgetId = 42,
                widgetProvider = "com.w/com.w.Provider",
                widgetPadding = 12, unitsX = 4, unitsY = 6, widgetPrecision = 8
            ),
            // A launcher-action item and an activity item exercise the new
            // intentUri/iconBase64 fields through the backup round-trip.
            LauncherItem(
                id = "action",
                itemType = ItemType.SHORTCUT,
                page = 0,
                cellX = 0,
                cellY = 0,
                label = "Open drawer",
                intentUri = "nebula://action/OPEN_DRAWER"
            ),
            LauncherItem(
                id = "activity",
                itemType = ItemType.SHORTCUT,
                page = 0,
                cellX = 1,
                cellY = 0,
                label = "Some activity",
                intentUri = "intent:#Intent;component=com.x/.Act;end",
                iconBase64 = "AAAA"
            )
        ) + editedShortcut,
        pageCount = 3,
        defaultPage = 1
    )

    @Test
    fun backupPayloadRoundTripsEveryField() {
        val payload = BackupPayload(
            exportedAtEpochMs = 1_722_000_000_000,
            model = sampleModel(),
            prefs = nonDefaultPrefs(),
            workProfiles = setOf(10L)
        )
        val decoded = json.decodeFromString<BackupPayload>(json.encodeToString(BackupPayload.serializer(), payload))
        assertEquals(payload, decoded)
    }

    // Nebula: settings-before-groups.json is the settings of a backup made
    // before LauncherPrefs had groups, none of them at its default. They must
    // all arrive, and a backup made now must hold them in the same way.
    @Test
    fun aBackupFromBeforeTheGroupsRestoresAndIsWrittenTheSame() {
        val raw = checkNotNull(javaClass.getResource("/settings-before-groups.json")).readText()
        val old = Json.parseToJsonElement(raw).jsonObject
        val retired = RetiredPrefs.keys.map(RetiredPrefs::fieldOf).toSet()
        assertEquals("gone without RetiredPrefs", emptySet<String>(), old.keys - PrefFields.all.toSet() - retired)
        val kept = old.filterKeys { it !in retired }

        val restored = json.decodeFromString(LauncherPrefs.serializer(), raw)
        val written = Json.parseToJsonElement(json.encodeToString(LauncherPrefs.serializer(), restored)).jsonObject
        assertEquals("side by side, in no group", PrefFields.all.toSet(), written.keys)
        assertEquals(kept, written.filterKeys { it in kept })

        val stored = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, restored) }
        Pref.all.filter { it.field in kept }.forEach { spec ->
            val inBackup = old.getValue(spec.field)
            val value = checkNotNull(stored[spec.key]) { "${spec.field} wasn't written" }
            val expected = if (value is Set<*>) {
                inBackup.jsonArray.map { it.jsonPrimitive.content }.toSet()
            } else {
                inBackup.jsonPrimitive.content
            }
            assertEquals(spec.field, expected, if (value is Set<*>) value else value.toString())
        }
    }

    // Nebula: a drawer opening this build doesn't know reads as the default,
    // as None does in a build from before it.
    @Test
    fun aDrawerOpeningFromANewerBuildReadsAsTheDefault() {
        fun opening(name: String) = json.decodeFromString<BackupPayload>(
            """{"version":1,"exportedAtEpochMs":1,"model":{"version":5,"items":[],"pageCount":1,"defaultPage":0},
             "prefs":{"drawerTransition":"$name"}}"""
        ).prefs.drawer.drawerTransition

        for (known in DrawerTransition.entries) assertEquals(known, opening(known.name))
        assertEquals(DrawerTransition.SLIDE_UP, opening("SPIN"))
    }

    // Nebula: a backup with Blink, an app animation since removed, restores as
    // System default, the settings beside it as they were, and stays so in
    // the next backup.
    @Test
    fun aBackupWithBlinkRestoresAsSystemDefault() {
        val before = BackupPayload(exportedAtEpochMs = 1, model = sampleModel(), prefs = nonDefaultPrefs())
        val raw = json.encodeToString(BackupPayload.serializer(), before)
        val old = raw.replace("\"launchAnimation\":\"SLIDE_UP\"", "\"launchAnimation\":\"BLINK\"")
        assertNotEquals(raw, old)

        val restored = json.decodeFromString<BackupPayload>(old)
        assertEquals(nonDefaultPrefs().withScreen { copy(launchAnimation = LaunchAnimation.SYSTEM) }, restored.prefs)
        val again = json.encodeToString(BackupPayload.serializer(), restored)
        assertEquals(restored, json.decodeFromString<BackupPayload>(again))
    }

    // Nebula: over a Folders page that shows three rows (nonDefaultPrefs), a
    // folder that follows it, one with a number and one with Auto stay apart,
    // at home and in the drawer.
    @Test
    fun aFoldersAutoOverThePagesNumberSurvivesABackup() {
        val looks = mapOf(
            "follows" to FolderLook(paddingH = 6),
            "number" to FolderLook(columns = 4, rows = 5),
            "auto" to FolderLook(columns = FolderLook.AUTO).withRows(FolderLook.AUTO)
        )
        val prefs = DrawerExtras.with(
            nonDefaultPrefs().withFolders { copy(folderColumns = 3) }
        ) { copy(folderLooks = looks) }
        val items = looks.map { (id, look) -> LauncherItem(id = id, itemType = ItemType.FOLDER, folderLook = look) }
        val payload = BackupPayload(
            exportedAtEpochMs = 1, model = sampleModel().copy(items = items), prefs = prefs
        )
        val decoded = json.decodeFromString<BackupPayload>(json.encodeToString(BackupPayload.serializer(), payload))

        val home = decoded.model.items.associate { it.id to it.folderLook }
        for (kept in listOf(home, DrawerExtras.of(decoded.prefs).folderLooks)) {
            fun opens(id: String) = FolderLooks.opening(decoded.prefs, kept.getValue(id)).rows
            fun columns(id: String) = FolderLooks.prefs(decoded.prefs, kept.getValue(id)).folders.folderColumns
            assertEquals(listOf(3, 5, null), looks.keys.map(::opens))
            assertEquals(listOf(3, 4, FolderLook.AUTO), looks.keys.map(::columns))
            assertEquals(listOf(null, 5, FolderLook.AUTO), looks.keys.map { kept.getValue(it)?.rowsSet })
        }
    }

    // A backup written before this session's fields existed must still decode:
    // omitted prefs fall back to their defaults and omitted item fields to null,
    // so an older export imports without loss or crash.
    @Test
    fun backupOmittingNewFieldsDecodesToDefaults() {
        val raw = """
            {"version":1,"exportedAtEpochMs":1,
             "model":{"version":5,"items":[
               {"id":"a","itemType":"APP","label":"A","packageName":"p","className":"c"}
             ],"pageCount":1,"defaultPage":0},
             "prefs":{"gridRows":5,"gridCols":4,"popupNotifications":false}}
        """.trimIndent()
        val decoded = json.decodeFromString<BackupPayload>(raw)
        // New item fields default to null.
        val item = decoded.model.items.single()
        assertEquals(null, item.intentUri)
        assertEquals(null, item.iconBase64)
        assertEquals(false, decoded.prefs.menu.popupNotifications)
        // New prefs fall back to their declared defaults.
        assertEquals(false, decoded.prefs.icons.themedIcons)
        assertEquals(true, decoded.prefs.folders.folderBadges)
        assertEquals(LockMethod.ACCESSIBILITY, decoded.prefs.gestures.lockMethod)
        assertEquals(com.jwlei.nebula.ui.AnimationSpeed.RELAXED, decoded.prefs.screen.animationSpeed)
        assertEquals(0, decoded.prefs.dock.dockPaddingH)
        assertEquals(0, decoded.prefs.drawer.drawerPaddingH)
        assertEquals(0, decoded.prefs.drawer.drawerPaddingV)
        assertEquals(-1, decoded.prefs.drawer.drawerPaddingBottom)
        // Not "no work profiles", which would leave them where they are.
        assertEquals(null, decoded.workProfiles)
    }

    // Nebula: a saved theme from a newer build (a surface this one doesn't
    // know) is left out; the layout and settings around it still restore.
    @Test
    fun aThemeThisBuildCantReadDoesntSinkTheBackup() {
        val raw = """
            {"version":1,"exportedAtEpochMs":1,
             "model":{"version":5,"items":[],"pageCount":1,"defaultPage":0},
             "prefs":{"gridRows":6},
             "themes":[
               {"nebulaTheme":1,"name":"Dusk"},
               {"nebulaTheme":1,"name":"Future","style":{"surfaces":{"HOLOGRAM":{}}}},
               {"nebulaTheme":99,"name":"Later"}
             ]}
        """.trimIndent()
        val decoded = json.decodeFromString<BackupPayload>(raw)
        assertEquals(6, decoded.prefs.home.gridRows)
        assertEquals(listOf("Dusk"), decoded.themes.map { it.name })
    }

    // The top row's own order was retired (#164): a backup or store that
    // still holds it reads as if it weren't there, and the sort button
    // keeps the choice stored with it.
    @Test
    fun theRetiredTopRowOrderIsIgnored() {
        val raw = """
            {"version":1,"exportedAtEpochMs":1,
             "model":{"version":5,"items":[],"pageCount":1,"defaultPage":0},
             "prefs":{"drawerTopRowSort":"INSTALL_DATE","drawerSortButtons":true}}
        """.trimIndent()
        assertEquals(true, json.decodeFromString<BackupPayload>(raw).prefs.drawer.drawerSortButtons)

        val store = mutablePreferencesOf(
            androidx.datastore.preferences.core.stringPreferencesKey("drawer_top_row_sort") to "ALPHA",
            Pref.drawerSortButtons.key to true
        )
        assertEquals(true, LauncherPreferences.decode(store).drawer.drawerSortButtons)
        assertEquals(false, LauncherPreferences.decode(mutablePreferencesOf()).drawer.drawerSortButtons)
    }

    @Test
    fun writeAllPersistsOneKeyPerPrefsField() {
        val target = mutablePreferencesOf()
        LauncherPreferences.writeAll(target, nonDefaultPrefs())

        val fieldCount = PrefFields.all.size
        assertEquals(
            "writeAll must persist exactly one key per LauncherPrefs field; " +
                "a new pref was probably added without a writeAll line",
            fieldCount,
            target.asMap().size
        )
    }

    // A grid set with Labs' Big grid size options on has to come back from
    // a backup or preset as it was: clamped to the normal limits, its items
    // would sit off the grid.
    @Test
    fun writeAllKeepsBigGridSizes() {
        val target = mutablePreferencesOf()
        LauncherPreferences.writeAll(
            target,
            nonDefaultPrefs()
                .withHome { copy(gridRows = GridLimits.DESKTOP_BIG, gridCols = 16) }
                .withDock { copy(dockCount = GridLimits.DOCK_WIDE) }
                .withDrawer {
                    copy(drawerColumns = GridLimits.DRAWER_COLUMNS_WIDE, drawerRows = GridLimits.DRAWER_ROWS_BIG)
                }
                .withFolders { copy(folderColumns = GridLimits.FOLDER_COLUMNS_BIG) }
        )
        assertEquals(GridLimits.DESKTOP_BIG, target[Pref.gridRows.key])
        assertEquals(16, target[Pref.gridCols.key])
        assertEquals(GridLimits.DOCK_WIDE, target[Pref.dockCount.key])
        assertEquals(GridLimits.DRAWER_COLUMNS_WIDE, target[Pref.drawerColumns.key])
        assertEquals(GridLimits.DRAWER_ROWS_BIG, target[Pref.drawerRows.key])
        assertEquals(GridLimits.FOLDER_COLUMNS_BIG, target[Pref.folderColumns.key])
    }

    @Test
    fun writeAllPersistsTheValuesItWasGiven() {
        val target = mutablePreferencesOf()
        val prefs = nonDefaultPrefs()
        LauncherPreferences.writeAll(target, prefs)

        assertEquals(7, target[Pref.gridRows.key])
        assertEquals(6, target[Pref.gridCols.key])
        assertEquals(4, target[Pref.dockCount.key])
        assertEquals(1.25f, target[Pref.iconScale.key])
        assertEquals(false, target[Pref.showLabels.key])
        assertEquals("REVERSE", target[Pref.wallpaperScrollMode.key])
        assertEquals("com.example.iconpack", target[Pref.iconPack.key])
        assertEquals("CUBE", target[Pref.scrollEffect.key])
        assertEquals("HEXAGON", target[Pref.iconShape.key])
        assertEquals(true, target[Pref.subgrid.key])
        assertEquals(true, target[Pref.badges.key])
        assertEquals("DYNAMIC", target[Pref.badgeStyle.key])
        assertEquals(prefs.privacy.hiddenApps, target[Pref.hiddenApps.key])
        assertEquals(prefs.gestures.gestureBindings, target[Pref.gestureBindings.key])
        assertEquals(prefs.drawer.drawerGroups, target[Pref.drawerGroups.key])
    }

    @Test
    fun aWidgetKeepsItsIdOnlyWhileItIsStillBoundToItsProvider() {
        val model = LauncherModel(
            items = listOf(
                LauncherItem(id = "live", itemType = ItemType.WIDGET, appWidgetId = 7, widgetProvider = "a/.B"),
                LauncherItem(id = "stale", itemType = ItemType.WIDGET, appWidgetId = 8, widgetProvider = "a/.C")
            ),
            feedCards = listOf(
                com.jwlei.nebula.feed.FeedCard(id = "card", appWidgetId = 9, widgetProvider = "a/.D")
            )
        )
        val cleared = RestoredWidgets.withStaleCleared(model) { id, provider -> id == 7 && provider == "a/.B" }
        assertEquals(7, cleared.items[0].appWidgetId)
        assertEquals(null, cleared.items[1].appWidgetId)
        assertEquals("a/.C", cleared.items[1].widgetProvider)
        assertEquals(null, cleared.feedCards[0].appWidgetId)
        assertEquals("a/.D", cleared.feedCards[0].widgetProvider)
        assertEquals(2, RestoredWidgets.needingRebind(cleared))
    }

    @Test
    fun widgetsFollowTheIdsAndroidsOwnRestoreReBound() {
        val model = LauncherModel(
            items = listOf(
                LauncherItem(id = "moved", itemType = ItemType.WIDGET, appWidgetId = 7, widgetProvider = "a/.B"),
                LauncherItem(id = "notInMap", itemType = ItemType.WIDGET, appWidgetId = 8, widgetProvider = "a/.C"),
                LauncherItem(id = "otherProvider", itemType = ItemType.WIDGET, appWidgetId = 9, widgetProvider = "a/.D")
            ),
            feedCards = listOf(
                com.jwlei.nebula.feed.FeedCard(id = "card", appWidgetId = 10, widgetProvider = "a/.E")
            )
        )
        val map = mapOf(7 to 70, 9 to 90, 10 to 100)
        // 90 came back bound to something else: that item keeps its dead id
        // and its placeholder rather than showing a stranger's widget.
        val remapped = RestoredWidgets.withRemappedIds(model, map) { id, provider ->
            (id == 70 && provider == "a/.B") || (id == 100 && provider == "a/.E")
        }
        assertEquals(70, remapped.items[0].appWidgetId)
        assertEquals(8, remapped.items[1].appWidgetId)
        assertEquals(9, remapped.items[2].appWidgetId)
        assertEquals(100, remapped.feedCards[0].appWidgetId)
        assertEquals(model, RestoredWidgets.withRemappedIds(model, emptyMap()) { _, _ -> true })
    }
}
