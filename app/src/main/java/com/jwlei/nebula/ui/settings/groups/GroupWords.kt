package com.jwlei.nebula.ui.settings.groups

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroupType

// Nebula: what a drawer group is called on screen: a folder or a tab, never
// a group, which is only the code's word for both.

// Its page's title: "Folder · Media".
internal fun DrawerGroupType.pageTitle(context: Context, name: String): String {
    val kind = if (this == DrawerGroupType.TAB) R.string.group_type_tab else R.string.folder
    return context.getString(R.string.group_page_title, context.getString(kind), name)
}

// Its name field's label.
@get:StringRes
internal val DrawerGroupType.nameLabel: Int
    get() = if (this == DrawerGroupType.TAB) R.string.tab_name else R.string.folder_name
