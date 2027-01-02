package com.jwlei.nebula.ui.settings

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BulletSpan
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.SheetWhatsNewBinding
import com.jwlei.nebula.ui.AppTraySheet
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.SettingsContext
import com.jwlei.nebula.ui.Sheets
import com.jwlei.nebula.ui.dp

// Nebula: What's new as a page: a card for each part of the release's notes
// (ReleaseNotes.page), the first in the accent's wash, and the full changelog
// under them. A line has a bullet, clear of its text. The places inside a
// test build's two cards are small headings.
internal class WhatsNewSheet(private val context: Context, prefs: LauncherPrefs) {

    private val look = PickerLook.of(context, prefs)
    private val colors = SettingsContext.of(context, prefs)

    fun show() {
        val views = SheetWhatsNewBinding.inflate(LayoutInflater.from(colors))
        val release = AboutLinks.releaseNotes(context)
        views.whatsNewTitle.text = AboutLinks.whatsNewTitle(context, release)
        val page = release?.let { ReleaseNotes.page(it.text) }
            ?: ReleaseNotes.page(context.getString(R.string.about_whats_new_none))
        page.parts.forEachIndexed { index, part -> views.whatsNewParts.addView(card(part, first = index == 0)) }
        views.whatsNewClosing.isVisible = page.closing != null
        views.whatsNewClosing.text = page.closing
        val changelog = AboutLinks.changelogUrl(context, release)
        views.whatsNewChangelog.isVisible = changelog != null
        views.whatsNewChangelog.setOnClickListener { changelog?.let { AboutLinks.open(context, it) } }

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
        part.lines.forEach { addView(if (it.heading) place(it.text) else line(it)) }
    }

    private fun heading(name: String) = text(name, R.dimen.text_title).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(0, 0, 0, dp(HEADING_GAP_DP))
        ViewCompat.setAccessibilityHeading(this, true)
    }

    private fun place(name: String) = text(name, R.dimen.text_body).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(0, dp(PLACE_GAP_DP), 0, 0)
        ViewCompat.setAccessibilityHeading(this, true)
    }

    private fun line(line: ReleaseNotes.Line): TextView {
        val text = SpannableString(line.text)
        if (line.listed) {
            val bullet = BulletSpan(colors.dp(BULLET_GAP_DP), look.accent, colors.dp(BULLET_DP))
            text.setSpan(bullet, 0, text.length, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
        }
        return text(text, R.dimen.text_body).apply {
            setLineSpacing(0f, LINE_SPACING)
            setPadding(0, dp(LINE_GAP_DP), 0, dp(LINE_GAP_DP))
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
        const val LINE_GAP_DP = 5
        const val PLACE_GAP_DP = 8
        const val LINE_SPACING = 1.12f
    }
}
