package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.data.LabelOrder
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.LabelSections
import com.jwlei.nebula.ui.LetterGroups
import com.jwlei.nebula.ui.LetterGroups.Arranged
import com.jwlei.nebula.ui.LetterHeadingText
import com.jwlei.nebula.ui.RestLine
import com.jwlei.nebula.ui.dp
import kotlin.math.roundToInt

// Nebula: the App drawer preview's list by letter (DrawerLetters.headed):
// which sample apps it shows under which letters, and each letter's heading,
// drawn as the A-Z list draws its own (modes/LetterRow) in the drawer's text
// colour and label font.
internal class PreviewLetters private constructor(
    private val context: Context,
    private val prefs: LauncherPrefs,
    private val ink: Int
) {
    private val headings = ArrayList<TextView>()

    // Each letter shown with its apps, in two parts where the line between the
    // rows that go first and the rest falls among them. count: the list's
    // rows, or the grid's columns. fill: the rows of a whole screen to fill
    // from the top, or 0 for a page's few.
    fun sample(apps: List<LaunchableApp>, count: Int, fill: Int = 0): List<Pair<String, List<List<LaunchableApp>>>> {
        val list = prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST
        val letters = DrawerLetters.of(prefs)
        val byName = if (prefs.drawer.drawerSort.byName) apps else LabelOrder.sorted(apps) { it.label }
        val rows = if (prefs.drawer.drawerSort.ranks) letters.first else LetterGroups.ALL
        val groups = LetterGroups.of(byName, apps, LetterGroups.First(rows, columns = if (list) 1 else count)) {
            LabelSections.of(it.label)
        }.map { (letter, under) -> letter to if (letters.line) under else under.copy(restAt = null) }
        val shown = when {
            fill > 0 -> filling(groups, fill, columns = if (list) 1 else count)
            list -> rows(groups, count)
            else -> tiles(groups, count)
        }
        return shown.map { (letter, under) -> letter to parts(under) }
    }

    fun heading(letter: String): View = LetterHeadingText.view(context).apply {
        gravity = Gravity.START
        LetterHeadingText.wear(this, letter, prefs, ink)
        headings += this
    }

    // Over the edge the last row and the next one added share, taking no
    // room, as RestLine draws it.
    fun addLine(items: LinearLayout) {
        val line = View(context)
        val thick = line.dp(RestLine.THICK_DP).roundToInt().coerceAtLeast(1)
        line.setBackgroundColor(ColorUtils.setAlphaComponent(ink, (Color.alpha(ink) * RestLine.SHADE).roundToInt()))
        val params = LinearLayout.LayoutParams(line.dp(RestLine.LENGTH_DP).roundToInt(), thick)
        params.gravity = Gravity.CENTER_HORIZONTAL
        params.setMargins(0, -thick / 2, 0, thick / 2 - thick)
        items.addView(line, params)
        // Each time, as the names move with the icons' size.
        items.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val under = items.getChildAt(items.indexOfChild(line) + 1)
            val start = under?.let { RestLine.nameStart(it, line.width.toFloat()) }
            line.translationX = if (start == null) 0f else start - line.left
        }
    }

    // The size bar, as it is dragged.
    fun tick(prefs: LauncherPrefs) {
        val size = DrawerLetters.of(prefs).headingSp.toFloat()
        headings.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_SP, size) }
    }

    companion object {
        fun of(context: Context, prefs: LauncherPrefs, ink: Int): PreviewLetters? =
            if (DrawerLetters.headed(prefs)) PreviewLetters(context, prefs, ink) else null

        // The list's few rows: a letter's apps and then the next one's, which
        // always gets a row, so a second heading shows. From the first letter
        // whose line is among its rows, else from the top.
        fun <T> rows(groups: List<Pair<String, Arranged<T>>>, count: Int): List<Pair<String, Arranged<T>>> {
            val lined = groups.indexOfFirst { (_, under) -> (under.restAt ?: count) < count - 1 }
            val from = groups.drop(lined.coerceAtLeast(0))
            val next = from.drop(1).take(1)
            val first = from.take(1).map { (letter, under) -> letter to under.cut(count - next.size) }
            val left = count - first.sumOf { it.second.items.size }
            return first + next.map { (letter, under) -> letter to under.cut(left) }
        }

        // The grid's one row is one letter's: the first with enough apps to
        // fill it, else the one with the most. A second row comes with it
        // where the line is between the two.
        fun <T> tiles(groups: List<Pair<String, Arranged<T>>>, columns: Int): List<Pair<String, Arranged<T>>> {
            val lined = groups.firstOrNull { it.second.restAt == columns }
            val shown = lined
                ?: groups.firstOrNull { it.second.items.size >= columns }
                ?: groups.maxByOrNull { it.second.items.size }
            val count = if (lined == null) columns else columns * 2
            return listOfNotNull(shown).map { (letter, under) -> letter to under.cut(count) }
        }

        // As many letters, all their apps, as it takes to fill so many rows.
        fun <T> filling(
            groups: List<Pair<String, Arranged<T>>>, rows: Int, columns: Int
        ): List<Pair<String, Arranged<T>>> {
            var left = rows
            return groups.takeWhile { (_, under) ->
                (left > 0).also { left -= (under.items.size + columns - 1) / columns }
            }
        }

        // Its apps before the line and after it, or all of them with no line.
        fun <T> parts(under: Arranged<T>): List<List<T>> = under.restAt
            ?.let { listOf(under.items.take(it), under.items.drop(it)) }
            ?: listOf(under.items)

        private fun <T> Arranged<T>.cut(count: Int) =
            Arranged(items.take(count), restAt?.takeIf { it < count })
    }
}
