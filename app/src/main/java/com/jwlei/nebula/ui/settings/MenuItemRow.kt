package com.jwlei.nebula.ui.settings

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.annotation.StringRes
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemSettingMenuItemBinding
import com.jwlei.nebula.databinding.ItemSettingMenuPlacesBinding
import com.jwlei.nebula.ui.OneLock
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupMenus
import com.jwlei.nebula.ui.PopupRows
import com.jwlei.nebula.ui.dp

// Nebula: one optional row of the long-press menus, with a tick for the home
// screen's menus and one for the app drawer's (MenuItemsPage). A row that only
// one of them can have shows a dash in the other's column.
internal class MenuItemRow(
    val row: PopupExtraRow,
    val change: (PopupMenus.() -> PopupMenus) -> Unit
) : OwnRow() {

    override val title: Int = EnumLabels.of(row)
    override val visibleIf: (LauncherPrefs) -> Boolean = { PopupRows.offered(listOf(row)).isNotEmpty() }

    val onHome: Boolean = row in PopupRows.homeChoices
    val inDrawer: Boolean = row in PopupRows.drawerChoices

    // What the menu calls it: with one lock for home and drawer, Lock drawer
    // locks both there (DrawerLock.addRow).
    @StringRes
    fun name(prefs: LauncherPrefs): Int =
        if (row == PopupExtraRow.DRAWER_LOCK && OneLock.on(prefs)) R.string.lock_both else title

    init {
        if (row == PopupExtraRow.DRAWER_LOCK) searchableBy(R.string.lock_both)
        resettable(
            RowReset({ a, b -> ticks(a) != ticks(b) }) { prefs ->
                val other = PopupMenus.of(prefs)
                change { withRowOf(row, other) }
            }
        )
    }

    private fun ticks(prefs: LauncherPrefs): Pair<Boolean, Boolean> =
        PopupMenus.of(prefs).let { (row in it.home) to (row in it.drawer) }

    // Where it is ticked, for search and Changed settings: "Home screen, App drawer".
    fun summary(context: Context, prefs: LauncherPrefs): String {
        val (home, drawer) = ticks(prefs)
        val places = listOfNotNull(
            R.string.settings_section_home.takeIf { home }, R.string.settings_section_drawer.takeIf { drawer }
        )
        if (places.isEmpty()) return context.getString(R.string.mode_off)
        return places.joinToString { context.getString(it) }
    }

    override val viewType: Int = MENU_ITEM

    override fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder =
        Holder(ItemSettingMenuItemBinding.inflate(inflater, parent, false))

    override fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs) =
        (holder as Holder).bind(this, prefs)

    class Holder(private val binding: ItemSettingMenuItemBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MenuItemRow, prefs: LauncherPrefs) {
            val name = item.name(prefs)
            binding.menuItemTitle.setText(name)
            // It is inside Add to, the row over it.
            val inset = if (item.row == PopupExtraRow.DRAWER_GROUPS) itemView.context.dp(INSIDE_DP) else 0
            binding.menuItemTitle.setPaddingRelative(
                inset, binding.menuItemTitle.paddingTop, 0, binding.menuItemTitle.paddingBottom
            )
            val (home, drawer) = item.ticks(prefs)
            binding.menuItemHomeCell.isInvisible = !item.onHome
            binding.menuItemNotHome.isVisible = !item.onHome
            binding.menuItemDrawerCell.isInvisible = !item.inDrawer
            binding.menuItemNotDrawer.isVisible = !item.inDrawer
            tick(binding.menuItemHome, item, name to R.string.settings_section_home, home) { withHome(item.row, it) }
            tick(binding.menuItemDrawer, item, name to R.string.settings_section_drawer, drawer) {
                withDrawer(item.row, it)
            }
            binding.menuItemHomeCell.setOnClickListener { binding.menuItemHome.toggle() }
            binding.menuItemDrawerCell.setOnClickListener { binding.menuItemDrawer.toggle() }
        }

        // The listener goes first: a rebind is no tick of the user's. said: the
        // row's name and the column's, for a screen reader.
        private fun tick(
            box: CheckBox, item: MenuItemRow, said: Pair<Int, Int>, on: Boolean, set: PopupMenus.(Boolean) -> PopupMenus
        ) {
            val context = box.context
            box.setOnCheckedChangeListener(null)
            box.isChecked = on
            box.contentDescription =
                context.getString(R.string.a11y_named, context.getString(said.first), context.getString(said.second))
            box.setOnCheckedChangeListener { _, checked -> item.change { set(checked) } }
        }
    }

    private companion object {
        private const val INSIDE_DP = 16
    }

    // The names of the two columns, over the first row of ticks.
    class Places : OwnRow() {
        override val title: Int = 0
        override val visibleIf: (LauncherPrefs) -> Boolean = { true }

        override val viewType: Int = MENU_PLACES

        override fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder =
            Holder(ItemSettingMenuPlacesBinding.inflate(inflater, parent, false))

        override fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs) = Unit

        class Holder(binding: ItemSettingMenuPlacesBinding) : RecyclerView.ViewHolder(binding.root)
    }
}
