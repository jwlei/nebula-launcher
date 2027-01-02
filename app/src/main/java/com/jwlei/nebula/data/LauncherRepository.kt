package com.jwlei.nebula.data

import android.content.Context
import android.content.res.Resources
import android.util.AtomicFile
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jwlei.nebula.data.imports.ScreenImport
import com.jwlei.nebula.modes.HomePiece
import com.jwlei.nebula.modes.HomePlace
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.LauncherModes
import com.jwlei.nebula.ui.openFolderName
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import com.jwlei.nebula.modes.PieceRoom
import com.jwlei.nebula.modes.ScreenKind
import com.jwlei.nebula.modes.homePiece
import com.jwlei.nebula.R
import com.jwlei.nebula.runLogged
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

class LauncherRepository(private val context: Context) {

    // encodeDefaults keeps schema fields (version, userSerial, ...) present in
    // persisted JSON even when they equal their defaults, so migrations can
    // trust what they read back.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Nebula: a backup from a newer build may hold a choice this one doesn't
    // know (a new shape, style or effect): that setting falls back to its
    // default rather than the whole file reading as no backup at all.
    private val backupJson = Json(json) { coerceInputValues = true }

    // flowOn keeps the whole-document JSON decode off whichever thread
    // collects; the state combine reads through this. A stored layout this
    // build can't read shows as an empty one, but stays as it is (decode).
    // The store re-emits on every write to it, a changed setting included:
    // the document is decoded only when its own text has moved.
    val modelFlow: Flow<LauncherModel> = context.nebulaStore.data
        .map { prefs -> prefs[StoreKeys.model] }
        .distinctUntilChanged()
        .map { raw -> decode(raw) ?: LauncherModel(version = CURRENT_MODEL_VERSION) }
        .distinctUntilChanged()
        .flowOn(kotlinx.coroutines.Dispatchers.Default)

    // The last document decoded, by its text: an edit starts from the
    // layout the flow has already decoded instead of decoding it again.
    @Volatile
    private var lastDecoded: Pair<String, LauncherModel>? = null

    // Null for a stored layout that doesn't decode, one written by a newer
    // build say (an older one installed over it can't read its new types).
    // Nothing is ever written over it (mutate), so installing a build that
    // can read it brings it back; a copy is kept in files/ as well.
    private fun decode(raw: String?): LauncherModel? {
        if (raw == null) return LauncherModel(version = CURRENT_MODEL_VERSION)
        val cached = lastDecoded?.takeIf { it.first == raw }?.second
        return cached ?: decodeDocument(raw)?.also { lastDecoded = raw to it }
    }

    private fun decodeDocument(raw: String): LauncherModel? {
        return runCatching { json.decodeFromString<LauncherModel>(raw) }
            .onFailure { failure ->
                // Into the shared log too: this is the failure a tester most
                // needs to be able to send.
                com.jwlei.nebula.Diagnostics.caught("read the stored layout; leaving it untouched", failure)
                runCatching {
                    val copy = File(context.filesDir, "unreadable_model.json")
                    if (!copy.exists() || copy.readText() != raw) copy.writeText(raw)
                }
            }
            .getOrNull()
            ?.let(ModelMigrations::migrate)
    }

    // The retired folder A-Z setting (StoreKeys.retiredFolderSortAz): left
    // on, every folder is sorted once so none looks different; either way
    // the key goes. Not over a layout this build can't read.
    suspend fun retireFolderSortAz() {
        lock.withLock {
            val values = context.nebulaStore.data.first()
            val on = values[StoreKeys.retiredFolderSortAz] ?: return
            val current = decode(values[StoreKeys.model]) ?: return
            val sorted = if (on) FolderSort.allSorted(current) else current
            context.nebulaStore.edit { prefs ->
                if (sorted != current) prefs[StoreKeys.model] = json.encodeToString(sorted)
                prefs.remove(StoreKeys.retiredFolderSortAz)
            }
        }
    }

    // False while the stored layout can't be decoded: nothing may act on the
    // empty stand-in, like the widget sweep freeing every id it doesn't see.
    suspend fun modelReadable(): Boolean = decode(context.nebulaStore.data.first()[StoreKeys.model]) != null

    suspend fun addAppToWorkspace(
        app: LaunchableApp,
        page: Int,
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        val item = LauncherItem(
            id = id(),
            itemType = ItemType.APP,
            container = ContainerType.WORKSPACE,
            page = page,
            cellX = cellX,
            cellY = cellY,
            workspaceX = workspaceX,
            workspaceY = workspaceY,
            label = app.label,
            packageName = app.packageName,
            className = app.className,
            userSerial = app.userSerial
        )
        addNewWorkspaceItem(item, cols, rows, displace, mergeFolders, mergeTargetId)
    }

    // A new install on the first free cell of the first page with one,
    // checked and placed under the lock: every open screen's view model
    // hears the same install, and only the first to get here adds it.
    suspend fun autoAddApp(app: LaunchableApp, cols: Int, rows: Int) {
        mutateFitted(cols, rows) { current ->
            LauncherModes.onGrid(current) { AutoAdd.place(it, app, id(), cols, rows) }
        }
    }

    suspend fun addShortcutToWorkspace(
        app: LaunchableApp,
        shortcutId: String,
        label: String,
        page: Int,
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        iconBase64: String? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        val item = LauncherItem(
            id = id(),
            itemType = ItemType.SHORTCUT,
            container = ContainerType.WORKSPACE,
            page = page,
            cellX = cellX,
            cellY = cellY,
            workspaceX = workspaceX,
            workspaceY = workspaceY,
            label = label,
            packageName = app.packageName,
            className = app.className,
            shortcutId = shortcutId,
            userSerial = app.userSerial,
            iconBase64 = iconBase64
        )
        addNewWorkspaceItem(item, cols, rows, displace, mergeFolders, mergeTargetId)
    }

    // A drawer folder placed on the home screen: a new folder with the
    // group's name, icon and own look, holding the apps and folders given, in
    // their order. The copy is the home screen's own; the drawer group stays as
    // it is.
    suspend fun addFolderToWorkspace(
        group: DrawerGroup,
        contents: List<FolderCopy>,
        page: Int,
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) {
        if (contents.isEmpty()) return
        val looks = drawerFolderLooks()
        val folder = FolderFromDrawer.dressed(
            group,
            LauncherItem(
                id = id(),
                itemType = ItemType.FOLDER,
                container = ContainerType.WORKSPACE,
                page = page,
                cellX = cellX,
                cellY = cellY,
                workspaceX = workspaceX,
                workspaceY = workspaceY,
                label = group.name,
                hideLabel = group.hideLabel
            ),
            looks
        )
        val members = FolderFromDrawer.items(folder.id, contents, ::id, looks)
        mutateFitted(cols, rows) { withNewFolder(it, folder, members, displace, cols, rows) }
    }

    // Nebula: the drawer folders' own looks, by their groups' ids.
    private suspend fun drawerFolderLooks(): Map<String, FolderLook> =
        DrawerExtras.decode(context.nebulaStore.data.first()[Pref.drawerExtras.key].orEmpty()).folderLooks

    // A launcher action, an activity, or a legacy created shortcut: a SHORTCUT
    // item carrying an intentUri (and an optional snapshot icon) rather than an
    // app-shortcut id. launchItem routes on the uri.
    suspend fun addIntentItemToWorkspace(
        intentUri: String,
        label: String,
        iconBase64: String?,
        page: Int,
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) {
        val item = LauncherItem(
            id = id(),
            itemType = ItemType.SHORTCUT,
            container = ContainerType.WORKSPACE,
            page = page,
            cellX = cellX,
            cellY = cellY,
            workspaceX = workspaceX,
            workspaceY = workspaceY,
            label = label,
            intentUri = intentUri,
            iconBase64 = iconBase64
        )
        addNewWorkspaceItem(item, cols, rows, displace, mergeFolders = false)
    }

    suspend fun addAppToDock(app: LaunchableApp, rank: Int, cols: Int, rows: Int, preferredPage: Int = 0) {
        addNewItemToDock(
            LauncherItem(
                id = id(),
                itemType = ItemType.APP,
                container = ContainerType.DOCK,
                rank = rank,
                label = app.label,
                packageName = app.packageName,
                className = app.className,
                userSerial = app.userSerial
            ),
            emptyList(), rank, cols, rows, preferredPage
        )
    }

    suspend fun addShortcutToDock(
        app: LaunchableApp,
        shortcutId: String,
        label: String,
        iconBase64: String?,
        rank: Int,
        cols: Int,
        rows: Int,
        preferredPage: Int = 0
    ) {
        addNewItemToDock(
            LauncherItem(
                id = id(),
                itemType = ItemType.SHORTCUT,
                container = ContainerType.DOCK,
                rank = rank,
                label = label,
                packageName = app.packageName,
                className = app.className,
                shortcutId = shortcutId,
                userSerial = app.userSerial,
                iconBase64 = iconBase64
            ),
            emptyList(), rank, cols, rows, preferredPage
        )
    }

    suspend fun addFolderToDock(
        group: DrawerGroup,
        contents: List<FolderCopy>,
        rank: Int,
        cols: Int,
        rows: Int,
        preferredPage: Int = 0
    ) {
        if (contents.isEmpty()) return
        val looks = drawerFolderLooks()
        val folder = FolderFromDrawer.dressed(
            group,
            LauncherItem(
                id = id(), itemType = ItemType.FOLDER, container = ContainerType.DOCK, rank = rank, label = group.name,
                hideLabel = group.hideLabel
            ),
            looks
        )
        addNewItemToDock(
            folder, FolderFromDrawer.items(folder.id, contents, ::id, looks), rank, cols, rows, preferredPage
        )
    }

    // A new item into a dock slot, with its folder members if it is a folder.
    private suspend fun addNewItemToDock(
        item: LauncherItem,
        members: List<LauncherItem>,
        rank: Int,
        cols: Int,
        rows: Int,
        preferredPage: Int
    ) {
        mutateFitted(cols, rows) { withNewDockItem(it, item, members, rank, cols, rows, preferredPage) }
    }

    suspend fun moveItemToWorkspace(
        itemId: String,
        page: Int,
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        workspaceX: Float? = null,
        workspaceY: Float? = null,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        mutateFitted(cols, rows) { original ->
            val current = applyDisplacement(original, displace, itemId, cols, rows) ?: original
            val moving = current.items.firstOrNull { it.id == itemId } ?: return@mutateFitted original
            val target = mergeTarget(current, page, cellX, cellY, itemId, mergeTargetId)

            // Folder semantics win over collision: dropping onto an icon or
            // folder merges as before. Reorder drops (mergeFolders = false)
            // land beside the target instead - the caller already ruled the
            // hover outside the folder centre zone.
            val next = when {
                mergeFolders && target != null && target.itemType == ItemType.FOLDER &&
                    NestedFolders.canHold(current.items, target.id, moving) ->
                    moveIntoFolderModel(current, moving, target.id)
                mergeFolders && target != null && isFolderEligible(moving) && isFolderEligible(target) ->
                    createNewFolderModel(current, moving, target)
                else -> {
                    val moved = moving.copy(
                        container = ContainerType.WORKSPACE,
                        page = page,
                        cellX = cellX,
                        cellY = cellY,
                        workspaceX = workspaceX?.coerceIn(0f, 1f),
                        workspaceY = workspaceY?.coerceIn(0f, 1f),
                        folderId = null,
                        rank = 0
                    ).let {
                        // A large icon in Grid precision's steps (#19).
                        if (moving.isLargeIcon && workspaceX != null && workspaceY != null) {
                            LargeIconSteps.droppedAt(it, workspaceX, workspaceY, LargeIcons.Grid(cols, rows))
                        } else {
                            it
                        }
                    }
                    // Occupied destination: relocate to the nearest free
                    // cell, or bounce the drop entirely (with any
                    // displacement undone) when the page is full.
                    val placed = resolvePlacement(current, moved, cols, rows) ?: return@mutateFitted original
                    current.copy(items = current.items.map { if (it.id == placed.id) placed else it })
                }
            }
            // An app taken out of a folder may leave too little of it to
            // stay a folder.
            if (moving.container == ContainerType.FOLDER) withSparseFolderDissolved(next, moving.folderId) else next
        }
    }

