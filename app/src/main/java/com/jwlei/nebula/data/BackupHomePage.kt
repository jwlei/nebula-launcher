package com.jwlei.nebula.data

// Nebula: a backup's home page and its dock as a small picture shows them
// (ui/settings/preview/BackupHomeView): what stands on which cells.
class BackupHomePage private constructor(
    val cols: Int,
    val rows: Int,
    val tiles: List<Tile>,
    val dockCols: Int,
    val dockRows: Int,
    val dock: List<Tile>
) {
    // members: what a folder's icon is drawn from. hidden: of an app that is
    // private here, so its place is drawn and nothing says whose it is.
    class Tile(
        val item: LauncherItem,
        val rect: WorkspaceGeometry.CellRect,
        val members: List<LauncherItem>,
        val hidden: Boolean
    )

    companion object {
        // The page Home goes to, and the dock's first page.
        fun of(setup: Setup, unnamed: Set<String>): BackupHomePage {
            val prefs = setup.prefs
            val cols = prefs.home.gridCols.coerceAtLeast(1)
            val rows = prefs.home.gridRows.coerceAtLeast(1)
            val page = setup.model.defaultPage.coerceIn(0, setup.model.pageCount.coerceAtLeast(1) - 1)
            val columns = prefs.dock.dockCount.coerceAtLeast(1)
            // The folded dock's rows, as the home screen shows it at rest.
            val dockRows = DockRows.shown(prefs)
            fun tile(item: LauncherItem, rect: WorkspaceGeometry.CellRect) =
                Tile(item, rect, members(setup.model, item, unnamed), item.isIn(unnamed))
            return BackupHomePage(
                cols, rows,
                WorkspaceGeometry.fitted(
                    setup.model, cols, rows, prefs.home.subgrid, prefs.widgets.widgetPrecision
                ).items
                    .filter { it.container == ContainerType.WORKSPACE && it.page == page }
                    .map { tile(it, WorkspaceGeometry.itemRect(it, cols, rows)) },
                columns, dockRows,
                // Its first row is the bottom one (DockRows); a widget is
                // on the cells from its own to the right and up (DockSpans).
                DockSpans.shown(setup.dock, DockSpans.Grid.of(prefs)).filter { it.rank < columns * dockRows }.map {
                    val top = dockRows - it.rank / columns - it.spanY
                    tile(it.item, WorkspaceGeometry.cellRect(it.rank % columns, top, it.spanX, it.spanY))
                }
            )
        }

        private fun members(model: LauncherModel, item: LauncherItem, unnamed: Set<String>): List<LauncherItem> =
            if (item.itemType == ItemType.FOLDER) {
                NestedFolders.members(model.items, item.id)
                    .filterNot { it.itemType == ItemType.FOLDER || it.isIn(unnamed) }.sortedBy { it.rank }
            } else {
                emptyList()
            }
    }
}
