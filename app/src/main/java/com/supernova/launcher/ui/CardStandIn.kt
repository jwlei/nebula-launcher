package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import android.widget.TextView
import com.supernova.launcher.R

// The text in a card's widget's place where the widget can't be hosted: the
// settings rendering, or an id left unbound by a restore. Nebula: with a tap
// (onTap), it says that one puts it right, as a widget's placeholder on the
// home screen does.
object CardStandIn {

    fun of(context: Context, textColor: Int, onTap: View.OnClickListener?): View = TextView(context).apply {
        val gone = context.getString(R.string.card_widget_unavailable)
        text = if (onTap != null) context.getString(R.string.widget_finish_setup, gone) else gone
        setTextColor((ALPHA shl ALPHA_SHIFT) or (textColor and RGB))
        textSizeOf(R.dimen.text_body)
        setPadding(0, context.dp(PADDING_DP), 0, context.dp(PADDING_DP))
        if (onTap != null) {
            foreground = PressScale.ripple(textColor, context.dp(CORNER_DP).toFloat())
            setOnClickListener(onTap)
        }
    }

    private const val ALPHA = 0xB3
    private const val ALPHA_SHIFT = 24
    private const val RGB = 0xFFFFFF
    private const val PADDING_DP = 14
    private const val CORNER_DP = 12
}
