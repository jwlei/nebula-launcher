package com.jwlei.nebula

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.descendants
import androidx.core.view.isVisible
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.databinding.ItemSettingGroupRowBinding
import com.jwlei.nebula.databinding.ItemSettingLockButtonsBinding
import com.jwlei.nebula.databinding.ItemSettingSliderBinding
import com.jwlei.nebula.databinding.ItemSettingToggleBinding
import com.jwlei.nebula.databinding.SheetAppEditBinding
import com.jwlei.nebula.ui.TitleValueRow
import com.jwlei.nebula.ui.settings.LockSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula (#38): a row's title and value on narrow phones, in every language:
// the title is never narrower than its longest word, and the value is whole
// beside it or under it.
@RunWith(AndroidJUnit4::class)
class TitleValueRowTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    // The settings rows with the longest titles and values of the Theme tab.
    private val titles = listOf(
        R.string.theme_mode, R.string.launcher_palette, R.string.accent_color, R.string.themes, R.string.presets,
        R.string.new_app_dot_fades
    )
    private val values = listOf(
        R.string.theme_system, R.string.palette_from_preset, R.string.accent_system, R.string.theme_default_name,
        R.string.new_app_dot_day
    )

    @Test
    fun aSettingsRowsTitleKeepsItsWordsWhole() = eachPhone { context, width ->
        titles.flatMap { title ->
            values.flatMap { value ->
                val row = ItemSettingGroupRowBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
                row.groupRowIcon.setImageResource(R.drawable.ic_tab_style)
                row.settingTitle.setText(title)
                row.groupRowValue.setText(value)
                row.groupRowValue.isVisible = true
                row.groupRowSwatch.isVisible = true
                layOut(context, row.root, width - 2 * GUTTER_DP)
                val apart = "the swatch left its value".takeUnless { beside(row.groupRowSwatch, row.groupRowValue) }
                faults(row.settingTitle, row.groupRowValue) + listOfNotNull(apart)
            }
        }
    }

    @Test
    fun anEditSheetsRowTitlesKeepTheirWordsWhole() = eachPhone { context, width ->
        val sheet = SheetAppEditBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
        val rows = sheet.root.descendants.filterIsInstance<TitleValueRow>().toList()
        rows.forEach { row ->
            row.isVisible = true
            row.children.forEach { it.isVisible = true }
            (row.children.last() as TextView).setText(R.string.option_default)
        }
        // The cards of rows only some kinds of item have.
        listOf(sheet.gestureCard, sheet.drawerCard).forEach { it.isVisible = true }
        // Reset shows with colours of its own only.
        sheet.tileColorsValue.setText(R.string.widget_look_own_color)
        sheet.shapeValue.setText(R.string.edit_shape_default)
        layOut(context, sheet.root, width)
        rows.flatMap { faults(it.getChildAt(0) as TextView, it.children.last() as TextView) }
    }

    @Test
    fun aValueThatFitsStaysBesideTheTitle() {
        instrumentation.runOnMainSync {
            val context = contextIn(instrumentation.targetContext, "en-US", 1f, DENSITIES.first())
            val sheet = SheetAppEditBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
            sheet.shapeValue.setText(R.string.edit_shape_default)
            layOut(context, sheet.root, USUAL_DP)
            val title = (sheet.shapeValue.parent as ViewGroup).getChildAt(0)
            assertEquals(title.top + title.baseline, sheet.shapeValue.top + sheet.shapeValue.baseline)
        }
    }

    // Android 13 and later break it between phrases (Widget.Nebula.TextView).
    @Test
    fun japaneseBreaksBetweenPhrases() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        instrumentation.runOnMainSync {
            val context = contextIn(instrumentation.targetContext, "ja", 1f, DENSITIES.first())
            val locks = ItemSettingLockButtonsBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
            listOf(locks.lockHome to R.string.lock_home, locks.lockDrawer to R.string.lock_drawer).forEach { (lock, text) ->
                lock.setText(text)
                lock.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    LockSign.of(lock, locked = false, relocks = true), null, null, null
                )
            }
            layOut(context, locks.root, NARROW_DP - 2 * GUTTER_DP)
            listOf(locks.lockHome, locks.lockDrawer).filter { it.lineCount > 1 }.forEach {
                val first = it.text.substring(0, it.layout.getLineEnd(0))
                assertTrue("\"${it.text}\" breaks after \"$first\"", first.endsWith("を"))
            }
        }
    }

    // The Dock page's Expandable dock and what is under it, and Let items
    // overlap with its choices: titles wrap, but only between words. The dot's
    // texts too: words that break beside the pill's number and fit without it.
    @Test
    fun theExpandableDocksRowsKeepTheirWordsWhole() = eachPhone { context, width ->
        val whole = width - 2 * GUTTER_DP
        val room = whole - NESTED_DP
        toggles.flatMap { (title, subtitle) ->
            val row = ItemSettingToggleBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
            row.settingTitle.setText(title)
            row.settingSubtitle.setText(subtitle)
            row.settingSubtitle.isVisible = true
            // The switch the others are under has all the width, and its pill.
            val head = title in listOf(R.string.dock_expandable, R.string.new_app_dot_fades, R.string.badges)
            row.settingNest.root.isVisible = head
            row.settingNestDivider.isVisible = head
            // Closed, it says how many: Rows when expanded and the four after it.
            row.settingNest.nestCount.text = context.resources.getQuantityString(R.plurals.setting_nest_options, 5, 5)
            layOut(context, row.root, if (head) whole else room)
            wordsCut(row.settingTitle, row.settingSubtitle)
        } + bars.flatMap { title ->
            val row = ItemSettingSliderBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
            row.settingTitle.setText(title)
            row.settingValue.text = "100 %"
            layOut(context, row.root, room)
            wordsCut(row.settingTitle, row.settingValue)
        } + choices.flatMap { (title, value) ->
            val row = ItemSettingGroupRowBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
            row.settingTitle.setText(title)
            row.settingSubtitle.setText(value)
            row.settingSubtitle.isVisible = true
            layOut(context, row.root, room)
            wordsCut(row.settingTitle, row.settingSubtitle)
        }
    }

    private val toggles = listOf(
        R.string.dock_expandable to R.string.dock_expandable_summary,
        R.string.dock_expandable to R.string.dock_expandable_all_rows,
        R.string.dock_expandable to R.string.dock_expandable_by_gesture,
        R.string.dock_swipe_expands to R.string.dock_swipe_expands_summary,
        R.string.dock_close_on_launch to R.string.dock_close_on_launch_summary,
        R.string.new_app_dot_fades to R.string.new_app_dot_day,
        R.string.badges to R.string.new_app_dot_summary,
        R.string.badge_pops to R.string.badge_pops_summary
    )
    private val bars = listOf(
        R.string.dock_rows, R.string.dock_expanded_rows, R.string.dock_behind_dim, R.string.dock_behind_blur,
        R.string.dock_behind_dim_full, R.string.dock_behind_blur_full,
        R.string.search_behind_dim_full, R.string.search_behind_blur_full
    )
    private val choices = listOf(
        R.string.dock_behind to R.string.folder_behind_darken_blur,
        R.string.search_behind to R.string.folder_behind_darken_blur,
        R.string.drop_overlap to R.string.drop_overlap_none,
        R.string.drop_overlap to R.string.drop_overlap_widgets,
        R.string.drop_overlap to R.string.drop_overlap_anything
    )

    private fun wordsCut(vararg texts: TextView): List<String> = texts.filter(::cut).map { "\"${it.text}\"" }

    // Beside its value a title of a language without spaces keeps to one line.
    private fun faults(title: TextView, value: TextView): List<String> {
        val torn = beside(title, value) && title.lineCount > 1 && title.text.any { it >= FIRST_CJK }
        return listOf(title, value).filter { cut(it) || it === title && torn }
            .map { "\"${it.text}\" of \"${title.text}\" and \"${value.text}\"" }
    }

    private fun beside(first: View, second: View): Boolean {
        val (one, two) = listOf(first, second).map(::spot)
        return one.right <= two.left && one.top < two.bottom && two.top < one.bottom
    }

    // Where it is in its layout.
    private fun spot(view: View): Rect {
        val root = generateSequence(view) { it.parent as? View }.last() as ViewGroup
        return Rect(0, 0, view.width, view.height).also { root.offsetDescendantRectToMyCoords(view, it) }
    }

    private fun eachPhone(faultsIn: (Context, Int) -> List<String>) {
        val found = mutableListOf<String>()
        for (language in AppLanguage.LANGUAGES) for (scale in FONT_SCALES) for (dpi in DENSITIES) {
            instrumentation.runOnMainSync {
                val context = contextIn(instrumentation.targetContext, language.tag, scale, dpi)
                for (width in WIDTHS_DP) {
                    found += faultsIn(context, width).map { "${language.tag} at $scale, $dpi dpi, $width dp: $it" }
                }
            }
        }
        assertEquals("", found.joinToString("\n"))
    }

    // Again and again, as a list does with a row that is on screen when something near it
    // changes: what fitted the first time must the next time too.
    private fun layOut(context: Context, root: View, widthDp: Int) {
        val density = context.resources.displayMetrics.density
        val width = MeasureSpec.makeMeasureSpec((widthDp * density).toInt(), MeasureSpec.EXACTLY)
        val tall = MeasureSpec.makeMeasureSpec(TALL_PX, MeasureSpec.AT_MOST)
        listOf(tall, MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED).forEach { height ->
            root.forceLayout()
            root.measure(width, height)
            root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        }
    }

    private companion object {
        const val NARROW_DP = 320
        const val USUAL_DP = 411
        const val TALL_PX = 10_000

        // What a row two levels under another gives up, or more.
        const val NESTED_DP = 32
        val WIDTHS_DP = listOf(NARROW_DP, 360)
    }
}
