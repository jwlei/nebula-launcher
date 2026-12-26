package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BulletSpan
import android.text.style.LeadingMarginSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetWhatsNewBinding
import com.supernova.launcher.ui.AppTraySheet
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp

// Nebula: What's new as a page: a card for each part of the release's notes
// (ReleaseNotes.page), the Highlights in the accent's wash, and the full
// changelog under them. A line's bullet hangs clear of its text, and what the
// line is about is in bold, so the page can be skimmed.
internal class WhatsNewSheet(private val context: Context, prefs: LauncherPrefs) {

    private val look = PickerLook.of(context, prefs)
    private val colors = SettingsContext.of(context, prefs)

    fun show() {
        val views = SheetWhatsNewBinding.inflate(LayoutInflater.from(colors))
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        views.whatsNewTitle.text = context.getString(R.string.about_whats_new_title, ReleaseNotes.versionOf(version))
        val page = AboutLinks.releaseNotes(context)?.let { ReleaseNotes.page(it.text) }
            ?: ReleaseNotes.page(context.getString(R.string.about_whats_new_none))
        page.parts.forEachIndexed { index, part -> views.whatsNewParts.addView(card(part, first = index == 0)) }
        views.whatsNewClosing.isVisible = page.closing != null
        views.whatsNewClosing.text = page.closing
        views.whatsNewChangelog.setOnClickListener { AboutLinks.open(context, AboutLinks.changelogUrl(context)) }

        val dialog = Sheets.open(colors)
        dialog.setContentView(views.root)
        look.sheet(dialog)
        Sheets.fullPage(dialog)
        AppTraySheet.fillBars(dialog, look)
        dialog.show()
    }

    private fun card(part: ReleaseNotes.Part, first: Boolean) = LinearLayout(colors).apply {
        orientation = LinearLayout.VERTICAL
        background = look.plate(if (first && part.name.isNotEmpty()) look.tinted else look.card, CARD_RADIUS_DP)
        setPadding(dp(CARD_SIDE_DP), dp(CARD_TOP_DP), dp(CARD_SIDE_DP), dp(CARD_TOP_DP))
        val wide = ViewGroup.LayoutParams.MATCH_PARENT
        layoutParams = LinearLayout.LayoutParams(wide, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(CARD_GAP_DP) }
        if (part.name.isNotEmpty()) addView(heading(part.name))
        part.lines.forEach { addView(line(it)) }
    }

    private fun heading(name: String) = text(name, R.dimen.text_title).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(0, 0, 0, dp(HEADING_GAP_DP))
        ViewCompat.setAccessibilityHeading(this, true)
    }

    private fun line(line: ReleaseNotes.Line): TextView {
        val text = SpannableString(line.text)
        fun span(what: Any, end: Int = text.length) = text.setSpan(what, 0, end, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
        if (line.nested) span(LeadingMarginSpan.Standard(colors.dp(NEST_DP)))
        if (line.listed) {
            val color = if (line.nested) look.muted else look.accent
            span(BulletSpan(colors.dp(BULLET_GAP_DP), color, colors.dp(BULLET_DP)))
        }
        if (line.topic > 0) span(StyleSpan(Typeface.BOLD), line.topic)
        return text(text, R.dimen.text_body).apply {
            setLineSpacing(0f, LINE_SPACING)
            val gap = dp(if (line.nested) NESTED_GAP_DP else LINE_GAP_DP)
            setPadding(0, gap, 0, gap)
        }
    }

    private fun text(text: CharSequence, size: Int) = TextView(colors).apply {
        this.text = text
        setTextColor(look.ink)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(size))
    }

    private fun dp(value: Int) = colors.dp(value)

    private companion object {
        const val CARD_RADIUS_DP = 20
        const val CARD_SIDE_DP = 20
        const val CARD_TOP_DP = 16
        const val CARD_GAP_DP = 12
        const val HEADING_GAP_DP = 4
        const val BULLET_DP = 3
        const val BULLET_GAP_DP = 12
        const val NEST_DP = 18
        const val LINE_GAP_DP = 5
        const val NESTED_GAP_DP = 2
        const val LINE_SPACING = 1.12f
    }
}
