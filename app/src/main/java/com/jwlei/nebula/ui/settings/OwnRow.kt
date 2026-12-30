package com.jwlei.nebula.ui.settings

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: a settings row that brings its own view, so that a new kind of one
// is a class of its own and nothing in SettingsAdapter.
abstract class OwnRow : SettingItem() {

    // Rows of one type share their views: past the adapter's own (TYPE_).
    abstract val viewType: Int

    // Whether it sits on the page's cards, or stands outside them.
    open val inCard: Boolean = true

    abstract fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder

    abstract fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs)

    companion object {
        const val WHATS_NEW = 100
        const val UPDATE_GUIDE = 101
        const val MENU_ITEM = 102
        const val MENU_PLACES = 103
    }
}
