package com.supernova.launcher.data

// Nebula: which end of the app drawer the favorites row is at, its Position
// (TopRowPins.place): the top, over the app list, or the bottom, by the thumb.
// At the bottom the drawer's foot is, from the list down: the favorites row,
// the drawer dock, the tab bar, the search bar, each only when it is there.
@kotlinx.serialization.Serializable(with = TopRowPlace.Names::class)
enum class TopRowPlace {
    TOP,
    BOTTOM;

    object Names : SettingEnumSerializer<TopRowPlace>("TopRowPlace", entries, TOP)

    companion object {
        fun atBottom(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).topRow.place == BOTTOM

        // The row of cells at a height on the screen. Each row's top and
        // height, the first pins' row first: at the bottom that one is the
        // lowest, so they come in either order. Null more than slack off them.
        fun lineAt(rows: List<Pair<Int, Int>>, y: Float, slack: Int): Int? {
            val on = rows.any { (top, height) -> y >= top - slack && y <= top + height + slack }
            if (!on) return null
            val under = rows.indices.filter { y >= rows[it].first }
            return under.maxByOrNull { rows[it].first } ?: rows.indices.minBy { rows[it].first }
        }
    }
}
