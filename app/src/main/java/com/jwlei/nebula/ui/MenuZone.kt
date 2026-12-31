package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer

// Nebula: where the long-press menu has its contextual rows: the app's own
// shortcuts (#51), and the rows an item has only for where it was held
// (MenuPlace.CONTEXT). The rest are its base, the same in every such menu.
@kotlinx.serialization.Serializable(with = MenuZone.Names::class)
enum class MenuZone {
    TOP,
    BOTTOM;

    // Every row of the menu in its order. notices: the notifications, with
    // what parts them from the rest, over both. rule: what goes between the
    // contextual rows and the base, asked for only when there are both. Pure,
    // for tests.
    fun <T> order(notices: List<T>, contextual: List<T>, base: List<T>, rule: () -> T?): List<T> {
        val between = if (contextual.isEmpty() || base.isEmpty()) emptyList() else listOfNotNull(rule())
        return notices + if (this == TOP) contextual + between + base else base + between + contextual
    }

    object Names : SettingEnumSerializer<MenuZone>("MenuZone", entries, TOP)

    companion object {
        fun of(prefs: LauncherPrefs): MenuZone = DrawerExtras.of(prefs).menuContextAt
    }
}
