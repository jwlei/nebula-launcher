package com.supernova.launcher

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.LayoutRes
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.SheetButtonRow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.ceil
import kotlin.math.roundToInt

// Nebula (#38): the buttons side by side whose texts, in every language, are to
// fit as the row is: a sheet's on one line, the lock buttons whole on two. One
// that doesn't gets a shorter text. Those still waiting for one are listed in
// assets/known_button_misfits.txt: one not in it fails the test, and so does a
// line of it that fits by now. What each has room for goes to the log (TAG).
//
// Android versions set the same text a few dp wider or narrower. The usual font
// size has to fit on them all; at the larger one, a row within NEAR_DP of
// fitting is only logged.
@RunWith(AndroidJUnit4::class)
class ButtonRoomTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    // A new place is a line here.
    private val places = listOf(
        lock("Settings, home lock", R.string.lock_home, R.id.lockHome),
        lock("Settings, home lock", R.string.unlock_home, R.id.lockHome),
        lock("Settings, drawer lock", R.string.lock_drawer, R.id.lockDrawer),
        lock("Settings, drawer lock", R.string.unlock_drawer, R.id.lockDrawer),
        edit("Edit sheet", words(R.string.save)),
        Place(
            "Card editor", R.layout.sheet_card_editor, SHEET,
            words(R.string.card_menu_remove) to R.id.cardRemove, words(R.string.cancel) to R.id.cardCancel,
            words(R.string.save) to R.id.cardSave
        ),
        Place(
            "App picker, 25 apps", R.layout.sheet_app_tray, SHEET,
            words(R.string.cancel) to R.id.appTrayCancel, picked(25) to R.id.appTraySave
        ),
        Place(
            "New folder or tab", R.layout.sheet_new_group, SHEET,
            words(R.string.cancel) to R.id.newGroupCancel, words(R.string.edit_group_apps) to R.id.newGroupCreate
        ),
        Place(
            "Pick sheet", R.layout.sheet_pick, SHEET,
            words(R.string.cancel) to R.id.pickCancel, words(R.string.save) to R.id.pickSave
        ),
        Place(
            "Pick sheet of an import", R.layout.sheet_pick, SHEET,
            words(R.string.cancel) to R.id.pickCancel, words(R.string.next) to R.id.pickSave
        ),
        Place(
            "Placed icons", R.layout.sheet_placed_icons, SHEET,
            words(R.string.reset) to R.id.placedReset, words(R.string.icon_pack_apply) to R.id.placedApply
        ),
        Place(
            "Smart folders", R.layout.sheet_smart_groups, SHEET,
            words(R.string.cancel) to R.id.smartCancel, words(R.string.icon_pack_apply) to R.id.smartConfirm
        )
    )

    @Test
    fun everyButtonsTextFitsOrIsAKnownMisfit() {
        val found = sortedMapOf<String, MutableSet<String>>()
        val near = mutableSetOf<String>()
        val known = known()
        for (language in AppLanguage.LANGUAGES) for (scale in FONT_SCALES) for (dpi in DENSITIES) {
            instrumentation.runOnMainSync {
                val context = contextIn(instrumentation.targetContext, language.tag, scale, dpi)
                for (place in places) for (width in WIDTHS_DP) {
                    val case = "${language.tag} | ${place.name} | ${place.strings}"
                    val at = "$width@$scale"
                    val misfit = misfit(context, place, width)
                    if (misfit == null) {
                        // One of the list that fits by a hair may not elsewhere.
                        val listed = scale > 1f && at in known[case].orEmpty()
                        if (listed && misfit(context, place, width - NEAR_DP) != null) near += case
                        continue
                    }
                    val hair = scale > 1f && misfit(context, place, width + NEAR_DP) == null
                    if (hair) near += case else found.getOrPut(case) { sortedSetOf() } += at
                    Log.i(TAG, "$case | $at | $dpi | $misfit${if (hair) " | near" else ""}")
                }
            }
        }
        val new = found.mapNotNull { (case, at) ->
            (at - known[case].orEmpty()).takeIf { it.isNotEmpty() }?.let { "$case | ${it.joinToString(" ")}" }
        }
        assertEquals("not known", "", new.joinToString("\n"))
        assertEquals("fits by now, take it off the list", "", (known.keys - found.keys - near).joinToString("\n"))
    }

    private fun known(): Map<String, Set<String>> =
        instrumentation.context.assets.open(KNOWN).bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .associate { it.substringBeforeLast(" | ") to it.substringAfterLast(" | ").split(" ").toSet() }

    // Null for a row that fits, else its texts, their room and what they need.
    private fun misfit(context: Context, place: Place, widthDp: Int): String? {
        val density = context.resources.displayMetrics.density
        val root = LayoutInflater.from(context).inflate(place.layout, FrameLayout(context), false)
        val buttons = place.buttons.map { (words, id) ->
            root.findViewById<TextView>(id).apply {
                text = words.text(context)
                isVisible = true
                (parent as View).isVisible = true
                if (place.kind == LOCK) {
                    setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_lock_open, 0, 0, 0)
                }
            }
        }
        // The folder sheet has no Reset.
        (buttons.first().parent as? SheetButtonRow)?.children?.forEach { it.isVisible = it in buttons }
        val width = ((widthDp - 2 * place.kind.aroundDp) * density).toInt()
        root.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((HEIGHT_DP * density).toInt(), MeasureSpec.AT_MOST)
        )
        root.layout(0, 0, width, root.measuredHeight)
        val apart = buttons.maxOf { it.top } >= buttons.minOf { it.bottom }
        if (!apart && buttons.none { cut(it) || it.lineCount > place.kind.lines }) return null
        val letters = buttons.sumOf { it.text.length }
        val room = when (place.kind) {
            SHEET -> rowsRoom(buttons, letters, density)
            else -> labelsRoom(buttons.single(), letters, density)
        }
        return "${buttons.joinToString(" + ") { it.text }} | $room"
    }

    // The buttons of a sheet's row, their sides counted in, and how many letters
    // are too many. A button has a least width too, which no shorter word helps.
    private fun rowsRoom(buttons: List<TextView>, letters: Int, density: Float): String {
        val row = buttons.first().parent as View
        val gaps = (buttons.size - 1) * row.resources.getDimensionPixelSize(R.dimen.space_sm)
        val room = row.width - row.paddingLeft - row.paddingRight - gaps
        buttons.forEach { it.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED) }
        val needed = buttons.sumOf { it.measuredWidth }
        val letter = buttons.map(::textWidth).sum() / letters
        val over = ceil((needed - room) / letter).toInt()
        val least = buttons.sumOf { it.minimumWidth.coerceAtLeast(it.minWidth) }
        val hopeless = if (least > room) ", no words fit" else ""
        return "room ${dp(room, density)}, needs ${dp(needed, density)} | $letters letters, $over too many$hopeless"
    }

    // A label on two lines, broken between words only.
    private fun labelsRoom(button: TextView, letters: Int, density: Float): String {
        val line = button.width - button.compoundPaddingLeft - button.compoundPaddingRight
        val needed = textWidth(button)
        val fit = (line * letters / needed).toInt()
        return "room 2 x ${dp(line, density)}, needs ${dp(needed.toInt(), density)}" +
            " | $letters letters, about $fit fit a line"
    }

    private fun dp(pixels: Int, density: Float) = "${(pixels / density).roundToInt()} dp"

    private fun textWidth(button: TextView) = button.paint.measureText(button.text.toString())

    // aroundDp: what the list leaves at each side of it.
    private class Kind(val lines: Int, val aroundDp: Int)

    private class Place(
        val name: String,
        @LayoutRes val layout: Int,
        val kind: Kind,
        vararg val buttons: Pair<Words, Int>
    ) {
        val strings = buttons.joinToString(" + ") { it.first.name }
    }

    private class Words(val name: String, val text: (Context) -> String)

    private fun words(id: Int) = Words(nameOf(id)) { it.getString(id) }

    private fun picked(count: Int) =
        Words(nameOf(R.string.save)) { it.getString(R.string.tray_save, it.getString(R.string.save), count) }

    private fun nameOf(id: Int) = instrumentation.targetContext.resources.getResourceEntryName(id)

    private fun lock(name: String, words: Int, button: Int) =
        Place(name, R.layout.item_setting_lock_buttons, LOCK, words(words) to button)

    private fun edit(name: String, save: Words) = Place(
        name, R.layout.sheet_app_edit, SHEET,
        words(R.string.reset) to R.id.resetButton, words(R.string.cancel) to R.id.cancelButton, save to R.id.saveButton
    )

    private companion object {
        const val TAG = "ButtonRoom"
        const val KNOWN = "known_button_misfits.txt"
        const val HEIGHT_DP = 720
        // About a letter.
        const val NEAR_DP = 8
        val WIDTHS_DP = listOf(320, 360, 411)
        val LOCK = Kind(lines = 2, aroundDp = GUTTER_DP)
        val SHEET = Kind(lines = 1, aroundDp = 0)
    }
}
