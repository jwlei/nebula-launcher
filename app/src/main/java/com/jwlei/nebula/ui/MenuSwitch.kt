package com.jwlei.nebula.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.theme.SwitchTrack

// Nebula: a switch in a ChoiceMenu over Settings, in the settings' own look. Its
// whole row turns it, and a screen reader hears the row as the switch.
internal object MenuSwitch {

    fun row(context: Context, ink: Int, label: CharSequence, on: Boolean, onTurn: () -> Unit): View {
        val switch = SwitchCompat(context).apply {
            isChecked = on
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            SwitchTrack.inSettings(this)
        }
        val words = TextView(context).apply {
            text = label
            setTextColor(ink)
            textSizeOf(R.dimen.text_body)
        }
        return Row(context, switch).apply {
            addView(words, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(switch, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = context.dp(SIDE_DP) })
            setOnClickListener {
                switch.toggle()
                onTurn()
            }
        }
    }

    private class Row(context: Context, private val switch: SwitchCompat) : LinearLayout(context) {
        init {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(HEIGHT_DP)
            val side = context.dp(SIDE_DP)
            setPadding(side, context.dp(ENDS_DP), side, context.dp(ENDS_DP))
        }

        override fun getAccessibilityClassName(): CharSequence = Switch::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.isCheckable = true
            info.isChecked = switch.isChecked
        }
    }

    private const val HEIGHT_DP = 48
    private const val SIDE_DP = 16
    private const val ENDS_DP = 6
}
