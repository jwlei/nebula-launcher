package com.jwlei.nebula.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.ui.LabelConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart

class LauncherPreferences(private val context: Context) {

    // A plain setting is one key written. The setters that read first or
    // write several keys keep their own edit block.
    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        context.nebulaStore.edit { it[key] = value }
    }

    // Any one setting, held to its range: LauncherPreferences.set(Pref.gridRows, 7).
    suspend fun <T : Any> set(spec: PrefSpec<T>, value: T) {
        context.nebulaStore.edit { spec.write(it, value) }
    }

    // Several settings in one edit, as the first run's looks write them.
    suspend fun setAll(writes: List<PrefWrite<*>>) {
        if (writes.isEmpty()) return
        context.nebulaStore.edit { target -> writes.forEach { it.into(target) } }
    }

    companion object {
        // Enough to put most of a phone's apps in Recently used order.
        private const val RECENT_LAUNCHES_MAX = 100
        private const val SMART_ID_PREFIX = "smart:"
        const val MAX_RECENT_SEARCHES = 8

        // Every LauncherPrefs field to its key (see Pref), so a setting that
        // reads also restores. homePromptShown and the other gate flags are
        // device-local state, not settings, and stay out of both.
        fun writeAll(target: MutablePreferences, prefs: LauncherPrefs) = PrefStoreFormat.write(target, prefs)

        // updateDrawerGroups inside an edit that writes more than the groups.
        internal fun editDrawerGroups(
            prefs: MutablePreferences,
            transform: (List<DrawerGroup>) -> List<DrawerGroup>
        ) {
            val stored = prefs[Pref.drawerGroups.key].orEmpty()
            val undecodable = stored.filter { DrawerGroup.decode(it) == null }
            val groups = stored.mapNotNull { DrawerGroup.decode(it) }
            val changed = transform(groups)
            prefs[Pref.drawerGroups.key] = (undecodable + changed.map { it.encode() }).toSet()
            // Nebula: a folder that goes leaves the drawer dock with it, or
            // its cell stayed there, blank and in use.
            val gone = foldersGone(groups, changed)
            // And a tab that goes takes its favorites row's pins along.
            val tabsGone = TopRowPins.tabsGone(groups, changed)
            if (gone.isEmpty() && tabsGone.isEmpty()) return
            editDrawerExtras(prefs) {
                it.copy(dock = it.dock.withoutFolders(gone), topRow = it.topRow.withoutTabs(tabsGone))
            }
        }

        // Nebula: the same for what DrawerExtras holds. A text this build
        // can't read all of is kept beside the one written over it.
        internal fun editDrawerExtras(prefs: MutablePreferences, transform: (DrawerExtras) -> DrawerExtras) {
            val text = prefs[Pref.drawerExtras.key].orEmpty()
            val stored = DrawerExtras.decode(text)
            val next = transform(stored)
            if (next == stored) return
            if (!DrawerExtras.reads(text)) prefs[StoreKeys.unreadDrawerExtras] = text
            prefs[Pref.drawerExtras.key] = next.encode()
        }

        // Nebula: and for what LabelConfig holds.
        internal fun editLabelConfig(prefs: MutablePreferences, transform: (LabelConfig) -> LabelConfig) {
            val stored = LabelConfig.decode(prefs[Pref.labelConfig.key].orEmpty())
            val next = transform(stored)
            if (next != stored) prefs[Pref.labelConfig.key] = next.encode()
        }

        // Nebula: what Jump to page and Choose a folder to open open from the
        // settings, as their pages or folder change (BoundTargets).
        internal fun editTargets(prefs: MutablePreferences, follow: (LauncherPrefs) -> LauncherPrefs) {
            val before = decode(prefs)
            val after = follow(before)
            fun <T : Any> write(pref: PrefSpec<T>, value: (LauncherPrefs) -> T) {
                if (value(after) != value(before)) PrefWrite(pref, value(after)).into(prefs)
            }
            write(Pref.gestureBindings) { it.gestures.gestureBindings }
            write(Pref.homeButtonAction) { it.gestures.homeButtonAction }
            write(Pref.homeScreens) { it.home.homeScreens }
            write(Pref.shortcutMenus) { it.privacy.shortcutMenus }
            editDrawerExtras(prefs) { DrawerExtras.of(after) }
        }

        // The read-side twin: what the store holds, on LauncherPrefs' defaults.
        fun decode(values: Preferences): LauncherPrefs = PrefStoreFormat.read(values)

        // What the settings come to once `writes` land, worked out the way
        // the store reads them back, so it compares equal to what the store
        // then holds.
        fun applied(prefs: LauncherPrefs, writes: List<PrefWrite<*>>): LauncherPrefs {
            val target = mutablePreferencesOf()
            writeAll(target, prefs)
            writes.forEach { it.into(target) }
            return decode(target)
        }

        // The stored drawer groups once a smart-folder regeneration lands:
        // the user's own groups as they were, plus the generated folders.
        fun withSmartGroups(stored: Set<String>, generated: List<DrawerGroup>, dismissed: Set<String>): Set<String> {
            val userGroups = stored.filterNot { DrawerGroup.decode(it)?.smart == true }.toSet()
            val userDecoded = userGroups.mapNotNull { DrawerGroup.decode(it) }
            val userNames = userDecoded.map { it.name }.toSet()
            val userIds = userDecoded.map { it.id }.toSet()
            // A smart folder moved in the list keeps its place when it's
            // generated again.
            val smartOrder = stored.mapNotNull { DrawerGroup.decode(it) }
                .filter { it.smart }
                .associate { smartKey(it) to it.order }
            return userGroups + generated
                // Never shadow a user-created group of the same name (or of
                // the key's, its English one), or bring back a dismissed one.
                .filterNot { it.name in userNames || it.id in userNames || it.id in dismissed }
                // A generated folder's id is its category's key, unless a
                // user group holds that id (one from before ids, renamed since).
                .map {
                    val id = if (it.id in userIds) SMART_ID_PREFIX + it.id else it.id
                    it.copy(smart = true, order = smartOrder[it.id] ?: it.order, id = id).encode()
                }
        }

        // The category (SmartCategory.key) a smart folder is for.
        fun smartKey(group: DrawerGroup): String = group.id.removePrefix(SMART_ID_PREFIX)

        // The smart folders under their names in the language in use
        // ([names], by category key); everything else about them, and every
        // other group, stays. Only a smart folder still has the name it was
        // made with: a rename makes it the user's.
        fun withSmartNames(groups: List<DrawerGroup>, names: Map<String, String>): List<DrawerGroup> = groups.map {
            val name = names[smartKey(it)]
            if (it.smart && name != null && name != it.name) it.copy(name = name) else it
        }
    }

    suspend fun writeAll(prefs: LauncherPrefs) {
        context.nebulaStore.edit { writeAll(it, prefs) }
    }

    // distinctUntilChanged: unrelated store writes (the model document, a
    // gate flag) otherwise re-emit an equal snapshot and re-render the UI.
    // Decoded off the main thread: every store write (a layout edit too)
    // re-reads the whole store, and the collectors are on the main thread.
    val flow: Flow<LauncherPrefs> = context.nebulaStore.data.map(::decode).distinctUntilChanged()
        .onEach {
            // Pin requests can place items before the launcher view model exists.
            WorkspaceGeometry.allowSubgrid = it.home.subgrid
            WorkspaceGeometry.gridPrecision = it.widgets.widgetPrecision
            latest = it
        }
        .flowOn(kotlinx.coroutines.Dispatchers.Default)

    // The settings as last read, for whoever can't wait for the flow: a
    // screen picks its accent color before it inflates anything, and its
    // view model has no state of its own yet. The process reads them once
    // at start (snapshot), so there is always an answer by then.
    @Volatile
    var latest: LauncherPrefs? = null
        private set

    suspend fun saveDrawerGroup(group: DrawerGroup) {
        context.nebulaStore.edit { prefs ->
            val others = prefs[Pref.drawerGroups.key].orEmpty()
                .filterNot { DrawerGroup.decode(it)?.id == group.id }
                .toSet()
            // Empty groups are kept: a group is created before its apps are
            // picked, and only explicit deletion removes one.
            prefs[Pref.drawerGroups.key] = others + group.encode()
        }
    }

    // Every group edit as one read-modify-write of the stored set. Callers
    // used to save a whole group copied from the list the screen was drawn
    // from, which trails the store by a write: tick two apps in a group's
    // checklist quickly and the second save, built on a copy without the
    // first app, took it back out. Entries that don't decode are kept.
    suspend fun updateDrawerGroups(transform: (List<DrawerGroup>) -> List<DrawerGroup>) {
        context.nebulaStore.edit { prefs -> editDrawerGroups(prefs, transform) }
    }

    // Nebula: the groups and what DrawerExtras holds in one edit, for a
    // change to both: in two, the drawer would draw its tabs half changed.
    suspend fun updateDrawerTabs(
        groups: (List<DrawerGroup>) -> List<DrawerGroup>,
        extras: (DrawerExtras) -> DrawerExtras
    ) {
        context.nebulaStore.edit { prefs ->
            editDrawerGroups(prefs, groups)
            editDrawerExtras(prefs, extras)
        }
    }

    // Nebula: what DrawerExtras holds alone, read and written in one edit.
    suspend fun updateDrawerExtras(transform: (DrawerExtras) -> DrawerExtras) {
        context.nebulaStore.edit { prefs -> editDrawerExtras(prefs, transform) }
    }

    // Nebula: the same for the labels' own settings by place (LabelConfig).
    suspend fun updateLabelConfig(transform: (LabelConfig) -> LabelConfig) {
        context.nebulaStore.edit { prefs -> editLabelConfig(prefs, transform) }
    }

    // Nebula: and for the shortcuts each app's menu lists (ShortcutMenus).
    suspend fun updateShortcutMenus(transform: (ShortcutMenus) -> ShortcutMenus) {
        context.nebulaStore.edit { prefs ->
            val stored = ShortcutMenus.decode(prefs[Pref.shortcutMenus.key].orEmpty())
            val next = transform(stored)
            if (next != stored) prefs[Pref.shortcutMenus.key] = next.encode()
        }
    }

    suspend fun setGestureBinding(gesture: String, encoded: String) {
        context.nebulaStore.edit { prefs ->
            val current = prefs[Pref.gestureBindings.key].orEmpty()
                .filterNot { it.startsWith("$gesture:") }
                .toSet()
            prefs[Pref.gestureBindings.key] = current + encoded
        }
    }

    suspend fun setAppHidden(key: String, hidden: Boolean) {
        context.nebulaStore.edit { prefs ->
            val current = prefs[Pref.hiddenApps.key].orEmpty()
            prefs[Pref.hiddenApps.key] = if (hidden) current + key else current - key
        }
    }

    suspend fun setSearchBarWidget(id: Int, provider: String, expectedId: Int? = null): Int {
        var previous = 0
        context.nebulaStore.edit {
            val current = it[Pref.searchBarWidgetId.key] ?: 0
            if (expectedId != null && current != expectedId) return@edit
            previous = current
            it[Pref.searchBarWidgetId.key] = id
            it[Pref.searchBarWidgetProvider.key] = provider
        }
        return previous
    }

    // Smart Folders bookkeeping: one atomic edit replaces every smart-marked
    // group so a regeneration can never interleave with a user edit. The
    // dismissed keys are read (and [dismiss] joins them) in that same edit:
    // on a fresh install the launcher's own first pass can land after the
    // wizard's, and must still leave out the folders that one left out. A
    // pass that started before Smart Folders went off writes nothing.
    suspend fun replaceSmartGroups(groups: List<DrawerGroup>, dismiss: Set<String> = emptySet()) {
        context.nebulaStore.edit { prefs ->
            if (prefs[Pref.smartFolders.key] == false) return@edit
            val dismissed = prefs[Pref.smartFoldersDismissed.key].orEmpty() + dismiss
            if (dismiss.isNotEmpty()) prefs[Pref.smartFoldersDismissed.key] = dismissed
            prefs[Pref.drawerGroups.key] =
                withSmartGroups(prefs[Pref.drawerGroups.key].orEmpty(), groups, dismissed)
        }
    }

    // Nebula: the Smart folders sheet's Confirm, in one edit: the switch on,
    // the kind chosen, the categories deleted and back, and the smart groups
    // as ticked. A folder that goes, or is a tab from now on, leaves the
    // drawer dock and whatever held it.
    suspend fun confirmSmartGroups(outcome: SmartGroupPlan.Outcome, kind: SmartKind) {
        context.nebulaStore.edit { prefs ->
            prefs[Pref.smartFolders.key] = true
            val dismissed = prefs[Pref.smartFoldersDismissed.key].orEmpty() - outcome.revive + outcome.dismiss
            prefs[Pref.smartFoldersDismissed.key] = dismissed
            val stored = prefs[Pref.drawerGroups.key].orEmpty()
            val made = withSmartGroups(stored, outcome.groups, dismissed)
            val before = stored.mapNotNull(DrawerGroup::decode)
            val after = made.mapNotNull(DrawerGroup::decode)
            val gone = SmartGroupPlan.foldersGone(before, after, outcome.dismiss)
            // A tab whose category is only empty for now is not one of them.
            val unticked = before.filter { smartKey(it) in outcome.dismiss }
            val tabsGone = TopRowPins.tabsGone(unticked, after)
            prefs[Pref.drawerGroups.key] = SmartGroupPlan.withoutFolders(made, gone)
            editDrawerExtras(prefs) {
                it.copy(
                    smartKind = kind,
                    smartConfirmed = SmartGroupPlan.confirmedAfter(it.smartConfirmed, outcome),
                    dock = it.dock.withoutFolders(gone),
                    topRow = it.topRow.withoutTabs(tabsGone)
                )
            }
        }
    }

    suspend fun dismissSmartGroup(key: String) {
        context.nebulaStore.edit {
            it[Pref.smartFoldersDismissed.key] = it[Pref.smartFoldersDismissed.key].orEmpty() + key
        }
    }

    suspend fun clearDismissedSmartGroups() {
        context.nebulaStore.edit { it.remove(Pref.smartFoldersDismissed.key) }
    }

    suspend fun removeSmartGroups() = updateDrawerGroups { groups -> groups.filterNot { it.smart } }

    suspend fun setFolderShowCount(value: Boolean) = put(Pref.folderShowCount.key, value)

    suspend fun setThemeSchedule(startMinute: Int, endMinute: Int) {
        context.nebulaStore.edit {
            it[Pref.themeScheduleStart.key] = Pref.themeScheduleStart.clamped(startMinute)
            it[Pref.themeScheduleEnd.key] = Pref.themeScheduleEnd.clamped(endMinute)
        }
    }

    suspend fun setPopupActionIcons(value: Boolean) = put(Pref.popupActionIcons.key, value)

    // Recent search queries: device-local usage data like launchCounts,
    // newest first, deduplicated case-insensitively, capped at 8.
    suspend fun recentSearches(): List<String> =
        decodeRecents(context.nebulaUsageStore.data.first()[UsageKeys.searchRecents])

    suspend fun recordSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.nebulaUsageStore.edit { prefs ->
            val current = decodeRecents(prefs[UsageKeys.searchRecents])
            prefs[UsageKeys.searchRecents] =
                (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) })
                    .take(MAX_RECENT_SEARCHES)
                    .joinToString("\n")
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.nebulaUsageStore.edit { prefs ->
            prefs[UsageKeys.searchRecents] = decodeRecents(prefs[UsageKeys.searchRecents])
                .filterNot { it == query }
                .joinToString("\n")
        }
    }

    private fun decodeRecents(raw: String?): List<String> =
        raw.orEmpty().split('\n').filter { it.isNotBlank() }

    // Device-local dock page state for dockRememberPosition.
    suspend fun searchAppTab(): String? = context.nebulaUsageStore.data.first()[UsageKeys.searchAppTab]

    suspend fun setSearchAppTab(name: String) {
        context.nebulaUsageStore.edit { it[UsageKeys.searchAppTab] = name }
    }

    // Nebula: Change icon's line of icon packs, and the What's new card.
    suspend fun recentIconPacks(): List<String> =
        RecentPacks.decode(context.nebulaUsageStore.data.first()[UsageKeys.recentIconPacks])

    suspend fun noteIconPack(pack: String) {
        context.nebulaUsageStore.edit {
            it[UsageKeys.recentIconPacks] = RecentPacks.noted(it[UsageKeys.recentIconPacks], pack)
        }
    }

    suspend fun whatsNewSeen(): Long? = context.nebulaUsageStore.data.first()[UsageKeys.whatsNewSeen]

    suspend fun setWhatsNewSeen(versionCode: Long) {
        context.nebulaUsageStore.edit { it[UsageKeys.whatsNewSeen] = versionCode }
    }

    // Nebula: the "Finish updating" guide (UpdateGuideGate).
    suspend fun updatedAcrossRename(): Boolean =
        context.nebulaUsageStore.data.first()[UsageKeys.updatedAcrossRename] == true

    suspend fun oldGrants(): Set<String> = context.nebulaUsageStore.data.first()[UsageKeys.oldGrants].orEmpty()

    suspend fun updateGuide(): String? = context.nebulaUsageStore.data.first()[UsageKeys.updateGuide]

    suspend fun keepUpdateGuide(kept: String) {
        context.nebulaUsageStore.edit { it[UsageKeys.updateGuide] = kept }
    }

    // Nebula: the drawer's New tab (NewApps). Empty first: the screen doesn't
    // wait for this store.
    val newAppsFlow: Flow<Set<String>> = context.nebulaUsageStore.data
        .map { it[UsageKeys.newApps].orEmpty() }
        .onStart { emit(emptySet()) }
        .distinctUntilChanged()

    // Nebula: the keys of the new apps not opened yet, which have a dot. Its
    // time is looked at again whenever seen emits: no timer runs for it.
    fun unopenedFlow(seen: Flow<Long>): Flow<Set<String>> = combine(
        context.nebulaUsageStore.data.map { it[UsageKeys.unopened].orEmpty() }.distinctUntilChanged(),
        flow.map { it.badge }.distinctUntilChanged(),
        seen
    ) { marks, badge, _ -> NewApps.dotted(marks, badge, System.currentTimeMillis()) }
        .onStart { emit(emptySet()) }
        .distinctUntilChanged()

    // Nebula: an uninstalled package's apps are on neither.
    suspend fun forgetNewApps(packageName: String, userSerial: Long) {
        editNewApps { NewApps.without(it, packageName, userSerial) }
        context.nebulaUsageStore.edit { usage ->
            val before = usage[UsageKeys.unopened].orEmpty()
            val after = NewApps.without(before, packageName, userSerial)
            if (after != before) usage[UsageKeys.unopened] = after
        }
    }

    suspend fun editNewApps(change: (Set<String>) -> Set<String>) {
        context.nebulaUsageStore.edit { prefs ->
            val before = prefs[UsageKeys.newApps].orEmpty()
            val after = change(before)
            if (after != before) prefs[UsageKeys.newApps] = after
        }
    }

    // The apps installed since the last scan, put where new apps go. Two
    // screens scan at once: whichever takes them first has them.
    suspend fun placeNewApps(apps: List<LaunchableApp>) = placeNew { usage ->
        val until = usage[UsageKeys.newAppsUntil]
        val latest = NewApps.latest(until, apps)
        if (latest != until) usage[UsageKeys.newAppsUntil] = latest
        NewApps.since(until, apps)
    }

    // Nebula: a shortcut into the drawer's list. It goes where a new app does,
    // but not by its time, as a scan's: an app installed just before it would
    // count as seen. Added again, it stays where it was put.
    suspend fun addDrawerShortcut(added: DrawerShortcut, entry: LaunchableApp) {
        val known = DrawerExtras.of(snapshot()).shortcuts.any(added::isSameAs)
        updateDrawerExtras { it.withShortcut(added) }
        if (!known) placeNew { listOf(entry) }
    }

    private suspend fun placeNew(found: (MutablePreferences) -> List<LaunchableApp>) {
        val prefs = snapshot()
        val groups = prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode)
        val tabs = groups.filter { it.type == DrawerGroupType.TAB }.map { it.id }
        val target = NewApps.target(prefs, tabs)
        val placed = NewApps.placed(groups, com.jwlei.nebula.ui.DrawerTabSet.hidesAll(prefs, tabs.isNotEmpty()))
        var fresh = emptySet<String>()
        context.nebulaUsageStore.edit { usage ->
            val new = found(usage)
            fresh = NewApps.sorted(new, prefs).mapTo(HashSet(), NewApps::keyOf)
            val now = System.currentTimeMillis()
            val marks = usage[UsageKeys.unopened].orEmpty()
            val kept = if (usage[UsageKeys.oldDotsGone] == true) marks else NewAppDot.DAY.still(marks, now)
            usage[UsageKeys.oldDotsGone] = true
            val marked = NewApps.marked(kept, new, now)
            if (marked != marks) usage[UsageKeys.unopened] = marked
            // Those placed since have left New for good.
            val before = usage[UsageKeys.newApps].orEmpty()
            val after = before - placed + if (target == NewApps.NEW_TAB) fresh else emptySet()
            if (after != before) usage[UsageKeys.newApps] = after
        }
        if (target in tabs && fresh.isNotEmpty()) {
            updateDrawerGroups { all -> all.map { if (it.id == target) it.copy(members = it.members + fresh) else it } }
        }
    }

    suspend fun setDockPageState(value: Int) {
        context.nebulaUsageStore.edit { it[UsageKeys.dockPageState] = value.coerceAtLeast(0) }
    }

    // 0 unless the remember pref is on, so a stale saved page can't leak.
    suspend fun restoredDockPage(): Int {
        if (context.nebulaStore.data.first()[Pref.dockRememberPosition.key] != true) return 0
        return (context.nebulaUsageStore.data.first()[UsageKeys.dockPageState] ?: 0).coerceAtLeast(0)
    }

    // Read once at process start so the theme is set before any inflation.
    suspend fun snapshot(): LauncherPrefs = flow.first()

    // Redraw all icons (Icons and labels): every catalog listening drops its icons.
    val iconCacheClearsFlow: Flow<Long> = context.nebulaStore.data
        .map { it[StoreKeys.iconCacheCleared] ?: 0L }
        .distinctUntilChanged()

    suspend fun requestIconCacheClear() = put(StoreKeys.iconCacheCleared, System.currentTimeMillis())

    // Nebula: the labels' own font file changed: every screen draws again.
    val labelFontChangesFlow: Flow<Long> = context.nebulaStore.data
        .map { it[StoreKeys.labelFontChanged] ?: 0L }
        .distinctUntilChanged()

    suspend fun noteLabelFontChange() = put(StoreKeys.labelFontChanged, System.currentTimeMillis())

    // Launch-count bookkeeping for most-used sort. Encoded "key=count"; one
    // set rewrite per launch, in the usage store's own small file.
    val launchCountsFlow: Flow<Map<String, Int>> = context.nebulaUsageStore.data.map { values ->
        values[UsageKeys.launchCounts].orEmpty().mapNotNull { entry ->
            val key = entry.substringBeforeLast('=')
            val count = entry.substringAfterLast('=').toIntOrNull() ?: return@mapNotNull null
            key to count
        }.toMap()
    }

    // App keys, most recently opened first.
    val recentLaunchesFlow: Flow<List<String>> = context.nebulaUsageStore.data.map { values ->
        values[UsageKeys.recentLaunches].orEmpty()
            .sortedByDescending { it.substringAfterLast('=').toLongOrNull() ?: 0L }
            .map { it.substringBeforeLast('=') }
    }

    suspend fun recordLaunch(key: String) {
        context.nebulaUsageStore.edit { prefs ->
            val current = prefs[UsageKeys.launchCounts].orEmpty()
            val existing = current.firstOrNull { it.substringBeforeLast('=') == key }
            val count = existing?.substringAfterLast('=')?.toIntOrNull() ?: 0
            prefs[UsageKeys.launchCounts] = (current - setOfNotNull(existing)) + "$key=${count + 1}"
            prefs[UsageKeys.unopened]?.let { prefs[UsageKeys.unopened] = NewApps.opened(it, setOf(key)) }
            val recents = prefs[UsageKeys.recentLaunches].orEmpty()
                .filterNot { it.substringBeforeLast('=') == key } + "$key=${System.currentTimeMillis()}"
            prefs[UsageKeys.recentLaunches] = recents
                .sortedByDescending { it.substringAfterLast('=').toLongOrNull() ?: 0L }
                .take(RECENT_LAUNCHES_MAX)
                .toSet()
        }
    }

    suspend fun homePromptShown(): Boolean {
        return context.nebulaStore.data.first()[StoreKeys.homePromptShown] ?: false
    }

    suspend fun markHomePromptShown() = put(StoreKeys.homePromptShown, true)

    // Writes the screen's starting grid into any grid key that has never
    // been set, once per install. Keys the user (or a restored backup) has
    // already written are left alone, and a second call is a no-op, so an
    // upgrade on a phone changes nothing: the phone profile is the default
    // the store already fell back to.
    suspend fun applyDeviceProfileOnce(profile: DeviceProfile) {
        context.nebulaStore.edit { values ->
            if (values[StoreKeys.deviceProfileApplied] == true) return@edit
            if (values[Pref.gridCols.key] == null) values[Pref.gridCols.key] = profile.gridCols
            if (values[Pref.gridRows.key] == null) values[Pref.gridRows.key] = profile.gridRows
            if (values[Pref.dockCount.key] == null) values[Pref.dockCount.key] = profile.dockCount
            listOf(
                Pref.iconScale.key, Pref.dockIconScale.key,
                Pref.drawerIconScale.key, Pref.folderIconScale.key
            ).forEach { key ->
                if (values[key] == null) values[key] = profile.iconScale
            }
            values[StoreKeys.deviceProfileApplied] = true
        }
    }

    // Onboarding gate twin of homePromptShown: device-local, never backed up.
    suspend fun onboardingDone(): Boolean {
        return context.nebulaStore.data.first()[StoreKeys.onboardingDone] ?: false
    }

    suspend fun markOnboardingDone() = put(StoreKeys.onboardingDone, true)

    // Whether the fresh-install home screen has been planted (or its one
    // shot spent).
    suspend fun defaultLayoutSeeded(): Boolean =
        context.nebulaStore.data.first()[StoreKeys.defaultLayoutSeeded] == true

    // One-shot claim on the fresh-install layout, true only for the call that
    // took it. A single DataStore edit does the check and the write, so two
    // racing callers (the wizard opening and the wizard finishing, say) can
    // never both plant a copy.
    suspend fun claimDefaultLayoutSeed(): Boolean {
        var claimed = false
        context.nebulaStore.edit { values ->
            if (values[StoreKeys.defaultLayoutSeeded] == true) return@edit
            values[StoreKeys.defaultLayoutSeeded] = true
            claimed = true
        }
        return claimed
    }

    // Wizard completion writes both gate flags in ONE edit: two sequential
    // writes leave a half-finished gate (onboarding done, home prompt not
    // marked) if the scope is cancelled between them - observed in the wild
    // from an interrupted first run.
    suspend fun markOnboardingComplete() {
        context.nebulaStore.edit { writeOnboardingComplete(it) }
    }

    // Nebula: the step a first run was left on (OnboardingResume), or null.
    suspend fun onboardingStep(): Int? = context.nebulaStore.data.first()[StoreKeys.onboardingStep]

    suspend fun keepOnboardingStep(step: Int) = put(StoreKeys.onboardingStep, step)
}

// A confirmed restore completes setup even when the restored layout is empty.
internal fun LauncherPreferences.Companion.writeRestored(target: MutablePreferences, prefs: LauncherPrefs) {
    writeAll(target, prefs)
    target.remove(StoreKeys.retiredFolderSortAz)
    writeOnboardingComplete(target)
}

private fun writeOnboardingComplete(target: MutablePreferences) {
    target[StoreKeys.onboardingDone] = true
    target[StoreKeys.homePromptShown] = true
    // Nebula: a finished first run is never opened again on a step.
    target.remove(StoreKeys.onboardingStep)
}
