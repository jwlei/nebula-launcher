package com.jwlei.nebula.ui

import android.app.Activity
import android.view.View
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TopRowPins

// Nebula: the drawer's top row as a favourites row (data/TopRowPins): the
// pinned apps, then the recently opened ones in the places they leave, as
// many as its rows hold. The last row is completed from the rest of the apps,
// the most used first. tab: whose row it is, by its dock's key; inTab: the
// apps that tab lists, asked for only while each tab has a row of its own.
internal fun LauncherViewModel.topRowApps(
    prefs: LauncherPrefs,
    columns: Int,
    tab: String?,
    inTab: () -> Collection<LaunchableApp>
): List<LaunchableApp> {
    val topRow = DrawerExtras.of(prefs).topRow.forTab(tab)
    val visible = if (topRow.perTab) inTab().toHashSet().let { visibleApps().filter(it::contains) } else visibleApps()
    val apps = TopRowPins.Apps(
        visible = visible,
        suggested = if (topRow.fill) recentApps(Int.MAX_VALUE, visible) else emptyList(),
        rest = { sortedApps(visible, DrawerSort.RECENTLY_USED) }
    )
    return topRow.row(apps, columns, TopRows.of(prefs), TopRowPins::keyOf)
}

// tab: whose pins change, null for the All tab's (TopRowPins.edited).
internal fun LauncherViewModel.editTopRow(tab: String? = null, change: TopRowPins.() -> TopRowPins) =
    editDrawerExtras { copy(topRow = topRow.edited(tab, change)) }

// An uninstalled app leaves the top row's pins and its Don't suggest list.
// Nothing is written when neither held it.
internal fun LauncherViewModel.dropFromTopRow(packageName: String, userSerial: Long) {
    val gone = listOf(packageName to userSerial)
    val topRow = DrawerExtras.of(state.value.prefs).topRow
    if (topRow.withoutPackages(gone) != topRow) editTopRow { withoutPackages(gone) }
}

