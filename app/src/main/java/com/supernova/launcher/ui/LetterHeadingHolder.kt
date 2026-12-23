package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a letter over its apps in the drawer's list, set as the A-Z list's
// is (modes/LetterRow) and in line with the drawer's rows.
internal class LetterHeadingHolder(context: Context) : RecyclerView.ViewHolder(TextView(context)) {

    private val text = itemView as TextView

    init {
        val side = context.resources.getDimensionPixelSize(R.dimen.space_ml)
        text.setPaddingRelative(side, context.dp(TOP_DP), side, context.dp(BOTTOM_DP))
        text.isAllCaps = true
        text.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        SpokenRole.heading(text)
    }

    fun bind(heading: LetterHeading, prefs: LauncherPrefs) {
        text.text = heading.letter
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, heading.sp.toFloat())
        text.setTypeface(LabelStyler.typeface(prefs, LabelContext.DRAWER), Typeface.BOLD)
        text.setTextColor(Styles.resolve(text.context, prefs).of(SurfaceId.DRAWER).text)
    }

    private companion object {
        const val TOP_DP = 20
        const val BOTTOM_DP = 4
    }
}
