package com.supernova.launcher.ui.settings.groups

import com.supernova.launcher.data.DrawerGroupType

// Nebula: the Drawer groups page's two cards as its list's rows make them:
// the card a row is on, the order on each, and what a drag or a step may do
// to it. Worked out from the rows alone, so the rules can be tested without
// a list on screen.
internal object GroupCards {

    fun isCardRow(row: GroupListRow?): Boolean =
        row is GroupListRow.Movable || row is GroupListRow.Add || row is GroupListRow.DefaultTab ||
            row is GroupListRow.TabBar

    // The card a row that moves, or a New row, is on now: the kind whose New
    // row is the next below it. A row dragged across keeps its old type until
    // it is dropped, so its card, not its type, says where it went.
    fun typeAt(rows: List<GroupListRow>, position: Int): DrawerGroupType? =
        (rows.drop(position.coerceAtLeast(0)).firstOrNull { it is GroupListRow.Add } as? GroupListRow.Add)?.type

    // One card's rows that move, in the order the list shows them now.
    private fun on(rows: List<GroupListRow>, type: DrawerGroupType): List<GroupListRow.Movable> =
        rows.filterIndexed { index, _ -> typeAt(rows, index) == type }.filterIsInstance<GroupListRow.Movable>()

    // Their ids; the Tabs card's have All's (AllTab.ID) in its place.
    fun ids(rows: List<GroupListRow>, type: DrawerGroupType): List<String> = on(rows, type).map { it.id }

    // Whether the dragged row may take the place of another: any that moves,
    // or the other card's New row, the way onto that card when it is empty,
    // and its foot coming up from below. All stays among the tabs: it can't
    // become a folder.
    fun canDrop(rows: List<GroupListRow>, from: Int, to: Int): Boolean {
        val dragged = rows.getOrNull(from)
        val crossing = typeAt(rows, from) != typeAt(rows, to)
        val leaves = dragged is GroupListRow.Movable && !(crossing && dragged is GroupListRow.All)
        return leaves && when (rows.getOrNull(to)) {
            is GroupListRow.Movable -> true
            is GroupListRow.Add -> crossing
            else -> false
        }
    }

    // Where a row dragged over another goes in: they trade places. Passed
    // onto the other card (over its first row going down, its New row going
    // up), it goes in just before that row: the top of the folders, or the
    // foot of the tabs.
    fun landing(rows: List<GroupListRow>, from: Int, to: Int): Int {
        val crossing = typeAt(rows, from) != typeAt(rows, to)
        return if (crossing && from < to) to - 1 else to
    }

    // The rows after that, the tab bar preview's tabs in their new order.
    fun moved(rows: List<GroupListRow>, from: Int, to: Int): List<GroupListRow> {
        val next = rows.toMutableList().apply { add(landing(rows, from, to), removeAt(from)) }
        val tabs = on(next, DrawerGroupType.TAB)
        return next.map { if (it is GroupListRow.Preview) it.inOrder(tabs) else it }
    }

    // The tabs' ids with one a step along, past All as past any other; null
    // at the end of the bar.
    fun stepped(order: List<String>, id: String, delta: Int): List<String>? {
        val from = order.indexOf(id)
        val to = from + delta
        if (from < 0 || to !in order.indices) return null
        return order.toMutableList().apply { add(to, removeAt(from)) }
    }
}
