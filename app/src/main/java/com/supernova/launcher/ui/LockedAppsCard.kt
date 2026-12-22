package com.supernova.launcher.ui

import android.view.View
import android.widget.PopupWindow
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: the Private apps section (AppLock): the locked apps in a folder
// card over the home screen or drawer, as the private space's are, opened
// only past the phone's lock. Its title row's Edit picks which apps are
// locked; an app held in it can be taken out. With none locked yet, the
// unlock leads straight to the picking. The card closes, and the lock comes
// back, as soon as the home screen goes away.
class LockedAppsCard(
    private val activity: ComponentActivity,
    private val viewModel: LauncherViewModel,
    private val folderPopup: FolderPopup,
    private val host: PrivateSpaceCard.Host
) {
    private var card: PopupWindow? = null
    private var appsById: Map<String, LaunchableApp> = emptyMap()

    init {
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                AppLock.relock()
                card?.dismiss()
            }
        })
    }

    fun open(anchor: View?) {
        AppLock.authenticate(activity) {
            if (lockedApps().isEmpty()) pick() else show(anchor?.takeIf { it.isAttachedToWindow } ?: host.homeAnchor)
        }
    }

    private fun pick() = LockedAppsPicker.show(activity, viewModel)

    private fun show(anchor: View) {
        host.closeOtherCards()
        val prefs = viewModel.state.value.prefs
        appsById = lockedApps()
        val adapter = newAdapter()
        val surface = Styles.resolve(activity, prefs).of(SurfaceId.FOLDER)
        var self: PopupWindow? = null
        var watch: Job? = null
        folderPopup.spacing = FolderSpacing.of(prefs)
        val shown = folderPopup.show(
            anchor = anchor,
            title = activity.getString(R.string.locked_apps),
            members = items(appsById),
            adapter = adapter,
            columnsOverride = prefs.folderColumns,
            mode = prefs.folderMode,
            scroll = prefs.folderScroll,
            surfaceColor = surface.surface,
            textColor = surface.text,
            cornerRadiiDp = surface.cornerRadiiDp,
            // The title row carries Edit, whatever the folder setting.
            showTitle = true,
            showCount = prefs.folderShowCount,
            shadow = prefs.folderShadow,
            glass = com.supernova.launcher.data.GlassPrefs.folder(prefs),
            blurPercent = com.supernova.launcher.data.GlassPrefs.folderBlur(prefs),
            behindDim = FolderBehind.dimOf(prefs, prefs.folderMode),
            behindBlur = prefs.folderBehindBlur,
            animate = Animations.enabled(prefs),
            speed = Animations.factor(prefs),
            titleEditable = false,
            keepAboveScreenY = host.dockTopOnScreen(),
            actionLabel = activity.getString(R.string.edit),
            // Past the lock again, as the rows of a held app's menu (hold).
            onAction = {
                AppLock.authenticate(activity) {
                    self?.dismiss()
                    pick()
                }
            },
            onRename = {},
            onMenu = null,
            onDismiss = {
                watch?.cancel()
                host.onClosed(self)
                if (card === self) card = null
                // After the tap that closed it has opened its app.
                activity.window.decorView.post { AppLock.closed() }
            }
        )
        self = shown
        card = shown
        host.onShown(shown, adapter)
        watch = keepCurrent(shown, adapter)
    }

    private fun newAdapter(): FolderMemberAdapter {
        val prefs = viewModel.state.value.prefs
        return FolderMemberAdapter(
            appCatalog = viewModel.appCatalog(),
            showLabels = prefs.folderLabels,
            labelPrefs = prefs,
            iconScale = if (prefs.folderMatchDesktop) prefs.iconScale else prefs.folderIconScale,
            onClick = { item ->
                appsById[item.id]?.let { app ->
                    if (viewModel.state.value.prefs.folderCloseOnLaunch) card?.dismiss()
                    host.launchApp(app)
                }
            },
            onLongPress = { view, item -> appsById[item.id]?.let { hold(view, item.id, it) } }
        ).apply { decorateIcon = host::decorate }
    }

    // Held: take it out of the locked apps, back into the drawer; or lock
    // them all again now rather than when the unlock runs out. Nebula: also
    // App info and Add to home. All but Lock now are past the lock again if
    // the unlock ran out while the card stayed open (AppLock.authenticate
    // opens at once while it holds). The drawer's own menu is not used: its
    // Hide, Edit and Add to folder rows would put a private app where it
    // shows unlocked.
    private fun hold(view: View, key: String, app: LaunchableApp) {
        host.showMenu(view) { menu ->
            // Nebula: Lock now, the card closing with the unlock.
            menu.addRow(activity.getString(R.string.locked_apps_lock_now), R.drawable.ic_menu_lock) {
                AppLock.relock()
                card?.dismiss()
            }
            menu.addRow(activity.getString(R.string.locked_apps_remove), R.drawable.ic_menu_show) {
                AppLock.authenticate(activity) { AppLock.setLocked(viewModel, setOf(key), locked = false) }
            }
            menu.addRow(activity.getString(R.string.add_to_home), R.drawable.ic_menu_add) {
                AppLock.authenticate(activity) { addToHome(app) }
            }
            menu.addRow(activity.getString(R.string.app_info), R.drawable.ic_menu_info) {
                AppLock.authenticate(activity) {
                    viewModel.appCatalog().openAppInfo(app.packageName, app.className, app.userSerial)
                }
            }
        }
    }

    // On the page shown, in its first free cell; it still asks for the
    // lock there, as every private app's icon does.
    private fun addToHome(app: LaunchableApp) {
        TappedPlacement.place(viewModel, viewModel.state.value.currentPage) { spot ->
            viewModel.addAppToWorkspace(app, spot.page, spot.cellX, spot.cellY)
            card?.dismiss()
        }
    }

    // Kept to the locked apps while open; closes once none are left.
    private fun keepCurrent(shown: PopupWindow, adapter: FolderMemberAdapter): Job = activity.lifecycleScope.launch {
        viewModel.state.map { it.prefs.lockedApps to it.apps }.distinctUntilChanged().collect {
            val now = lockedApps()
            if (now.isEmpty()) {
                shown.dismiss()
                return@collect
            }
            if (now.keys.toList() != appsById.keys.toList()) {
                appsById = now
                adapter.submit(items(now))
            }
        }
    }

    // The locked apps installed now, by their key, in the drawer's order
    // and under the names the user gave them.
    private fun lockedApps(): Map<String, LaunchableApp> {
        val locked = viewModel.state.value.prefs.lockedApps
        if (locked.isEmpty()) return emptyMap()
        // Nebula: lockedAppsForCard is already every entry of a private app.
        return viewModel.lockedAppsForCard().associateBy(viewModel::hiddenKey)
    }

    private fun items(apps: Map<String, LaunchableApp>): List<LauncherItem> = apps.map { (id, app) ->
        LauncherItem(
            id = id,
            itemType = ItemType.APP,
            label = app.label,
            packageName = app.packageName,
            className = app.className,
            userSerial = app.userSerial
        )
    }
}
