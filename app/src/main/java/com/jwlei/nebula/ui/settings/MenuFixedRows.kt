package com.jwlei.nebula.ui.settings

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemSettingMenuItemBinding
import com.jwlei.nebula.databinding.ItemSettingMenuRuleBinding
import com.jwlei.nebula.ui.MenuItemOrder

// Nebula: a row the long-press menus always have, in its place among the ones
// that can be ticked (MenuItemsPage): both ticks on, greyed, and no setting, so
// search has nothing of it.
internal class MenuFixedRow(private val fixed: MenuItemOrder.Fixed) : OwnRow() {

    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { true }
    override val viewType: Int = MENU_FIXED

    private val label: Int
        get() = when (fixed) {
            MenuItemOrder.Fixed.ADD_TO -> R.string.add_to
            MenuItemOrder.Fixed.EDIT -> R.string.edit
        }

    override fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder {
        val binding = ItemSettingMenuItemBinding.inflate(inflater, parent, false)
        binding.menuItemTitle.alpha = DIMMED
        listOf(binding.menuItemHome, binding.menuItemDrawer).forEach { box ->
            box.isChecked = true
            box.isEnabled = false
            box.alpha = DIMMED
        }
        binding.menuItemNotHome.visibility = View.GONE
        binding.menuItemNotDrawer.visibility = View.GONE
        return Holder(binding)
    }

    override fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs) = (holder as Holder).bind(label)

    private class Holder(private val binding: ItemSettingMenuItemBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(label: Int) {
            val context = itemView.context
            val name = context.getString(label)
            binding.menuItemTitle.text = name
            binding.menuItemHome.contentDescription =
                context.getString(R.string.a11y_named, name, context.getString(R.string.settings_section_home))
            binding.menuItemDrawer.contentDescription =
                context.getString(R.string.a11y_named, name, context.getString(R.string.settings_section_drawer))
        }
    }

    private companion object {
        private const val DIMMED = 0.5f
    }
}

// Nebula: the menu's line between the contextual entries and the rest, while
// Divider is on.
internal class MenuRuleRow : OwnRow() {

    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = MenuItemOrder::ruled
    override val viewType: Int = MENU_RULE
    override val isRule: Boolean = true

    override fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder =
        Holder(ItemSettingMenuRuleBinding.inflate(inflater, parent, false))

    override fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs) = Unit

    private class Holder(binding: ItemSettingMenuRuleBinding) : RecyclerView.ViewHolder(binding.root)
}
