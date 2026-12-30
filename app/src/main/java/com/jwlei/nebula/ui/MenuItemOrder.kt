package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: the rows of an app's long-press menu in the order the menu has them,
// home screen and app drawer in one: what only one of them has stands where it
// does there. Long-press menu items lists them so, and the menu's preview draws
// them so. The menu itself adds its rows in LauncherActivity (showDrawerItemMenu,
// showWorkspaceItemMenu): keep the two in step. Pure, for tests.
internal object MenuItemOrder {

    sealed interface Entry

    // One that can be ticked.
    data class Choice(val row: PopupExtraRow) : Entry

    // One that is always there.
    enum class Fixed : Entry { ADD_TO, EDIT }

    // The line between the contextual entries and the rest.
    data object Rule : Entry

    private val contextual = choices(PopupExtraRow.SHORTCUTS, PopupExtraRow.FAVORITES_ROW)

    // Drawer tabs and folders is inside Add to. App info, Remove and Uninstall
    // end the menu (MenuPlace).
    private val base = listOf(Fixed.ADD_TO) +
        choices(PopupExtraRow.DRAWER_GROUPS, PopupExtraRow.WIDGETS, PopupExtraRow.RESIZE) + Fixed.EDIT +
        choices(
            PopupExtraRow.HIDE, PopupExtraRow.LOCK, PopupExtraRow.SPLIT_SCREEN, PopupExtraRow.SHARE,
            PopupExtraRow.PLAY_STORE, PopupExtraRow.CLOSE_APP, PopupExtraRow.RELAUNCH, PopupExtraRow.SAVE_APK,
            PopupExtraRow.APP_INFO, PopupExtraRow.REMOVE, PopupExtraRow.UNINSTALL
        )

    // As Contextual entries position has them: the menu's own MenuZone.order.
    fun of(zone: MenuZone): List<Entry> =
        zone.order(choices(PopupExtraRow.NOTIFICATIONS), contextual, base) { Rule }

    // The ones that can be ticked, with the position at the top.
    val ticked: List<PopupExtraRow> = of(MenuZone.TOP).filterIsInstance<Choice>().map { it.row }

    // Whether the menu draws the line: not in Pills, which are apart already.
    fun ruled(prefs: LauncherPrefs): Boolean =
        DrawerExtras.of(prefs).menuContextDivider && prefs.menu.popupStyle != PopupMenuStyle.PILLS

    private fun choices(vararg rows: PopupExtraRow): List<Entry> = rows.map(::Choice)
}