    // Nebula: the dock's ranks for a new number of rows (DockRows), on every
    // screen, each with its own columns (countOf a screen's key).
    suspend fun regridDock(countOf: (String) -> Int, from: Int, grid: DockSpans.Grid) {
        mutate { current -> DockRows.regridEvery(current, countOf, from, grid) }
    }

    // Nebula: Expandable dock turned off: the rows above the grid's fold go,
    // and what is in them keeps its place there for the switch's return
    // (DockParked).
    suspend fun parkDockAboveFold(countOf: (String) -> Int, grid: DockSpans.Grid) {
        mutate { current ->
            val parked = DockParked.parkEvery(current, countOf, grid)
            DockRows.regridEvery(parked, countOf, grid.rows, grid.copy(rows = grid.fold))
        }
    }

    // Nebula: an icon dropped on a docked widget's cells lies over it, or
    // takes a free slot of that page or stays where it was where that is not
    // allowed (DockSpans.landing). trade: places with the icon there, though
    // it may be lain over (a screen reader's step along the dock).
    suspend fun moveItemToDock(itemId: String, rank: Int, grid: DockSpans.Grid, trade: Boolean) {
        mutate { current ->
            val over = !trade && grid.overlap == DockSpans.Overlap.ANYTHING
            DockSpans.landing(current, rank, itemId, grid)?.let { at ->
                val moved = if (over) DockLayers.laidOver(current, itemId, at) else movedToDock(current, itemId, at)
                DockLayers.raised(current, moved, itemId, grid)
            } ?: current
        }
    }

    // Nebula: a placed widget dropped on the dock cell `hit` (DockSpans).
    // page: the home pages' columns and rows.
    suspend fun moveWidgetToDock(itemId: String, hit: Int, grid: DockSpans.Grid, page: Pair<Int, Int>) {
        mutate { current -> DockSpans.docked(current, itemId, hit, grid, page) }
    }

    // Nebula: a new widget on the dock, its spans the size asked for. False
    // when the dock has no room for it any more: nothing was added, and its
    // id is the caller's to give back.
    suspend fun addWidgetToDock(widget: LauncherItem, hit: Int, grid: DockSpans.Grid): Boolean {
        var added = false
        mutate { current ->
            val new = widget.copy(id = id(), itemType = ItemType.WIDGET, container = ContainerType.DOCK)
            DockSpans.added(current, new, hit, grid).also { added = it !== current }
        }
        return added
    }

    // Nebula: a docked widget on the cells its resize frame is dragged to
    // (DockSpans.placed).
    suspend fun placeDockWidget(
        itemId: String,
        cells: DockSpans.Cells,
        grid: DockSpans.Grid,
        start: DockSpans.DragStart
    ) {
        mutate { current -> DockSpans.placed(current, itemId, cells, grid, start) }
    }

    // Nebula: a docked widget at another size, in the dock's cells.
    suspend fun resizeDockWidget(itemId: String, spanX: Int, spanY: Int, grid: DockSpans.Grid): Boolean {
        var saved = false
        mutate { current -> DockSpans.resized(current, itemId, spanX, spanY, grid).also { saved = it !== current } }
        return saved
    }

    // The app list went from [before] to [now]: see AppNames and
    // AppRetargets. Icons left on a switched-off activity are looked for on
    // every scan, not only on a change: one may have been left so while the
    // launcher wasn't running, or by an older version. So are app icons an
    // older import left with no name (AppNames.filled, #610).
    suspend fun followApps(
        before: List<LaunchableApp>,
        now: List<LaunchableApp>,
        main: (packageName: String, userSerial: Long) -> String?
    ) {
        AppKeyMoves.moves(before, now).takeIf { it.isNotEmpty() }?.let { moveAppKeys(it) }
        val model = modelFlow.first()
        // Nebula: a missing name is filled in on every home screen too.
        val everywhere = model.copy(items = LauncherModes.itemsOf(model))
        if (before == now && !AppRetargets.needed(model, now) && AppNames.blanks(everywhere, now) == 0) return
        mutate { current ->
            LauncherModes.onEvery(AppRetargets.followedOnEvery(current, before, now, main)) { AppNames.filled(it, now) }
        }
    }

    // What the drawer keeps by activity, moved to the one an app swapped to:
    // its drawer edit in the layout, the rest in the settings. A layout this
    // build can't read is left as it is, as mutate leaves it.
    private suspend fun moveAppKeys(moves: Map<String, String>) = withContext(Dispatchers.Default) {
        lock.withLock {
            context.nebulaStore.edit { prefs ->
                prefs[StoreKeys.model]?.let(::decode)?.let { model ->
                    val overrides = AppKeyMoves.movedOverrides(model.appOverrides, moves)
                    if (overrides != model.appOverrides) {
                        prefs[StoreKeys.model] = json.encodeToString(model.copy(appOverrides = overrides))
                    }
                }
                AppKeyMoves.moveSettings(prefs, moves)
            }
        }
    }

    // A drop on the middle of a dock icon: into the folder there, or a new
    // folder of the two. An item from the drawer comes in new.
    suspend fun mergeIntoDock(item: LauncherItem, rank: Int) {
        mutate { current ->
            val moving = current.items.firstOrNull { it.id == item.id } ?: item
            DockFolders.merged(current, moving, rank, id(), context.getString(R.string.folder))
        }
    }

    suspend fun moveItemIntoFolder(itemId: String, folderId: String) {
        mutate { current ->
            val moving = current.items.firstOrNull { it.id == itemId } ?: return@mutate current
            if (!NestedFolders.canHold(current.items, folderId, moving)) return@mutate current
            moveIntoFolderModel(current, moving, folderId)
        }
    }

    // Select apps' result, in one change: the ticked apps come in as new items
    // (drawer copies), the unticked ones go, and a folder left too small gives
    // way. Returns what it did, for its Undo (undoChanges).
    suspend fun applyFolderChecklist(
        folderId: String,
        added: List<LaunchableApp>,
        removedIds: Set<String>
    ): ItemChange? {
        var change: ItemChange? = null
        mutate { current ->
            FolderChecklist.applied(current, folderId, added.map { app -> app to id() }, removedIds)
                .also { change = ItemChange.between(current, it) }
        }
        return change
    }

    // Nebula: each on its own home screen, and all of them in one write.
    suspend fun undoChanges(changes: List<Pair<ItemChange, UndoHome>>) = mutate { current ->
        changes.fold(current) { model, (change, home) -> home.undone(model, change) }
    }

    // Nebula: a folder in an icon's place, with it and these apps (NewFolders).
    suspend fun addFolderAround(itemId: String, name: String, others: List<LaunchableApp>) =
        mutate { NewFolders.around(it, itemId, id() to name, others.map { app -> app to id() }) }

    // Nebula: what opens it by its name goes by the new one (FolderRename).
    suspend fun renameFolder(folderId: String, name: String) {
        var renamed: FolderRename? = null
        mutate(settings = { prefs, _ -> renamed?.let { LauncherPreferences.editTargets(prefs, it::everywhere) } }) {
            current ->
            val folder = current.items.firstOrNull { it.id == folderId && it.itemType == ItemType.FOLDER }
                ?: return@mutate current
            val rename = folderRename(FolderTarget(inDrawer = false, folderId), folder.label, name.trim())
            renamed = rename
            val next = current.copy(
                items = current.items.map { if (it.id == folderId) it.copy(label = name.trim()) else it }
            )
            LauncherModes.onEvery(next, rename::on)
        }
    }

    // Nebula: the same for a drawer folder, whose own name is with the
    // drawer's groups.
    suspend fun drawerFolderRenamed(groupId: String, from: String, to: String) {
        val rename = folderRename(FolderTarget(inDrawer = true, groupId), from, to)
        mutate { LauncherModes.onEvery(it, rename::on) }
        context.nebulaStore.edit { LauncherPreferences.editTargets(it, rename::everywhere) }
    }

    private fun folderRename(target: FolderTarget, from: String, to: String) =
        FolderRename(target, context.openFolderName(from), context.openFolderName(to))

