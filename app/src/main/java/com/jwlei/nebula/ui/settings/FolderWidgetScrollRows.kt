package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.ui.FolderHint
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.widget.FolderWidgetSettings

// Nebula: how a Folder widget moves to the icons that don't fit, and what says
// there are more: the rows the Folders page has for an open folder
// (FolderScrollRows), of the widget's own.
internal class FolderWidgetScrollRows(
    private val held: HeldWidget,
    private val rows: HeldRows,
    private val get: () -> FolderWidgetSettings,
    private val set: (FolderWidgetSettings) -> Unit
) {

    fun rows(): List<SettingItem> = listOf(
        rows.choice(R.string.folder_scroll, KINDS, { get().moves(inUpDownStack()).paged }) {
            set(get().copy(scroll = picked().with(paged = it)))
        },
        // A stack that turns on swipes up and down leaves it only sideways.
        rows.choice(R.string.color_gradient_direction, DIRECTIONS, { picked().vertical }) {
            set(get().copy(scroll = picked().with(vertical = it)))
        }.hiddenWhen { dependsOn(R.string.stack_swipe, inUpDownStack()) }.nested(),
        rows.toggle(R.string.widget_folder_hint, { get().scrollHint }) { set(get().copy(scrollHint = it)) },
        rows.choice(R.string.menu_hint_look, HINTS, { get().hintLook }) { set(get().copy(hintLook = it)) }
            .hiddenWhen { needsOn(R.string.widget_folder_hint, !get().scrollHint) }.nested()
    )

    // As it moves outside such a stack: a pick made in one keeps the
    // direction it had.
    private fun picked(): FolderScroll = get().moves(stackUpDown = false)

    private fun inUpDownStack(): Boolean = held.stacked() && held.item()?.let(WidgetStacks::style)?.vertical == true

    private companion object {
        val KINDS = listOf(false, true).map { it to FolderScrollRows.kind(it) }
        val DIRECTIONS = listOf(true, false).map { it to FolderScrollRows.direction(it) }
        val HINTS = FolderHint.entries.map { it to EnumLabels.of(it) }
    }
}
