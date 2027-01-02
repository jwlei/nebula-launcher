package com.jwlei.nebula.ui

import android.app.Application
import android.appwidget.AppWidgetHostView
import com.jwlei.nebula.ui.theme.AccentTheme
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jwlei.nebula.AppGraph
import com.jwlei.nebula.R
import com.jwlei.nebula.appGraph
import com.jwlei.nebula.data.ShortcutMenu
import com.jwlei.nebula.data.placeKeeper
import com.jwlei.nebula.data.imports.withPacks
import com.jwlei.nebula.data.AutoBackupName
import com.jwlei.nebula.data.AllList
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.AppCatalog
import com.jwlei.nebula.data.AppItemEdits
import com.jwlei.nebula.data.AppChange
import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.CustomIcons
import com.jwlei.nebula.data.CustomShapeSpec
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupEdit
import com.jwlei.nebula.data.DrawerGroupOrder
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.DrawerTarget
import com.jwlei.nebula.data.FolderCopy
import com.jwlei.nebula.data.FolderFromDrawer
import com.jwlei.nebula.data.FolderMove
import com.jwlei.nebula.data.DrawerPlaces
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.HiddenLabels
import com.jwlei.nebula.data.IconPack
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.ItemChange
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LabelOrder
import com.jwlei.nebula.data.LargeIcons
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.NewApps
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.PausedApps
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.PrefSpec
import com.jwlei.nebula.data.PrivateSpace
import com.jwlei.nebula.data.TabFolders
import com.jwlei.nebula.data.UndoHome
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.imports.BackupFiles
import com.jwlei.nebula.data.imports.LayoutConverter
import com.jwlei.nebula.data.imports.PickedBackup
import com.jwlei.nebula.data.packages
import com.jwlei.nebula.data.withFolderBack
import com.jwlei.nebula.data.withoutPackages
import com.jwlei.nebula.data.appWithoutEntry
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.HomePlace
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.StyleGestures
import com.jwlei.nebula.onboarding.DefaultLayoutBuilder
import com.jwlei.nebula.ui.ScrollEffect
import com.jwlei.nebula.runLogged
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class LauncherViewModel(
    application: Application,
    private val repository: LauncherRepository,
    private val preferences: LauncherPreferences,
    private val catalog: AppCatalog,
    // Nebula: the home screen's own, whose settings give way to the
    // launcher mode's (HomeScreens.onHome). Settings shows them as set.
    private val home: Boolean = false
) : AndroidViewModel(application) {

    // Each activity keeps its own view model, but all of them share the
    // app's one repository, preferences and catalog (and so its one icon
    // cache): see AppGraph.
    class Factory(private val graph: AppGraph, private val home: Boolean = false) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LauncherViewModel(graph.application, graph.repository, graph.preferences, graph.catalog, home) as T
    }

    private val appsFlow = MutableStateFlow(emptyList<LaunchableApp>())
    private val privateSpaceFlow = MutableStateFlow<PrivateSpace?>(null)
    private val pausedAppsFlow = MutableStateFlow(PausedApps())
    private val currentPageFlow = MutableStateFlow(0)
    // Above init: the startup scan reads it from a background thread that can
    // get there before the constructor reaches a later line.
    private val appListCache by lazy { com.jwlei.nebula.data.AppListCache(getApplication()) }
    // Nebula: and so does a rescan: which reports of a package are worth one, and
    // the packages updated since the last.
    private val rescans = PackageRescans(home) { serial, name -> catalog.stamps.of(serial, name) }
    private val updatedPackages = java.util.concurrent.atomic.AtomicReference(emptySet<String>())
    // Launch counts for most-used sort; device-local, collected eagerly.
    private var launchCounts: Map<String, Int> = emptyMap()
    private var recentLaunches: List<String> = emptyList()
    // Bumped whenever either of those moves. Launches stay out of state (each
    // would re-render every screen), so the rows that list them - the
    // drawer's frequent row, the feed's - watch this to catch up while open.
    private val launches = MutableStateFlow(0)
    val launchGeneration: StateFlow<Int> = launches

    // Bumped when the icon pack changes so the workspace redraws cached icons.
    private val iconGeneration = MutableStateFlow(0)

    // Nebula: when the screen last came in sight; a new app's dot may be past
    // its time then.
    private val shownAt = MutableStateFlow(0L)

    // Nebula: and the apps whose icons alone changed: an update or an Edit had
    // every home page, the dock and the drawer built again.
    private val iconChanges = MutableStateFlow(IconChanges())

    // Rescan requests. The Boolean is "run it now": an icon-config change is
    // one the user is waiting to see, while package callbacks can wait for
    // their burst to settle. Only the newest pending ask is kept
    // (DROP_OLDEST), which is what coalesces a burst; replay = 1 so an ask
    // made before the collector below has subscribed still lands.
    private val refreshRequests = MutableSharedFlow<Boolean>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    // What state holds until the first real one: not loaded, but with the
    // settings as the process last read them rather than the defaults. A
    // screen that took the default accent color from here drew itself, then
    // found the real one and started over - on every cold start, and every
    // time Settings opened.
    private val placeholderState = LauncherUiState(prefs = onScreen(preferences.latest ?: LauncherPrefs()))

    // screen: the one whose layout the model shows, whose own grid and dock
    // the home screen then draws (ScreenLayouts.onScreen).
    private fun onScreen(prefs: LauncherPrefs, screen: String = ""): LauncherPrefs = if (home) {
        com.jwlei.nebula.modes.ScreenLayouts.onScreen(
            com.jwlei.nebula.modes.HomeScreens.onHome(prefs), screen
        )
    } else {
        prefs
    }

    // Nebula: with the shortcuts in the drawer's list (DrawerShortcuts). Off
    // the main thread: the system is asked about an app that isn't listed.
    private val listedAppsFlow = combine(
        appsFlow,
        preferences.flow.map { com.jwlei.nebula.data.DrawerExtras.of(it).shortcuts }.distinctUntilChanged()
    ) { apps, shortcuts ->
        com.jwlei.nebula.data.DrawerShortcuts.listed(apps, shortcuts) {
            catalog.appWithoutEntry(getApplication(), it.packageName, it.userSerial)
        }
    }.flowOn(Dispatchers.Default)

    val state = combine(
        repository.modelFlow,
        preferences.flow,
        combine(listedAppsFlow, privateSpaceFlow, pausedAppsFlow, ::Triple),
        currentPageFlow,
        combine(
            iconGeneration, iconChanges,
            combine(preferences.newAppsFlow, preferences.unopenedFlow(shownAt), ::Pair), ::Triple
        )
    ) { model, prefs, (apps, privateSpace, pausedApps), page, (generation, changes, new) ->
        LauncherUiState(
            model = model,
            prefs = onScreen(prefs, model.screen),
            apps = apps,
            privateSpace = privateSpace,
            pausedApps = pausedApps,
            currentPage = page,
            iconGeneration = generation,
            iconChanges = changes,
            newApps = new.first,
            unopened = new.second,
            loaded = true,
            // 0 means the icon configuration has not been applied yet, so
            // nothing has been warmed; see the startup scan in init.
            iconsReady = generation > 0
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, placeholderState)

    // A setting's write: off the main thread, fire and forget. Every plain
    // setter below is one of these.
    // A write that fails (a full disk) is noted, not a crash on every tap.
    // Nebula: and one asked for as the screen closes is still made (#760), so
    // nothing here waits for the screen itself (state), which has stopped.
    private fun persist(block: suspend () -> Unit) {
        viewModelScope.launchToEnd { com.jwlei.nebula.runLogged("save to the settings store") { block() } }
    }

    // Any one setting: viewModel.set(Pref.gridRows, 7). The settings that
    // need more than their own key written keep a function of their own.
    fun <T : Any> set(spec: PrefSpec<T>, value: T) = persist { preferences.set(spec, value) }

    // Nebula: editDrawerExtras (DrawerExtrasEdits), which every caller uses.
    internal fun changeDrawerExtras(change: (DrawerExtras) -> DrawerExtras) =
        persist { preferences.updateDrawerExtras(change) }

    // Nebula: the dock's rows that always show, and the rows it expands to
    // (DockRows). Where the grid gets other rows its icons keep their page,
    // row and column (DockRows.regrid) rather than flowing onto the new rows.
    // Every screen's dock is regridded with that screen's own columns, read
    // from the stored prefs rather than the shown screen's. Nothing is done
    // to a widget the new rows or fold leave less room: it is drawn as tall
    // as fits and keeps its stored height (DockSpans.shown).
    // Expandable dock's switch changes the grid's rows too, and Dock rows
    // may take the expanded size with it (DockExpandable.rowsWrites). Turned
    // off, what is in the upper rows keeps its place there (DockParked).
    fun setDockRows(rows: Int) = reshapeDock { com.jwlei.nebula.data.DockExpandable.rowsWrites(it, rows) }

    fun setDockExpandable(on: Boolean) = reshapeDock { com.jwlei.nebula.data.DockExpandable.expandableWrites(it, on) }

    fun setDockExpandedRows(rows: Int) = reshapeDock { listOf(PrefWrite(Pref.dockExpandedRows, rows)) }

    private fun reshapeDock(writesFor: (LauncherPrefs) -> List<PrefWrite<*>>) = persist {
        val prefs = preferences.snapshot()
        val writes = writesFor(prefs)
        val next = com.jwlei.nebula.data.LauncherPreferences.applied(prefs, writes)
        val countOf = { screen: String ->
            com.jwlei.nebula.modes.ScreenLayouts.onScreen(prefs, screen).dock.dockCount
        }
        val from = com.jwlei.nebula.data.DockRows.rows(prefs)
        if (prefs.dock.dockExpandable && !next.dock.dockExpandable) {
            repository.parkDockAboveFold(countOf, com.jwlei.nebula.data.DockSpans.Grid.of(prefs))
        } else {
            repository.regridDock(countOf, from, com.jwlei.nebula.data.DockSpans.Grid.of(next))
        }
        preferences.setAll(writes)
    }

    // OK commits both orientations together.
    fun setDrawerGrid(rows: Int, columns: Int, rowsLand: Int, columnsLand: Int) = persist {
        preferences.setAll(
            listOf(
                PrefWrite(Pref.drawerRows, rows),
                PrefWrite(Pref.drawerColumns, columns),
                PrefWrite(Pref.drawerRowsLand, rowsLand),
                PrefWrite(Pref.drawerColumnsLand, columnsLand)
            )
        )
    }

    // Several settings in one write (the first run's looks). With replant,
    // the planted first-run layout is built again for the grid they set; not
    // once the first run is done, as a restored backup marks it.
    fun setAll(writes: List<com.jwlei.nebula.data.PrefWrite<*>>, replant: Boolean = false) = persist {
        if (replant && !preferences.onboardingDone()) replantFor(writes) else preferences.setAll(writes)
    }

    // Nebula: one grid change at a time, as the planting is
    // (seedDefaultLayout): of two quick taps, the first's layout could land
    // last, under the second's grid. And only over the layout still as planted
    // (PlantedLayout, read from the store, so also after the app was killed):
    // a first run opened again keeps what was arranged since.
    private val replanting = kotlinx.coroutines.sync.Mutex()

    private suspend fun replantFor(writes: List<com.jwlei.nebula.data.PrefWrite<*>>) {
        replanting.withLock {
            val before = preferences.snapshot()
            preferences.setAll(writes)
            val after = preferences.snapshot()
            val current = repository.modelFlow.first().items
            val planted = withContext(Dispatchers.Default) {
                com.jwlei.nebula.onboarding.PlantedLayout.isPlantedForEither(current) { tablet ->
                    DefaultLayoutBuilder.buildItems(getApplication(), catalog, before, tablet)
                }
            }
            if (planted) {
                repository.replantDefaultLayout(current, withContext(Dispatchers.Default) { defaultItems(after) })
            }
        }
    }

    private fun defaultItems(prefs: LauncherPrefs): List<LauncherItem> =
        DefaultLayoutBuilder.buildItems(getApplication(), catalog, prefs)

    private var appliedIconPack: String? = null
    private var appliedIconShape: IconShape? = null
    private var appliedIconShapeCustom: String? = null
    private var appliedReshape: com.jwlei.nebula.data.ReshapeLegacy? = null
    private var appliedSizeNormalize: Boolean? = null
    private var appliedShadow: Boolean? = null
    private var appliedGlass: com.jwlei.nebula.data.PaneGlass? = null
    // Themed-icon colors depend on the whole palette, so track a signature.
    private var appliedThemedSig: String? = null
    private var appliedNight: Boolean? = null
    @Volatile private var drawnLook: com.jwlei.nebula.ui.theme.IconLook? = null
    // One look refresh at a time, so one change redraws once however many
    // signals bring it.
    private val lookRefresh = kotlinx.coroutines.sync.Mutex()
    // Set while the session's snapshot is written and once it is in; a
    // failed write clears it, and the tries are counted.
    private var autoBackupWritten = false
    private var autoBackupTries = 0
    private var shortcutsRepinned = false

    // Whether each of the two icon-configuration collectors has applied its
    // first emission. The startup scan waits for both: a warm that runs
    // before applyIconPack / applyIconShape / applyOverrides is thrown away
    // by their evictAll, and the workspace would draw the stock icons it
    // produced only to replace them a moment later.
    @Volatile private var prefsApplied = false
    @Volatile private var overridesApplied = false
    private val configApplied = CompletableDeferred<Unit>()
    // Held so onCleared can remove exactly this view model's listener from
    // the shared catalog.
    private val appChangeListener: (AppChange) -> Unit
    // The most cells the shorter side of a home screen icon has, and how
    // many are larger than a cell. Above the init that starts the settings'
    // collector, which reads it from another thread before a property
    // declared further down has its value.
    @Volatile
    private var largest = LargeIcons.Largest(1, 0)

    init {
        // The one place the app list is enumerated. A single collector makes
        // the scans single-file and ordered: before this, every package
        // callback launched its own coroutine, so a Play Store batch ran a
        // full enumeration per app and an older scan finishing last could
        // overwrite a newer list.
        viewModelScope.launch(Dispatchers.Default) {
            refreshRequests.collect { immediate ->
                // Package changes arrive in bursts, so let the burst settle
                // and enumerate once over the result. Deliberately a plain
                // delay rather than Flow.debounce: debounce is still
                // @FlowPreview in coroutines 1.8.1 and this codebase opts in
                // to nothing. It also starves the rescan while a long burst
                // keeps arriving, where this scans every COALESCE_MS.
                if (!immediate) delay(REFRESH_COALESCE_MS)
                doRefresh()
            }
        }
        // The icon configuration's two collectors and the startup scan they
        // release run off the main thread from the start. On a cold start the
        // main thread is busy building the activity and its first frames for
        // most of a second; a collector resumed there waited all of it before
        // the first-frame warm could even begin, so the home screen came up
        // empty and its icons arrived late (#463: home after the system had
        // killed the launcher behind a video app). Off it, the warm runs while
        // the activity is built.
        viewModelScope.launch(Dispatchers.Default) {
            // Under the look lock: refreshThemedIcons applies the look too,
            // from the main thread.
            preferences.flow.collect { prefs -> lookRefresh.withLock {
                WorkspaceGeometry.allowWidgetOverlap = prefs.widgets.widgetOverlap
                WorkspaceGeometry.allowPlacementOverlap = prefs.home.overlapWhenPlacing
                val packChanged = prefs.icons.iconPack != appliedIconPack
                val shapeChanged = prefs.icons.iconShape != appliedIconShape ||
                    prefs.icons.iconShapeCustom != appliedIconShapeCustom
                val reshape = com.jwlei.nebula.data.ReshapeLegacy.fromPrefs(prefs)
                val normalizeChanged = reshape != appliedReshape
                val sizeNormalizeChanged = prefs.icons.iconNormalization != appliedSizeNormalize
                val shadowChanged = prefs.icons.iconShadow != appliedShadow
                val iconGlass = com.jwlei.nebula.data.GlassPrefs.icons(prefs)
                val glassChanged = iconGlass != appliedGlass
                val themedSig = themedIconSignature(prefs)
                val themedChanged = themedSig != appliedThemedSig
                val resolution = iconResolution(prefs)
                val resolutionChanged = resolution != appliedResolution
                val largeResolution = largeIconResolution(prefs, resolution)
                val largeResolutionChanged = largeResolution != appliedLargeResolution
                val night = isNightMode(prefs)
                val nightChanged = night != appliedNight
                val changes = listOf(
                    packChanged, shapeChanged, normalizeChanged, sizeNormalizeChanged, shadowChanged,
                    glassChanged, themedChanged, resolutionChanged, largeResolutionChanged, nightChanged
                )
                if (changes.none { it }) return@collect
                appliedResolution = resolution
                appliedLargeResolution = largeResolution
                appliedIconPack = prefs.icons.iconPack
                appliedIconShape = prefs.icons.iconShape
                appliedIconShapeCustom = prefs.icons.iconShapeCustom
                appliedReshape = reshape
                appliedSizeNormalize = prefs.icons.iconNormalization
                appliedShadow = prefs.icons.iconShadow
                appliedGlass = iconGlass
                appliedThemedSig = themedSig
                appliedNight = night
                // A themed-color change that dropped no icon (Themed icons
                // off) has nothing to redraw.
                val redraw = withContext(Dispatchers.Default) {
                    // Before the pack: a pack loads in the mode and palette
                    // it is set to.
                    val lookChanged = applyLook(prefs)
                    if (packChanged) catalog.applyIconPack(prefs.icons.iconPack)
                    if (shapeChanged) {
                        catalog.applyIconShape(
                            prefs.icons.iconShape,
                            CustomShapeSpec.decode(prefs.icons.iconShapeCustom)
                        )
                    }
                    if (normalizeChanged || sizeNormalizeChanged) {
                        catalog.applyReshapeLegacy(reshape, prefs.icons.iconNormalization)
                    }
                    if (shadowChanged) catalog.applyIconShadow(prefs.icons.iconShadow)
                    if (glassChanged) {
                        catalog.applyIconGlass(iconGlass)
                    }
                    if (resolutionChanged) catalog.applyIconResolution(resolution)
                    if (largeResolutionChanged) catalog.applyLargeIconResolution(largeResolution)
                    lookChanged || packChanged || shapeChanged || normalizeChanged ||
                        sizeNormalizeChanged || shadowChanged ||
                        glassChanged || resolutionChanged || largeResolutionChanged
                }
                // The first emission is the startup configuration: it applies
                // it and stops there, leaving the enumeration, the warm and
                // the single generation bump to the startup scan. Only a
                // LATER change rescans and redraws on its own - and the user
                // is watching for that one, so it skips the coalescing wait.
                val firstConfig = !prefsApplied
                prefsApplied = true
                signalConfigAppliedIfReady()
                if (!firstConfig && redraw) {
                    // What the home screen shows draws before it rebinds, so
                    // it changes at once rather than icon by icon; the rest
                    // follows in the refresh's warm (#288).
                    warmHomeFirst()
                    requestRefresh(immediate = true)
                    iconGeneration.update { it + 1 }
                }
            } }
        }
        // Both flows re-emit on every store write; only a real move counts.
        viewModelScope.launch {
            preferences.launchCountsFlow.distinctUntilChanged().collect {
                launchCounts = it
                launches.value += 1
            }
        }
        viewModelScope.launch {
            // Redraw all icons (Icons and labels), asked for from whichever activity:
            // the first value is only where the store stands.
            preferences.iconCacheClearsFlow.drop(1).collect {
                withContext(Dispatchers.Default) { catalog.clearIconCache() }
                requestRefresh(immediate = true)
                iconGeneration.value += 1
            }
        }
        viewModelScope.launch {
            // Nebula: the labels' own font file (OwnFontPicker): what shows is
            // drawn again, from the icons there are.
            preferences.labelFontChangesFlow.drop(1).collect { iconGeneration.value += 1 }
        }
        viewModelScope.launch {
            preferences.recentLaunchesFlow.distinctUntilChanged().collect {
                recentLaunches = it
                launches.value += 1
            }
        }
        // Smart folders are on by default, so the category folders are made
        // automatically; the toggle and the install hook regenerate them, so
        // this first pass only covers a store that has none yet.
        viewModelScope.launch {
            val ready = state.first { it.loaded && it.apps.isNotEmpty() }
            persist {
                if (ready.prefs.drawer.smartFolders && drawerGroups().none { it.smart }) regenerateSmartFolders()
                translateSmartFolders()
            }
        }
        viewModelScope.launch(Dispatchers.Default) { followLargestIcon() }
        viewModelScope.launch(Dispatchers.Default) {
            var edits = emptyMap<String, AppOverride>()
            repository.modelFlow.map { it.appOverrides }.distinctUntilChanged().collect { overrides ->
                catalog.applyOverrides(overrides)
                val edited = BadgeDiff.changedValues(edits, overrides)
                edits = overrides
                // As above: the first emission only settles the overrides.
                val firstConfig = !overridesApplied
                overridesApplied = true
                signalConfigAppliedIfReady()
                if (!firstConfig) {
                    catalog.warmIcons(edited.mapNotNull(com.jwlei.nebula.data.AppIconSource::appOf))
                    iconChanges.update { it + packagesOf(edited) }
                }
            }
        }
        appChangeListener = { change ->
            // Only the enumeration is coalesced. Everything below stays
            // immediate: an uninstall has to clear its items now, and a new
            // install's auto-add and smart-folder placement both run their
            // own fresh lookups rather than waiting on appsFlow.
            // Nebula: an update only where it changed something (PackageRescans).
            if (change !is AppChange.Updated) requestRefresh(immediate = false)
            SearchMarks.forget()
            when (change) {
                is AppChange.Removed -> {
                    viewModelScope.launch(Dispatchers.Default) { catalog.invalidatePackages(listOf(change.packageName)) }
                    persist { repository.removeItemsForPackage(change.packageName, change.userSerial) }
                    // Nebula: and out of the drawer dock, whose cell would stay blank.
                    dropFromDrawerDock(change.packageName, change.userSerial)
                    dropFromTopRow(change.packageName, change.userSerial)
                    dropDrawerShortcuts(change.packageName, change.userSerial)
                    persist { preferences.forgetNewApps(change.packageName, change.userSerial) }
                }
                is AppChange.Added -> {
                    maybeAutoAddToHome(change.packageName, change.userSerial)
                    // New installs slot into their smart folder while enabled.
                    if (state.value.prefs.drawer.smartFolders) {
                        persist { regenerateSmartFolders() }
                    }
                    // It may be the icon pack set, or one an icon was picked
                    // from, which a restored backup names before it is there.
                    redrawIconsOf(listOf(change.packageName), added = true)
                    // Nebula: a restored shortcut of it had nothing to pin yet.
                    shortcutsRepinned = false
                }
                is AppChange.Updated -> viewModelScope.launch(Dispatchers.Default) {
                    rescans.updated(change.userSerial, change.packageNames)?.let { redrawIconsOf(it) }
                }
                // Only how its icons look: the rescan above finds it.
                AppChange.Suspension -> Unit
                // Nebula: the rescan above gives up the place kept for it.
                com.jwlei.nebula.data.InstallStopped -> Unit
            }
        }
        catalog.registerAppChangeListener(appChangeListener)
        // Startup: one enumeration and one warm, run once both icon-config
        // collectors have applied their first emission. This is the only
        // thing that moves the generation off 0, so it is also what lets the
        // workspace bind at all.
        viewModelScope.launch(Dispatchers.Default) {
            configApplied.await()
            runStartupScan()
        }
        // Safety valve for a warm that takes too long (a big icon pack, a
        // large work profile): let the workspace draw anyway.
        //
        // It waits for the configuration first, deliberately. A main-thread
        // icon render takes AppCatalog's renderLock, and applyIconPack holds
        // that lock for the whole appfilter parse - so flipping early during
        // a slow pack would park the main thread on the lock rather than
        // produce an earlier frame. The second wait is the last resort: if
        // the configuration never arrives at all, a workspace drawn with
        // stock icons still beats one that never draws.
        viewModelScope.launch {
            delay(STARTUP_VALVE_MS)
            withTimeoutOrNull(STARTUP_VALVE_GIVE_UP_MS) { configApplied.await() }
            iconGeneration.compareAndSet(0, 1)
        }
    }

    private fun signalConfigAppliedIfReady() {
        if (prefsApplied && overridesApplied) configApplied.complete(Unit)
    }

    // The icons the first frame actually draws: the dock, the default page,
    // and the members of any folder on either - a folder's icon is drawn from
    // its members, so they are first-frame work too.
    //
    // Built straight from the model, exactly as the workspace builds them
    // (LauncherActivity.viewForItem turns each item into its own
    // LaunchableApp), so warming these needs no app-list enumeration.
    private fun firstFrameApps(model: com.jwlei.nebula.data.LauncherModel): List<LaunchableApp> {
        val front = model.items.filter {
            it.container == ContainerType.DOCK ||
                (it.container == ContainerType.WORKSPACE && it.page == model.defaultPage)
        }
        // Those inside folders inside them too: a nested folder's preview
        // draws its own members (#369).
        val members = front.filter { it.itemType == ItemType.FOLDER }
            .flatMap { com.jwlei.nebula.data.NestedFolders.contents(model.items, it.id) }
        return (front + members).mapNotNull { item ->
            val pkg = item.packageName ?: return@mapNotNull null
            val cls = item.className ?: return@mapNotNull null
            LaunchableApp(pkg, cls, item.label, item.userSerial)
        }
    }

    // The home screen's front icons, drawn ahead of a redraw's rebind.
    private suspend fun warmHomeFirst() {
        catalog.warmIcons(firstFrameApps(repository.modelFlow.first()))
    }

    // Every app the home screen shows, on any page, in the dock or in their
    // folders, the front ones first: a redraw warms them before the drawer.
    private fun homeApps(model: com.jwlei.nebula.data.LauncherModel): List<LaunchableApp> {
        val rest = model.items.filter {
            it.itemType == ItemType.APP &&
                (it.container == ContainerType.WORKSPACE || it.container == ContainerType.FOLDER)
        }.mapNotNull { item ->
            val pkg = item.packageName ?: return@mapNotNull null
            val cls = item.className ?: return@mapNotNull null
            LaunchableApp(pkg, cls, item.label, item.userSerial)
        }
        return (firstFrameApps(model) + rest).distinctBy { "${it.userSerial}/${it.packageName}/${it.className}" }
    }

    // The single enumeration the first frame waits for. What the first frame
    // shows is warmed BEFORE the workspace is allowed to bind, so those binds
    // are cache hits; the rest of the drawer warms behind the drawn frame.
    private suspend fun runStartupScan() {
        // What the first frame shows, warmed first and on its own. The full
        // enumeration below is the drawer's, and the workspace must not wait
        // on it: it costs ~350-750 ms on a 58-app device, and the home screen
        // needs a handful of icons it can already name from the model.
        catalog.warmIcons(firstFrameApps(repository.modelFlow.first()))
        iconGeneration.compareAndSet(0, 1)

        // The list as the last run left it, so a drawer opened now has its
        // apps while they are listed afresh: with a few hundred apps that
        // takes seconds, and the drawer was empty until it was done.
        if (appsFlow.value.isEmpty()) appsFlow.value = appListCache.load()

        // Behind the drawn frame: the list the drawer needs, and every other
        // icon. The first-frame icons are cache hits here.
        val apps = scanApps()
        val followed = followApps(apps)
        privateSpaceFlow.value = catalog.privateSpace()
        pausedAppsFlow.value = catalog.pausedApps()
        appsFlow.value = apps
        if (followed) appListCache.save(apps)
        runLogged("remove uninstalled apps") { pruneUninstalled(apps) }
        runLogged("place new apps") { preferences.placeNewApps(apps) }
        catalog.warmIcons(apps)
    }

    // Nebula: the list a failed followApps started from.
    @Volatile private var unfollowed: List<LaunchableApp>? = null

    // Nebula: the layout following apps that changed since the last scan. A
    // write that fails (a full disk) is noted, not a crash at every start. The
    // list it started from is kept, and stays the saved one, so the next scan
    // or start follows the same changes.
    private suspend fun followApps(apps: List<LaunchableApp>): Boolean {
        val before = unfollowed ?: appsFlow.value
        val followed = runLogged("follow changed apps") {
            repository.followApps(before, apps, ::mainActivityOf)
        }.isSuccess
        unfollowed = if (followed) null else before
        return followed
    }

    // An app's own launcher activity, the first the system lists for it.
    private fun mainActivityOf(packageName: String, userSerial: Long): String? =
        catalog.mainActivityFor(packageName, userSerial)?.className

    // Catching up on uninstalls the launcher missed (its process was gone
    // when the app went): an item whose app is no longer installed goes, as
    // it does on onPackageRemoved. Only apps the scan didn't list are asked
    // about, and isUninstalled keeps anything that may come back. Nebula: so
    // does an install under way, asked for before what is installed. An app of
    // a work profile that was removed goes too, while Nebula ran
    // (removedProfiles) or before it started (keepsPlace, as for a restore): a
    // paused or locked profile is still the phone's, and keeps its apps.
    private suspend fun pruneUninstalled(apps: List<LaunchableApp>) {
        val listed = apps.mapTo(HashSet()) { "${it.userSerial}/${it.packageName}" }
        // Nebula: every home screen's items, not only the shown one's: the
        // removal below reaches the waiting screens and styles too.
        val placed = com.jwlei.nebula.modes.LauncherModes.itemsOf(repository.modelFlow.first()).asSequence()
            .filter { it.itemType == ItemType.APP || it.itemType == ItemType.SHORTCUT }
            .mapNotNull { item -> item.packageName?.let { it to item.userSerial } }
        // Nebula: and the drawer dock's, whose cell would stay blank.
        // And the top row's pins and its Don't suggest list (TopRowPins).
        val extras = com.jwlei.nebula.data.DrawerExtras.of(preferences.snapshot())
        val docked = extras.dock.packages() + extras.topRow.packages() +
            extras.shortcuts.map { it.packageName to it.userSerial }
        val unlisted = (placed + docked)
            .distinct()
            .filter { (pkg, serial) -> "$serial/$pkg" !in listed }
            .toList()
        if (unlisted.isEmpty()) return
        val pending = com.jwlei.nebula.data.PendingInstalls.now(getApplication())
        val gone = unlisted.filterNot { (pkg, serial) ->
            pending.keeps(pkg, serial) { p, s -> s !in removedProfiles && catalog.keepsPlace(p, s) }
        }
        gone.forEach { (pkg, serial) -> repository.removeItemsForPackage(pkg, serial) }
        if (gone.any { it in docked }) {
            preferences.updateDrawerExtras {
                it.copy(
                    dock = it.dock.withoutPackages(gone),
                    topRow = it.topRow.withoutPackages(gone),
                    shortcuts = it.shortcuts.filterNot { one -> (one.packageName to one.userSerial) in gone }
                )
            }
        }
    }

    // Auto-add: an app newly installed in the launcher's own profile lands
    // on the first page with a free cell, or a new last page, when the pref
    // is on.
    private fun maybeAutoAddToHome(packageName: String, userSerial: Long) {
        if (userSerial != catalog.ownSerial) return
        viewModelScope.launch(Dispatchers.Default) {
            // Nebula: the grid of the screen whose layout shows (a foldable's
            // inner screen with its own): the main grid refitted every icon
            // on it, for good.
            val prefs = com.jwlei.nebula.modes.ScreenLayouts.onScreen(
                preferences.flow.first(), repository.modelFlow.first().screen
            )
            if (!prefs.home.autoAddApps) return@launch
            // Nebula: nor a private or hidden app installed again.
            val app = catalog.mainActivityFor(packageName, userSerial)
                ?.takeIf { com.jwlei.nebula.data.AutoAdd.mayShow(prefs, hiddenKey(it)) } ?: return@launch
            repository.autoAddApp(app, prefs.home.gridCols, prefs.home.gridRows)
        }
    }

    // The private space locking or unlocking, work apps pausing or turning
    // back on, or either profile coming or going: their apps show or vanish
    // with it.
    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            noteRemovedProfile(intent)
            requestRefresh(immediate = true)
        }
    }

    // Nebula: the profiles the phone said it removed, by serial number, which
    // no later one gets again. As it says so it still knows them for a moment,
    // and the rescan that follows took their apps for paused ones.
    private val removedProfiles = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()

    private fun noteRemovedProfile(intent: Intent) {
        // A private space's own word for it, which only Android 15 sends.
        val removed = intent.action == Intent.ACTION_MANAGED_PROFILE_REMOVED ||
            (
                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM &&
                    intent.action == Intent.ACTION_PROFILE_REMOVED
                )
        if (!removed) return
        val user = androidx.core.content.IntentCompat.getParcelableExtra(
            intent, Intent.EXTRA_USER, android.os.UserHandle::class.java
        ) ?: return
        removedProfiles += catalog.serialFor(user)
    }

    init {
        registerProfileReceiver()
        // A retired setting still has something to settle in the store.
        persist { repository.retireFolderSortAz() }
    }

    private fun registerProfileReceiver() {
        val filter = IntentFilter().apply {
            // The work profile's own broadcasts: Android 15's profile ones
            // below only come with private space support, which not every
            // phone has. Both arriving coalesce into one rescan or two.
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            // There is no private space before Android 15.
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_PROFILE_ADDED)
                addAction(Intent.ACTION_PROFILE_REMOVED)
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(
            getApplication(), profileReceiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    fun privateSpace(): PrivateSpace? = state.value.privateSpace

    fun setPrivateSpaceLocked(locked: Boolean) = viewModelScope.launch(Dispatchers.Default) {
        catalog.setPrivateSpaceLocked(locked)
        // The broadcast follows; this covers a refused request too.
        requestRefresh(immediate = true)
    }

    fun isPrivateSerial(userSerial: Long): Boolean = state.value.privateSpace?.userSerial == userSerial

    // Work apps paused: the Work tab shows a card that turns them back on
    // in their place.
    fun workPaused(): Boolean = state.value.pausedWorkProfiles.isNotEmpty()

    fun setWorkPaused(paused: Boolean) = viewModelScope.launch(Dispatchers.Default) {
        catalog.setWorkPaused(paused)
        // The broadcast follows; this covers a refused request too.
        requestRefresh(immediate = true)
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(profileReceiver) }
        catalog.unregisterAppChangeListener(appChangeListener)
        super.onCleared()
    }

    fun appCatalog(): AppCatalog = catalog

    fun setCurrentPage(page: Int) {
        currentPageFlow.value = page
    }

    // Ask for a rescan; the collector in init decides when it runs.
    private fun requestRefresh(immediate: Boolean) {
        if (rescans.mayScan()) refreshRequests.tryEmit(immediate)
    }

    // Nebula: the screen comes in sight or leaves it: what the phone reported
    // of its apps meanwhile is caught up on then, in one scan.
    fun onShown(shown: Boolean) {
        if (shown) shownAt.value = System.currentTimeMillis()
        val waited = rescans.shown(shown) ?: return
        if (waited.scan) requestRefresh(immediate = false)
        viewModelScope.launch(Dispatchers.Default) { rescans.redraws(waited)?.let { redrawIconsOf(it) } }
    }

    private fun scanApps(): List<LaunchableApp> =
        catalog.listLaunchableApps { stamps -> rescans.scanned(stamps)?.let { redrawIconsOf(it) } }

    // The enumeration itself. Only ever called from the single collector, so
    // two scans can never be in flight at once and a slow one can't finish
    // last and overwrite a newer list.
    private suspend fun doRefresh() {
        val stale = iconsStale
        iconsStale = false
        val updated = updatedPackages.getAndSet(emptySet())
        val apps = scanApps()
        val followed = followApps(apps)
        privateSpaceFlow.value = catalog.privateSpace()
        pausedAppsFlow.value = catalog.pausedApps()
        appsFlow.value = apps
        if (followed) appListCache.save(apps)
        runLogged("remove uninstalled apps") { pruneUninstalled(apps) }
        runLogged("place new apps") { preferences.placeNewApps(apps) }
        // Pre-warm off the main thread so binds become cache hits; the
        // render lock keeps this safe alongside main-thread misses. The home
        // screen's icons first, after a redraw (#288); all hits otherwise.
        catalog.warmIcons(homeApps(repository.modelFlow.first()) + apps)
        if (stale) iconGeneration.value += 1 else if (updated.isNotEmpty()) iconChanges.update { it + updated }
    }

    // An app was updated since the last scan: its icon may have changed.
    // Nebula: iconsStale for one that others wear (its pack is in use), else
    // the packages whose icons are to be drawn again (updatedPackages).
    @Volatile private var iconsStale = false

    // The screens draw an updated app's new icon once the rescan has it:
    // nothing else about the app changed, so no signature would have moved.
    // The old icons (and the old pack, if it is the one in use) go first, so
    // the rescan's redraw always follows them.
    // Nebula: added: just installed, or come back: a restored backup may have
    // named it before, as a pack, an icon's source or a widget's app.
    private fun redrawIconsOf(packageNames: List<String>, added: Boolean = false) {
        viewModelScope.launch(Dispatchers.Default) {
            catalog.invalidatePackages(packageNames)
            val packRead = catalog.onPackagesUpdated(packageNames)
            if (added || packRead || wornElsewhere(packageNames)) {
                iconsStale = true
            } else {
                val edits = repository.modelFlow.first().appOverrides
                val wearers = packageNames.flatMap { com.jwlei.nebula.data.AppIconSource.wearers(edits, it) }
                updatedPackages.updateAndGet { it + packageNames + packagesOf(wearers) }
            }
            requestRefresh(immediate = false)
        }
    }

    // Nebula: whether more than the apps themselves shows their icons; taken to
    // be so where the phone names none.
    private suspend fun wornElsewhere(packageNames: List<String>): Boolean {
        val items = repository.modelFlow.first().items
        val groups = drawerGroups()
        val all = com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).allTab
        return packageNames.isEmpty() ||
            packageNames.any { com.jwlei.nebula.data.AppIconSource.isWornIn(items, groups, all, it) }
    }

    // Of apps' "userSerial/pkg/cls" keys.
    private fun packagesOf(keys: Collection<String>): Set<String> =
        keys.mapNotNullTo(HashSet()) { com.jwlei.nebula.data.AppIconSource.appOf(it)?.packageName }

    fun workspaceItems(page: Int): List<LauncherItem> {
        return state.value.model.items.filter { it.container == ContainerType.WORKSPACE && it.page == page }
    }

    fun dockItems(): List<LauncherItem> {
        return state.value.model.items.filter { it.container == ContainerType.DOCK }.sortedBy { it.rank }
    }

    private var appliedResolution = 0f
    private var appliedLargeResolution = 0f

    // The largest icon size any surface draws at, rounded up to a fifth so a
    // size slider's drag re-renders at a few steps rather than every tick.
    // A Large icon's copy is rendered on its own (largeIconResolution); one
    // on the home screen used to raise every icon to it, so the cache held a
    // fifth as many.
    fun iconResolution(prefs: com.jwlei.nebula.data.LauncherPrefs): Float {
        val scales = listOf(
            prefs.icons.iconScale,
            if (prefs.dock.dockMatchDesktop) prefs.icons.iconScale else prefs.dock.dockIconScale,
            if (prefs.drawer.drawerMatchDesktop) prefs.icons.iconScale else prefs.drawer.drawerIconScale,
            if (prefs.folders.folderMatchDesktop) prefs.icons.iconScale else prefs.folders.folderIconScale
        )
        val largest = scales.maxOrNull()?.coerceIn(1f, MAX_ICON_RESOLUTION) ?: 1f
        return kotlin.math.ceil(largest * 5f - 0.001f) / 5f
    }

    // A Large icon fills its block, as wide as the largest on the home screen
    // is on this grid, rounded up to a fifth as iconResolution is.
    fun largeIconResolution(prefs: com.jwlei.nebula.data.LauncherPrefs, normal: Float): Float {
        val screenDp = getApplication<Application>().resources.configuration.smallestScreenWidthDp
        val blockDp = screenDp / prefs.home.gridCols.coerceAtLeast(1).toFloat() * largest.side.coerceAtLeast(2)
        val density = getApplication<Application>().resources.displayMetrics.density
        val large = LargeIcons.Sharpness.resolution(
            blockDp * density, ICON_BASE_DP * density, largest.count,
            LargeIcons.Sharpness.budgetBytes(catalog.iconCacheKb)
        )
        return maxOf(normal, kotlin.math.ceil(large * 5f - 0.001f) / 5f)
    }

    // A resize can need the large copies sharper than they were drawn.
    private suspend fun followLargestIcon() =
        repository.modelFlow.map(LargeIcons::largest).distinctUntilChanged().collect { now ->
            lookRefresh.withLock {
                largest = now
                // Before the first settings are in, they apply it themselves.
                if (!prefsApplied) return@withLock
                val prefs = state.value.prefs
                val next = largeIconResolution(prefs, iconResolution(prefs))
                if (next == appliedLargeResolution) return@withLock
                appliedLargeResolution = next
                catalog.applyLargeIconResolution(next)
                iconGeneration.update { it + 1 }
            }
        }

    // Called as the launcher's activity is created: a Display size change
    // recreates it (the view model survives), and icons rendered for the
    // old density are drawn again.
    fun onDisplayDensity(densityDpi: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            if (catalog.applyDensity(densityDpi)) {
                requestRefresh(immediate = true)
                iconGeneration.value += 1
            }
        }
    }

    // The language the app list was last made in, as the launcher was created.
    private var language: String? = null

    // Called as onDisplayDensity is, for a language change, the phone's or
    // Nebula's own: apps are listed again under their names in it, and
    // the smart folders take theirs.
    fun onLanguage(tags: String) {
        val changed = language != null && language != tags
        language = tags
        if (!changed) return
        requestRefresh(immediate = true)
        persist { translateSmartFolders() }
    }

    // Signature over everything themed-icon colors depend on, so a palette or
    // theme change re-tints monochrome icons even though no icon-shape pref moved.
    private fun themedIconSignature(prefs: com.jwlei.nebula.data.LauncherPrefs): String {
        val night = isNightMode(prefs)
        return "${prefs.icons.themedIcons}|${prefs.icons.themedIconsAutogen}|" +
            "${prefs.colors.paletteSource}|${prefs.colors.paletteSeed}|" +
            "${AccentTheme.accentKey(prefs)}|${prefs.colors.themeMode}|$night|${prefs.icons.themedIconLook}"
    }

    // The launcher's own dark or light, Schedule's and Auto's windows
    // included, not the system's.
    private fun isNightMode(prefs: com.jwlei.nebula.data.LauncherPrefs): Boolean =
        com.jwlei.nebula.ui.theme.ThemeEngine.isNight(getApplication(), prefs)

    // The launcher can turn dark or light, or the palette change, with no
    // pref changing: the system's dark mode, Schedule's and Auto's
    // boundaries, the system's colors, the wallpaper. Judged by the colors
    // themselves, so a signal that changed none of them redraws nothing.
    fun refreshThemedIcons() {
        if (!prefsApplied) return
        viewModelScope.launch {
            lookRefresh.withLock {
                if (refreshLook(state.value.prefs)) iconGeneration.value += 1 else return@launch
            }
            // Nothing else warms after a theme flip: the drawer drew its
            // icons one by one as it was opened.
            withContext(Dispatchers.Default) {
                catalog.warmIcons(homeApps(repository.modelFlow.first()) + appsFlow.value)
            }
        }
    }

    private suspend fun refreshLook(prefs: com.jwlei.nebula.data.LauncherPrefs): Boolean {
        appliedThemedSig = themedIconSignature(prefs)
        appliedNight = isNightMode(prefs)
        return withContext(Dispatchers.Default) {
            applyLook(prefs).also { if (it) warmHomeFirst() }
        }
    }

    // Gives the catalog the mode, palette and themed colors as they now are
    // (a day/night icon pack swaps halves too, #288). True when the icons on
    // screen are out of date.
    private fun applyLook(prefs: com.jwlei.nebula.data.LauncherPrefs): Boolean {
        val look = iconLook(prefs)
        val packEvicted = catalog.applyNight(isNightMode(prefs), look.systemColors)
        val themedEvicted = catalog.applyThemedIcons(
            prefs.icons.themedIcons,
            com.jwlei.nebula.data.ThemedTint(look.plate, look.glyph, look.bare),
            prefs.icons.themedIconsAutogen
        )
        val outdated = look.outdates(drawnLook, iconPack = prefs.icons.iconPack.isNotBlank())
        drawnLook = look
        return packEvicted || themedEvicted || outdated
    }

    private fun iconLook(prefs: com.jwlei.nebula.data.LauncherPrefs): com.jwlei.nebula.ui.theme.IconLook {
        val worn = com.jwlei.nebula.data.ThemedIconLook.of(prefs)
        val (plate, glyph) = themedIconColors(prefs, worn)
        return com.jwlei.nebula.ui.theme.IconLook(
            plate, glyph, com.jwlei.nebula.ui.theme.SystemColors.key(getApplication()), bare = !worn.plate,
            themed = prefs.icons.themedIcons, autogen = prefs.icons.themedIconsAutogen
        )
    }

    // Android's themed-icon colors from the palette (ThemedColors): a tonal
    // plate with a contrasting tinted glyph, flipped for dark mode.
    // Nebula: the palette is the one the icons' own look names (the theme's
    // unless it says otherwise), or none for its fixed white and black.
    private fun themedIconColors(
        prefs: com.jwlei.nebula.data.LauncherPrefs,
        worn: com.jwlei.nebula.data.ThemedIconLook
    ): Pair<Int, Int> {
        worn.fixed()?.let { return it }
        val theme = prefs.colors.paletteSource to prefs.colors.paletteSeed
        val (mode, seed) = worn.palette(theme.first, theme.second) ?: theme
        val app = getApplication<Application>()
        val night = isNightMode(prefs)
        val palette = com.jwlei.nebula.ui.theme.PaletteFactory.resolve(
            com.jwlei.nebula.ui.theme.ThemedColors.inMode(app, night), mode, seed
        )
        val themed = com.jwlei.nebula.ui.theme.ThemedColors
        return themed.plate(night).of(palette) to themed.glyph(night).of(palette)
    }

    fun folderMembers(folderId: String): List<LauncherItem> {
        return state.value.model.items.filter { it.container == ContainerType.FOLDER && it.folderId == folderId }.sortedBy { it.rank }
    }

    // Everything inside a folder, the folders inside it and theirs (#369).
    fun folderContents(folderId: String): List<LauncherItem> =
        com.jwlei.nebula.data.NestedFolders.contents(state.value.model.items, folderId)

    // The apps and shortcuts inside a folder at any depth: what its badge sums.
    fun folderLeaves(folderId: String): List<LauncherItem> =
        com.jwlei.nebula.data.NestedFolders.leaves(state.value.model.items, folderId)

    // The app a swipe-to-open folder's tap launches: the first one its window
    // shows.
    fun folderFirstMember(folderId: String): LauncherItem? = folderMembers(folderId).firstOrNull()

    fun setFolderSwipeToOpen(folderId: String, on: Boolean) = persist { repository.setFolderSwipeToOpen(folderId, on) }

    // What overlaps a placed item from below and above on its page.
    fun stacking(item: LauncherItem): WorkspaceGeometry.Stacking {
        val current = state.value
        // Nebula: or in the dock's cells (DockLayers).
        if (item.container == com.jwlei.nebula.data.ContainerType.DOCK) {
            val grid = com.jwlei.nebula.data.DockSpans.Grid.of(current.prefs)
            return com.jwlei.nebula.data.DockLayers.stacking(current.model, item.id, grid)
        }
        return WorkspaceGeometry.stacking(current.model, item, current.prefs.home.gridCols, current.prefs.home.gridRows)
    }

    fun restackItem(itemId: String, toFront: Boolean) = persist { repository.restackItem(itemId, toFront) }

    // Nebula: the plate under an icon or a folder of more than one cell.
    fun setTileBackground(itemId: String, on: Boolean, style: com.jwlei.nebula.ui.theme.SurfaceStyle?) =
        persist { repository.setTileBackground(itemId, on, style) }

    // Nebula: a widget's own margins; null goes back to the Widgets surface's.
    fun setWidgetMargins(itemId: String, room: com.jwlei.nebula.data.OwnRoom?) =
        persist { repository.setWidgetMargins(itemId, room) }

    // Nebula: null goes back to 100 %.
    fun setWidgetScale(itemId: String, percent: Int?) = persist { repository.setWidgetScale(itemId, percent) }

    fun setWidgetPrecision(itemId: String, level: Int?) = persist { repository.setWidgetPrecision(itemId, level) }

    fun setStackStyle(itemId: String, style: com.jwlei.nebula.data.StackStyle) =
        persist { repository.setStackStyle(itemId, style) }

    fun addAppToWorkspace(
        app: LaunchableApp,
        page: Int,
        cellX: Int,
        cellY: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.addAppToWorkspace(
                app, page, cellX, cellY, prefs.home.gridCols, prefs.home.gridRows,
                workspaceX, workspaceY, displace, mergeFolders, mergeTargetId
            )
        }
    }

    fun addShortcutToWorkspace(
        app: LaunchableApp,
        shortcutId: String,
        label: String,
        page: Int,
        cellX: Int,
        cellY: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        iconBase64: String? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.addShortcutToWorkspace(
                app, shortcutId, label, page, cellX, cellY, prefs.home.gridCols, prefs.home.gridRows,
                workspaceX, workspaceY, iconBase64, displace, mergeFolders, mergeTargetId
            )
        }
    }

    fun addShortcutToDock(
        app: LaunchableApp,
        shortcutId: String,
        label: String,
        iconBase64: String?,
        rank: Int,
        preferredPage: Int = 0
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.addShortcutToDock(
                app, shortcutId, label, iconBase64, rank, prefs.home.gridCols, prefs.home.gridRows, preferredPage
            )
        }
    }

    // A drawer folder's copy on the home screen or in the dock: the apps
    // given, and the folders inside it with theirs (FolderFromDrawer).
    private fun folderCopy(group: DrawerGroup, apps: List<LaunchableApp>): List<FolderCopy> =
        FolderFromDrawer.contents(group) {
            drawerFolderContents(it, if (it.id == group.id) apps else drawerFolderApps(it))
        }

    fun addFolderToWorkspace(
        group: DrawerGroup,
        apps: List<LaunchableApp>,
        page: Int,
        cellX: Int,
        cellY: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) {
        val prefs = state.value.prefs
        val contents = folderCopy(group, apps)
        viewModelScope.launch {
            repository.addFolderToWorkspace(
                group, contents, page, cellX, cellY, prefs.home.gridCols, prefs.home.gridRows, workspaceX, workspaceY,
                displace
            )
        }
    }

    fun addFolderToDock(group: DrawerGroup, apps: List<LaunchableApp>, rank: Int, preferredPage: Int = 0) {
        val prefs = state.value.prefs
        val contents = folderCopy(group, apps)
        viewModelScope.launch {
            repository.addFolderToDock(group, contents, rank, prefs.home.gridCols, prefs.home.gridRows, preferredPage)
        }
    }

    fun addIntentItemToWorkspace(
        intentUri: String,
        label: String,
        iconBase64: String?,
        page: Int,
        cellX: Int,
        cellY: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.addIntentItemToWorkspace(
                intentUri, label, iconBase64, page, cellX, cellY,
                prefs.home.gridCols, prefs.home.gridRows, workspaceX, workspaceY, displace
            )
        }
    }

    fun addAppToDock(app: LaunchableApp, rank: Int, preferredPage: Int = 0) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.addAppToDock(app, rank, prefs.home.gridCols, prefs.home.gridRows, preferredPage)
        }
    }

    // A placed widget onto `rect` (in cells, half ones included).
    fun moveWidget(
        itemId: String,
        page: Int,
        rect: WorkspaceGeometry.CellRect,
        displace: List<WorkspaceGeometry.ReorderMove>
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.moveWidget(itemId, page, rect, prefs.home.gridCols, prefs.home.gridRows, displace)
        }
    }

    fun moveItemToWorkspace(
        itemId: String,
        page: Int,
        cellX: Int,
        cellY: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.moveItemToWorkspace(
                itemId, page, cellX, cellY, prefs.home.gridCols, prefs.home.gridRows,
                workspaceX, workspaceY, displace, mergeFolders, mergeTargetId
            )
        }
    }

    fun moveItemToDock(itemId: String, rank: Int, trade: Boolean = false) {
        val grid = com.jwlei.nebula.data.DockSpans.Grid.of(state.value.prefs)
        persist { repository.moveItemToDock(itemId, rank, grid, trade) }
    }

    // Nebula: a widget in the dock (DockSpans): dropped there from a page or
    // from another dock cell, added from the picker, and resized in cells.
    fun moveWidgetToDock(itemId: String, hit: Int) {
        val prefs = state.value.prefs
        val grid = com.jwlei.nebula.data.DockSpans.Grid.of(prefs)
        persist { repository.moveWidgetToDock(itemId, hit, grid, prefs.home.gridCols to prefs.home.gridRows) }
    }

    fun addWidgetToDock(widget: LauncherItem, hit: Int, onRefused: () -> Unit) {
        val grid = com.jwlei.nebula.data.DockSpans.Grid.of(state.value.prefs)
        viewModelScope.launch { if (!repository.addWidgetToDock(widget, hit, grid)) onRefused() }
    }

    fun placeDockWidget(
        itemId: String,
        cells: com.jwlei.nebula.data.DockSpans.Cells,
        start: com.jwlei.nebula.data.DockSpans.DragStart
    ) {
        val grid = com.jwlei.nebula.data.DockSpans.Grid.of(state.value.prefs)
        persist { repository.placeDockWidget(itemId, cells, grid, start) }
    }

    fun resizeDockWidget(itemId: String, spanX: Int, spanY: Int, done: (Boolean) -> Unit = {}) {
        val grid = com.jwlei.nebula.data.DockSpans.Grid.of(state.value.prefs)
        viewModelScope.launch { done(repository.resizeDockWidget(itemId, spanX, spanY, grid)) }
    }

    fun mergeIntoDock(item: LauncherItem, rank: Int) = persist { repository.mergeIntoDock(item, rank) }

    fun moveIntoFolder(itemId: String, folderId: String) = persist { repository.moveItemIntoFolder(itemId, folderId) }

    // onApplied hears what it did once it is saved, for its Undo.
    fun applyFolderChecklist(
        folderId: String,
        added: List<LaunchableApp>,
        removedIds: Set<String>,
        onApplied: (ItemChange) -> Unit
    ) = persist { repository.applyFolderChecklist(folderId, added, removedIds)?.let(onApplied) }

    fun undoChange(change: ItemChange) = undoChanges(listOf(change))

    fun undoChanges(changes: List<ItemChange>) =
        persist { repository.undoChanges(changes.map { it to undoHome(it.home) }) }

    // Nebula: the home screen an Undo puts things back on, which need not be
    // the one that shows by then, with that one's own grid.
    private suspend fun undoHome(home: HomePlace) = UndoHome.of(preferences.snapshot(), home)

    fun removeItem(itemId: String) = persist { repository.removeItem(itemId) }

    // Nebula: onRemoved hears what went, by home screen, once it is saved,
    // for its Undo (undoChanges); nothing when nothing could be.
    fun removePrivateCopies(key: String, onRemoved: (List<ItemChange>) -> Unit) =
        persist {
            val removed = repository.removePrivateCopies(key)
            if (viewModelScope.isActive) onRemoved(removed)
        }

    fun addFolderAround(itemId: String, name: String, others: List<LaunchableApp>) =
        persist { repository.addFolderAround(itemId, name, others) }

    fun renameFolder(folderId: String, name: String) = persist { repository.renameFolder(folderId, name) }

    fun sortFolder(folderId: String) = persist { repository.sortFolder(folderId) }

    // Nebula: the order it had, on the home screen it was sorted on.
    fun undoFolderSort(folderId: String, orderedIds: List<String>, home: HomePlace) =
        persist { repository.undoFolderSort(folderId, orderedIds, undoHome(home)) }

    fun reorderFolder(folderId: String, orderedIds: List<String>) =
        persist { repository.reorderFolder(folderId, orderedIds) }

    fun addWidget(
        page: Int,
        cellX: Int,
        cellY: Int,
        appWidgetId: Int,
        provider: String,
        label: String,
        spanX: Int,
        spanY: Int,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        userSerial: Long = 0L,
        stackStyle: com.jwlei.nebula.data.StackStyle? = null
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.addWidget(
                page, cellX, cellY, prefs.home.gridCols, prefs.home.gridRows, appWidgetId, provider, label, spanX,
                spanY, displace, userSerial, stackStyle
            )
        }
    }

    // Every host id something still points at, from the one list of holders
    // (data/WidgetIdSources). The orphan sweep deletes whatever this leaves
    // out, and it is null while the layout can't be read: then nobody knows.
    suspend fun persistedWidgetIds(): Set<Int>? {
        if (!repository.modelReadable()) return null
        return com.jwlei.nebula.data.WidgetIdSources.referenced(
            repository.modelFlow.first(), preferences.snapshot()
        )
    }

    // The widgets Android's own restore re-bound under fresh ids: the layout
    // and the search bar's replaced widget follow the map, and come up live
    // with the settings their apps kept. False while the layout can't be
    // read - the map then waits for a later start instead of being dropped.
    suspend fun adoptRestoredWidgetIds(oldToNew: Map<Int, Int>): Boolean {
        // Nebula: a widget whose app is still to be installed is taken over too.
        val manager = android.appwidget.AppWidgetManager.getInstance(getApplication())
        val held = com.jwlei.nebula.widget.NebulaWidgetHost(
            getApplication(), com.jwlei.nebula.widget.NebulaWidgetHost.HOST_ID
        ).appWidgetIds.toSet()
        val bound = com.jwlei.nebula.data.RestoredWidgets.takenOver(held) {
            manager.getAppWidgetInfo(it)?.provider?.flattenToString()
        }
        if (!repository.adoptRestoredWidgetIds(oldToNew, bound)) return false
        val prefs = preferences.snapshot()
        val moved = oldToNew[prefs.search.searchBarWidgetId]
        if (moved != null && bound(moved, prefs.search.searchBarWidgetProvider)) {
            preferences.setSearchBarWidget(moved, prefs.search.searchBarWidgetProvider)
        }
        val favorites = com.jwlei.nebula.modes.FavoriteWidgets.remapped(prefs, oldToNew, bound).home.homeScreens
        if (favorites != prefs.home.homeScreens) preferences.set(Pref.homeScreens, favorites)
        // Nebula: the drawer dock's widgets too, which it keeps by id alone:
        // they follow the map where the new id is a widget of the launcher's.
        preferences.updateDrawerExtras { extras ->
            val dock = com.jwlei.nebula.data.DockWidgetRestore.applied(extras.dock) { id, _ ->
                oldToNew[id]?.takeIf { it in held } ?: id
            }
            extras.copy(dock = dock)
        }
        return true
    }

    // The widget at that place in its item (WidgetStacks), bound again.
    fun setWidgetId(itemId: String, index: Int, appWidgetId: Int) = editStack(itemId) { widgets ->
        widgets.mapIndexed { at, widget -> if (at == index) widget.copy(appWidgetId = appWidgetId) else widget }
    }

    // Nebula: a waiting widget was bound under widgetId, and has its look back
    // with it. refused: something else was bound there first, or it is gone.
    internal fun bindWaiting(
        waiting: com.jwlei.nebula.data.WaitingWidget, provider: String, widgetId: Int, refused: () -> Unit
    ) = persist {
        var given = false
        try {
            given = repository.bindWaiting(waiting, provider, widgetId)
        } finally {
            if (!given) refused()
        }
        if (given) com.jwlei.nebula.widget.KeptLooks.adopt(getApplication(), waiting.place, widgetId)
    }

    fun editStack(
        itemId: String,
        edit: (List<com.jwlei.nebula.data.StackedWidget>) -> List<com.jwlei.nebula.data.StackedWidget>
    ) = persist { repository.editStack(itemId, edit) }

    // Nebula: a widget onto `rect` from Fine positioning (FinePlacement).
    fun placeWidgetFinely(itemId: String, rect: WorkspaceGeometry.CellRect, onRefused: () -> Unit = {}) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            if (!repository.placeWidgetFinely(itemId, rect, prefs.home.gridCols, prefs.home.gridRows)) onRefused()
        }
    }

    fun resizeWidget(
        itemId: String,
        rect: WorkspaceGeometry.CellRect,
        onRefused: () -> Unit = {},
        onSaved: () -> Unit = {}
    ) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            if (repository.resizeWidget(itemId, rect, prefs.home.gridCols, prefs.home.gridRows)) {
                onSaved()
            } else {
                onRefused()
            }
        }
    }

    // Nebula: the launcher mode set in Settings, and its home screen with
    // it. The launcher calls showMode too, for a mode that changed another
    // way (a restored backup, a reset).
    fun setLauncherMode(experimental: Boolean, mode: com.jwlei.nebula.modes.LauncherMode) = persist {
        val screens = com.jwlei.nebula.modes.HomeScreens.of(preferences.snapshot())
        preferences.set(Pref.homeScreens, screens.copy(experimental = experimental, mode = mode).encode())
        showMode()
    }

    suspend fun showMode() {
        val prefs = preferences.snapshot()
        val mode = com.jwlei.nebula.modes.HomeScreens.mode(prefs)
        repository.showMode(mode, pieceRoom(prefs))
    }

    // Nebula: the home screen of the screen the launcher is on now.
    suspend fun showScreen(kind: com.jwlei.nebula.modes.ScreenKind) = repository.showScreen(kind)

    // Whether a screen has a home screen of its own, and its grid and dock.
    fun editScreens(
        change: com.jwlei.nebula.modes.ScreenSettings.() -> com.jwlei.nebula.modes.ScreenSettings
    ) = persist {
        gestureEdits.withLock {
            val changed = com.jwlei.nebula.modes.ScreenSettings.edited(preferences.snapshot(), change)
            preferences.set(Pref.homeScreens, changed.home.homeScreens)
        }
    }

    fun restartScreen(kind: com.jwlei.nebula.modes.ScreenKind) = persist { repository.restartScreen(kind) }


    // The List launcher on the home screen that shows, as a piece: cell and
    // spans as x to y.
    fun addListLauncher(
        page: Int,
        cell: Pair<Int, Int>,
        spans: Pair<Int, Int>,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) = persist {
        val prefs = state.value.prefs
        val piece = com.jwlei.nebula.modes.PiecePlaces.listLauncher(
            page, cell, spans, pieceName(com.jwlei.nebula.modes.HomePiece.LIST)
        )
        repository.addListLauncher(piece, prefs.home.gridCols, prefs.home.gridRows, displace)
    }

    // Nebula: the home search bar's settings.
    fun editDesktopBar(change: (DesktopSearchBarConfig) -> DesktopSearchBarConfig) =
        editSearchBars { copy(desktop = change(desktop)) }

    // The home search bar as a piece of the home screen that shows, a row
    // wide on that page, at its top or its foot (BarPieceSync).
    fun addBarPiece(page: Int, atTop: Boolean) = persist {
        val prefs = state.value.prefs
        val piece = com.jwlei.nebula.modes.PiecePlaces.bar(
            page, if (atTop) 0 else prefs.home.gridRows - 1, prefs.home.gridCols,
            pieceName(com.jwlei.nebula.modes.HomePiece.BAR)
        )
        repository.addBarPiece(piece, prefs.home.gridCols, prefs.home.gridRows)
    }

    fun removeBarPiece(onDone: () -> Unit) = persist {
        repository.removeBarPiece()
        if (viewModelScope.isActive) onDone()
    }

    // The List launcher's letters on the left or right of its frame.
    fun setLettersSide(left: Boolean) = persist {
        val prefs = com.jwlei.nebula.modes.HomeScreens.withList(preferences.snapshot()) {
            copy(letters = letters.copy(onLeft = left))
        }
        preferences.set(Pref.homeScreens, prefs.home.homeScreens)
    }

    // Nebula: the A-Z list's own dock, filled the first time before it shows.
    fun setListDock(on: Boolean) = persist {
        if (on) repository.fillListDock()
        val prefs = com.jwlei.nebula.modes.HomeScreens.withList(preferences.snapshot()) { copy(dock = on) }
        preferences.set(Pref.homeScreens, prefs.home.homeScreens)
    }

    private fun pieceRoom(prefs: LauncherPrefs): com.jwlei.nebula.modes.PieceRoom {
        val list = com.jwlei.nebula.modes.HomeScreens.list(prefs)
        return com.jwlei.nebula.modes.PieceRoom(
            prefs.home.gridCols, prefs.home.gridRows, list.dock,
            { java.util.UUID.randomUUID().toString() }, ::pieceName
        )
    }

    private fun pieceName(piece: com.jwlei.nebula.modes.HomePiece): String =
        getApplication<Application>().getString(com.jwlei.nebula.modes.HomePieceLabels.of(piece))


    // Keep newly assigned ids out of any sweep that began before the save.
    private val searchBarWidgetCommitIds = mutableSetOf<Int>()

    internal fun isSearchBarWidgetCommittedHere(id: Int): Boolean = id in searchBarWidgetCommitIds

    fun setSearchBarWidget(id: Int, provider: String, expectedId: Int? = null) {
        if (id != 0) searchBarWidgetCommitIds += id
        viewModelScope.launch {
            withContext(kotlinx.coroutines.NonCancellable) {
                val context = getApplication<Application>()
                val host = com.jwlei.nebula.widget.NebulaWidgetHost(
                    context, com.jwlei.nebula.widget.NebulaWidgetHost.HOST_ID
                )
                val saved = runLogged("save search bar widget") {
                    preferences.setSearchBarWidget(id, provider, expectedId)
                }
                val unused = saved.getOrElse { id }
                if (unused != 0 && (saved.isFailure || unused != id)) {
                    runLogged("release search bar widget") { host.deleteAppWidgetId(unused) }
                }
                if (saved.isFailure) {
                    PillToast.makeText(
                        context, R.string.widget_bind_failed, android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Rewrites one context's slice of the labelConfig document. The transform
    // sees the stored override (values kept while switched off); an all-null
    // or switched-off one inherits the desktop labels.
    fun updateLabelOverride(context: LabelContext, transform: (LabelOverride) -> LabelOverride) {
        // Nebula: from what the store holds, as changeDrawerExtras.
        persist { preferences.updateLabelConfig { it.with(context, transform(it.stored(context))) } }
    }

    fun setFolderShowCount(value: Boolean) = persist { preferences.setFolderShowCount(value) }

    fun setThemeSchedule(startMinute: Int, endMinute: Int) = persist { preferences.setThemeSchedule(startMinute, endMinute) }

    fun setPopupActionIcons(value: Boolean) = persist { preferences.setPopupActionIcons(value) }

    fun clearIconCache() = persist { preferences.requestIconCacheClear() }

    fun labelFontChanged() = persist { preferences.noteLabelFontChange() }

    // Labs' Export PNG: the drawn item, held across a recreate while the
    // file picker is open (LauncherActivity.exportPngLauncher).
    var pendingExportPng: android.graphics.Bitmap? = null

    // A widget part way through being added (LauncherActivity's
    // PendingWidget), held across a recreate while the system's bind or the
    // widget's own setup screen is up.
    var pendingWidgetAdd: Any? = null

    // A shortcut part way through being added, held across a recreate while
    // the app's shortcut screen is up (ShortcutPlacer).
    var pendingShortcut: ShortcutPlacer.Pending? = null

    fun feedCards(): List<com.jwlei.nebula.feed.FeedCard> = state.value.model.feedCards

    fun upsertFeedCard(card: com.jwlei.nebula.feed.FeedCard) = persist { repository.upsertFeedCard(card) }

    fun removeFeedCard(cardId: String) = persist { repository.removeFeedCard(cardId) }

    fun restoreFeedCard(card: com.jwlei.nebula.feed.FeedCard, index: Int) =
        persist { repository.restoreFeedCard(card, index) }

    fun feedOrder(): List<String> = state.value.model.feedOrder

    fun setFeedOrder(keys: List<String>) = persist { repository.setFeedOrder(keys) }

    fun setCardWidget(cardId: String, appWidgetId: Int, provider: String) = persist { repository.setCardWidget(cardId, appWidgetId, provider) }

    // Undo-remove: puts the captured item (plus folder members) back, on the
    // home screen it was on.
    fun restoreItems(items: List<LauncherItem>, home: HomePlace) =
        persist { repository.restoreItems(items, undoHome(home)) }

    // Undo of an app's removal from a two-app folder, which dissolved it:
    // the app left behind gives way, and the folder comes back whole.
    fun restoreFolder(items: List<LauncherItem>, home: HomePlace) =
        persist { repository.replaceItems(items, undoHome(home)) }

    // A home or dock folder moved into the drawer (FolderToDrawer). onMoved
    // hears it once it is saved; not when the folder holds no app a drawer
    // group can, and nothing moved.
    fun moveFolderToDrawer(folderId: String, target: DrawerTarget, onMoved: (FolderMove) -> Unit) {
        val prefs = state.value.prefs
        viewModelScope.launch {
            repository.moveFolderToDrawer(folderId, target, prefs.home.gridCols, prefs.home.gridRows)?.let(onMoved)
        }
    }

    // The move's Undo: the groups go (and their places in a tab), and the
    // home screen comes back as it was.
    fun undoFolderMove(move: FolderMove) = persist { repository.undoFolderMove(move, undoHome(move.home)) }

    // Snapshot for search ranking and the frequent-apps strip.
    fun launchCounts(): Map<String, Int> = launchCounts

    suspend fun recentSearches(): List<String> = preferences.recentSearches()

    fun recordSearch(query: String) = persist { preferences.recordSearch(query) }

    suspend fun removeRecentSearch(query: String) = preferences.removeRecentSearch(query)

    fun persistDockPage(page: Int) = persist { preferences.setDockPageState(page) }

    suspend fun restoredDockPage(): Int = preferences.restoredDockPage()

    fun setGestureBinding(gesture: Gesture, binding: GestureBinding) {
        // Nebula: the style's own while it has them.
        editGestures({ prefs, mode ->
            StyleGestures.with(prefs, mode, gesture, binding).takeIf { StyleGestures.of(prefs, mode).own }
        }) { preferences.setGestureBinding(gesture.name, GestureDefaults.encode(gesture, binding)) }
    }

    // Nebula: the Gestures page sets the style on the home screen: the grid's
    // in the settings it always had, another's among its own (StyleGestures).
    fun setHomeButton(binding: GestureBinding) =
        editGestures({ prefs, mode -> StyleGestures.withHome(prefs, mode, binding) }) {
            preferences.set(Pref.homeButtonAction, GestureDefaults.encodeBinding(binding))
        }

    fun setHomeOnMainPage(on: Boolean) =
        editGestures({ prefs, mode -> StyleGestures.withHomeOnMain(prefs, mode, on) }) {
            preferences.set(Pref.homeButtonOnMainPage, on)
        }

    fun setReturnToDefaultPage(on: Boolean) =
        editGestures({ prefs, mode -> StyleGestures.withReturnHome(prefs, mode, on) }) {
            preferences.set(Pref.homeReturnToDefaultPage, on)
        }

    fun setOwnGestures(own: Boolean) =
        editGestures({ prefs, mode -> StyleGestures.withOwn(prefs, mode, own) }) {}

    // One at a time: each writes all the styles' gestures back, so two at
    // once (a page's reset) would lose one. inStyle: null for a setting the
    // style shares with the grid.
    private val gestureEdits = kotlinx.coroutines.sync.Mutex()

    private fun editGestures(
        inStyle: (LauncherPrefs, LauncherMode) -> LauncherPrefs?,
        onGrid: suspend () -> Unit
    ) = persist {
        gestureEdits.withLock {
            val prefs = preferences.snapshot()
            val mode = com.jwlei.nebula.modes.HomeScreens.mode(prefs)
            val changed = if (mode == LauncherMode.GRID) null else inStyle(prefs, mode)
            if (changed == null) onGrid() else preferences.set(Pref.homeScreens, changed.home.homeScreens)
        }
    }

    fun gestureBindings(): Map<Gesture, GestureBinding> =
        GestureDefaults.decode(state.value.prefs.gestures.gestureBindings)

    fun shortcutsFor(packageName: String, userSerial: Long): List<android.content.pm.ShortcutInfo> =
        catalog.shortcutsFor(packageName, userSerial)

    fun setIconShape(shape: IconShape) = persist { preferences.set(Pref.iconShape, shape) }

    fun setScrollEffect(effect: ScrollEffect) = persist { preferences.set(Pref.scrollEffect, effect) }

    fun setAppHidden(app: LaunchableApp, hidden: Boolean) = persist { preferences.setAppHidden(hiddenKey(app), hidden) }

    // Nebula: an app's shortcuts as its menu lists them (Manage shortcuts).
    fun editShortcutMenu(userSerial: Long, packageName: String, edit: ShortcutMenu.() -> ShortcutMenu) = persist {
        preferences.updateShortcutMenus { it.with(userSerial, packageName, it.of(userSerial, packageName).edit()) }
    }

    fun isAppHidden(app: LaunchableApp): Boolean = hiddenKey(app) in state.value.prefs.privacy.hiddenApps

    // Drawer visibility is per launchable activity, not per package: some apps
    // ship several entries and users hide them individually.
    fun hiddenKey(app: LaunchableApp): String = "${app.userSerial}/${app.packageName}/${app.className}"

    // Every list but the private space's own tab and search leaves its apps
    // out: they can't go home, into folders or onto gestures, which would
    // still show or open them once the space is locked.
    fun visibleApps(): List<LaunchableApp> {
        val current = state.value
        val hidden = current.prefs.privacy.hiddenApps
        // Launch counts only order the usage sorts: keyed on them always,
        // every app launch re-sorted the whole list at the next open.
        val sort = current.prefs.drawer.drawerSort
        val byUsage = sort == com.jwlei.nebula.ui.DrawerSort.MOST_USED ||
            sort == com.jwlei.nebula.ui.DrawerSort.RECENTLY_USED
        // Nebula: locked apps (AppLock) stay out wherever hidden ones do,
        // every entry of a private app's package (PrivateKeys).
        val locked = current.prefs.privacy.lockedApps
        val inputs = listOf(
            current.apps, hidden, locked, current.model.appOverrides, sort,
            launchCounts.takeIf { byUsage }, recentLaunches.takeIf { byUsage },
            java.util.Locale.getDefault()
        )
        visibleAppsMemo?.takeIf { it.matches(inputs) }?.let { return it.value.first }
        val privateApps = com.jwlei.nebula.data.PrivateKeys.apps(locked)
        val apps = sortedApps(
            withOverrides(
                current.apps.filterNot { app ->
                    app.privateSpace || hiddenKey(app).let { key ->
                        key in hidden || com.jwlei.nebula.data.PrivateKeys.appOf(key) in privateApps
                    }
                }
            )
        )
        visibleAppsMemo = Memo(inputs, apps to apps.map(::hiddenKey))
        return apps
    }

    // visibleApps() with each app's key beside it, by position.
    private fun visibleAppKeys(): Pair<List<LaunchableApp>, List<String>> {
        val apps = visibleApps()
        return visibleAppsMemo?.value?.takeIf { it.first === apps } ?: (apps to apps.map(::hiddenKey))
    }

    // A drawer tab switch asks for the visible apps once per folder and tab
    // (#278), and each answer sorted every app with a Collator: kept while
    // what it is made from is the same objects.
    private class Memo<T>(val inputs: List<Any?>, val value: T) {
        fun matches(now: List<Any?>): Boolean =
            inputs.size == now.size && inputs.indices.all { inputs[it] === now[it] }
    }

    @Volatile private var visibleAppsMemo: Memo<Pair<List<LaunchableApp>, List<String>>>? = null
    @Volatile private var drawerGroupsMemo: Memo<List<DrawerGroup>>? = null

    // Listed only while the space is unlocked (AppCatalog).
    fun privateApps(): List<LaunchableApp> {
        val hidden = state.value.prefs.privacy.hiddenApps
        return sortedApps(withOverrides(state.value.apps.filter { it.privateSpace && hiddenKey(it) !in hidden }))
    }

    // The apps search matches: the drawer's and the unlocked private
    // space's, plus the hidden ones when the user wants them found.
    fun searchableApps(): List<LaunchableApp> =
        (if (state.value.prefs.search.searchHiddenApps) appsForPicking() else visibleApps()) + privateApps()

    // Every app, hidden ones too, under the names the user gave them: what a
    // gesture or icon swipe can open.
    // Nebula: not the locked ones (AppLock), which only their card shows.
    fun appsForPicking(): List<LaunchableApp> =
        sortedApps(withOverrides(AppLock.pickable(state.value.apps, state.value.prefs, ::hiddenKey)))

    // Nebula: the locked apps, for their card (LockedAppsCard).
    fun lockedAppsForCard(): List<LaunchableApp> {
        val locked = com.jwlei.nebula.data.PrivateKeys.apps(state.value.prefs.privacy.lockedApps)
        return sortedApps(
            withOverrides(
                state.value.apps.filter {
                    !it.privateSpace && com.jwlei.nebula.data.PrivateKeys.appOf(hiddenKey(it)) in locked
                }
            )
        )
    }

    private fun withOverrides(apps: List<LaunchableApp>): List<LaunchableApp> {
        val overrides = state.value.model.appOverrides
        return apps.map { app ->
            val override = overrides[hiddenKey(app)] ?: return@map app
            app.copy(
                label = override.customLabel ?: app.label,
                hideLabel = override.hideLabel
            )
        }
    }

    // What a placed item shows: a shortcut's own edit, or an app copy's own
    // name and hidden label with its own icon or else the drawer's
    // (AppItemEdits).
    fun overrideFor(item: LauncherItem): AppOverride? {
        if (item.itemType == ItemType.SHORTCUT) return item.shortcutEdit
        return AppItemEdits.effective(item, state.value.model.appOverrides)
    }

    // An app copy's Edit: saved on the item, the drawer's icon left out
    // when it is unchanged so the copy keeps following it. Reset (null)
    // gives the copy back the app's own name and the drawer's icon.
    fun setItemAppEdit(item: LauncherItem, app: LaunchableApp, edit: AppOverride?) {
        val drawer = state.value.model.appOverrides[hiddenKey(app)]
        val stored = edit?.let { AppItemEdits.stored(it, drawer) }
        persist { repository.setItemAppEdit(item.id, rawLabelOf(app), stored) }
    }

    fun overrideFor(app: LaunchableApp): AppOverride =
        state.value.model.appOverrides[hiddenKey(app)] ?: AppOverride()

    // The catalog's label, ignoring any rename override.
    fun rawLabelOf(app: LaunchableApp): String =
        state.value.apps.firstOrNull {
            it.packageName == app.packageName && it.className == app.className &&
                it.userSerial == app.userSerial
        }?.label ?: app.label

    fun renameShortcut(itemId: String, label: String) = persist { repository.renameShortcut(itemId, label) }

    fun editShortcut(itemId: String, label: String, edit: AppOverride) =
        persist { repository.editShortcut(itemId, label, edit) }

    fun setAppOverride(app: LaunchableApp, transform: (AppOverride) -> AppOverride) {
        val key = hiddenKey(app)
        viewModelScope.launch {
            // The drawer entry's edit. Placed copies keep their own names
            // and hidden labels; those with no icon of their own draw its icon.
            val after = transform(state.value.model.appOverrides[key] ?: AppOverride())
            repository.setAppOverride(key) { after }
        }
    }

    fun setFolderIcon(folderId: String, pack: String?, drawableName: String?, base64: String? = null) = persist { repository.setFolderIcon(folderId, pack, drawableName, base64) }

    fun setFolderIconRaw(folderId: String, raw: Boolean) = persist { repository.setFolderIconRaw(folderId, raw) }

    fun customIcons(): CustomIcons.Count {
        val count = CustomIcons.count(state.value.model)
        val all = com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).allTab
        val drawer = drawerGroups().count { it.hasCustomIcon } + if (all.hasCustomIcon) 1 else 0
        return count.copy(folders = count.folders + drawer)
    }

    // Drawer folders and tabs go with the placed folders (FOLDERS).
    fun resetCustomIcons(kinds: Set<CustomIcons.Kind>) = persist {
        repository.resetCustomIcons(kinds)
        if (CustomIcons.Kind.FOLDERS !in kinds) return@persist
        preferences.updateDrawerTabs(
            groups = { groups ->
                groups.map {
                    if (!it.hasCustomIcon) return@map it
                    it.copy(iconPack = null, iconName = null, iconBase64 = null, iconRaw = false)
                }
            },
            extras = { it.copy(allTab = it.allTab.withIcon(null, null, null)) }
        )
    }

    fun setFolderHideLabel(folderId: String, hide: Boolean) =
        persist { repository.setFolderHideLabel(folderId, hide) }

    // Nebula: one folder's own way of opening, on Home or in the drawer.
    fun setFolderLook(folderId: String, look: com.jwlei.nebula.data.FolderLook) =
        persist { repository.setFolderLook(folderId, com.jwlei.nebula.data.FolderLook.orNull(look)) }

    fun setGroupFolderLook(id: String, look: com.jwlei.nebula.data.FolderLook) =
        editDrawerExtras { withLook(id, look) }

    // Nebula: a tab arranged by drag, its list (DrawerExtras.orders) or a
    // folder on it (DrawerGroup.memberOrder); tab null is the main list.
    fun hasDrawerOrder(tab: String?): Boolean =
        com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).orderOf(tab) != null ||
            arrangedFolders(tab).isNotEmpty()

    fun resetDrawerOrder(tab: String?) {
        val folders = arrangedFolders(tab)
        editDrawerExtras { withOrder(tab, null) }
        if (folders.isEmpty()) return
        persist {
            preferences.updateDrawerGroups { DrawerGroupOrder.unarranged(it, folders) }
        }
    }

    private fun arrangedFolders(tab: String?): Set<String> {
        val group = tab?.let { id -> drawerGroups().firstOrNull { it.id == id } }
        val shown = if (tab == null || group != null) drawerFoldersFor(group) else emptyList()
        return DrawerGroupOrder.arrangedIn(shown, drawerFolderGroups())
    }

    // Nebula (F3): the folders with a look of their own, on Home and in the
    // drawer, by id; and all of them written at once (Reset all, its Undo).
    fun ownFolderLooks(): com.jwlei.nebula.ui.FolderLooks.Owned {
        val home = state.value.model.items
            .filter { it.itemType == ItemType.FOLDER }
            .associate { it.id to com.jwlei.nebula.data.FolderLook.of(it.folderLook) }
            .filterValues { !it.isDefault }
        val drawer = com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).folderLooks
            .filterValues { !it.isDefault }
        return com.jwlei.nebula.ui.FolderLooks.Owned(home, drawer)
    }

    fun setOwnFolderLooks(owned: com.jwlei.nebula.ui.FolderLooks.Owned) {
        editDrawerExtras { copy(folderLooks = owned.drawer) }
        persist { repository.setFolderLooks(owned.home) }
    }

    fun groupFolderLook(id: String): com.jwlei.nebula.data.FolderLook =
        com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).lookOf(id)

    // As a custom icon does, this makes a smart folder the user's.
    fun setGroupHideLabel(id: String, hide: Boolean) = editGroup(id) { it.copy(hideLabel = hide, smart = false) }

    fun hiddenLabels(): HiddenLabels.Count {
        val count = HiddenLabels.count(state.value.model, state.value.apps)
        return count.copy(folders = count.folders + drawerGroups().count { it.hideLabel })
    }

    // Drawer folders go with the placed ones.
    fun resetHiddenLabels() = persist {
        repository.resetHiddenLabels(state.value.apps)
        preferences.updateDrawerGroups { groups -> groups.map { it.copy(hideLabel = false) } }
    }

    // As a rename does, a custom icon makes a smart folder the user's, or the
    // next regeneration would drop it.
    fun setGroupIcon(id: String, icon: DrawerGroup) = persist {
        preferences.updateDrawerGroups { groups ->
            groups.map {
                if (it.id == id) {
                    it.copy(
                        smart = false, iconPack = icon.iconPack, iconName = icon.iconName,
                        iconBase64 = icon.iconBase64, iconRaw = icon.iconRaw
                    )
                } else {
                    it
                }
            }
        }
    }

    // Nebula: Change icon's line of packs (RecentPacks), and Icons by place.
    suspend fun recentIconPacks(): List<String> = preferences.recentIconPacks()

    fun noteIconPack(pack: String) = persist { preferences.noteIconPack(pack) }

    suspend fun whatsNewSeen(): Long? = preferences.whatsNewSeen()

    fun setWhatsNewSeen(versionCode: Long) = persist { preferences.setWhatsNewSeen(versionCode) }

    // Nebula: the "Finish updating" guide (UpdateGuideGate).
    suspend fun updatedAcrossRename(): Boolean = preferences.updatedAcrossRename()

    suspend fun oldGrants(): Set<String> = preferences.oldGrants()

    suspend fun updateGuide(): String? = preferences.updateGuide()

    suspend fun keepUpdateGuide(kept: String) = preferences.keepUpdateGuide(kept)

    suspend fun editPlacedIcons(
        change: (com.jwlei.nebula.data.LauncherModel) -> com.jwlei.nebula.data.LauncherModel
    ): Map<String, AppOverride?> =
        repository.editPlacedIcons(change)

    suspend fun packDrawableNames(packPackage: String): List<String> =
        withContext(Dispatchers.Default) { catalog.listPackDrawables(packPackage) }

    // By the label the drawer shows. The catalog comes A-Z by the apps' own
    // labels, which left a renamed app filed under its old name - and out
    // of the A-Z rail's reach.
    private fun sortedApps(apps: List<LaunchableApp>): List<LaunchableApp> =
        sortedApps(apps, state.value.prefs.drawer.drawerSort)

    fun sortedApps(apps: List<LaunchableApp>, sort: DrawerSort): List<LaunchableApp> =
        DrawerOrder.sorted(apps, sort, usage())

    private fun usage(): AppUsage = AppUsage(launchCounts, recentLaunches, ::hiddenKey)

    // The apps opened most recently (search's row of them, and the drawer's
    // top row). Until there is any recency to go on, the most-launched stand
    // in.
    // Nebula: among these, for a tab's favorites row.
    fun recentApps(limit: Int, among: List<LaunchableApp> = visibleApps()): List<LaunchableApp> =
        DrawerOrder.recentRow(among, usage(), limit)

    // The empty search window's apps: a row of the recent ones, or with a
    // tab (the WINDOW card, #590) two rows of that tab's.
    fun suggestedApps(tab: SearchAppTab?, columns: Int): List<LaunchableApp> = if (tab == null) {
        recentApps(columns)
    } else {
        SearchAppTabs.apps(tab, visibleApps(), usage(), System.currentTimeMillis(), columns * SearchAppTabs.ROWS)
    }

    suspend fun searchAppTab(): SearchAppTab = SearchAppTabs.of(preferences.searchAppTab())

    fun setSearchAppTab(tab: SearchAppTab) = persist { preferences.setSearchAppTab(tab.name) }

    fun noteLaunch(app: LaunchableApp) = persist { preferences.recordLaunch(hiddenKey(app)) }

    fun personalApps(): List<LaunchableApp> = visibleApps().filterNot { it.work }

    fun workApps(): List<LaunchableApp> = visibleApps().filter { it.work }

    // A paused work profile counts too, so its tab stays to turn it back on.
    fun hasWorkApps(): Boolean =
        workPaused() || state.value.apps.any { it.work }

    fun drawerGroups(): List<DrawerGroup> {
        val stored = listOf(state.value.prefs.drawer.drawerGroups)
        drawerGroupsMemo?.takeIf { it.matches(stored) }?.let { return it.value }
        val groups = state.value.prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode)
            .sortedWith(compareBy<DrawerGroup> { it.order }.then(LabelOrder.by { it.name }))
        drawerGroupsMemo = Memo(stored, groups)
        return groups
    }

    // TAB groups drive the tab bar; FOLDER groups render as drawer folders.
    fun drawerTabGroups(): List<DrawerGroup> =
        drawerGroups().filter { it.type == DrawerGroupType.TAB }

    fun drawerFolderGroups(): List<DrawerGroup> =
        drawerGroups().filter { it.type == DrawerGroupType.FOLDER }

    // Whether a group's apps leave the All/Personal list: the group's own
    // Keep apps in main app tab choice, else a folder's apps leave and a
    // tab's stay (the old Isolate tabs switch was carried in, RetiredPrefs).
    fun leavesMainList(group: DrawerGroup): Boolean = AllList.hides(group, tabs = false, byAll = false)

    // Nebula: the group's Hide its apps from All, as it counts now (AllList).
    fun hidesFromAll(group: DrawerGroup): Boolean = AllList.hides(group, allBesideTabs(), allHidesFolderApps())

    // Nebula: whether a tab the folder is on hides its apps from All already.
    fun hiddenByItsTab(folder: DrawerGroup): Boolean =
        allBesideTabs() && folder.id in AllList.onHidingTabs(drawerGroups(), ::hidesFromAll)

    // Every key a TAB-type group takes out of the All/Personal list: its
    // apps', and its drawer folders' (TabFolders).
    // None while the tab bar is hidden: those tabs can't be opened (#327).
    fun isolatedTabKeys(): Set<String> = drawerPlaces().isolated

    // Nebula: what each of the drawer's lists shows, by how it is set now.
    fun drawerPlaces(): DrawerPlaces {
        val prefs = state.value.prefs
        val rules = DrawerPlaces.Rules(
            tabBar = drawerTabBarShown(), allHidden = DrawerTabSet.hidesAll(prefs, drawerTabGroups().isNotEmpty()),
            allHidesFolders = allHidesFolders(), allHidesFolderApps = allHidesFolderApps()
        )
        return DrawerPlaces(drawerGroups(), rules)
    }

    // Nebula: All stands beside tabs of the user's (AllList).
    fun allBesideTabs(): Boolean = drawerTabBarShown() && drawerTabGroups().isNotEmpty()

    // Nebula: All shows no folders, so one made there would be seen nowhere.
    fun allHidesFolders(): Boolean = AllFolders.of(state.value.prefs, allBesideTabs()) == AllFolders.HIDDEN

    // Whether a new group is asked about hiding its apps from All: a folder
    // beside tabs starts as All has it, and its page has the switch.
    fun keepIsAsked(type: DrawerGroupType): Boolean = type == DrawerGroupType.TAB || !allBesideTabs()

    // The apps the main list has in its folders alone. With All's folders
    // hidden, one on no tab is out of sight: its apps stay in the list.
    fun leftToFolders(): Set<String> = drawerPlaces().leftToFolders

    // Whether the main list leaves a row out: an app or folder a tab took
    // out of it, an app left to its folder, or a folder inside another.
    fun offMainList(): (GroupPick) -> Boolean {
        val off = drawerPlaces().offMainList
        return { memberKey(it) in off }
    }

    // The drawer folders a list shows: a tab's own, or for the main list
    // (null) every folder no tab took out of it.
    // A folder inside another folder (#229) shows there, not on the main list.
    fun drawerFoldersFor(tab: DrawerGroup?): List<DrawerGroup> {
        val folders = drawerFolderGroups()
        return if (tab == null) {
            TabFolders.onMainList(folders, isolatedTabKeys() + TabFolders.nestedKeys(folders, ::leavesMainList))
        } else {
            TabFolders.inTab(tab, folders)
        }
    }

    // The drawer folders a drawer folder holds that have something to show.
    // Nebula: every app a drawer folder's badge counts: its own, and those
    // of the folders inside it, which its icon shows too. A home folder's
    // badge counts the same way (ItemIcons.folderBadgeCount).
    fun drawerFolderBadgeApps(group: DrawerGroup, own: List<LaunchableApp>, depth: Int = 0): List<LaunchableApp> {
        if (depth >= BADGE_FOLDER_DEPTH) return own
        val inside = drawerFolderFolders(group).flatMap { drawerFolderBadgeApps(it, drawerFolderApps(it), depth + 1) }
        return if (inside.isEmpty()) own else (own + inside).distinct()
    }

    fun drawerFolderFolders(group: DrawerGroup): List<DrawerGroup> {
        val folders = drawerFolderGroups()
        return TabFolders.heldBy(group, folders).filter { hasFolderContent(it, folders) }
    }

    // Whether a drawer folder shows: an app of its own, or a folder inside
    // it that has one.
    fun drawerFolderHasContent(group: DrawerGroup): Boolean = hasFolderContent(group, drawerFolderGroups())

    private fun hasFolderContent(group: DrawerGroup, folders: List<DrawerGroup>): Boolean =
        TabFolders.hasContent(group, folders) { drawerFolderApps(it).isNotEmpty() }

    // The card and preview share the manual order. For unranked members
    // keep the drawer's usual sort, mixing folders with apps only when
    // sorted by name without folders first.
    fun drawerFolderContents(
        group: DrawerGroup,
        apps: List<LaunchableApp>,
        nested: Boolean = true
    ): List<GroupPick> {
        val folders = if (nested) drawerFolderFolders(group).map(GroupPick::Folder) else emptyList()
        val items = apps.map(GroupPick::App)
        if (folders.isEmpty()) return DrawerGroupOrder.orderedMembers(group, items, ::memberKey)
        val prefs = state.value.prefs
        val byName = prefs.drawer.drawerSort == DrawerSort.ALPHA || prefs.drawer.drawerSort == DrawerSort.ALPHA_REVERSE
        // Nebula: first at their letter is first in a folder too.
        val defaults = if (byName && DrawerFolderPlace.of(prefs) == DrawerFolderPlace.LETTER_SORTED) {
            val descending = prefs.drawer.drawerSort == DrawerSort.ALPHA_REVERSE
            LabelOrder.sorted(folders + items, descending) { it.label }
        } else {
            LabelOrder.sorted(folders) { it.label } + items
        }
        return DrawerGroupOrder.orderedMembers(group, defaults, ::memberKey)
    }

    fun reorderDrawerFolder(id: String, keys: List<String>) {
        editGroup(id) { DrawerGroupOrder.reorderMembers(it, keys) }
    }

    // Like any edit, it makes a smart folder the user's: regenerating the
    // smart ones would otherwise put the folder back without the choice.
    // Nebula: a folder set as All has it goes by All again.
    fun setHidesFromAll(group: DrawerGroup, hide: Boolean) {
        val asFolder = group.type == DrawerGroupType.FOLDER && allBesideTabs()
        editGroup(group.id) {
            if (asFolder) it.copy(hideInAll = unlessAsAll(hide), smart = false)
            else it.copy(keepInMain = !hide, smart = false)
        }
    }

    private fun unlessAsAll(hide: Boolean): Boolean? = hide.takeIf { it != allHidesFolderApps() }

    // Nebula: a folder's apps beside it too in the tabs it is on, or in it alone.
    fun setLooseInTab(folder: DrawerGroup, loose: Boolean) {
        editGroup(folder.id) { it.copy(looseInTab = loose, smart = false) }
    }

    fun setGroupType(group: DrawerGroup, type: DrawerGroupType) {
        // A user retype of a smart group takes ownership of it, so the smart
        // toggle can no longer silently delete their customization. Its
        // apps stay in All, or out of it, as they were.
        editGroup(group.id) { retyped(it, type) }
    }

    private fun retyped(group: DrawerGroup, type: DrawerGroupType): DrawerGroup {
        val hides = hidesFromAll(group)
        return group.copy(
            type = type, smart = false, keepInMain = !hides,
            hideInAll = if (type == DrawerGroupType.FOLDER) unlessAsAll(hides) else null,
            // A tab always shows its name.
            hideLabel = group.hideLabel && type == DrawerGroupType.FOLDER
        )
    }

    // One group changed against what is stored, not against the caller's
    // copy of it; see LauncherPreferences.updateDrawerGroups.
    private fun editGroup(id: String, change: (DrawerGroup) -> DrawerGroup) {
        persist {
            preferences.updateDrawerGroups { groups -> groups.map { if (it.id == id) change(it) else it } }
        }
    }

    // Storage separates a group's fields with '|'; a name holding one would
    // lose the group's apps.
    internal fun groupName(raw: String): String = raw.trim().replace('|', '/')

    // The name the group goes by afterwards (unchanged for an empty or same
    // name). Another group may have it too: groups are found by id.
    // keepInMain, when given, is the group's Keep apps in main app tab
    // choice, saved with the name (a tab's Edit dialog).
    fun renameGroup(group: DrawerGroup, newName: String, keepInMain: Boolean? = null): String {
        val name = groupName(newName).ifEmpty { group.name }
        val keptNow = !leavesMainList(group)
        val keep = keepInMain?.takeIf { it != keptNow }
        if (name != group.name || keep != null) {
            persist {
                // One edit, so the group is never briefly missing (the
                // drawer's tabs would rebuild without it).
                preferences.updateDrawerGroups { groups -> DrawerGroupEdit.apply(groups, group.id, name, keep) }
                if (name != group.name) repository.drawerFolderRenamed(group.id, group.name, name)
            }
        }
        return name
    }

    // Swaps the group with the next one of its own type in that direction,
    // then reassigns sequential orders: tabs and folders are separate lists
    // (the tab bar, the drawer's folders, the Drawer groups page), and a move
    // across one of the other type changed nothing anyone could see.
    fun moveGroup(id: String, delta: Int) {
        persist {
            preferences.updateDrawerGroups { stored ->
                val groups = stored.sortedWith(compareBy<DrawerGroup> { it.order }.then(LabelOrder.by { it.name }))
                    .toMutableList()
                val index = groups.indexOfFirst { it.id == id }
                val target = if (index < 0) null else generateSequence(index + delta) { it + delta }
                    .takeWhile { it in groups.indices }
                    .firstOrNull { groups[it].type == groups[index].type }
                if (target == null) return@updateDrawerGroups stored
                groups[index] = groups[target].also { groups[target] = groups[index] }
                groups.mapIndexed { position, group -> group.copy(order = position) }
            }
        }
    }

    // Nebula: the tab bar in a new order: every group tab's id with All's
    // (AllTab.ID) among them. An order without All's leaves it in its place.
    fun arrangeTabs(order: List<String>) = placeTabs(order) {
        DrawerGroupOrder.reordered(it, DrawerGroupType.TAB, AllTab.groupsIn(order))
    }

    private fun placeTabs(order: List<String>, groups: (List<DrawerGroup>) -> List<DrawerGroup>) {
        persist {
            preferences.updateDrawerTabs(groups) { it.copy(allTab = it.allTab.withOrder(order)) }
        }
    }

    // A drag on the Drawer groups page that may carry a group from one card
    // to the other (#267): both kinds' order, any group in the other list
    // retyped as the group page's Show as does. A tab turned folder is no
    // tab to open the drawer on. Nebula: tabs takes All's id too, as
    // arrangeTabs does.
    fun arrangeGroups(tabs: List<String>, folders: List<String>) {
        placeTabs(tabs) { DrawerGroupOrder.arranged(it, AllTab.groupsIn(tabs), folders, ::retyped) }
        if (state.value.prefs.drawer.drawerDefaultTab in folders) set(Pref.drawerDefaultTab, "")
    }

    // Undo of a delete on the Drawer groups page: the group back out of
    // before, the list as it stood when it was deleted. Nebula: and a folder
    // into its cells of the drawer dock, and a tab with its favorites row's
    // pins, out of extras, as they stood then.
    fun restoreGroup(before: List<DrawerGroup>, extras: com.jwlei.nebula.data.DrawerExtras, id: String) {
        persist {
            preferences.updateDrawerTabs({ DrawerGroupOrder.restored(it, before, id) }) {
                it.copy(
                    dock = it.dock.withFolderBack(extras.dock, id), topRow = it.topRow.withTabBack(extras.topRow, id)
                )
            }
        }
    }

    // Nebula: the keys on the drawer's New tab (newApps).
    fun editNewApps(change: (Set<String>) -> Set<String>) = persist { preferences.editNewApps(change) }

    fun appsInGroup(group: DrawerGroup?): List<LaunchableApp> {
        if (group == null) return visibleApps()
        val (visible, keys) = visibleAppKeys()
        return visible.filterIndexed { index, _ -> keys[index] in group.members }
    }

    // A group's Select apps rows: [apps], and first the drawer folders it
    // can hold - each one with something to show, and any it already holds,
    // so an emptied one can still be let go. A folder can hold folders too
    // (#229), but never itself or one it sits inside.
    fun groupPicks(group: DrawerGroup, apps: List<LaunchableApp>): List<GroupPick> {
        val all = drawerFolderGroups()
        val folders = all.filter { folder ->
            val fits = group.type == DrawerGroupType.TAB || TabFolders.canHold(group, folder, all)
            fits && (hasFolderContent(folder, all) || isPicked(GroupPick.Folder(folder), group))
        }
        return folders.map(GroupPick::Folder) + apps.map(GroupPick::App)
    }

    fun isPicked(pick: GroupPick, group: DrawerGroup): Boolean = memberKey(pick) in group.members

    fun memberKey(pick: GroupPick): String = when (pick) {
        is GroupPick.App -> hiddenKey(pick.app)
        is GroupPick.Folder -> TabFolders.keyOf(pick.group.id)
    }

    // With the tab bar hidden there is no Work tab to hold the work apps:
    // they stay on the drawer's one list (#327).
    fun workTabActive(): Boolean =
        state.value.prefs.drawer.drawerWorkTab && hasWorkApps() && drawerTabBarShown()

    // Hidden, the bar leaves the drawer one list of every app: no tab, the
    // Work tab included, can take apps out of it where nobody can reach them.
    fun drawerTabBarShown(): Boolean = state.value.prefs.drawer.drawerTabBar != DrawerTabBar.NONE

    // A drawer folder's apps as the All list shows them: with the Work tab
    // on, a work app stays in that tab, out of the personal folders.
    fun drawerFolderApps(group: DrawerGroup): List<LaunchableApp> {
        val apps = appsInGroup(group)
        return if (workTabActive()) apps.filterNot { it.work } else apps
    }

    // A checklist's Save: every changed tick in one write. Picking a smart
    // folder's apps makes it the user's, as a retype does.
    fun setGroupMembership(groupId: String, changes: Map<GroupPick, Boolean>) {
        val add = changes.filterValues { it }.keys.map(::memberKey).toSet()
        val remove = changes.filterValues { !it }.keys.map(::memberKey).toSet()
        editGroup(groupId) { it.copy(members = it.members - remove + add, smart = false) }
    }

    // Nebula: Undo of an app dropped into a folder: the group as it was, smart
    // again if it was, its own order too.
    fun putGroupBack(before: DrawerGroup) = editGroup(before.id) { before }

    // Nebula: an app taken out of a drawer folder into a tab, in one write, and
    // its Undo (FolderExit).
    fun takeOutOfFolder(app: LaunchableApp, folder: String, tab: String?) = persist {
        preferences.updateDrawerGroups { com.jwlei.nebula.data.FolderExit.takenOut(it, hiddenKey(app), folder, tab) }
    }

    fun putBackInFolder(before: List<DrawerGroup>) = persist {
        preferences.updateDrawerGroups { com.jwlei.nebula.data.FolderExit.putBack(it, before) }
    }

    // The new group ('|' can't be in its name), or null, and nothing
    // created, when the name is empty. Another group may have the name.
    fun createGroup(
        name: String,
        type: DrawerGroupType = DrawerGroupType.TAB,
        keepInMain: Boolean = false
    ): DrawerGroup? {
        val clean = groupName(name)
        if (clean.isEmpty()) return null
        val group = DrawerGroup(clean, emptySet(), type = type, keepInMain = keepInMain, id = DrawerGroup.newId())
        if (type == DrawerGroupType.FOLDER) {
            addDrawerFolder(group, tab = null)
        } else {
            persist { preferences.saveDrawerGroup(group) }
        }
        return group
    }

    // Nebula: first among the folders, in the tab with that id (NewFolders).
    // onto: the key of the app it was made on by a drag, whose place it takes
    // where the tab has an order of its own.
    fun addDrawerFolder(folder: DrawerGroup, tab: String?, onto: String? = null) = persist {
        preferences.updateDrawerExtras { extras ->
            val order = extras.orderOf(tab) ?: return@updateDrawerExtras extras
            extras.withOrder(tab, com.jwlei.nebula.data.NewFolders.placed(order, folder.id, onto))
        }
        preferences.updateDrawerGroups { com.jwlei.nebula.data.NewFolders.added(it, folder, tab) }
    }

    // Nebula: Undo of that: the folder goes again, and its place in the tab.
    fun takeBackDrawerFolder(id: String, tab: String?) = persist {
        preferences.updateDrawerTabs({ groups -> TabFolders.forgotten(groups.filterNot { it.id == id }, id) }) {
            val order = it.orderOf(tab)
            if (order == null) it
            else it.withOrder(tab, com.jwlei.nebula.data.NewFolders.unplaced(order, id))
        }
    }

    fun removeGroup(group: DrawerGroup) {
        val id = group.id
        persist {
            // One edit: the group goes, and so does its place in any tab.
            preferences.updateDrawerGroups { groups -> TabFolders.forgotten(groups.filterNot { it.id == id }, id) }
            // A smart folder the user deleted stays deleted as apps install
            // (smart folders are generated, and dismissed, by category).
            if (group.smart) preferences.dismissSmartGroup(LauncherPreferences.smartKey(group))
        }
    }

    // Smart Folders: FOLDER groups generated from on-device categories. The
    // toggle owns the whole lifecycle - on generates, off removes only groups
    // carrying the smart marker. Turning them on again brings back the ones
    // the user deleted, too.
    // Nebula: or TAB groups (SmartKind). On from the settings row goes by
    // its sheet (confirmSmartGroups); this is Off, and On for a row's Reset
    // and Undo, which ask nothing.
    fun setSmartFolders(value: Boolean) {
        persist {
            preferences.set(Pref.smartFolders, value)
            if (value) {
                preferences.clearDismissedSmartGroups()
                regenerateSmartFolders()
            } else {
                preferences.removeSmartGroups()
            }
        }
    }

    // freshInstall: the one pass a new install makes as the wizard opens (see
    // seedDefaultLayout). It creates only the folders that start small; the
    // bigger categories are dismissed, as if the user had deleted them, so
    // no later pass brings them back. After that the folders are the user's:
    // they grow as apps install, and turning Smart Folders on again brings
    // the big ones back too.
    // Nebula: from, the settings to read; the store's own right after a
    // Reset to default, which the state has not caught up with yet. What is
    // made, and as folders or tabs, is SmartGroupPlan's to say; the store
    // leaves out the deleted ones itself, in the same edit.
    private suspend fun regenerateSmartFolders(freshInstall: Boolean = false, from: LauncherPrefs? = null) {
        // The store's own: a pass right after the sheet's Apply must know
        // what was ticked there.
        val prefs = from ?: preferences.snapshot()
        val groups = prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode)
        val extras = DrawerExtras.of(prefs)
        val confirmed = extras.smartConfirmed
        val proposals = smartProposals(prefs, groups, dismissed = emptySet(), newer = confirmed.isNotEmpty()).first
        val made = com.jwlei.nebula.data.SmartGroupPlan.pass(
            proposals, extras.smartKind,
            maxApps = if (freshInstall) SMART_FOLDER_FRESH_INSTALL_MAX_APPS else Int.MAX_VALUE,
            confirmed = confirmed
        )
        preferences.replaceSmartGroups(made.groups, dismiss = made.dismiss)
    }

    // Nebula: the categories with an app to hold, and those apps by key.
    // newer: sorted with the newer categories and the bundled lists too, which
    // no pass reads before the sheet's first Apply.
    private suspend fun smartProposals(
        prefs: LauncherPrefs,
        groups: List<DrawerGroup>,
        dismissed: Set<String>,
        newer: Boolean = true
    ): Pair<List<com.jwlei.nebula.data.SmartGroupPlan.Proposal>, Map<String, LaunchableApp>> =
        withContext(Dispatchers.Default) {
            val hidden = prefs.privacy.hiddenApps
            val locked = prefs.privacy.lockedApps
            // Fresh enumeration: the install hook fires before appsFlow updates.
            val apps = catalog.listLaunchableApps().filterNot {
                it.privateSpace || hiddenKey(it) in hidden ||
                    com.jwlei.nebula.data.PrivateKeys.covers(locked, hiddenKey(it))
            }
                // With the Work tab on, work apps live there and stay out of
                // the folders on the personal list. Nebula: there is none
                // while the tab bar is hidden (workTabActive).
                .filter { !prefs.drawer.drawerWorkTab || prefs.drawer.drawerTabBar == DrawerTabBar.NONE || !it.work }
            val sorter = com.jwlei.nebula.data.AppCategories
            val lists = if (newer) com.jwlei.nebula.data.BundledCategories.of(getApplication()) else null
            val categories = apps.map { app ->
                val system = catalog.appCategory(app.packageName)
                hiddenKey(app) to if (lists == null) {
                    sorter.categoryOf(app.packageName, system)
                } else {
                    sorter.categoryOf(app.packageName, system, lists)
                }
            }
            val names = com.jwlei.nebula.data.SmartCategory.entries.associate { it.key to smartFolderName(it) }
            com.jwlei.nebula.data.SmartGroupPlan.proposals(
                categories, groups, dismissed, names, SMART_FOLDER_MIN_APPS
            ) to apps.associateBy(::hiddenKey)
        }

    // Nebula: what the Smart folders page opens on: the categories with
    // their ticks, their apps for the pictures, and folders or tabs as
    // chosen last. turningOn: the switch is off, and Apply turns it on.
    class SmartPreview(
        val proposals: List<com.jwlei.nebula.data.SmartGroupPlan.Proposal>,
        val apps: Map<String, LaunchableApp>,
        val kind: com.jwlei.nebula.data.SmartKind,
        val turningOn: Boolean
    )

    suspend fun smartPreview(): SmartPreview {
        val prefs = state.value.prefs
        val on = prefs.drawer.smartFolders
        // Turning them on brings back the ones deleted before, as it always did.
        val dismissed = if (on) prefs.drawer.smartFoldersDismissed else emptySet()
        val (proposals, apps) = smartProposals(prefs, drawerGroups(), dismissed)
        return SmartPreview(proposals, apps, DrawerExtras.of(prefs).smartKind, turningOn = !on)
    }

    // The page's Apply: exactly the ticked categories, as kind.
    fun confirmSmartGroups(
        preview: SmartPreview,
        ticked: Set<com.jwlei.nebula.data.SmartCategory>,
        kind: com.jwlei.nebula.data.SmartKind
    ) = persist {
        preferences.confirmSmartGroups(
            com.jwlei.nebula.data.SmartGroupPlan.confirmed(
                preview.proposals, ticked, kind, everyOther = preview.turningOn
            ),
            kind
        )
    }

    private fun smartFolderName(category: com.jwlei.nebula.data.SmartCategory): String =
        getApplication<Application>().getString(com.jwlei.nebula.ui.settings.EnumLabels.of(category))

    // After a language change, here or while the launcher wasn't running.
    private suspend fun translateSmartFolders() {
        val names = com.jwlei.nebula.data.SmartCategory.entries.associate { it.key to smartFolderName(it) }
        preferences.updateDrawerGroups { LauncherPreferences.withSmartNames(it, names) }
    }

    suspend fun availableIconPacks(): List<IconPack> =
        withContext(Dispatchers.Default) { catalog.availableIconPacks() }

    fun setSwipeAction(
        itemId: String,
        gesture: com.jwlei.nebula.data.IconGesture,
        component: String?,
        label: String?
    ) = persist { repository.setSwipeAction(itemId, gesture, component, label) }

    fun addPage() = persist { repository.addPage() }

    fun addPageFirst() = persist { repository.addPageFirst() }

    // Nebula: home, the home screen the page is one of; the one that shows
    // unless said otherwise.
    fun removePage(
        page: Int,
        home: com.jwlei.nebula.modes.HomePlace = com.jwlei.nebula.modes.HomePlace.of(state.value.model),
        onRemoved: (() -> Unit)? = null
    ) {
        viewModelScope.launch { if (repository.removePage(page, home)) onRemoved?.invoke() }
    }

    // A page with its content (#215); onRemoved hears what went, for Undo.
    fun removePageWithItems(page: Int, onRemoved: (com.jwlei.nebula.data.RemovedPage) -> Unit) {
        viewModelScope.launch { repository.removePageWithItems(page)?.let(onRemoved) }
    }

    fun restorePage(removed: com.jwlei.nebula.data.RemovedPage) =
        persist { repository.restorePage(removed) }

    // onRemoved hears the pages that went (old numbers), when any did.
    fun removeEmptyPages(keep: Set<Int>, onRemoved: (List<Int>) -> Unit) {
        viewModelScope.launch {
            val keepOne = com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).keepEmptyPage
            val removed = repository.removeEmptyPages(keep, keepOne)
            if (removed.isNotEmpty()) onRemoved(removed)
        }
    }

    fun movePage(from: Int, to: Int) = persist { repository.movePage(from, to) }

    fun setDefaultPage(page: Int) = persist { repository.setDefaultPage(page) }

    suspend fun homePromptShown(): Boolean = preferences.homePromptShown()

    suspend fun markHomePromptShown() = preferences.markHomePromptShown()

    // Onboarding gate (device-local, like homePromptShown).
    suspend fun onboardingDone(): Boolean = preferences.onboardingDone()

    suspend fun markOnboardingDone() = preferences.markOnboardingDone()

    suspend fun markOnboardingComplete() = preferences.markOnboardingComplete()

    // Nebula: the step a first run was left on, kept until it finishes, so
    // the home screen opens it there again (OnboardingResume).
    suspend fun onboardingStep(): Int? = preferences.onboardingStep()

    fun keepOnboardingStep(step: Int) {
        viewModelScope.launch { preferences.keepOnboardingStep(step) }
    }

    // Grandfathering check for the onboarding gate: any persisted layout item
    // marks this install as pre-onboarding. Reads the store directly because
    // the state snapshot may not have loaded yet at activity onCreate.
    suspend fun hasModelItems(): Boolean = repository.modelFlow.first().items.isNotEmpty()

    // The wizard plants the fresh-install layout as it opens; items it
    // planted don't make an install older than onboarding.
    suspend fun defaultLayoutSeeded(): Boolean = preferences.defaultLayoutSeeded()

    // The home screen a fresh install starts with (see
    // DefaultLayoutBuilder): on a phone, the device's phone, messages, maps,
    // browser and camera apps in the dock with the search bar under them,
    // and a few apps and Nebula Settings on the first page; on a tablet,
    // the default tablet dock. The first-run wizard plants it as it opens. Planted once per install, and only over a layout that
    // is still empty: an import brought its own arrangement. The drawer's
    // first smart folders come with it, the small ones only. True when this
    // call planted it.
    // Nebula: under the replant's lock, so it is planted for the grid a
    // choice made meanwhile set, or planted again for it after.
    suspend fun seedDefaultLayout(): Boolean = replanting.withLock {
        if (!preferences.claimDefaultLayoutSeed() || repository.modelFlow.first().items.isNotEmpty()) {
            return@withLock false
        }
        val prefs = preferences.snapshot()
        val items = withContext(Dispatchers.Default) { defaultItems(prefs) }
        repository.seedDefaultLayout(items)
        placeDefaultSearchBar()
        if (prefs.drawer.smartFolders) regenerateSmartFolders(freshInstall = true)
        true
    }

    // The default home-screen bar: the pill under the dock
    // icons, in the fresh style (DesktopSearchBarConfig.FRESH). Never touches a
    // bar the user has already placed. Reads the store rather than the state
    // snapshot, which may not have loaded yet on the wizard's first frame.
    suspend fun placeDefaultSearchBar() {
        val config = SearchBarConfig.decode(preferences.snapshot().search.searchBarConfig)
        if (SearchBarPlacement.fromName(config.desktop.placement) != SearchBarPlacement.NONE) return
        preferences.set(Pref.searchBarConfig, config.copy(desktop = DesktopSearchBarConfig.FRESH).encode())
    }

    // Back to what a fresh install on this screen starts with: its grid and
    // the default search bar, over an empty home screen.
    // Nebula: and the first run's start, as Settings reads "default" too;
    // and the home screen and dock the first run plants for that grid
    // (seedDefaultLayout), not an empty page: what a new install gets.
    suspend fun resetToDefaults() = withContext(Dispatchers.IO) {
        replanting.withLock {
            val fresh = com.jwlei.nebula.ui.settings.RowReset.defaults(getApplication())
            repository.resetToDefaults(fresh, withContext(Dispatchers.Default) { defaultItems(fresh) })
            // Nebula: and the drawer's first smart folders, the small ones,
            // as a new install's first run makes them (seedDefaultLayout).
            if (fresh.drawer.smartFolders) regenerateSmartFolders(freshInstall = true, from = preferences.snapshot())
        }
    }

    // Nebula: every colour back to Nebula's own. False, and nothing changed,
    // when the snapshot to go back to couldn't be saved.
    suspend fun resetColors(): Boolean {
        if (!repository.writeAutoBackup(AutoBackupName.Cause.COLORS)) return false
        return written(com.jwlei.nebula.ui.theme.ColorReset.writes(state.value.prefs))
    }

    // Nebula: a ready-made look. One of the user's own is saved first, as for
    // resetColors; trying one preset after another saves none of them.
    suspend fun applyPreset(preset: com.jwlei.nebula.ui.theme.ColorPreset): Boolean {
        val presets = com.jwlei.nebula.ui.theme.ColorPresets
        val saved = presets.isUntouched(state.value.prefs) || repository.writeAutoBackup(AutoBackupName.Cause.PRESET)
        if (!saved) return false
        return written(com.jwlei.nebula.ui.theme.PresetPick.writes(state.value.prefs, preset))
    }

    // Nebula: one of the user's own themes (ThemeFiles). snapshot: the look
    // in use is saved nowhere else, so it goes to Automatic backups first.
    suspend fun applyTheme(theme: com.jwlei.nebula.ui.theme.ThemeFile, snapshot: Boolean): Boolean {
        if (snapshot && !repository.writeAutoBackup(AutoBackupName.Cause.THEME)) return false
        return written(com.jwlei.nebula.ui.theme.ThemeFiles.writes(state.value.prefs, theme))
    }

    // Nebula: a look's settings written before its caller says it is applied,
    // unlike setAll's fire and forget; false when the write failed.
    private suspend fun written(writes: List<com.jwlei.nebula.data.PrefWrite<*>>): Boolean =
        com.jwlei.nebula.runLogged("save to the settings store") { preferences.setAll(writes) }.isSuccess

    suspend fun exportBackup(): String = repository.exportBackup()

    fun autoBackups(): List<java.io.File> = repository.autoBackups()

    // Nebula: what one of them holds; throws for one that can't be read.
    suspend fun backupSetup(file: java.io.File): com.jwlei.nebula.data.BackupPayload =
        repository.backupSetup(file, catalog.placeKeeper(getApplication()), widgetBoundCheck())

    // One snapshot per session, taken once the real layout has loaded. A
    // failed write gets one more try, on a later change, not one on every
    // change after it: each failure is a crash-log entry.
    // Nebula: cause, why it is taken (AutoBackupName). Quick start calls it
    // bare (OnboardingActivity), the home screen with OPENED.
    fun writeAutoBackupOnce(cause: AutoBackupName.Cause) {
        if (autoBackupWritten || autoBackupTries >= AUTO_BACKUP_TRIES) return
        autoBackupWritten = true
        autoBackupTries++
        viewModelScope.launch {
            autoBackupWritten = repository.writeAutoBackup(cause)
        }
    }

    // Once per session, with the real layout loaded: the home screen's app
    // shortcuts pinned again where a pin went missing - a layout restored
    // before this launcher held the home role couldn't pin them then.
    fun repinShortcutsOnce() {
        if (shortcutsRepinned) return
        shortcutsRepinned = true
        val items = state.value.model.items
        val listed = com.jwlei.nebula.data.DrawerExtras.of(state.value.prefs).shortcuts
        viewModelScope.launch(Dispatchers.IO) {
            // Not the home app yet: nothing was pinned, so try again later.
            if (!com.jwlei.nebula.data.ShortcutPins.repin(getApplication(), items, listed)) {
                shortcutsRepinned = false
            }
        }
    }

    // The prefs for the snapshot come from the store: onboarding can import
    // before this view model's state has loaded them.
    // Off the main thread: the decode, an install check per item and the
    // snapshot write are no work for it.
    // A backup file the user picked: Nebula's own, or another launcher's,
    // whose home screen is brought over.
    // Read first, import after: the user confirms in between, told whether the
    // file replaces settings too or only the home screen.
    internal suspend fun readBackupFile(uri: android.net.Uri): PickedBackup = withContext(Dispatchers.IO) {
        BackupFiles.read(getApplication(), uri)
    }

    // Nebula: what another launcher's backup has that this phone can use.
    internal suspend fun importOffer(picked: PickedBackup.Other) = withContext(Dispatchers.IO) {
        com.jwlei.nebula.data.imports.ImportOffer.of(picked.layout, importPhone())
    }

    // [pick] is what to take of another launcher's backup; Supernova's own
    // comes whole.
    internal suspend fun importPicked(
        picked: PickedBackup,
        pick: com.jwlei.nebula.data.imports.ImportPick?,
        preview: Boolean = false
    ): LauncherRepository.ImportResult = withContext(Dispatchers.IO) { importPickedNow(picked, pick, preview) }

    private suspend fun importPickedNow(
        picked: PickedBackup,
        pick: com.jwlei.nebula.data.imports.ImportPick?,
        preview: Boolean
    ): LauncherRepository.ImportResult =
        when (picked) {
            is PickedBackup.Own -> repository.importBackup(
                picked.json, catalog.placeKeeper(getApplication()), widgetBoundCheck(), preview = preview
            )
            is PickedBackup.Other -> repository.importLayout(
                com.jwlei.nebula.data.imports.PickedLayout(
                    onThisPhone(picked.layout),
                    checkNotNull(pick) { "nothing picked to import" }
                ),
                preferences.snapshot(),
                importPhone(),
                widgetBoundCheck(),
                preview = preview
            )
        }

    private fun importPhone() = LayoutConverter.Phone(
        activityFor = catalog::launchActivity,
        appName = appNames(),
        encodeIcon = { bytes ->
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?.let(com.jwlei.nebula.data.GalleryIconCodec::encode)
        },
        widgetName = ::widgetName,
        widgetPadding = ::defaultWidgetPadding,
        actionLabel = {
            getApplication<Application>().getString(com.jwlei.nebula.ui.settings.EnumLabels.of(it))
        },
        installed = catalog.placeKeeper(getApplication()),
        profileOf = com.jwlei.nebula.data.ProfileKeys.here(getApplication())::serial,
        groupNames = importGroupNames()
    )

    // Another launcher's layout as this phone has it: its palette colours
    // the colours they are here, an icon pack it doesn't have left out.
    private fun onThisPhone(
        layout: com.jwlei.nebula.data.imports.ForeignLayout
    ): com.jwlei.nebula.data.imports.ForeignLayout {
        val app = getApplication<Application>()
        val packs = app.appGraph.iconPacks.availablePacks().map { it.packageName }.toSet()
        val resolved = com.jwlei.nebula.data.imports.PhonePalette.applied(app, layout)
        return resolved.copy(iconLook = resolved.iconLook?.withPacks { it in packs })
    }

    // Installed apps' names, for imported icons that come with none (#610):
    // the loaded list, or the phone's when onboarding imports before it is.
    private fun appNames(): (String, String, Long) -> String? {
        val names by lazy {
            state.value.apps.ifEmpty { catalog.listLaunchableApps() }
                .associate { "${it.userSerial}/${it.packageName}/${it.className}" to it.label }
        }
        return { packageName, className, userSerial -> names["$userSerial/$packageName/$className"] }
    }

    private fun importGroupNames(): com.jwlei.nebula.data.imports.GroupNames {
        val app = getApplication<Application>()
        return com.jwlei.nebula.data.imports.GroupNames(
            folder = app.getString(R.string.folder),
            tab = app.getString(R.string.group_type_tab),
            categories = mapOf(
                "phone" to app.getString(R.string.import_tab_contacts),
                "internet" to app.getString(R.string.import_tab_internet),
                "games" to app.getString(R.string.category_games),
                "media" to app.getString(R.string.import_tab_media),
                "utility" to app.getString(R.string.import_tab_utilities),
                "settings" to app.getString(R.string.settings)
            )
        )
    }

    // The name of an installed widget, by its provider's "package/class".
    private fun widgetName(provider: String, userSerial: Long): String? {
        val component = android.content.ComponentName.unflattenFromString(provider)
        val app = getApplication<Application>()
        return catalog.userForSerial(userSerial)
            ?.let { android.appwidget.AppWidgetManager.getInstance(app).getInstalledProvidersForProfile(it) }
            ?.firstOrNull { it.provider == component }
            ?.loadLabel(app.packageManager)
    }

    // The backup stores a toggle for Android's default widget padding.
    // Nebula's host removes that padding and uses a single inset in dp.
    private fun defaultWidgetPadding(provider: String): Int? {
        val component = android.content.ComponentName.unflattenFromString(provider) ?: return null
        val app = getApplication<Application>()
        val padding = AppWidgetHostView.getDefaultPaddingForWidget(app, component, null)
        return (padding.left / app.resources.displayMetrics.density).roundToInt()
    }

    // Whether a widget id is still bound here, to that provider.
    private fun widgetBoundCheck(): (Int, String?) -> Boolean {
        val manager = android.appwidget.AppWidgetManager.getInstance(getApplication())
        val hostIds = com.jwlei.nebula.widget.NebulaWidgetHost(
            getApplication(), com.jwlei.nebula.widget.NebulaWidgetHost.HOST_ID
        ).appWidgetIds.toSet()
        return { id, provider ->
            id in hostIds && provider != null &&
                manager.getAppWidgetInfo(id)?.provider?.flattenToString() == provider
        }
    }

    data class FreeSpot(val page: Int, val cellX: Int, val cellY: Int)

    // Where a tapped "Add to Home" puts something: the page given when it has
    // room, else the next page with room (then the ones before it), else a
    // new page after the last, which the pager shows once the item is on it.
    // Null only when no page has room and no more pages can be added.
    fun freeSpotFrom(page: Int, spanX: Int = 1, spanY: Int = 1): FreeSpot? {
        val current = state.value
        val model = current.model
        val shown = maxOf(
            1,
            model.pageCount,
            (model.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1) + 1
        )
        val start = page.coerceIn(0, shown - 1)
        for (p in (start until shown) + (0 until start)) {
            firstFreeWorkspaceCell(p, spanX, spanY)?.let { return FreeSpot(p, it.first, it.second) }
        }
        val fits = spanX <= current.prefs.home.gridCols && spanY <= current.prefs.home.gridRows
        return if (fits && shown < LauncherRepository.MAX_PAGES) FreeSpot(shown, 0, 0) else null
    }

    // Null when the page has no free area of the requested size.
    fun firstFreeWorkspaceCell(page: Int, spanX: Int = 1, spanY: Int = 1): Pair<Int, Int>? {
        val current = state.value
        return WorkspaceGeometry.findFreeCell(
            model = current.model,
            page = page,
            spanX = spanX,
            spanY = spanY,
            cols = current.prefs.home.gridCols,
            rows = current.prefs.home.gridRows
        )
    }

    private companion object {
        // How deep a drawer folder's badge follows the folders inside it.
        const val BADGE_FOLDER_DEPTH = 4
        // The session's automatic backup: the first write and one retry.
        const val AUTO_BACKUP_TRIES = 2
        // The icon size settings' top.
        const val MAX_ICON_RESOLUTION = 2f
        // An icon's own size, which the resolutions are times of.
        private const val ICON_BASE_DP = 48f
        // How long a package-callback rescan waits for its burst to settle.
        const val REFRESH_COALESCE_MS = 300L
        // How long the first frame may wait for the startup warm before the
        // workspace is allowed to draw regardless.
        const val STARTUP_VALVE_MS = 1500L
        // ...and how much longer it then waits for the icon configuration
        // itself, before drawing with whatever the catalog has.
        const val STARTUP_VALVE_GIVE_UP_MS = 3500L
        // Categories with fewer apps than this don't earn a smart folder.
        const val SMART_FOLDER_MIN_APPS = 3
        // ...and on a fresh install, nor do ones with more than this.
        const val SMART_FOLDER_FRESH_INSTALL_MAX_APPS = 4
    }
}
