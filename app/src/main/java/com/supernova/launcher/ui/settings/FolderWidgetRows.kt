package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderWidgetContent
import com.supernova.launcher.ui.FolderWidgetContents
import com.supernova.launcher.ui.FolderWidgetPicker
import com.supernova.launcher.ui.FolderWidgetViews
import com.supernova.launcher.widget.FolderWidgetProvider
import com.supernova.launcher.widget.FolderWidgetSettings
import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt

// Nebula: a Folder widget's rows on its page: the folder it shows, its
// columns and rows, its icons' labels, the scroll hint and its header. Kept by widget id
// (FolderWidgetSettings), and the widget drawn again, with every change.
internal class FolderWidgetRows(private val held: HeldWidget, private val rows: HeldRows) {

    private val shown: Boolean = FolderWidgetProvider.isFolder(held.provider)
    private val picker = FolderWidgetPicker(held.context, held.viewModel, held.id, held::refresh)

    fun rows(): List<SettingItem> = if (shown) folder() + grid() + icons() + header() else emptyList()

    // Back to the defaults, with the folder it shows kept.
    fun reset() {
        if (shown) set(value().reset())
    }

    private fun value(): FolderWidgetSettings = FolderWidgetSettings.store.of(held.context, held.id)

    private fun set(next: FolderWidgetSettings) {
        FolderWidgetSettings.store.save(held.context, held.id, next)
        FolderWidgetViews.redraw(held.id)
        held.refresh()
    }

    // Select apps is for a folder of the widget's own: any other's apps are
    // picked where that folder is.
    private fun folder(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.widget_folder_title),
        SettingItem.Row(R.string.widget_folder_choose, subtitle = { folderName() }, onClick = picker::choose),
        SettingItem.Row(R.string.select_apps, onClick = picker::selectApps)
            .hiddenWhen { notOwn.takeUnless { picker.ownApps } }
    )

    private fun folderName(): String {
        val content = FolderWidgetContents(held.context, held.viewModel).of(value())
        return when (content.state) {
            FolderWidgetContent.State.SHOWN -> content.title.ifBlank { held.context.getString(R.string.folder) }
            FolderWidgetContent.State.UNSET -> held.context.getString(R.string.widget_folder_none)
            FolderWidgetContent.State.GONE -> held.context.getString(R.string.widget_folder_gone)
        }
    }

    private fun grid(): List<SettingItem> = listOf(
        rows.choiceText(R.string.widget_folder_columns, COUNTS, ::countLabel, { value().columns }) {
            set(value().copy(columns = it))
        },
        rows.choiceText(R.string.widget_folder_rows, COUNTS, ::countLabel, { value().rows }) {
            set(value().copy(rows = it))
        }
    )

    private fun countLabel(count: Int): String =
        if (count == FolderWidgetSettings.AUTO) {
            held.context.getString(R.string.folder_columns_auto)
        } else {
            count.toString()
        }

    // The labels are the folder's until they are set here.
    private fun icons(): List<SettingItem> = listOf(
        rows.toggle(R.string.folder_labels, {
            val folder = FolderWidgetContents(held.context, held.viewModel).of(value()).look
            value().showsLabels(FolderLooks.prefs(held.viewModel.state.value.prefs, folder).folderLabels)
        }) { set(value().copy(labels = it)) },
        rows.toggle(R.string.widget_folder_hint, { value().scrollHint }, R.string.widget_folder_hint_summary) {
            set(value().copy(scrollHint = it))
        }
    )

    private fun header(): List<SettingItem> = listOf(
        rows.toggle(R.string.widget_folder_header, { value().header }) { set(value().copy(header = it)) },
        rows.choice(R.string.widget_folder_header_at, PLACES, { value().headerAt }) {
            set(value().copy(headerAt = it))
        }.hiddenWhen { noHeader.takeUnless { value().header } }.nested()
    )

    private val notOwn = SettingItem.HiddenBy(R.string.widget_folder_choose, SettingItem.HiddenBy.Needs.OTHER)
    private val noHeader = SettingItem.HiddenBy(R.string.widget_folder_header, SettingItem.HiddenBy.Needs.ON)

    private companion object {
        val COUNTS = (FolderWidgetSettings.AUTO..FolderWidgetSettings.MAX).toList()
        val PLACES = listOf(
            HeaderAt.TOP_START to R.string.widget_folder_top_start,
            HeaderAt.TOP_CENTER to R.string.widget_folder_top_center,
            HeaderAt.TOP_END to R.string.widget_folder_top_end,
            HeaderAt.BOTTOM_START to R.string.widget_folder_bottom_start,
            HeaderAt.BOTTOM_CENTER to R.string.widget_folder_bottom_center,
            HeaderAt.BOTTOM_END to R.string.widget_folder_bottom_end
        )
    }
}
