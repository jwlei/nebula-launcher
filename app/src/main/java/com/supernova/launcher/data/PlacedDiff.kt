package com.supernova.launcher.data

// Nebula: what going back to one setup does to what stands on the home screen,
// or in the dock, of the one in use: for a backup's card (AutoBackupFacts).
// An item is told by what it is, not by its id, which a layout made anew
// doesn't keep.
class PlacedDiff private constructor(
    // Only there after going back, and only there now, in reading order.
    val added: List<LauncherItem>,
    val removed: List<LauncherItem>,
    // With the same items on both: whether any stands elsewhere, and, with
    // none that does, whether any was edited (its name, icon, gestures).
    val moved: Boolean,
    val edited: Boolean
) {
    companion object {
        fun home(then: Setup, now: Setup) = of(SetupChanges.onPages(then), SetupChanges.onPages(now))

        fun dock(then: Setup, now: Setup) = of(SetupChanges.docked(then), SetupChanges.docked(now))

        private fun of(then: List<LauncherItem>, now: List<LauncherItem>): PlacedDiff {
            val added = without(then, now)
            val removed = without(now, then)
            val same = added.isEmpty() && removed.isEmpty()
            val moved = same && places(then) != places(now)
            return PlacedDiff(added, removed, moved, edited = same && !moved && differs(then, now))
        }

        private fun differs(a: List<LauncherItem>, b: List<LauncherItem>): Boolean =
            SetupChanges.compared(a) != SetupChanges.compared(b)

        // The items that others has no match for; of two alike, one matches one.
        private fun without(items: List<LauncherItem>, others: List<LauncherItem>): List<LauncherItem> {
            val left = others.groupingBy(::what).eachCount().toMutableMap()
            return items.sortedWith(compareBy({ it.page }, { it.cellY }, { it.cellX }, { it.rank })).filter { item ->
                val matches = left[what(item)] ?: 0
                if (matches > 0) left[what(item)] = matches - 1
                matches == 0
            }
        }

        private fun what(item: LauncherItem): List<Any?> = when (item.itemType) {
            ItemType.FOLDER -> listOf(item.itemType, item.givenName)
            ItemType.WIDGET -> listOf(item.itemType, item.widgetProvider, item.userSerial)
            else -> listOf(
                item.itemType, item.packageName, item.className, item.shortcutId, item.userSerial,
                item.label.takeIf { item.packageName == null }
            )
        }

        private fun places(items: List<LauncherItem>): Set<List<Any?>> = items.mapTo(HashSet()) {
            listOf(
                what(it), it.container, it.folderId, it.page, it.cellX, it.cellY, it.workspaceX, it.workspaceY,
                it.spanX, it.spanY, it.unitsX, it.unitsY, it.rank
            )
        }
    }
}
