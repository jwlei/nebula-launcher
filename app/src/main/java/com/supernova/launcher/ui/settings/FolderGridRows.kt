package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.GridLimits
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderScroll
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras
import com.supernova.launcher.ui.settings.FolderStyleLenses.own

// Nebula: the bars for the grid an open folder shows, its columns and its
// rows before it scrolls, on the Folders page and on one folder's page. Auto
// is each bar's first place.
internal object FolderGridRows {

    private val COLUMNS = FolderLook.AUTO..GridLimits.FOLDER_COLUMNS_BIG
    private val ROWS = FolderLook.AUTO..FolderLook.ROWS_MAX

    // A folder's own columns, rows and scrolling; following, the row says the
    // page's too.
    fun own(context: Context, rows: FolderStyleRows): List<SettingItem> {
        val count = { value: Int -> countLabel(context, value) }
        val followed = { value: Int -> context.getString(R.string.folder_style_follow_value, count(value)) }
        return listOf(
            rows.slider(
                R.string.folder_columns_named, COLUMNS,
                own({ it.columnsSet }) { look, v -> look.copy(columns = v) }.saying(followed),
                { it.folderColumns }, count
            ),
            rows.slider(
                R.string.folder_look_rows, ROWS,
                own({ it.rowsSet }, FolderLook::withRows).saying(followed).noted { _, _ -> rowsNote(context) },
                ::pageRows, count
            ),
            rows.choice(
                R.string.folder_scroll, FolderScroll.entries, { context.getString(EnumLabels.of(it)) },
                own({ it.scroll }) { look, v -> look.copy(scroll = v) }
            ) { context.getString(EnumLabels.of(it.folderScroll)) }
        )
    }

    // The Folders page's Rows shown; its columns are the catalogue's.
    fun rows(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Slider(
        R.string.folder_look_rows,
        min = ROWS.first, max = ROWS.last,
        get = ::pageRows,
        set = { viewModel.editDrawerExtras { copy(folderPage = withRows(folderPage, it)) } },
        display = { countLabel(context, it) },
        preview = { prefs, count -> DrawerExtras.with(prefs) { copy(folderPage = withRows(folderPage, count)) } },
        note = { rowsNote(context) }
    )

    // The page's rows as its bar has them, and its look with a place of the
    // bar's: none set is Auto.
    fun pageRows(prefs: LauncherPrefs): Int = FolderLooks.page(prefs).rowsSet ?: FolderLook.AUTO

    fun withRows(page: FolderLook, count: Int): FolderLook = page.copy(rows = count.takeIf { it != FolderLook.AUTO })

    private fun countLabel(context: Context, count: Int): String =
        if (count == FolderLook.AUTO) context.getString(R.string.folder_columns_auto) else count.toString()

    // What Auto is for rows, the same at every value.
    private fun rowsNote(context: Context): String =
        "${context.getString(R.string.folder_columns_auto)} · ${context.getString(R.string.folder_rows_fit)}"
}
