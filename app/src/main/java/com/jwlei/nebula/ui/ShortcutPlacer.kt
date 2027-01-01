package com.jwlei.nebula.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.jwlei.nebula.R
import com.jwlei.nebula.data.GalleryIconCodec
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.search.viewIntent
import com.jwlei.nebula.ui.settings.EnumLabels

// A shortcut picked from search or the add sheet, placed as an icon: one an app makes
// on its own shortcut screen, a launcher action, or any exported activity of
// an app. A tapped row's icon goes on the first free cell of the page in
// view, a dragged row's on the cell it was dropped on. A field of the
// activity, so the shortcut screen's result is registered before it starts.
class ShortcutPlacer(
    private val activity: ComponentActivity,
    // Nebula: pins an app's own shortcut to Nebula, and what it is placed as.
    private val pinned: (DragPayload.DrawerShortcut) -> ShortcutItem,
    private val viewModel: () -> LauncherViewModel
) {
    // Where a row's result lands: the cell a drag dropped it on (with
    // subgrid, the exact spot) and the neighbours the drop moved aside, or
    // for a tap the page's first free cell.
    data class DropCell(
        val page: Int,
        val cellX: Int,
        val cellY: Int,
        val workspaceX: Float? = null,
        val workspaceY: Float? = null,
        val displace: List<WorkspaceGeometry.ReorderMove> = emptyList()
    )

    // One whose app's own screen is up. cell: as pick's.
    class Pending(val cell: DropCell?)

    private val createShortcutLauncher =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            // The cell goes with the screen it was kept for, answered or not.
            val cell = viewModel().pendingShortcut?.cell
            viewModel().pendingShortcut = null
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.let { handleCreateShortcutResult(it, cell) }
            }
        }

    // A shortcut row from the add sheet: an app's CREATE_SHORTCUT flow, a
    // launcher action placed as an icon, or the any-activity picker. cell:
    // where a dragged row was dropped; null for a tap.
    fun pick(target: ShortcutTarget, cell: DropCell? = null) {
        // Before an app's own shortcut screen, not after it.
        val asked = Asked(activity.getString(R.string.add_to_home))
        if (DesktopLock.refused(activity, viewModel(), asked) { pick(target, cell) }) return
        when (target) {
            is ShortcutTarget.Create -> {
                // Nebula: a private app's screen (a chat app's lists its
                // chats) after its lock; refused, nothing opens.
                val open = { openCreator(target, cell) }
                if (!PackageLock.guardPackage(activity, target.packageName, open)) open()
            }
            is ShortcutTarget.Published -> {
                val shortcut = target.shortcut
                val add = {
                    // The room first: a shortcut is only pinned for a place.
                    landing(cell)?.let { at ->
                        val item = pinned(shortcut)
                        addPinnedShortcut(item.owner, shortcut.shortcutId, shortcut.label, item.iconBase64, at)
                    }
                    Unit
                }
                if (!PackageLock.guard(activity, viewModel(), shortcut.userSerial, shortcut.packageName, add)) add()
            }
            is ShortcutTarget.Contact -> {
                val contact = target.contact
                addIntentItem(
                    contact.viewIntent().toUri(Intent.URI_INTENT_SCHEME),
                    contact.name, contact.photo?.let { GalleryIconCodec.encode(it) }, cell
                )
            }
            is ShortcutTarget.Action -> pickAction(target.action, cell)
            ShortcutTarget.Activities -> showActivitiesPicker(cell)
        }
    }

    // An app's own shortcut screen; its answer comes to createShortcutLauncher.
    private fun openCreator(target: ShortcutTarget.Create, cell: DropCell?) {
        val intent = Intent(Intent.ACTION_CREATE_SHORTCUT)
            .setClassName(target.packageName, target.activityName)
        // Kept in the view model: a recreate while the app's screen is
        // up still places its answer where the row was dropped, and a lock
        // taken off for it stays off until then (relockIfPending).
        viewModel().pendingShortcut = Pending(cell)
        runLogged("open shortcut creator") { createShortcutLauncher.launch(intent) }
            .onFailure {
                viewModel().pendingShortcut = null
                PillToast.makeText(activity, R.string.launch_failed, Toast.LENGTH_SHORT).show()
            }
    }

    // A launcher action as an icon. Jump to page asks for its page first and
    // is named after it; Choose a folder to open, for its folder.
    private fun pickAction(action: GestureAction, cell: DropCell?) {
        val look = PickerLook.of(activity, viewModel().state.value.prefs)
        if (action == GestureAction.JUMP_TO_PAGE) {
            PagePicker.show(look, viewModel().state.value.model.pageCount) { index, label ->
                addIntentItem(ActionShortcut.encode(action, index.toString()), label, iconBase64 = null, cell)
            }
        } else if (action == GestureAction.OPEN_CHOSEN_FOLDER) {
            FolderPicker.show(look, viewModel()) { target, label ->
                addIntentItem(ActionShortcut.encode(action, target), label, iconBase64 = null, cell)
            }
        } else {
            addIntentItem(ActionShortcut.encode(action), activity.getString(EnumLabels.of(action)), null, cell)
        }
    }

    // The dropped cell, or for a tap a free cell from the page in view on
    // (TappedPlacement); null, with a toast, when there is no room anywhere.
    private fun landing(cell: DropCell?): DropCell? {
        if (cell != null) return cell
        var landed: DropCell? = null
        TappedPlacement.place(viewModel(), viewModel().state.value.currentPage) { spot ->
            landed = DropCell(spot.page, spot.cellX, spot.cellY)
        }
        return landed
    }

    private fun addIntentItem(intentUri: String, label: String, iconBase64: String?, cell: DropCell?) {
        val at = landing(cell) ?: return
        viewModel().addIntentItemToWorkspace(
            intentUri, label, iconBase64, at.page, at.cellX, at.cellY, at.workspaceX, at.workspaceY, at.displace
        )
    }

    // Any exported activity of any installed app as an icon: the launch
    // intent is stored as an intentUri and the icon is snapshotted.
    private fun showActivitiesPicker(cell: DropCell?) {
        ActivitiesPickerSheet.show(
            activity, viewModel().state.value.prefs, WidgetPickerIcons.of(viewModel().appCatalog())
        ) { pick ->
            val intent = Intent()
                .setComponent(pick.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val icon = runCatching { activity.packageManager.getActivityIcon(pick.component) }.getOrNull()
            addIntentItem(
                intent.toUri(Intent.URI_INTENT_SCHEME), pick.label, icon?.let { GalleryIconCodec.encode(it) }, cell
            )
        }
    }

    // The app answered with nothing that can be placed: said, as the
    // swipe-action picker says it, rather than nothing happening.
    private fun unusable() {
        PillToast.makeText(activity, R.string.shortcut_unusable, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun handleCreateShortcutResult(data: Intent, cell: DropCell?) {
        // Newer apps return a pinnable shortcut request; accepting it pins the
        // shortcut to us, so it launches reliably through startShortcut.
        val launcherApps = activity.getSystemService(LauncherApps::class.java)
        val pin = runCatching { launcherApps?.getPinItemRequest(data) }.getOrNull()
        if (pin != null && pin.isValid &&
            pin.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT
        ) {
            val shortcut = pin.shortcutInfo
            // Android throws at one it finds fault with, as in PinRequestActivity.
            if (shortcut != null && runLogged("accept created shortcut") { pin.accept() }.getOrDefault(false)) {
                val label = (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.`package`).toString()
                val icon = runCatching {
                    launcherApps.getShortcutIconDrawable(shortcut, activity.resources.displayMetrics.densityDpi)
                }.getOrNull()
                val icon64 = icon?.let { GalleryIconCodec.encode(it) }
                val serial = activity.getSystemService(UserManager::class.java)
                    ?.getSerialNumberForUser(shortcut.userHandle) ?: 0L
                val owner = LaunchableApp(shortcut.`package`, shortcut.activity?.className.orEmpty(), label, serial)
                addPinnedShortcut(owner, shortcut.id, label, icon64, cell)
            } else {
                unusable()
            }
            return
        }

        // Legacy result: an intent to fire plus a name and an optional icon.
        @Suppress("DEPRECATION")
        val shortcutIntent = data.getParcelableExtra<Intent>(Intent.EXTRA_SHORTCUT_INTENT)
            ?: return unusable()
        val name = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME).orEmpty()
        addIntentItem(
            shortcutIntent.toUri(Intent.URI_INTENT_SCHEME), name, extractLegacyShortcutIcon(data), cell
        )
    }

    private fun addPinnedShortcut(
        owner: LaunchableApp,
        shortcutId: String,
        label: String,
        iconBase64: String?,
        cell: DropCell?
    ) {
        val at = landing(cell) ?: return
        viewModel().addShortcutToWorkspace(
            owner, shortcutId, label, at.page, at.cellX, at.cellY, at.workspaceX, at.workspaceY,
            iconBase64 = iconBase64, displace = at.displace, mergeFolders = false
        )
    }

    // The other app names its icon; there is no id of ours to look it up by.
    @android.annotation.SuppressLint("DiscouragedApi")
    @Suppress("DEPRECATION")
    private fun extractLegacyShortcutIcon(data: Intent): String? {
        data.getParcelableExtra<Bitmap>(Intent.EXTRA_SHORTCUT_ICON)?.let {
            return GalleryIconCodec.encode(it)
        }
        val iconRes = data.getParcelableExtra<Intent.ShortcutIconResource>(Intent.EXTRA_SHORTCUT_ICON_RESOURCE)
            ?: return null
        val drawable = runCatching {
            val res = activity.packageManager.getResourcesForApplication(iconRes.packageName)
            val id = res.getIdentifier(iconRes.resourceName, null, null)
            if (id != 0) androidx.core.content.res.ResourcesCompat.getDrawable(res, id, null) else null
        }.getOrNull() ?: return null
        return GalleryIconCodec.encode(drawable)
    }
}
