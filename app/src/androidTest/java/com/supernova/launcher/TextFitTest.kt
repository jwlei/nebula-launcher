package com.supernova.launcher

import android.content.Context
import android.content.res.Configuration
import android.content.res.XmlResourceParser
import android.graphics.Color
import android.graphics.Rect
import android.text.Layout
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.appcompat.app.AppCompatDialog
import androidx.core.graphics.Insets
import androidx.core.view.descendants
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.databinding.ActivitySettingsBinding
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.databinding.ViewEditBarBinding
import com.supernova.launcher.ui.EditBarView
import com.supernova.launcher.ui.PreviewBar
import com.supernova.launcher.ui.SearchAppTab
import com.supernova.launcher.ui.SearchAppTabsView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser
import java.util.Locale
import kotlin.math.abs

// Nebula (#38): the app's texts on the narrowest usual phone, in every
// language of AppLanguage.LANGUAGES and so in one added later. Every layout is
// tried, so a new sheet is held to it as well.
@RunWith(AndroidJUnit4::class)
class TextFitTest {

    @Test
    fun everyTextIsWholeAndOnTheScreen() = eachLanguage { context ->
        layouts(context).flatMap { (name, id) ->
            val root = LayoutInflater.from(context).inflate(id, FrameLayout(context), false)
            faults(context, root).map { "$name: $it" }
        }
    }

    // The longest text the Edit sheet's Save has is set in code.
    @Test
    fun theEditSheetsButtonsFitWithChangesToSave() = eachLanguage { context ->
        val sheet = SheetAppEditBinding.inflate(LayoutInflater.from(context))
        sheet.saveButton.text = context.resources.getQuantityString(R.plurals.save_changes, CHANGES, CHANGES)
        faults(context, sheet.root)
    }

    // Its labels are sized once it is laid out, in the frame after.
    @Test
    fun theEditBarsLabelsAreWhole() {
        eachLanguage { context ->
            val bar = ViewEditBarBinding.inflate(LayoutInflater.from(context), FrameLayout(context), false)
            val view = EditBarView(bar)
            layOut(context, bar.root)
            view.fitLabels()
            faults(context, bar.root, fittedInCode = emptySet())
        }
    }

    @Test
    fun theSearchWindowsAppTabsAreWhole() = eachLanguage { context ->
        val tabs = SearchAppTabsView(context)
        tabs.bind(SearchAppTab.RECENT, emptyList(), COLUMNS, Color.BLACK, Color.BLUE, SIDE_DP, look = null)
        faults(context, tabs)
    }

    @Test
    fun theHomeScreensBarFitsWithDone() = eachLanguage { context ->
        val bar = PreviewBar(context, Color.BLUE, Color.WHITE, editing = true)
        bar.place((WIDTH_DP * context.resources.displayMetrics.density).toInt(), Insets.NONE)
        faults(context, FrameLayout(context).apply { addView(bar) })
    }

    // Side by side in halves, or with a large font one under the other, on the
    // narrowest phones too, and the first on the same line however small the two get.
    @Test
    fun theSettingsTitlesStandWholeInTheMiddleOfTheirHalves() = eachLanguage(TITLE_SCALES) { context ->
        TITLE_WIDTHS_DP.flatMap { width -> titleFaults(context, width).map { "$it at $width dp" } }
    }

    private fun titleFaults(context: Context, widthDp: Int): List<String> {
        val views = ActivitySettingsBinding.inflate(LayoutInflater.from(context))
        val alone = TextView(context, null, 0, R.style.Widget_Supernova_SettingsTitle)
        alone.text = views.tabSettings.text
        alone.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
        val cut = faults(context, views.root, widthDp = widthDp).filter { it in titlesOf(views) }
        val row = views.settingsTabs
        val first = views.tabSettings
        val second = views.tabStyle
        val sideBySide = first.top + first.baseline == second.top + second.baseline
        val apart = if (sideBySide) second.left > first.right else second.top >= first.bottom
        // Each a half of the width, or all of it.
        val middles = listOf(first, second).map { (it.left + it.right) / 2f }
        val wanted = if (sideBySide) row.width - middles[0] else row.width / 2f
        return cut + listOfNotNull(
            "the titles touch".takeUnless { apart },
            "the titles take two lines".takeIf { !sideBySide && context.resources.configuration.fontScale == 1f },
            "the titles are not in the middle".takeUnless { abs(middles[1] - wanted) <= 1 },
            "a title is wider than its place".takeIf {
                listOf(first, second).any { it.paint.measureText(it.text.toString()) > it.width }
            },
            "the first title's line moved".takeUnless { first.top + first.baseline == alone.baseline }
        )
    }

    private fun titlesOf(views: ActivitySettingsBinding) =
        listOf(views.tabSettings, views.tabStyle).map { "\"${it.text}\"" }

