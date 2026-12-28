package com.supernova.launcher.data

// Nebula: where something another app asked to pin goes: the home page's
// first free area of its size, else the first page's with one, else a new
// page after the last, which is there once the item is on it.
object PinPlacement {

    data class Spot(val page: Int, val cellX: Int, val cellY: Int)

    // Null when it fits on no page and none can be added.
    fun find(model: LauncherModel, spanX: Int, spanY: Int, cols: Int, rows: Int): Spot? {
        val lastUsed = model.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1
        val shown = maxOf(1, model.pageCount, lastUsed + 1)
        val home = model.defaultPage.coerceIn(0, shown - 1)
        val pages = listOf(home) + (0 until shown).filterNot { it == home }
        val free = pages.firstNotNullOfOrNull { page ->
            WorkspaceGeometry.findFreeCell(model, page, spanX, spanY, cols, rows)
                ?.let { Spot(page, it.first, it.second) }
        }
        val fitsEmpty = spanX <= cols && spanY <= rows && shown < LauncherRepository.MAX_PAGES
        return free ?: if (fitsEmpty) Spot(shown, 0, 0) else null
    }
}
