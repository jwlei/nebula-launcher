package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: what is set on the home screen itself, on an icon's, a widget's, a
// folder's or a page's own menu, and so has no row in Settings to be found by.
// Each has a name, how to get there in the menus' own words (checked by
// HowToRowTest) and the words people type for it. Some stand on a page as a
// row that only says so (row); the others are search results alone, which
// open the nearest page (Pointer).
internal object HowToRow {

    enum class HowTo(@StringRes val title: Int, @StringRes val how: Int, @StringRes val words: Int) {
        APP(R.string.how_app, R.string.how_app_line, R.string.how_app_keywords),
        ICON_SIZE(R.string.how_icon_size, R.string.how_icon_size_line, R.string.how_icon_size_keywords),
        ICON_GESTURES(R.string.how_gestures, R.string.how_gestures_line, R.string.how_gestures_keywords),
        WIDGET(R.string.how_widget, R.string.how_widget_line, R.string.how_widget_keywords),
        STACK(R.string.widget_stack_title, R.string.how_stack_line, R.string.how_stack_keywords),
        ADD_WIDGET(R.string.how_add_widget, R.string.how_add_widget_line, R.string.how_add_widget_keywords),
        FOLDER(R.string.how_folder, R.string.how_folder_line, R.string.one_folder_keywords),
        HOME_PAGE(R.string.how_home_page, R.string.how_home_page_line, R.string.how_home_page_keywords)
    }

    // A search result with no row of its own, and the page it opens.
    class Pointer(val what: HowTo, @StringRes val page: Int)

    val POINTERS = listOf(
        Pointer(HowTo.ICON_SIZE, R.string.settings_section_icons),
        Pointer(HowTo.WIDGET, R.string.widgets_page),
        Pointer(HowTo.STACK, R.string.widgets_page),
        Pointer(HowTo.ADD_WIDGET, R.string.widgets_page),
        Pointer(HowTo.FOLDER, R.string.settings_section_folders)
    )

    // It takes no taps: what it is about is not in Settings.
    fun row(context: Context, what: HowTo): SettingItem = SettingItem.Row(
        what.title,
        subtitle = { context.getString(what.how) },
        onClick = {},
        look = SettingItem.RowLook(role = SettingItem.RowRole.NOTICE, end = 0)
    ).describedBy(what.how).searchableBy(what.words).apply { tells = true }
}