    // The media widget's request for access has more lines than an artist. Only
    // some of a view's methods are a widget's to call: a refused one throws.
    @Test
    fun theMediaWidgetMaySetItsLines() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val views = RemoteViews(context.packageName, R.layout.widget_media)
        views.setInt(R.id.widgetMediaArtist, "setMaxLines", 5)
        val shown = views.apply(context, FrameLayout(context))
        assertEquals(5, shown.findViewById<TextView>(R.id.widgetMediaArtist).maxLines)
    }

    // Each language at the usual font size and at a large one, on two of the
    // usual screens: sizes round differently on each.
    private fun eachLanguage(scales: List<Float> = FONT_SCALES, faultsIn: (Context) -> List<String>) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val found = mutableListOf<String>()
        for (language in AppLanguage.LANGUAGES) for (scale in scales) for (dpi in DENSITIES) {
            instrumentation.runOnMainSync {
                val context = contextIn(instrumentation.targetContext, language.tag, scale, dpi)
                found += faultsIn(context).map { "${language.tag} at $scale and $dpi dpi, $it" }
            }
        }
        assertEquals("", found.joinToString("\n"))
    }

    // An AppCompat dialog's, never shown: its inflater makes the buttons
    // Material ones, as an activity's does.
    private fun contextIn(base: Context, tag: String, scale: Float, dpi: Int): Context {
        val config = Configuration(base.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(tag))
            fontScale = scale
            densityDpi = dpi
        }
        val dialog = AppCompatDialog(base.createConfigurationContext(config), R.style.Theme_Supernova)
        dialog.create()
        return dialog.layoutInflater.context
    }

    private fun layouts(context: Context): List<Pair<String, Int>> =
        R.layout::class.java.fields.map { it.name to it.getInt(null) }
            .filter { (name, _) -> name != SAMPLE_SONG }
            .filter { (_, id) -> context.resources.getLayout(id).use(::rootTag) != "merge" }

    private fun rootTag(xml: XmlResourceParser): String {
        do { val event = xml.next() } while (event != XmlPullParser.START_TAG)
        return xml.name
    }

    private fun faults(
        context: Context,
        root: View,
        fittedInCode: Set<Int> = FITTED_IN_CODE,
        widthDp: Int = WIDTH_DP
    ): List<String> {
        val group = root as? ViewGroup ?: return emptyList()
        val texts = group.descendants.filterIsInstance<TextView>()
            .filter { it.text.isNotEmpty() && it.id !in fittedInCode }.toList()
        // Many wait hidden for their case.
        texts.forEach { show(it, root) }
        layOut(context, root, widthDp)
        return texts.filter { cut(it) || outside(it, group) }.map { "\"${it.text}\"" }
    }

    private fun layOut(context: Context, root: View, widthDp: Int = WIDTH_DP) {
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (HEIGHT_DP * density).toInt()
        root.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, width, height)
    }

    private fun show(view: View, root: View) {
        view.visibility = View.VISIBLE
        if (view !== root) (view.parent as? View)?.let { show(it, root) }
    }

    private fun cut(view: TextView): Boolean {
        val layout = view.layout ?: return true
        val room = view.height - view.compoundPaddingTop - view.compoundPaddingBottom
        val lines = 0 until layout.lineCount
        return layout.height > room || lines.any { layout.getEllipsisCount(it) > 0 || breaksWord(layout, it) }
    }

    // A line that ends inside a word; Japanese and Chinese break anywhere.
    private fun breaksWord(layout: Layout, line: Int): Boolean {
        val end = layout.getLineEnd(line)
        if (end !in 1 until layout.text.length) return false
        return listOf(layout.text[end - 1], layout.text[end]).all { it.isLetter() && it < FIRST_CJK }
    }

    private fun outside(view: View, root: ViewGroup): Boolean {
        val spot = Rect(0, 0, view.width, view.height)
        root.offsetDescendantRectToMyCoords(view, spot)
        return spot.left < 0 || spot.right > root.width
    }

    private companion object {
        const val WIDTH_DP = 360
        const val HEIGHT_DP = 720
        const val CHANGES = 25
        const val COLUMNS = 4
        const val SIDE_DP = 16
        const val FIRST_CJK = '\u2E80'
        val FONT_SCALES = listOf(1f, 1.3f)
        val TITLE_SCALES = listOf(1f, 1.3f, 2f)
        val TITLE_WIDTHS_DP = listOf(320, 360)
        val DENSITIES = listOf(420, 480)

        // The picture of the Media widget: its song is cut as a real one is.
        const val SAMPLE_SONG = "widget_media_preview"

        // Sized or wrapped by code once shown (TitleFit, EditBarView).
        val FITTED_IN_CODE = setOf(
            R.id.settingsTitle, R.id.editChipWidgets, R.id.editChipWallpapers, R.id.editChipSettings,
            R.id.editChipLock, R.id.editChipPages
        )
    }
}
