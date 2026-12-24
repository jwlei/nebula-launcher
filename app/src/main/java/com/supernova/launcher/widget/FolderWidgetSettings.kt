package com.supernova.launcher.widget

import com.supernova.launcher.widget.own.SettingsOf
import kotlinx.serialization.Serializable

// Nebula: what one Folder widget (FolderWidgetProvider) is set to, by widget
// id in WidgetSettings, so a backup, Android's own restore and Undo carry it
// as they do every widget's of Nebula's own. The rest of its look is a
// widget's (WidgetLooks), the folder card's until it is changed (FolderCard).
@Serializable
data class FolderWidgetSettings(
    // Null until one is picked.
    val source: Source? = null,
    // Set by hand, or AUTO: as the widget's size has room for (FolderWidgetGrid).
    val columns: Int = AUTO,
    val rows: Int = AUTO,
    val header: Boolean = true,
    val headerAt: HeaderAt = HeaderAt.TOP_START,
    // The names under its icons; null as the folder has them.
    val labels: Boolean? = null,
    // What says there are more icons than show: arrows at that edge, and a
    // fade there (FolderWidgetHint, FolderWidgetScroll).
    val scrollHint: Boolean = true
) {
    // The folder it shows: one on the home screen or the dock by its item's
    // id, one in the app drawer by its group's, or one that is this widget's
    // alone, its name and apps ("serial/package/class") kept here.
    @Serializable
    data class Source(
        val kind: Kind,
        val id: String = "",
        val name: String = "",
        val apps: List<String> = emptyList()
    ) {
        // The same folder, whatever is in it now: its list then stays where it
        // is scrolled to.
        fun isFolderOf(other: Source?): Boolean = other != null && kind == other.kind && id == other.id

        // Its apps in the order they show in now. One that doesn't show
        // (hidden, or made private since) keeps its place among them.
        fun arranged(shown: List<String>): Source {
            val moved = shown.filterTo(linkedSetOf()) { it in apps }
            val next = moved.iterator()
            return copy(apps = apps.distinct().map { if (it in moved) next.next() else it })
        }
    }

    enum class Kind { HOME, DRAWER, OWN }

    // An open folder's name has these places too (ui/FolderNamePlace), and
    // both are stored by them.
    enum class HeaderAt(val top: Boolean, val side: Side) {
        TOP_START(true, Side.START),
        TOP_CENTER(true, Side.CENTER),
        TOP_END(true, Side.END),
        BOTTOM_START(false, Side.START),
        BOTTOM_CENTER(false, Side.CENTER),
        BOTTOM_END(false, Side.END)
    }

    enum class Side { START, CENTER, END }

    // folder: whether its folder's icons have theirs.
    fun showsLabels(folder: Boolean): Boolean = labels ?: folder

    fun bounded(): FolderWidgetSettings =
        copy(columns = columns.coerceIn(AUTO, MAX), rows = rows.coerceIn(AUTO, MAX))

    // Everything back to the default but the folder, which is what the
    // widget is, not how it looks.
    fun reset(): FolderWidgetSettings = FolderWidgetSettings(source)

    companion object {
        const val AUTO = 0
        const val MAX = 10

        val store = SettingsOf(serializer(), FolderWidgetSettings(), FolderWidgetSettings::bounded)
    }
}