    // A placed shortcut's own label (a pinned shortcut, a launcher action,
    // a picked activity). An app icon's rename is an app override instead.
    suspend fun renameShortcut(itemId: String, label: String) {
        val name = label.trim()
        if (name.isEmpty()) return
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId && it.itemType == ItemType.SHORTCUT) it.copy(label = name) else it
                }
            )
        }
    }

    // A shortcut's own Edit, saved in one write: its name (blank keeps the
    // one it has), hidden label, custom icon, shape and style. An empty edit
    // is stored as none.
    suspend fun editShortcut(itemId: String, label: String, edit: AppOverride) {
        mutate { current ->
            current.copy(items = current.items.map { ShortcutEdits.apply(it, itemId, label, edit) })
        }
    }

    suspend fun removeItem(itemId: String) {
        mutate { current -> ItemRemoval.removed(current, itemId) }
    }

    // Nebula: a private app's icons off every home screen, in one change.
    // Returns what it did to each, for its Undo (undoChanges).
    suspend fun removePrivateCopies(key: String): List<ItemChange> {
        var changes = emptyList<ItemChange>()
        mutate { current ->
            val (left, lost) = PrivateCopies.removedEverywhere(current, key, ownUserSerial)
            changes = lost
            left
        }
        return changes
    }

    // Undo for a removal: re-adds the captured items verbatim. The first
    // workspace item goes back to its original cell when free, else the
    // nearest free cell; folder members re-attach by their kept folderId.
    // Items whose ids still exist (double-undo, races) are skipped.
    // home: the home screen they were on, shown or not by now.
    suspend fun restoreItems(items: List<LauncherItem>, home: UndoHome) = mutate { home.restored(it, items) }

    // A home or dock folder moved into the drawer (FolderToDrawer): it leaves
    // the home screen and its groups come in with one write, so neither side
    // is ever saved without the other. Null, and nothing changed, when it
    // holds no app a drawer group can.
    suspend fun moveFolderToDrawer(folderId: String, target: DrawerTarget, cols: Int, rows: Int): FolderMove? {
        val unnamed = context.getString(R.string.folder)
        var moved: MovedFolder? = null
        mutateFitted(
            cols, rows,
            groups = { stored -> moved?.let { FolderToDrawer.withGroupsAdded(stored, it.groups, target) } ?: stored },
            extras = { it.copy(folderLooks = it.folderLooks + moved?.looks.orEmpty()) }
        ) { current ->
            moved = FolderToDrawer.moved(current, folderId, target, unnamed, DrawerGroup::newId)
            moved?.home ?: current
        }
        return moved?.move
    }

    // Undo of that move, with one write too: its groups go, and the home
    // screen gets back what it took away or changed, as it was.
    suspend fun undoFolderMove(move: FolderMove, home: UndoHome) = mutate(
        groups = { stored -> FolderToDrawer.withGroupsRemoved(stored, move.groupIds) },
        extras = { it.copy(folderLooks = it.folderLooks - move.groupIds) }
    ) { home.replaced(it, move.items) }

    // Undo of a removal that dissolved the folder: what took the folder's
    // place gives way, and the folder comes back as it was.
    suspend fun replaceItems(items: List<LauncherItem>, home: UndoHome) = mutate { home.replaced(it, items) }

    suspend fun addWidget(
        page: Int,
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        appWidgetId: Int,
        provider: String,
        label: String,
        spanX: Int,
        spanY: Int,
        // Neighbours a drag previewed aside; re-validated like every other
        // displacement, and dropped wholesale if the layout moved on.
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        // The provider's profile, so a restore finds a work widget again.
        userSerial: Long = 0L,
        // Nebula: placed as a Widget stack, with this first widget in it.
        stackStyle: StackStyle? = null
    ) {
        val widget = LauncherItem(
            id = id(),
            itemType = ItemType.WIDGET,
            container = ContainerType.WORKSPACE,
            page = page,
            cellX = cellX,
            cellY = cellY,
            spanX = spanX.coerceAtLeast(1),
            spanY = spanY.coerceAtLeast(1),
            appWidgetId = appWidgetId,
            widgetProvider = provider,
            label = label,
            userSerial = userSerial,
            stackStyle = stackStyle
        )
        mutateFitted(cols, rows) { original ->
            val current = applyDisplacement(original, displace, null, cols, rows) ?: original
            // The widget is already bound by now, so if the layout changed
            // while it was being configured, keep it at the requested spot as
            // a last resort rather than dropping it.
            val placed = resolvePlacement(current, widget, cols, rows) ?: widget
            current.copy(items = current.items + placed)
        }
    }

    // Provider/grid constraint validation happens in the UI layer (WidgetSizing);
    // the repository enforces only occupancy and the >=1 floor. The anchor cell
    // moves along with the span when resizing from the top or left edge.
    // False when the resize was refused (nothing saved), so the caller can
    // put the widget and its frame back.
    // rect is in cells, on the widget's steps (WidgetUnits).
    suspend fun resizeWidget(itemId: String, rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int): Boolean {
        var saved = false
        mutateFitted(cols, rows) { current ->
            val widget = current.items.firstOrNull { it.id == itemId && it.itemType == ItemType.WIDGET }
                // Nebula: an icon or a folder, whose neighbours move aside.
                ?: return@mutateFitted LargeIcons.withCells(current, itemId, rect, LargeIcons.Grid(cols, rows))
                    ?.also { saved = true } ?: current
            val width = (rect.right - rect.left).coerceIn(WidgetUnits.MIN_SPAN, cols.toFloat())
            val height = (rect.bottom - rect.top).coerceIn(WidgetUnits.MIN_SPAN, rows.toFloat())
            // Nebula: one hanging over the grid's edge (Fine positioning)
            // keeps to its own bounds, not the grid's.
            val left = rect.left.coerceIn(if (widget.overhangs) FinePlacement.range(width, cols) else 0f..cols - width)
            val over = FinePlacement.range(height, rows, FinePlacement.TOP_REACH)
            val down = if (widget.overhangs) over else 0f..rows - height
            val top = rect.top.coerceIn(down)
            val area = WorkspaceGeometry.CellRect(left, top, left + width, top + height)
            // Items already under the widget were let in there (widget
            // overlap, overlap when placing); like the frame's room check,
            // the resize only has to keep clear of the rest. Counted, they
            // refused every resize, shrinking included.
            val underneath = WorkspaceGeometry.idsOverlapping(
                current, widget.page, WorkspaceGeometry.itemRect(widget, cols, rows), cols, rows
            )
            if (!FinePlacement.hasRoom(current, widget, area, cols to rows, underneath + widget.id)) {
                return@mutateFitted current
            }
            saved = true
            current.copy(
                items = current.items.map {
                    if (it.id == itemId) WorkspaceGeometry.widgetOverhanging(it, area, cols, rows) else it
                }
            )
        }
        return saved
    }

    // Nebula: a widget onto `rect` (in cells) from Fine positioning, which
    // may leave it past the grid's edge (FinePlacement). False when it was
    // refused (the spot was taken meanwhile), so the caller can put it back.
    suspend fun placeWidgetFinely(itemId: String, rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int): Boolean {
        var saved = false
        mutateFitted(cols, rows) { current ->
            val widget = current.items.firstOrNull { it.id == itemId && it.itemType == ItemType.WIDGET }
                ?: return@mutateFitted current
            val placed = WorkspaceGeometry.widgetOverhanging(widget, rect, cols, rows)
            val underneath = WorkspaceGeometry.idsOverlapping(
                current, widget.page, WorkspaceGeometry.itemRect(widget, cols, rows), cols, rows
            )
            val clear = FinePlacement.hasRoom(
                current, placed.copy(overhangs = true), rect, cols to rows, underneath + itemId
            )
            if (!clear) return@mutateFitted current
            saved = true
            current.copy(items = current.items.map { if (it.id == itemId) placed else it })
        }
        return saved
    }

    // Nebula: a widget's own margins, each side apart; the one Margin from
    // before goes, its sides now in these.
    suspend fun setWidgetMargins(itemId: String, room: OwnRoom?) = editWidget(itemId) {
        it.copy(widgetMargins = room?.bounded(0, SurfaceSpacing.MARGIN_MAX)?.orNull(), widgetPadding = null)
    }

    // Nebula: the widget's content zoom (WidgetScale); null is 100 %.
    suspend fun setWidgetScale(itemId: String, percent: Int?) =
        editWidget(itemId) { it.copy(widgetScale = WidgetScale.stored(percent)) }

    // Nebula: a widget's own precision, null to follow Grid precision.
    suspend fun setWidgetPrecision(itemId: String, level: Int?) =
        editWidget(itemId) { it.copy(widgetPrecision = level?.takeIf { l -> l in WidgetUnits.LEVELS && l > 1 }) }

    // Nebula: a stack's look and layout.
    suspend fun setStackStyle(itemId: String, style: StackStyle) =
        editWidget(itemId) { it.copy(stackStyle = style.bounded()) }

    private suspend fun editWidget(itemId: String, edit: (LauncherItem) -> LauncherItem) {
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId && it.itemType == ItemType.WIDGET) edit(it) else it
                }
            )
        }
    }

    // Nebula: Tile background in an icon's or a folder's Edit.
    // style: its own colours, null for the Widgets look.
    suspend fun setTileBackground(itemId: String, on: Boolean, style: com.jwlei.nebula.ui.theme.SurfaceStyle?) {
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId) it.copy(tileBackground = on, tileStyle = style) else it
                }
            )
        }
    }

    suspend fun restackItem(itemId: String, toFront: Boolean) {
        mutate { current ->
            current.copy(items = WorkspaceGeometry.restacked(current.items, itemId, toFront))
        }
    }

    suspend fun setFolderSwipeToOpen(folderId: String, on: Boolean) {
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == folderId && it.itemType == ItemType.FOLDER) it.copy(swipeToOpen = on) else it
                }
            )
        }
    }

    suspend fun setFolderHideLabel(folderId: String, hide: Boolean) {
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == folderId && it.itemType == ItemType.FOLDER) it.copy(hideLabel = hide) else it
                }
            )
        }
    }

    // Nebula: how one placed folder opens (FolderLook); null follows the settings.
    suspend fun setFolderLook(folderId: String, look: FolderLook?) {
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == folderId && it.itemType == ItemType.FOLDER) it.copy(folderLook = look) else it
                }
            )
        }
    }

    // Nebula (F3): every placed folder's own look at once, by folder id:
    // Reset all to Folder settings writes none, its Undo what each had.
    suspend fun setFolderLooks(looks: Map<String, FolderLook>) {
        mutate { current ->
            current.copy(
                items = current.items.map {
                    if (it.itemType == ItemType.FOLDER) it.copy(folderLook = looks[it.id]) else it
                }
            )
        }
    }

    suspend fun setSwipeAction(itemId: String, gesture: IconGesture, component: String?, label: String?) {
        mutate { current ->
            current.copy(
                items = current.items.map { if (it.id == itemId) it.withGesture(gesture, component, label) else it }
            )
        }
    }

    // One past every page shown, items on pages past pageCount included:
    // counted from pageCount alone, such a layout added a page nobody saw,
    // and edit mode's "+" then waited for it for the rest of the session.
    suspend fun addPage() {
        mutate { current ->
            val shown = maxOf(
                current.pageCount,
                (current.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1) + 1
            )
            current.copy(pageCount = (shown + 1).coerceAtMost(MAX_PAGES))
        }
    }

    // A new empty page before the first (#376): every page and the home page
    // move one along. Nothing at the page limit.
    suspend fun addPageFirst() {
        renumberPages({ _, page -> page + 1 }) { current ->
            val shown = maxOf(
                current.pageCount,
                (current.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1) + 1
            )
            if (shown >= MAX_PAGES) return@renumberPages current
            current.copy(
                pageCount = shown + 1,
                defaultPage = current.defaultPage + 1,
                items = current.items.map {
                    if (it.container == ContainerType.WORKSPACE) it.copy(page = it.page + 1) else it
                }
            )
        }
    }

    // False when the page wasn't removed: it holds something, or is the last.
    // Nebula: or home, the home screen it is a page of, no longer shows. Asked
    // here, of the model the write is made on: one before it may turn to
    // another home screen (PageRemoval.withoutEmpty).
    suspend fun removePage(page: Int, home: HomePlace): Boolean {
        var removed = false
        renumberPages({ _, target -> PageNumbers.without(target, listOf(page)) }) { current ->
            val left = PageRemoval.withoutEmpty(current, page, home)
            removed = left != null
            left ?: current
        }
        return removed
    }

    // The page and everything on it (#215); null when nothing went (the only
    // page). Widget host ids are the caller's to release.
    suspend fun removePageWithItems(page: Int): RemovedPage? {
        var removed: RemovedPage? = null
        renumberPages({ holder, target -> removed?.gone(holder, target) ?: target }) { current ->
            val result = PageRemoval.removed(current, page) ?: return@renumberPages current
            removed = result.second
            result.first
        }
        return removed
    }

    suspend fun restorePage(removed: RemovedPage) {
        var targets: PageTargets? = null
        mutate(settings = { prefs, _ -> followInSettings(prefs, removed.home, targets) }) { current ->
            PageRemoval.restored(current, removed) { layout ->
                // The page coming back is one to jump to as well.
                val follow = PageTargets(PageRemoval.shownPages(layout) + 1, ::pageName, removed::back)
                targets = follow
                follow.on(layout)
            }
        }
    }

    // Empty pages past the one allowed go (emptyPagesToRemove). The pages
    // after each one move down. Returns the pages removed, by their old
    // numbers, in order.
    suspend fun removeEmptyPages(keep: Set<Int>, keepOne: Boolean = true): List<Int> {
        var removed = emptyList<Int>()
        renumberPages({ _, page -> PageNumbers.without(page, removed) }) { current ->
            removed = emptyPagesToRemove(current, keep, keepOne)
            withoutPages(current, removed)
        }
        return removed
    }

    suspend fun movePage(from: Int, to: Int) {
        renumberPages({ _, page -> PageNumbers.afterMove(page, from, to) }) { current ->
            if (from == to || from !in 0 until current.pageCount || to !in 0 until current.pageCount) {
                return@renumberPages current
            }
            current.copy(
                defaultPage = PageNumbers.afterMove(current.defaultPage, from, to),
                items = current.items.map {
                    if (it.container == ContainerType.WORKSPACE) {
                        it.copy(page = PageNumbers.afterMove(it.page, from, to))
                    } else {
                        it
                    }
                }
            )
        }
    }

    // Nebula: an edit that gives the pages of the home screen that shows other
    // numbers. Jump to page follows its page (PageTargets), on that home
    // screen's icons and in the settings, with the one write. moved: a page's
    // new number, asked for once the edit is made.
    private suspend fun renumberPages(
        moved: (holder: String, page: Int) -> Int,
        edit: (LauncherModel) -> LauncherModel
    ) {
        var targets: PageTargets? = null
        mutate(settings = { prefs, model -> followInSettings(prefs, HomePlace.of(model), targets) }) { current ->
            val next = edit(current)
            if (next == current) return@mutate current
            PageTargets(PageRemoval.shownPages(current), ::pageName, moved).also { targets = it }.on(next)
        }
    }

    // The gestures, the Home button and the drawer dock are every home
    // screen's, and each has pages of its own: they go by the main screen's,
    // not by those of the phone held sideways or unfolded.
    private fun followInSettings(prefs: MutablePreferences, home: HomePlace, targets: PageTargets?) {
        if (targets == null || home.screen != ScreenKind.MAIN) return
        LauncherPreferences.editTargets(prefs) { targets.settings(it, home.mode) }
    }

    private fun pageName(page: Int): String = context.getString(R.string.page_number, page + 1)

    // Nebula: the home screen of another launcher mode (LauncherModes).
    suspend fun showMode(mode: LauncherMode, room: PieceRoom) {
        mutate { current -> LauncherModes.switched(current, mode, room) }
    }

    // Nebula: the home screen of another screen (ScreenLayouts).
    suspend fun showScreen(kind: com.jwlei.nebula.modes.ScreenKind) {
        mutate { current -> com.jwlei.nebula.modes.ScreenLayouts.switched(current, kind, ::id) }
    }

    // That screen's home screen as a new copy of the main one. The layout it
    // replaces goes to Automatic backups first, as before a reset; nothing
    // is replaced when that snapshot couldn't be saved.
    suspend fun restartScreen(kind: com.jwlei.nebula.modes.ScreenKind) {
        val saved = writeAutoBackup(AutoBackupName.Cause.SCREEN)
        check(saved) { "couldn't save the layout before starting the screen again" }
        mutate { current -> com.jwlei.nebula.modes.ScreenLayouts.startedAgain(current, kind, ::id) }
    }

    // Nebula: the List launcher put on this home screen from the widget
    // picker (ListLauncherProvider), as a piece. One a home screen: its views
    // are one of each, so a second is refused (false).
    suspend fun addListLauncher(
        piece: LauncherItem,
        cols: Int,
        rows: Int,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ): Boolean {
        val list = HomePiece.LIST
        var added = false
        mutateFitted(cols, rows) { original ->
            if (original.items.any { it.homePiece == list }) return@mutateFitted original
            added = true
            val current = applyDisplacement(original, displace, null, cols, rows) ?: original
            current.copy(items = current.items + (resolvePlacement(current, piece, cols, rows) ?: piece))
        }
        return added
    }

    // Nebula: the home search bar as a piece of this home screen
    // (BarPieceSync), near the row asked for. One a home screen: asked for
    // again, nothing is added.
    suspend fun addBarPiece(piece: LauncherItem, cols: Int, rows: Int) {
        mutateFitted(cols, rows) { current ->
            if (current.items.any { it.homePiece == HomePiece.BAR }) return@mutateFitted current
            // A free row first, whatever Overlap when placing allows: it
            // wasn't dropped there by hand.
            val free = WorkspaceGeometry.nearestFreeCell(
                current, piece.page, piece.spanX / 2f, piece.cellY + piece.spanY / 2f,
                piece.spanX, piece.spanY, cols, rows
            )?.let { piece.copy(cellX = it.first, cellY = it.second) }
            current.copy(items = current.items + (free ?: resolvePlacement(current, piece, cols, rows) ?: piece))
        }
    }

    suspend fun removeBarPiece() {
        mutate { current ->
            current.items.filter { it.homePiece == HomePiece.BAR }
                .fold(current) { model, item -> ItemRemoval.removed(model, item.id) }
        }
    }

    suspend fun fillListDock() {
        mutate { current -> com.jwlei.nebula.modes.ListDock.filled(current, ::id) }
    }

    suspend fun setDefaultPage(page: Int) {
        mutate { current -> current.copy(defaultPage = page.coerceIn(0, current.pageCount - 1)) }
    }

    // Widgets are bound for the launcher's own user: the picker lists only
    // that profile's providers, and widget items don't record a user.
    private val ownUserSerial: Long by lazy {
        context.getSystemService(android.os.UserManager::class.java)
            ?.getSerialNumberForUser(android.os.Process.myUserHandle()) ?: 0L
    }

    suspend fun removeItemsForPackage(packageName: String, userSerial: Long) {
        mutate { current ->
            LauncherModes.onEvery(current) {
                PackageRemoval.applied(it, packageName, userSerial, ownUserSerial)
            }
        }
    }

    suspend fun setAppOverride(key: String, transform: (AppOverride) -> AppOverride) {
        mutate { current ->
            val updated = transform(current.appOverrides[key] ?: AppOverride())
            current.copy(
                appOverrides = if (updated.isEmpty()) {
                    current.appOverrides - key
                } else {
                    current.appOverrides + (key to updated)
                }
            )
        }
    }

    suspend fun clearAppOverride(key: String) {
        mutate { current -> current.copy(appOverrides = current.appOverrides - key) }
    }

    // One placed app's own Edit (AppItemEdits): `label` is the app's own
    // name, what the copy shows with no name of its own; null edit = none.
    suspend fun setItemAppEdit(itemId: String, label: String, edit: AppOverride?) {
        mutate { current ->
            current.copy(items = current.items.map { item ->
                if (item.id == itemId && item.itemType == ItemType.APP) {
                    item.copy(label = label, appEdit = edit)
                } else {
                    item
                }
            })
        }
    }

    // A folder's Sort: its apps ranked A-Z, an order it then keeps.
    suspend fun sortFolder(folderId: String) {
        mutate { FolderSort.sorted(it, folderId) }
    }

    suspend fun undoFolderSort(folderId: String, orderedIds: List<String>, home: UndoHome) =
        mutate { home.reordered(it, folderId, orderedIds) }

    // An app moved inside the open folder: the members in the order it shows.
    suspend fun reorderFolder(folderId: String, orderedIds: List<String>) {
        mutate { FolderSort.reordered(it, folderId, orderedIds) }
    }

    suspend fun setFolderIconRaw(folderId: String, raw: Boolean) {
        mutate { current ->
            current.copy(items = current.items.map { item ->
                if (item.id == folderId) item.copy(iconRaw = raw) else item
            })
        }
    }

    suspend fun setFolderIcon(folderId: String, pack: String?, drawableName: String?, base64: String? = null) {
        mutate { current ->
            current.copy(items = current.items.map { item ->
                if (item.id == folderId) {
                    item.copy(customIconPack = pack, customIconName = drawableName, iconBase64 = base64)
                } else {
                    item
                }
            })
        }
    }

    // Nebula: Icons by place (PlacedIcons): what the change replaced, for Undo.
    suspend fun editPlacedIcons(change: (LauncherModel) -> LauncherModel): Map<String, AppOverride?> {
        var replaced = emptyMap<String, AppOverride?>()
        mutate { current -> change(current).also { replaced = PlacedIcons.replaced(current, it) } }
        return replaced
    }

    suspend fun resetCustomIcons(kinds: Set<CustomIcons.Kind>) {
        mutate { CustomIcons.reset(it, kinds) }
    }

    suspend fun resetHiddenLabels(apps: List<LaunchableApp>) {
        mutate { HiddenLabels.reset(it, apps) }
    }

    // Feed cards (model v5). Upsert-by-id so the editor's save path is one
    // call for both create and edit. An existing card keeps its slot: the
    // stored order is the feed's order within each group, and a pin/edit
    // must not shuffle it.
    suspend fun upsertFeedCard(card: com.jwlei.nebula.feed.FeedCard) {
        mutate { current ->
            val cards = current.feedCards
            val saved = if (cards.any { it.id == card.id }) {
                cards.map { if (it.id == card.id) card else it }
            } else {
                cards + card
            }
            // One card at a time fills the page: the one just saved takes
            // it from whichever card had it.
            current.copy(
                feedCards = if (card.fillPage) {
                    saved.map { if (it.id == card.id) it else it.copy(fillPage = false) }
                } else {
                    saved
                }
            )
        }
    }

    // The card's key stays in feedOrder, so an Undo puts it back where it
    // stood; the next reorder drops it.
    suspend fun removeFeedCard(cardId: String) {
        mutate { current ->
            current.copy(feedCards = current.feedCards.filterNot { it.id == cardId })
        }
    }

    // Undo after a delete: the card back in its old slot of the list.
    suspend fun restoreFeedCard(card: com.jwlei.nebula.feed.FeedCard, index: Int) {
        mutate { current ->
            val cards = current.feedCards.filterNot { it.id == card.id }.toMutableList()
            cards.add(index.coerceIn(0, cards.size), card)
            current.copy(feedCards = cards)
        }
    }

    // The feed's new card order. The cards list is put in the same order,
    // so the drawer, search and the Cards page list them as the feed does.
    suspend fun setFeedOrder(keys: List<String>) {
        mutate { current ->
            val order = com.jwlei.nebula.feed.FeedOrder.resolve(keys, current.feedCards.map { it.id })
            val rank = order.withIndex().associate { it.value to it.index }
            current.copy(
                feedOrder = order,
                feedCards = current.feedCards.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
            )
        }
    }

    // The layout follows the ids Android's own restore re-bound (see
    // WidgetHostRestore): the widgets it describes are already live and still
    // hold their settings. False while the layout can't be read, so the map
    // is kept for a later start rather than dropped.
    suspend fun adoptRestoredWidgetIds(
        oldToNew: Map<Int, Int>,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
    ): Boolean {
        if (!modelReadable()) return false
        mutate { current ->
            LauncherModes.onEvery(current) { RestoredWidgets.withRemappedIds(it, oldToNew, widgetBound) }
        }
        return true
    }

    // Nebula: both as stored; null while the layout can't be read.
    internal suspend fun layoutAndSettings(): Pair<LauncherModel, LauncherPrefs>? {
        val stored = context.nebulaStore.data.first()
        return decode(stored[StoreKeys.model])?.let { it to LauncherPreferences.decode(stored) }
    }

    // Nebula: the widgets the rename lost, back under their new ids or waiting
    // for one, and the rename done with, all in one write (RenamedWidgets).
    internal suspend fun putWidgetsBack(lost: Map<Int, String>, back: Map<Int, Int>) = lock.withLock {
        context.nebulaStore.edit { stored ->
            val model = decode(stored[StoreKeys.model]) ?: return@edit
            val before = LauncherPreferences.decode(stored)
            val after = LostWidgets.settings(before, lost, back)
            val layout = LostWidgets.layout(model, lost.keys, back)
            if (layout != model) stored[StoreKeys.model] = json.encodeToString(layout)
            if (after != before) writeWidgetHolders(stored, after)
            stored.remove(StoreKeys.renameToFinish)
        }
    }

    // Nebula: the settings that keep a widget's id.
    private fun writeWidgetHolders(stored: MutablePreferences, prefs: LauncherPrefs) {
        Pref.homeScreens.write(stored, prefs.home.homeScreens)
        Pref.searchBarWidgetId.write(stored, prefs.search.searchBarWidgetId)
        Pref.searchBarWidgetProvider.write(stored, prefs.search.searchBarWidgetProvider)
        LauncherPreferences.editDrawerExtras(stored) { DrawerExtras.of(prefs) }
    }

    // Nebula: the id a waiting widget was bound under. False, with nothing
    // written, when none waits there any more (WaitingWidgets).
    internal suspend fun bindWaiting(waiting: WaitingWidget, provider: String, id: Int): Boolean = lock.withLock {
        var given = false
        context.nebulaStore.edit { stored ->
            val model = decode(stored[StoreKeys.model]) ?: return@edit
            val layout = WaitingWidgets.layout(model, waiting, provider, id)
            val prefs = WaitingWidgets.settings(LauncherPreferences.decode(stored), waiting, provider, id)
            if (layout != null) stored[StoreKeys.model] = json.encodeToString(layout)
            if (prefs != null) writeWidgetHolders(stored, prefs)
            given = layout != null || prefs != null
        }
        given
    }

    // Nebula: what each automatic backup says of the drawer dock's widgets
    // (withDockProviders), the newest first, read as they are asked for.
    internal fun dockProvidersInBackups(): Sequence<Map<String, String>> = autoBackups().asSequence().mapNotNull {
        runLogged("read the dock's widgets in ${it.name}") {
            val prefs = json.parseToJsonElement(RenamedClasses.text(it.readText())).jsonObject["prefs"]?.jsonObject
            DrawerExtras.decode(prefs?.get("drawerExtras")?.jsonPrimitive?.content.orEmpty()).dock.providers
        }.getOrNull()
    }

    // Sets a bound widget as a card's featured content. The old host id (if
    // any) is freed by the caller before this runs.
    // Nebula: a widget item's widgets, one or a stack: one added, taken out,
    // or, restored without a live id, bound again.
    suspend fun editStack(itemId: String, edit: (List<StackedWidget>) -> List<StackedWidget>) =
        mutate { WidgetStacks.edited(it, itemId, edit) }

    // A widget bound to a card. Add card's Widget saves nothing until the
    // widget is bound, so a card that doesn't exist yet is made here, at the
    // end of the feed (a cancelled pick leaves no empty card behind), and
    // made as a new widget card is: without its background.
    suspend fun setCardWidget(cardId: String, appWidgetId: Int, provider: String) {
        mutate { current ->
            val known = current.feedCards.any { it.id == cardId }
            val cards = current.feedCards.takeIf { known }
                ?: (current.feedCards + com.jwlei.nebula.feed.FeedCard.newWidgetCard(cardId))
            current.copy(feedCards = cards.map { card ->
                if (card.id == cardId) {
                    card.copy(
                        featuredType = com.jwlei.nebula.feed.FeaturedType.WIDGET.name,
                        featuredTarget = appWidgetId.toString(),
                        appWidgetId = appWidgetId,
                        widgetProvider = provider
                    )
                } else {
                    card
                }
            })
        }
    }

    // Rolling local snapshots so a bad layout edit is recoverable without the
    // user having exported anything. Kept out of the export path's way.
    private val autoBackupDir: File get() = File(context.filesDir, "auto_backups")

    // Whether the snapshot was written. Nebula: its name says why, and how
    // much was on the home screen (AutoBackupName).
    suspend fun writeAutoBackup(cause: AutoBackupName.Cause): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            runLogged("write automatic backup") {
                writeAutoBackup(context.nebulaStore.data.first(), cause)
            }.isSuccess
        }
    }

    private fun writeAutoBackup(values: Preferences, cause: AutoBackupName.Cause) {
        val payload = encodeBackup(values)
        check(autoBackupDir.isDirectory || autoBackupDir.mkdirs()) { "couldn't create the backup directory" }
        val items = AutoBackupName.homeItems(decode(values[StoreKeys.model])?.items.orEmpty())
        val written = File(autoBackupDir, AutoBackupName.of(System.currentTimeMillis(), id(), cause, items))
        writeAtomically(written, payload)
        // The newest by name are kept, but never at the cost of the one
        // just written: a clock set back names it older than the rest, and
        // the snapshot taken before a reset or an import must survive.
        // Nebula: and the oldest of each of the last seven days (AutoBackupKeep).
        val files = autoBackups()
        val gone = AutoBackupKeep.deleted(
            files.map { it.name }, written.name, System.currentTimeMillis(), java.time.ZoneId.systemDefault()
        )
        files.filter { it.name in gone }.forEach { it.delete() }
        // Only asked for here: it copies on a thread of its own.
        BackupFolder.copy(context, ::autoBackups)
    }

    fun autoBackups(): List<File> =
        autoBackupDir.listFiles { file -> file.isFile && AutoBackupName.PATTERN.matches(file.name) }
            ?.sortedByDescending { it.name.removeSuffix(".json") }.orEmpty()

    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        encodeBackup(context.nebulaStore.data.first())
    }

    // Nebula: the drawer dock keeps a widget by its id alone, so the backup
    // says whose each is: a restore can then tell the widget from a dead id,
    // or from another widget that has the id on that phone.
    private fun withDockProviders(prefs: LauncherPrefs): LauncherPrefs {
        val extras = DrawerExtras.of(prefs)
        val ids = extras.dock.widgetIds()
        if (ids.isEmpty()) return prefs
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        val providers = ids.mapNotNull { id ->
            runCatching { manager.getAppWidgetInfo(id) }.getOrNull()?.provider?.flattenToString()
                ?.let { DrawerDock.widgetKey(id) to it }
        }.toMap()
        return prefs.withDrawer {
            copy(drawerExtras = extras.copy(dock = extras.dock.copy(providers = providers)).encode())
        }
    }

    private fun encodeBackup(values: Preferences): String {
        val model = checkNotNull(decode(values[StoreKeys.model])) { "the current layout is unreadable" }
        val prefs = withDockProviders(LauncherPreferences.decode(values))
        val payload = BackupPayload(
            version = BlurTenths.BACKUP_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            model = model,
            prefs = prefs,
            widgetLooks = com.jwlei.nebula.widget.KeptLooks.collect(context, WidgetPlace.all(model, prefs)),
            themes = com.jwlei.nebula.ui.theme.SavedThemes(context).all(),
            workProfiles = PhoneProfiles.workOf(context)
        )
        return json.encodeToString(payload)
    }

    // A manual restore can recover an unreadable layout. Keep its raw document
    // for a newer build without rotating out a usable snapshot.
    private fun snapshotBeforeReplace(values: Preferences, cause: AutoBackupName.Cause) {
        val raw = values[StoreKeys.model]
        if (raw != null && decode(raw) == null) {
            writeAtomically(File(context.filesDir, "unreadable_model.json"), raw)
            return
        }
        writeAutoBackup(values, cause)
    }

    private fun writeAtomically(file: File, contents: String) {
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(contents.toByteArray())
            output.fd.sync()
        } catch (failure: java.io.IOException) {
            atomic.failWrite(output)
            throw failure
        }
        atomic.finishWrite(output)
        check(file.isFile) { "couldn't finalize ${file.name}" }
    }

    data class ImportResult(
        val restored: Int,
        // Nebula: the apps not on this phone (SkippedApps).
        val droppedApps: List<SkippedApp>,
        val widgetsNeedingRebind: Int,
        // Another launcher's items Nebula has no place for.
        val leftOut: Int = 0,
        // Nebula: the parts of another launcher's backup besides its home
        // screen, and whether that came too.
        val home: Boolean = true,
        val tabs: Int = 0,
        val folders: Int = 0,
        val names: Int = 0,
        val hidden: Int = 0,
        // Nebula: the settings another launcher's home screen changes to
        // fit, named before it is confirmed (ImportChanges).
        val changes: Set<com.jwlei.nebula.data.imports.ImportChange> = emptySet()
    ) {
        val droppedMissingApps: Int get() = droppedApps.size

        // What an import tells the user, a sentence for each count:
        // "Restored 12 items. Skipped 1 missing app." Nebula: before it is
        // confirmed, not the first, which helps no one choose; and the
        // missing apps are named on a line under their sentence; not after
        // it, in a toast, which Android 12 and later cut at two lines.
        fun summary(res: Resources, preview: Boolean = false): String {
            val total = R.plurals.backup_imported_count
            val counts = listOf(
                total to restored,
                R.plurals.backup_dropped_apps to droppedMissingApps,
                R.plurals.backup_widgets_rebind to widgetsNeedingRebind,
                R.plurals.backup_left_out to leftOut
            ).filter { (text, count) -> if (text == total) home && !preview else count > 0 }
                .map { (text, count) ->
                    val sentence = res.getQuantityString(text, count, count)
                    val names = if (preview && text == R.plurals.backup_dropped_apps) {
                        SkippedApps.line(droppedApps)
                    } else {
                        ""
                    }
                    if (names.isEmpty()) sentence else "$sentence\n$names\n"
                }
            val parts = listOf(
                R.string.import_count_tabs to tabs,
                R.string.import_count_folders to folders,
                R.string.import_count_names to names,
                R.string.import_count_hidden to hidden
            ).filter { (_, count) -> count > 0 }.map { (text, count) -> res.getString(text, count) }
            return (counts + parts).joinToString(" ").replace("\n ", "\n").trim()
        }
    }

    suspend fun importBackup(
        raw: String,
        isInstalled: (packageName: String, userSerial: Long) -> Boolean,
        // Whether this id is still bound here, to this provider: a backup of
        // this same install, with its widget still up.
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean,
        // Off when there is nothing to keep (an unreadable store, emptied):
        // its empty snapshot would push a real backup out.
        snapshotFirst: Boolean = true,
        preview: Boolean = false
    ): ImportResult = restore(readBackup(raw), isInstalled, widgetBound, snapshotFirst, preview)

    // Nebula: what a restore of an automatic backup would bring, for its card
    // under Automatic backups (AutoBackupsSheet): what restore() would write,
    // not all the file holds. Only reads.
    suspend fun backupSetup(
        file: File,
        isInstalled: (packageName: String, userSerial: Long) -> Boolean,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
    ): BackupPayload = withContext(Dispatchers.IO) {
        val payload = readBackup(file.readText())
        payload.copy(
            model = RestoredLayout.of(payload.model, isInstalled, widgetBound).model,
            prefs = restoredPrefs(payload.prefs, widgetBound),
            themes = com.jwlei.nebula.ui.theme.ThemeFiles.restorable(payload.themes)
        )
    }

    // One of Nebula's own backups, brought up to this build and this
    // phone's profiles. Throws for a file that is none.
    private suspend fun readBackup(written: String): BackupPayload {
        // Nebula: made before its own classes were renamed, it names them.
        val raw = RenamedClasses.text(written)
        val payload = runCatching { backupJson.decodeFromString<BackupPayload>(raw) }.getOrElse {
            throw com.jwlei.nebula.data.imports.UnreadableBackupException(R.string.import_not_a_backup)
        }
        val current = if (payload.version < BlurTenths.BACKUP_VERSION) {
            // From before blur in tenths, and before the index button's
            // switch was drawerSearchShow (IndexButtonMove).
            val prefs = BlurTenths.fromPercent(payload.prefs).let {
                if (it.drawer.drawerIndexButton != com.jwlei.nebula.ui.DrawerIndexButton.OFF) {
                    it.withDrawer { copy(drawerSearchShow = com.jwlei.nebula.ui.DrawerSearchShow.BOTH) }
                } else {
                    it
                }
            }
            payload.copy(version = BlurTenths.BACKUP_VERSION, prefs = prefs)
        } else {
            payload
        }
        // Nebula: on every home screen, not only the one that shows.
        val named = LauncherModes.onEvery(current.model) { layout ->
            AppNames.restored(
                layout, context.packageName, context.getString(R.string.app_label),
                context.getString(R.string.settings_launcher_label)
            )
        }
        val retired = withRetiredPrefs(raw, withRetiredFolderSort(raw, current.copy(model = named)))
        // Each bar's own search behaviour, folded into one (SearchUnify).
        // A folder's shade and blur, an amount for each place (FolderBehindMove).
        // Even row spacing, Icons and labels' with a page's own over it (EvenRowsMove).
        // The dock background's padding, one with its icons' (DockPaddingMove).
        // Whether All has the apps in folders (FolderAppsMove).
        val prefs = FolderAppsMove.carried(
            DockPaddingMove.carried(
                EvenRowsMove.carried(FolderBehindMove.carried(SearchUnify.carried(retired.prefs)))
            )
        )
        val carried = retired.copy(prefs = prefs)
        // Nebula: before anything is looked up here by its profile.
        val moved = BackupProfiles(ProfileKeys.here(context, carried.workProfiles)).moved(carried)
        val now = LauncherPreferences.decode(context.nebulaStore.data.first())
        return moved.copy(prefs = ImportedLockMethod.applied(moved.prefs, now))
    }

    // Nebula: what a backup held in settings since retired, in the ones
    // that replaced them (RetiredPrefs).
    private fun withRetiredPrefs(raw: String, payload: BackupPayload): BackupPayload {
        val prefs = runCatching { json.parseToJsonElement(raw).jsonObject["prefs"]?.jsonObject }.getOrNull()
        val carried = RetiredPrefs.carried(payload.prefs, RetiredPrefs.fromBackup(prefs))
        // And the search providers of one of Supernova's (OwnProviders).
        return payload.copy(prefs = OwnProviders.carried(carried, prefs))
    }

    // A backup from before the folder A-Z setting was retired, taken with it
    // on: its folders come back sorted, as they showed.
    private fun withRetiredFolderSort(raw: String, payload: BackupPayload): BackupPayload {
        val on = runCatching {
            val prefs = json.parseToJsonElement(raw).jsonObject["prefs"]?.jsonObject
            prefs?.get("folderSortAz")?.jsonPrimitive?.booleanOrNull
        }.getOrNull() == true
        return if (on) payload.copy(model = FolderSort.allSorted(payload.model)) else payload
    }

    // Another launcher's home screen in place of this one: its icons, folders
    // and widgets where they were, the grids sized to hold them. Everything
    // else stays Nebula's: the other settings, per-app looks, feed cards.
    internal suspend fun importLayout(
        picked: com.jwlei.nebula.data.imports.PickedLayout,
        currentPrefs: LauncherPrefs,
        phone: com.jwlei.nebula.data.imports.LayoutConverter.Phone,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean,
        preview: Boolean = false
    ): ImportResult {
        val layout = picked.layout
        val pick = picked.pick
        val current = modelFlow.first()
        val names = if (pick.names) {
            com.jwlei.nebula.data.imports.ImportedAppNames.keyed(layout.names, phone)
        } else {
            emptyMap()
        }
        val named = current.copy(
            appOverrides = com.jwlei.nebula.data.imports.ImportedAppNames.applied(current.appOverrides, names)
        )
        // Nebula: the apps it hid, beside those hidden here.
        val hidden = if (pick.hidden) {
            com.jwlei.nebula.data.imports.ImportedHiddenApps.keyed(layout.hidden, phone)
        } else {
            emptySet()
        }
        val hiding = currentPrefs.withPrivacy { copy(hiddenApps = currentPrefs.privacy.hiddenApps + hidden) }
        val brought = ImportResult(
            0, emptyList(), 0,
            home = pick.home,
            tabs = if (pick.tabs) layout.groups.orEmpty().count { !it.folder } else 0,
            folders = pick.folders.size,
            names = names.keys.count { current.appOverrides[it]?.customLabel == null },
            hidden = (hidden - currentPrefs.privacy.hiddenApps).size
        )
        // Nebula: without its home screen, this one stays exactly as it is,
        // so none of restore's clearing out either.
        if (!pick.home) {
            val prefs = com.jwlei.nebula.data.imports.DrawerImport
                .applied(hiding, layout.groups, pick, phone)
            if (!preview) applyRestore(named, prefs, snapshotFirst = true)
            return brought
        }
        // Nebula: sized for the screen it lands on (ScreenImport).
        val onScreen = ScreenImport.base(hiding, current.screen)
        val converted = com.jwlei.nebula.data.imports.LayoutConverter.convert(layout, onScreen, phone, pick)
        if (converted.items.isEmpty()) {
            throw com.jwlei.nebula.data.imports.UnreadableBackupException(R.string.import_nothing_to_bring)
        }
        val sized = ScreenImport.sized(converted.prefs, hiding, current.screen)
        val payload = BackupPayload(
            version = BlurTenths.BACKUP_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            model = LauncherModes.switched(
                named, LauncherMode.GRID, PieceRoom(onScreen.home.gridCols, onScreen.home.gridRows)
            ).copy(
                items = converted.items, pageCount = converted.pageCount, defaultPage = converted.defaultPage
            ),
            prefs = HomeScreens.withMode(sized, LauncherMode.GRID)
        )
        val restored = restore(payload, phone.installed, widgetBound, preview = preview)
        return brought.copy(
            changes = com.jwlei.nebula.data.imports.ImportChanges.of(currentPrefs, payload.prefs, current.screen),
            restored = restored.restored,
            droppedApps = SkippedApps.told(
                restored.droppedApps + converted.missing, SkippedApps.unnamed(payload.prefs)
            ),
            widgetsNeedingRebind = restored.widgetsNeedingRebind,
            leftOut = converted.skipped
        )
    }

    private suspend fun restore(
        payload: BackupPayload,
        isInstalled: (packageName: String, userSerial: Long) -> Boolean,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean,
        snapshotFirst: Boolean = true,
        preview: Boolean = false
    ): ImportResult {
        val layout = RestoredLayout.of(payload.model, isInstalled, widgetBound)
        val validated = layout.model
        // Nebula: private here counts too, in a backup from before it was.
        // Read before the restore below replaces it.
        val unnamed = SkippedApps.unnamed(payload.prefs) +
            SkippedApps.unnamed(LauncherPreferences.decode(context.nebulaStore.data.first()))
        val restoredPrefs = restoredPrefs(payload.prefs, widgetBound)

        if (!preview) {
            // Nebula: with the widgets' looks and Clock styles the backup kept.
            com.jwlei.nebula.widget.KeptLooks.restoring(
                context, WidgetPlace.all(validated, restoredPrefs), payload.widgetLooks
            ) { applyRestore(validated, restoredPrefs, snapshotFirst) }
            // Nebula: its saved themes, beside the ones here, checked as a
            // theme file is (ThemeFiles.restorable).
            val themes = com.jwlei.nebula.ui.theme.SavedThemes(context)
            val restorable = com.jwlei.nebula.ui.theme.ThemeFiles.restorable(payload.themes)
            runLogged("restore saved themes") { restorable.forEach(themes::add) }
        }

        return ImportResult(
            restored = validated.items.size,
            droppedApps = SkippedApps.told(SkippedApps.appsOf(layout.skipped), unnamed),
            widgetsNeedingRebind = RestoredWidgets.needingRebind(validated) +
                if (payload.prefs.search.searchBarWidgetId != 0 && restoredPrefs.search.searchBarWidgetId == 0) 1 else 0
        )
    }

    // A backup's settings as a restore writes them: without the widgets that
    // are not bound here.
    private fun restoredPrefs(
        prefs: LauncherPrefs,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
    ): LauncherPrefs = if (widgetBound(prefs.search.searchBarWidgetId, prefs.search.searchBarWidgetProvider)) {
        prefs
    } else {
        prefs.withSearch { copy(searchBarWidgetId = 0, searchBarWidgetProvider = "") }
    }.let { com.jwlei.nebula.modes.FavoriteWidgets.withStaleCleared(it, widgetBound) }
        .let { withDockWidgetsChecked(it, widgetBound) }

    // The drawer dock's widgets that are not this install's go: a dead id
    // shows nothing, and a live one is some other widget's.
    private fun withDockWidgetsChecked(
        prefs: LauncherPrefs,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
    ): LauncherPrefs {
        val extras = DrawerExtras.of(prefs)
        if (extras.dock.widgetIds().isEmpty()) return prefs
        val hostIds = android.appwidget.AppWidgetHost(
            context, com.jwlei.nebula.widget.NebulaWidgetHost.HOST_ID
        ).appWidgetIds.toSet()
        val dock = DockWidgetRestore.checked(extras.dock, hostIds, widgetBound)
        return if (dock == extras.dock) prefs else prefs.withDrawer {
            copy(drawerExtras = extras.copy(dock = dock).encode())
        }
    }

    private suspend fun applyRestore(model: LauncherModel, restoredPrefs: LauncherPrefs, snapshotFirst: Boolean) {
        lock.withLock {
            context.nebulaStore.edit { prefs ->
                if (snapshotFirst) snapshotBeforeReplace(prefs, AutoBackupName.Cause.RESTORE)
                prefs[StoreKeys.model] = json.encodeToString(model)
                LauncherPreferences.writeRestored(prefs, restoredPrefs)
            }
        }
        ShortcutPins.repin(context, LauncherModes.itemsOf(model))
    }

    // The fresh-install layout (see DefaultLayoutBuilder), written only into a
    // model that holds nothing at all: an upgrade from an older version, a
    // restored backup, or anything the user has already placed keeps its own
    // layout untouched. Being once-per-install is the caller's business -
    // LauncherPreferences.claimDefaultLayoutSeed.
    suspend fun seedDefaultLayout(items: List<LauncherItem>) {
        if (items.isEmpty()) return
        mutate { current -> if (current.items.isEmpty()) current.copy(items = items) else current }
    }

    // The first run's grid step: the planted layout again, built for the
    // grid just picked. Nebula: over the items its caller found still as
    // planted (PlantedLayout), whichever run planted them, where upstream
    // remembers in memory what this process planted. They are looked at
    // again under the lock: a home edit or a restore may have landed since.
    suspend fun replantDefaultLayout(found: List<LauncherItem>, items: List<LauncherItem>) {
        if (items.isEmpty()) return
        mutate { current -> if (current.items == found) current.copy(items = items) else current }
    }

    // Settings > Reset to default. The auto-backup snapshot goes first so the
    // reset itself is recoverable from Automatic backups; then one atomic edit
    // replaces the model document and every LauncherPrefs key. Device-local
    // keys (launch counts, onboarding/home-prompt flags, dock page state,
    // search recents) are deliberately untouched. Host widget ids of the
    // removed widgets are deleted by the caller, which can reach the host by
    // id; the next launcher create's sweepOrphanWidgetIds would reclaim them
    // regardless.
    // Nebula: planted, the home screen and dock a new install is planted
    // with (LauncherViewModel.resetToDefaults), in the same edit.
    suspend fun resetToDefaults(fresh: LauncherPrefs, planted: List<LauncherItem> = emptyList()) {
        lock.withLock {
            context.nebulaStore.edit { target ->
                snapshotBeforeReplace(target, AutoBackupName.Cause.RESET)
                target[StoreKeys.model] =
                    json.encodeToString(LauncherModel(version = CURRENT_MODEL_VERSION, items = planted))
                LauncherPreferences.writeAll(target, fresh)
            }
        }
    }

    // A placed widget onto `rect` (in cells, half ones included), clear of
    // what a drag previewed aside; an occupied spot sends it to the nearest
    // free whole cells.
    suspend fun moveWidget(
        itemId: String,
        page: Int,
        rect: WorkspaceGeometry.CellRect,
        cols: Int,
        rows: Int,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) {
        mutateFitted(cols, rows) { original ->
            val current = applyDisplacement(original, displace, itemId, cols, rows) ?: original
            val moving = current.items.firstOrNull { it.id == itemId && it.itemType == ItemType.WIDGET }
                ?: return@mutateFitted original
            // Nebula: one dropped where it hung over the grid's edge stays
            // there (WorkspaceDrops.widgetDropRect lets no other drop past it).
            // Nebula: one dragged out of the dock is a page's again.
            val onPage = if (moving.container == ContainerType.DOCK) {
                moving.copy(container = ContainerType.WORKSPACE, rank = 0)
            } else {
                moving
            }
            val moved = WorkspaceGeometry.widgetOverhanging(onPage.copy(page = page), rect, cols, rows)
            val placed = resolvePlacement(current, moved, cols, rows) ?: return@mutateFitted original
            current.copy(items = current.items.map { if (it.id == placed.id) placed else it })
        }
    }

    private suspend fun addNewWorkspaceItem(
        item: LauncherItem,
        cols: Int,
        rows: Int,
        displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        mergeFolders: Boolean = true,
        mergeTargetId: String? = null
    ) {
        mutateFitted(cols, rows) { original ->
            val current = applyDisplacement(original, displace, null, cols, rows) ?: original
            val target = mergeTarget(current, item.page, item.cellX, item.cellY, null, mergeTargetId)

            when {
                mergeFolders && target != null && target.itemType == ItemType.FOLDER && isFolderEligible(item) ->
                    moveIntoFolderModel(
                        current.copy(items = current.items + item),
                        item,
                        target.id
                    )
                mergeFolders && target != null && isFolderEligible(item) && isFolderEligible(target) ->
                    createNewFolderModel(current, item, target)
                else -> {
                    val placed = resolvePlacement(current, item, cols, rows) ?: return@mutateFitted original
                    // A page it made counts as one: shown but not counted, it
                    // could not be made the home page or moved.
                    current.copy(
                        items = current.items + placed,
                        pageCount = maxOf(current.pageCount, placed.page + 1)
                    )
                }
            }
        }
    }

    // Keeps the item where it asked to be if that area is free; otherwise
    // relocates it to the nearest free cell (cell-centred), or returns null
    // when the page has no room at all.
    private fun moveIntoFolderModel(current: LauncherModel, moving: LauncherItem, folderId: String): LauncherModel {
        val nextRank = (current.items.filter { it.folderId == folderId }.maxOfOrNull { it.rank } ?: -1) + 1
        return current.copy(
            items = current.items.map {
                if (it.id == moving.id) {
                    it.copy(
                        container = ContainerType.FOLDER,
                        folderId = folderId,
                        workspaceX = null,
                        workspaceY = null,
                        rank = nextRank
                    )
                } else {
                    it
                }
            }
        )
    }

    // The item a folder drop merges with. The hover picks it by where icons
    // are drawn - their float centres - which after a grid change, or with
    // the subgrid, is not their stored cell; matching the drop cell merged
    // with another icon, or with none while the hovered one pulsed. So the
    // caller names it when it knows it, and the cell is only the fallback.
    private fun mergeTarget(
        current: LauncherModel,
        page: Int,
        cellX: Int,
        cellY: Int,
        excludeId: String?,
        targetId: String?
    ): LauncherItem? = if (targetId != null) {
        current.items.firstOrNull {
            it.id == targetId && it.id != excludeId && it.container == ContainerType.WORKSPACE && it.page == page
        }
    } else {
        current.items.firstOrNull {
            it.container == ContainerType.WORKSPACE && it.page == page &&
                LargeIconSteps.firstCell(it) == cellX to cellY &&
                it.id != excludeId
        }
    }

    // The new folder takes the target icon's place exactly, float position
    // included, rather than the drop's cell.
    private fun createNewFolderModel(
        current: LauncherModel,
        moving: LauncherItem,
        target: LauncherItem
    ): LauncherModel {
        val folderId = id()
        val folder = LauncherItem(
            id = folderId,
            itemType = ItemType.FOLDER,
            container = ContainerType.WORKSPACE,
            page = target.page,
            cellX = target.cellX,
            cellY = target.cellY,
            workspaceX = target.workspaceX,
            workspaceY = target.workspaceY,
            label = context.getString(R.string.folder)
            // A folder made on a large icon is as large.
        ).sizedAs(target)

        val itemsWithoutTarget = current.items.filterNot { it.id == target.id }
        val itemsWithMoving = if (itemsWithoutTarget.any { it.id == moving.id }) {
            itemsWithoutTarget
        } else {
            itemsWithoutTarget + moving
        }

        val result = itemsWithMoving.map {
            when (it.id) {
                target.id -> it
                moving.id -> it.copy(
                    container = ContainerType.FOLDER,
                    folderId = folderId,
                    workspaceX = null,
                    workspaceY = null,
                    rank = 1
                )
                else -> it
            }
        }.filterNot { it.id == target.id } + target.copy(
            container = ContainerType.FOLDER,
            folderId = folderId,
            workspaceX = null,
            workspaceY = null,
            rank = 0
        ) + folder

        return current.copy(items = result)
    }

    // Off the main thread: callers launch on the view model's (main) scope,
    // and DataStore runs the edit in the caller's context, so every drop,
    // resize and edit encoded the whole layout there.
    // groups: the drawer groups' side of an edit that changes both, saved
    // with the layout or, when the layout doesn't change, not at all.
    // extras: the same for the drawer's other settings (DrawerExtras).
    // settings: the same for any other, told the layout saved.
    private suspend fun mutate(
        groups: ((List<DrawerGroup>) -> List<DrawerGroup>)? = null,
        extras: ((DrawerExtras) -> DrawerExtras)? = null,
        settings: ((MutablePreferences, LauncherModel) -> Unit)? = null,
        block: (LauncherModel) -> LauncherModel
    ) {
        withContext(Dispatchers.Default) {
            lock.withLock {
                // Never over a layout this build couldn't read: an edit to the
                // empty stand-in would replace it for good.
                val current = decode(context.nebulaStore.data.first()[StoreKeys.model]) ?: return@withLock
                val edited = shortcutsPlaced(block(current))
                val next = AppItemEdits.stampNew(current, LargeIcons.withSmallIconsOffDesktop(edited))
                if (next == current) return@withLock
                context.nebulaStore.edit { prefs ->
                    prefs[StoreKeys.model] = json.encodeToString(next)
                    if (groups != null) LauncherPreferences.editDrawerGroups(prefs, groups)
                    if (extras != null) LauncherPreferences.editDrawerExtras(prefs, extras)
                    settings?.invoke(prefs, next)
                }
            }
        }
    }

    // A layout edit on the grid in use: it starts from the layout as shown
    // (WorkspaceGeometry.fitted), and saves the fitted spots only once
    // something changes.
    private suspend fun mutateFitted(
        cols: Int,
        rows: Int,
        groups: ((List<DrawerGroup>) -> List<DrawerGroup>)? = null,
        extras: ((DrawerExtras) -> DrawerExtras)? = null,
        block: (LauncherModel) -> LauncherModel
    ) {
        mutate(groups, extras) { current ->
            val shown = WorkspaceGeometry.fitted(current, cols, rows)
            val next = block(shown)
            if (next == shown) current else next
        }
    }

    // Nebula: a shortcut of the drawer's list is one on the home screen too,
    // by whichever way it came there (DrawerShortcuts.placed).
    private fun shortcutsPlaced(model: LauncherModel): LauncherModel = DrawerShortcuts.placed(model) { item, id ->
        context.getSystemService(android.os.UserManager::class.java)?.getUserForSerialNumber(item.userSerial)
            ?.let { user -> DrawerShortcuts.picture(context, item.packageName.orEmpty(), id, user) }
            ?.let { GalleryIconCodec.encode(it) }
    }

    private fun id(): String = UUID.randomUUID().toString()

    companion object {
        // One lock for the process, not one per repository: every open
        // screen's view model has its own repository, and each read-modify-
        // write has to see the others' writes or one of them is lost.
        private val lock = Mutex()

        // One empty page may stay, never more: a page kept clear on purpose
        // (wallpaper, room to drop onto). The home page and the pages in keep
        // (the one in view, being filled) are never taken; when one of them is
        // empty it is the one, and every other empty page goes. Otherwise the
        // last empty page stays and the ones before it go.
        // Nebula: with keepOne off (Keep one empty page) that one goes too,
        // unless it is all there is.
        internal fun emptyPagesToRemove(model: LauncherModel, keep: Set<Int>, keepOne: Boolean = true): List<Int> {
            val occupied = model.items.filter { it.container == ContainerType.WORKSPACE }.map { it.page }.toSet()
            // The pager shows a page for every item, whatever pageCount says.
            val count = maxOf(model.pageCount, (occupied.maxOrNull() ?: -1) + 1)
            val empty = (0 until count).filter { it !in occupied }
            val spared = keep + model.defaultPage
            val removable = empty.filter { it !in spared }
            val oneStays = if (keepOne) empty.none { it in spared } else removable.size == count
            return if (oneStays) removable.dropLast(1) else removable
        }

        internal fun withoutPages(model: LauncherModel, pages: List<Int>): LauncherModel {
            if (pages.isEmpty()) return model
            val count = maxOf(
                model.pageCount,
                (model.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1) + 1
            )
            fun shifted(page: Int) = PageNumbers.without(page, pages)
            return model.copy(
                pageCount = (count - pages.size).coerceAtLeast(1),
                defaultPage = shifted(model.defaultPage).coerceIn(0, (count - pages.size - 1).coerceAtLeast(0)),
                items = model.items.map {
                    if (it.container == ContainerType.WORKSPACE) it.copy(page = shifted(it.page)) else it
                }
            )
        }

        // Applies reorder displacements before the dragged item is placed. Every
        // displaced item's new spot is re-validated against the (possibly stale)
        // model this write actually sees; any mismatch abandons the whole
        // displacement rather than corrupting the layout.
        internal fun applyDisplacement(
            current: LauncherModel,
            displace: List<WorkspaceGeometry.ReorderMove>,
            movingId: String?,
            cols: Int,
            rows: Int
        ): LauncherModel? {
            if (displace.isEmpty()) return current
            val byId = displace.associateBy { it.itemId }
            if (!displace.all { m -> current.items.any { it.id == m.itemId } }) return null

            val updated = current.copy(
                items = current.items.map { item ->
                    val m = byId[item.id] ?: return@map item
                    // Nebula: and one hanging over the grid's edge (Fine
                    // positioning), which the clamps below would pull in.
                    if (WidgetUnits.fine(item) || item.overhangs) {
                        val rect = WorkspaceGeometry.displaced(WorkspaceGeometry.itemRect(item, cols, rows), m)
                        return@map if (item.overhangs && !m.snapToCell) {
                            WorkspaceGeometry.widgetOverhanging(item, rect, cols, rows)
                        } else {
                            WorkspaceGeometry.widgetOn(item, rect)
                        }
                    }
                    val newCellX = (item.cellX + m.dCellX).coerceIn(0, (cols - item.spanX).coerceAtLeast(0))
                    val newCellY = (item.cellY + m.dCellY).coerceIn(0, (rows - item.spanY).coerceAtLeast(0))
                    if (item.workspaceX == null || item.workspaceY == null || item.itemType == ItemType.WIDGET) {
                        item.copy(cellX = newCellX, cellY = newCellY)
                    } else if (m.snapToCell) {
                        val (wx, wy) = WorkspaceGeometry.cellCenteredPosition(
                            newCellX, newCellY, cols, rows, item.spanX to item.spanY
                        )
                        item.copy(cellX = newCellX, cellY = newCellY, workspaceX = wx, workspaceY = wy)
                    } else {
                        // A pushed subgrid icon keeps its fractional offset.
                        item.copy(
                            cellX = newCellX,
                            cellY = newCellY,
                            workspaceX = (item.workspaceX + m.dCellX / cols.toFloat()).coerceIn(0f, 1f),
                            workspaceY = (item.workspaceY + m.dCellY / rows.toFloat()).coerceIn(0f, 1f)
                        )
                    }
                }
            )
            val valid = displace.all { m ->
                val item = updated.items.first { it.id == m.itemId }
                val rect = WorkspaceGeometry.itemRect(item, cols, rows)
                FinePlacement.isFree(updated, item, rect, cols to rows, setOfNotNull(item.id, movingId))
            }
            return if (valid) updated else null
        }


        // addFolderToWorkspace's model change, pure for tests: the neighbours
        // make room as the drop's preview showed, then the folder takes its
        // spot or the nearest free one - never merged into what it lands
        // on, as a folder can go into no folder, nor make one with an icon.
        // A page with no room leaves the model as it was.
        internal fun withNewFolder(
            original: LauncherModel,
            folder: LauncherItem,
            members: List<LauncherItem>,
            displace: List<WorkspaceGeometry.ReorderMove>,
            cols: Int,
            rows: Int
        ): LauncherModel {
            val current = applyDisplacement(original, displace, null, cols, rows) ?: original
            val placed = resolvePlacement(current, folder, cols, rows) ?: return original
            return current.copy(items = current.items + placed + members)
        }

        // addNewItemToDock's model change, pure for tests. An icon already
        // in the slot moves out to a real free cell: on the page in view,
        // else any page. With no room anywhere the drop is refused.
        internal fun withNewDockItem(
            current: LauncherModel,
            item: LauncherItem,
            members: List<LauncherItem>,
            rank: Int,
            cols: Int,
            rows: Int,
            preferredPage: Int
        ): LauncherModel {
            // Nebula: a widget there is lain over (DockSpans.landing), and so
            // is the icon with Let icons and widgets overlap on Over anything.
            val displaced = DockFolders.slotIcon(current, rank, null)
                .takeUnless { WorkspaceGeometry.allowPlacementOverlap }
            val movedOut = if (displaced == null) {
                current.items
            } else {
                // It used to try page 0 alone and, that full, sat at cell
                // (0,0) on top of another icon.
                val pages = listOf(preferredPage) + (0 until current.pageCount).filter { it != preferredPage }
                val (page, cell) = pages.firstNotNullOfOrNull { page ->
                    WorkspaceGeometry.findFreeCell(current, page, 1, 1, cols, rows)?.let { page to it }
                } ?: return current
                current.items.map {
                    if (it.id == displaced.id) {
                        it.copy(
                            container = ContainerType.WORKSPACE,
                            page = page,
                            cellX = cell.first,
                            cellY = cell.second,
                            workspaceX = null,
                            workspaceY = null,
                            rank = 0
                        )
                    } else {
                        it
                    }
                }
            }
            return current.copy(items = movedOut + item + members)
        }

        private fun resolvePlacement(
            current: LauncherModel,
            item: LauncherItem,
            cols: Int,
            rows: Int
        ): LauncherItem? {
            val rect = WorkspaceGeometry.itemRect(item, cols, rows)
            val exclude = setOf(item.id)
            // Overlap-when-placing keeps the requested spot whenever it is inside
            // the grid, occupied or not. Nebula: or, for a widget hanging over
            // its edge, inside its own bounds (FinePlacement).
            if (FinePlacement.hasRoom(current, item, rect, cols to rows, exclude)) return item

            // A widget on half cells settles on whole ones when it has to
            // move somewhere else, and so does a large icon counted in steps.
            val stepped = item.itemType == ItemType.WIDGET || WidgetUnits.fine(item)
            val (spanX, spanY) = WorkspaceGeometry.wholeSpans(rect)
            val cell = WorkspaceGeometry.nearestFreeCell(
                model = current,
                page = item.page,
                nearCellX = (rect.left + rect.right) / 2f,
                nearCellY = (rect.top + rect.bottom) / 2f,
                spanX = if (stepped) spanX else item.spanX,
                spanY = if (stepped) spanY else item.spanY,
                cols = cols,
                rows = rows,
                excludeIds = exclude
            ) ?: return null

            return if (stepped) {
                WorkspaceGeometry.widgetOn(item, WorkspaceGeometry.cellRect(cell.first, cell.second, spanX, spanY))
            } else if (item.workspaceX == null || item.workspaceY == null) {
                item.copy(cellX = cell.first, cellY = cell.second)
            } else {
                val (centerX, centerY) = WorkspaceGeometry.cellCenteredPosition(
                    cell.first, cell.second, cols, rows, item.spanX to item.spanY
                )
                item.copy(cellX = cell.first, cellY = cell.second, workspaceX = centerX, workspaceY = centerY)
            }
        }

        // restoreItems' model change (undo of a removal), pure for tests. A
        // page item goes back to its spot or the nearest free one. A dock
        // item goes back to its slot if that is still free, else to the
        // first free slot, else to the nearest free cell of the home page.
        // Keeping the original spot is the last resort, rather than
        // dropping the undo.
        internal fun restored(
            current: LauncherModel,
            items: List<LauncherItem>,
            cols: Int,
            rows: Int,
            dockSlots: Int
        ): LauncherModel {
            val existing = current.items.map { it.id }.toSet()
            // Nebula: one search bar a home screen: not a second, where the
            // bar was set free again before the Undo (BarPieceSync).
            val hasBar = current.items.any { it.homePiece == HomePiece.BAR }
            val toRestore = ItemRemoval.outOfLostFolders(
                current, items.filter { it.id !in existing && !(hasBar && it.homePiece == HomePiece.BAR) }
            )
            if (toRestore.isEmpty()) return current
            val slots = DockLayers.Slots(current)
            val placed = toRestore.map { item ->
                when (item.container) {
                    ContainerType.WORKSPACE -> resolvePlacement(current, item, cols, rows) ?: item
                    ContainerType.DOCK -> when {
                        slots.take(item) -> item
                        else -> (0 until dockSlots).map { item.copy(rank = it) }.firstOrNull(slots::take)
                            ?: resolvePlacement(
                                current,
                                item.copy(
                                    container = ContainerType.WORKSPACE, page = current.defaultPage,
                                    cellX = 0, cellY = 0, workspaceX = null, workspaceY = null, rank = 0
                                ),
                                cols, rows
                            )
                            ?: item
                    }
                    ContainerType.FOLDER -> item
                }
            }
            return current.copy(items = current.items + placed)
        }

        private fun isFolderEligible(item: LauncherItem): Boolean {
            return item.itemType == ItemType.APP || item.itemType == ItemType.SHORTCUT
        }

        // moveItemToDock's model change, pure so the swaps can be tested.
        internal fun movedToDock(current: LauncherModel, itemId: String, rank: Int): LauncherModel {
            val moving = current.items.firstOrNull { it.id == itemId } ?: return current
            // Not as an icon, squeezed into a single slot. Nebula: a widget
            // docks on cells of its own, where the dock has room for them
            // (DockSpans.docked, moveWidgetToDock).
            if (moving.itemType == ItemType.WIDGET) return current
            val swapTarget = DockFolders.slotIcon(current, rank, moving.id)
            // The icon in the slot trades places with the one dropped on it,
            // wherever that came from: another dock slot, a page cell (free
            // now), or a folder, whose place it takes. Only the page cell is
            // the dragged item's page and cell; a dock or folder item's are
            // left over from long ago and may overlap or no longer exist.
            if (swapTarget != null && moving.container == ContainerType.FOLDER &&
                !(moving.folderId?.let { NestedFolders.canHold(current.items, it, swapTarget) } ?: false)
            ) {
                // The slot's folder can't go where the item came from (into
                // itself): leave both where they are.
                return current
            }
            val freed = LargeIconSteps.firstCell(moving)
            val moved = current.copy(
                items = current.items.map {
                    when {
                        it.id == moving.id -> it.copy(
                            container = ContainerType.DOCK,
                            workspaceX = null,
                            workspaceY = null,
                            rank = rank,
                            folderId = null
                        )
                        swapTarget != null && it.id == swapTarget.id -> when (moving.container) {
                            ContainerType.DOCK -> it.copy(rank = moving.rank)
                            ContainerType.FOLDER -> it.copy(
                                container = ContainerType.FOLDER,
                                folderId = moving.folderId,
                                workspaceX = null,
                                workspaceY = null,
                                rank = moving.rank
                            )
                            else -> it.copy(
                                container = ContainerType.WORKSPACE,
                                page = moving.page,
                                cellX = freed.first,
                                cellY = freed.second,
                                // A Large icon's own spot is the middle of its
                                // cells: the icon taking its place sits
                                // on the first whole one it held
                                // (LargeIcons.cellOf), not between them.
                                workspaceX = moving.workspaceX.takeIf { !moving.isLargeIcon },
                                workspaceY = moving.workspaceY.takeIf { !moving.isLargeIcon },
                                rank = 0,
                                folderId = null
                            )
                        }
                        else -> it
                    }
                }
            )
            // Out of a folder into an empty slot leaves the folder an app
            // short. A trade puts the slot's icon in the app's place, and
            // the folder stays as full as it was.
            return if (moving.container == ContainerType.FOLDER && swapTarget == null) {
                withSparseFolderDissolved(moved, moving.folderId)
            } else {
                moved
            }
        }

        // A folder an app has just been taken out of, with one app or none
        // left in it, gives way: the last app takes the
        // folder's place - its cell, or its dock slot - and an empty folder
        // simply goes. The folder's own name and icon go with it.
        internal fun withSparseFolderDissolved(current: LauncherModel, folderId: String?): LauncherModel {
            val folder = current.items.firstOrNull { it.id == folderId && it.itemType == ItemType.FOLDER }
                ?: return current
            val members = current.items.filter { it.container == ContainerType.FOLDER && it.folderId == folder.id }
            if (members.size > 1) return current
            val last = members.singleOrNull()?.copy(
                container = folder.container,
                page = folder.page,
                cellX = folder.cellX,
                cellY = folder.cellY,
                workspaceX = folder.workspaceX,
                workspaceY = folder.workspaceY,
                tileBackground = folder.tileBackground,
                tileStyle = folder.tileStyle,
                rank = folder.rank,
                // Into the folder that held this one, if one did (#369).
                folderId = folder.folderId
                // A large folder's last app is as large.
            )?.sizedAs(folder)
            // In the folder's place in the list too, which is its place in
            // the page's stacking.
            val next = current.copy(
                items = current.items.mapNotNull {
                    when (it.id) {
                        folder.id -> last
                        last?.id -> null
                        else -> it
                    }
                }
            )
            // An empty folder gone from inside another leaves that one an
            // item short, which may be too few for it as well.
            return if (last == null && folder.container == ContainerType.FOLDER) {
                withSparseFolderDissolved(next, folder.folderId)
            } else {
                next
            }
        }

        // Shared with the surfaces that offer an add-page control. The
        // reference launcher has no limit (#453: still adding at 27 pages);
        // this only stops a runaway, such as an import's stray page number.
        const val MAX_PAGES = 100
    }
}