// Nebula: the top row's rows in a drawer app's menu, and the same as a screen
// reader's actions on the app: Unpin from favorites wherever a pinned app
// is long-pressed, Pin to favorites on any other, and Don't suggest on an
// app the row shows unpinned. Outside the row, Pin goes by the menu's own list
// (PopupExtraRow.FAVORITES_ROW); in it, Pin is always there.
// None on a tab without the row (Show on, or the row off), nor outside the
// drawer, or for a private space app, which it never shows. While the drawer
// is locked they say so (DrawerLock). With a row on every tab it is the row of the tab showing, and an app
// that tab doesn't list has no such rows (DrawerController.rowTakes).
// They top the menu (MenuPlace.CONTEXT).
// host: a view of the window the Undo bar shows in.
class TopRowMenu(
    private val host: View,
    private val viewModel: LauncherViewModel,
    private val drawer: DrawerController
) {

    // anchor: the icon held, which says whether it is one of the row's.
    fun rows(menu: NebulaPopupMenu, app: LaunchableApp, anchor: View) {
        if (!offered(app)) return
        val context = host.context
        val inRow = drawer.inTopRow(anchor)
        if (pins().holds(TopRowPins.keyOf(app))) {
            val unpin = guarded { setPinned(app, false) }
            menu.addRow(
                context.getString(R.string.top_row_unpin), R.drawable.ic_menu_remove_item, unpin, MenuPlace.CONTEXT
            )
            return
        }
        // As an icon it is under Add to, whose + it would look the same as (addTo).
        if (pinOffered(app, anchor) && !menu.actionIcons) {
            val pin = guarded { setPinned(app, true) }
            menu.addRow(context.getString(R.string.top_row_pin), R.drawable.ic_menu_add, pin, MenuPlace.CONTEXT)
        }
        if (inRow) {
            val drop = guarded { dontSuggest(host, viewModel, app) }
            menu.addRow(
                context.getString(R.string.top_row_dont_suggest), R.drawable.ic_menu_hide, drop, MenuPlace.CONTEXT
            )
        }
    }

    // Pin to favorites, for the menu's Add to with its actions as icons.
    fun addTo(fold: NebulaPopupMenu.Fold, app: LaunchableApp, anchor: View) {
        if (!pinOffered(app, anchor)) return
        fold.add(host.context.getString(R.string.top_row_pin), R.drawable.ic_menu_add, guarded {
            setPinned(app, true)
        })
    }

    private fun pinOffered(app: LaunchableApp, anchor: View): Boolean =
        offered(app) && !pins().holds(TopRowPins.keyOf(app)) && (drawer.inTopRow(anchor) || pinsAnywhere())

    // Pin or Unpin, for an app anywhere in the drawer; the row's own have
    // their Pin from suggestedActions.
    fun actions(app: LaunchableApp): List<IconAction> {
        if (!offered(app)) return emptyList()
        return if (pins().holds(TopRowPins.keyOf(app))) {
            listOf(IconAction(R.id.a11y_top_row_unpin, R.string.top_row_unpin) { setPinned(app, false) })
        } else if (pinsAnywhere()) {
            listOf(IconAction(R.id.a11y_top_row_pin, R.string.top_row_pin) { setPinned(app, true) })
        } else {
            emptyList()
        }
    }

    private fun guarded(action: () -> Unit) = DrawerLock.guarded(host.context, viewModel) { action() }

    private fun pinsAnywhere(): Boolean = PopupExtraRow.FAVORITES_ROW in
        PopupRows.decode(viewModel.state.value.prefs.menu.popupItemsDrawer, PopupRows.drawerDefaults)

    private fun offered(app: LaunchableApp): Boolean =
        !app.privateSpace && drawer.rowTakes(app)

    private fun pins(): TopRowPins = DrawerExtras.of(viewModel.state.value.prefs).topRow.forTab(drawer.rowTab)

    private fun setPinned(app: LaunchableApp, on: Boolean) {
        val asked = if (on) R.string.top_row_pin else R.string.top_row_unpin
        if (refused(host, viewModel, asked) { setPinned(app, on) }) return
        val key = TopRowPins.keyOf(app)
        viewModel.editTopRow(drawer.rowTab) { if (on) withPin(key) else withoutPin(key) }
    }

    companion object {
        private fun refused(host: View, viewModel: LauncherViewModel, what: Int, then: () -> Unit): Boolean =
            DrawerLock.refused(host.context, viewModel, Asked(host.context.getString(what)), then)

        // Out of the apps that fill the row, with the way back in a bar; later,
        // it is Settings' Don't suggest in the favorites row.
        private fun dontSuggest(host: View, viewModel: LauncherViewModel, app: LaunchableApp) {
            if (refused(host, viewModel, R.string.top_row_dont_suggest) { dontSuggest(host, viewModel, app) }) return
            val key = TopRowPins.keyOf(app)
            viewModel.editTopRow { withExcluded(key, true) }
            val said = host.context.getString(R.string.top_row_not_suggested, app.label)
            UndoBar.make(host, said, elevationPx = host.dp(UndoBar.OVER_OVERLAYS_DP)) {
                viewModel.editTopRow { withExcluded(key, false) }
            }.show()
        }

        // Pin and Don't suggest as a screen reader's actions on one of the
        // row's own apps that isn't pinned (DrawerController.rowEntries).
        // tab: whose row it is.
        internal fun suggestedActions(
            host: View,
            viewModel: LauncherViewModel,
            app: LaunchableApp,
            tab: String?
        ): List<IconAction> =
            listOf(
                IconAction(R.id.a11y_top_row_pin, R.string.top_row_pin) {
                    val pin = { viewModel.editTopRow(tab) { withPin(TopRowPins.keyOf(app)) } }
                    if (!refused(host, viewModel, R.string.top_row_pin, pin)) pin()
                },
                IconAction(R.id.a11y_top_row_dont_suggest, R.string.top_row_dont_suggest) {
                    dontSuggest(host, viewModel, app)
                }
            )
    }
}

// Nebula: Settings' Don't suggest in the favorites row, under Favorites row:
// the apps kept out of the ones that fill it, ticked. A tick applies at once,
// with Undo in a bar, as in HiddenAppsPicker.
object TopRowExcludedPicker {

    fun show(activity: Activity, viewModel: LauncherViewModel) {
        val excluded = DrawerExtras.of(viewModel.state.value.prefs).topRow.excluded
        val apps = viewModel.appsForPicking()
        val checked = apps.map { TopRowPins.keyOf(it) in excluded }.toBooleanArray()
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        val live = AppChecklist.Live<LaunchableApp>(
            apply = { app, on -> viewModel.editTopRow { withExcluded(TopRowPins.keyOf(app), on) } },
            said = { app, on ->
                activity.getString(
                    if (on) R.string.top_row_not_suggested else R.string.top_row_suggested_again, app.label
                )
            }
        )
        AppChecklist(look, apps, checked, viewModel.appCatalog()::iconFor, LaunchableApp::label)
            .showLive(activity.getString(R.string.drawer_top_row_excluded), live)
    }
}
