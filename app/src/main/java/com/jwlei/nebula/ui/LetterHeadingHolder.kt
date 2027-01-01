package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: a letter over its apps in the drawer's list, set as the A-Z list's
// is (modes/LetterRow) and in line with the drawer's rows.
internal class LetterHeadingHolder(context: Context) : RecyclerView.ViewHolder(LetterHeadingText.view(context)) {

    private val text = itemView as TextView

    init {
        text.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        SpokenRole.heading(text)
    }

    fun bind(heading: LetterHeading, prefs: LauncherPrefs) {
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, heading.sp.toFloat())
        val ink = Styles.resolve(text.context, prefs).of(SurfaceId.DRAWER).text
        val said = heading.mark?.let { text.context.getString(it.spoken) } ?: heading.letter
        LetterHeadingText.wear(text, said, prefs, ink)
    }
}

// How such a letter looks, but for its size: also in the App drawer's
// preview (settings/preview/PreviewLetters).
internal object LetterHeadingText {
    private const val TOP_DP = 20
    private const val BOTTOM_DP = 4

    fun view(context: Context): TextView = TextView(context).apply {
        isAllCaps = true
        // From where a row's icon starts (item_drawer_app_row.xml).
        val side = resources.getDimensionPixelSize(R.dimen.space_ml)
        setPaddingRelative(side, dp(TOP_DP), side, dp(BOTTOM_DP))
    }

    fun wear(text: TextView, letter: String, prefs: LauncherPrefs, ink: Int) {
        text.text = letter
        text.setTypeface(LabelStyler.typeface(prefs, LabelContext.DRAWER), Typeface.BOLD)
        text.setTextColor(ink)
    }
}
