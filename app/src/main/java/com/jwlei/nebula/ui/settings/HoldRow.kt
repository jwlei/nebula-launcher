package com.jwlei.nebula.ui.settings

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat

// Nebula: a row's hold (SettingItem.hold), with its name for a screen reader.
// Set both ways, as rows are reused. onHeld is told the row first, which is
// what a menu opens under.
internal object HoldRow {

    fun bind(row: View, hold: SettingItem.Hold?, onHeld: (View) -> Unit) {
        if (hold == null) {
            row.setOnLongClickListener(null)
            row.isLongClickable = false
            ViewCompat.removeAccessibilityAction(row, AccessibilityActionCompat.ACTION_LONG_CLICK.id)
            return
        }
        row.setOnLongClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onHeld(it)
            hold.action()
            true
        }
        val label = row.context.getString(hold.label)
        ViewCompat.replaceAccessibilityAction(row, AccessibilityActionCompat.ACTION_LONG_CLICK, label, null)
    }
}
