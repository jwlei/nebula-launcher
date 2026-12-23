package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView

// Nebula: the line under each letter's first rows (RestLine), in the drawer's
// list and in the neighbour tab's beside it.
internal class DrawerRestLines {

    private val lines = mutableMapOf<RecyclerView, RestLine>()
    private var text = 0

    fun add(list: RecyclerView, adapter: AppDrawerAdapter) {
        val line = RestLine(list.context, adapter::isRestAt).also { it.color = text }
        list.addItemDecoration(line)
        lines[list] = line
    }

    // The drawer's text colour, set as its style or its letters' settings change.
    fun refresh(text: Int) {
        this.text = text
        lines.forEach { (list, line) ->
            line.color = text
            list.invalidateItemDecorations()
        }
    }
}
