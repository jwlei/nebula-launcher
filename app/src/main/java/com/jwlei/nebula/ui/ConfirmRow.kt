package com.jwlei.nebula.ui

import android.content.res.ColorStateList
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.view.children

// Nebula: a menu row that acts at its second tap (SecondTap). The first turns
// it red and into `again`, with the menu left open; closing the menu forgets
// it. locked: a lock refuses it, whose padlock onClick brings up; holding that
// is the second yes.
// Not for a menu of icons alone (actionIcons), which has no words to change.
fun NebulaPopupMenu.addConfirmRow(
    label: CharSequence,
    again: CharSequence,
    @DrawableRes icon: Int,
    locked: () -> Boolean,
    onClick: () -> Unit
): View {
    val action = addRow(label, icon, onClick = onClick)
    val words = action.part<TextView>()
    // As wide as the longer of the two from the start: an open menu keeps its width.
    words?.let { it.minWidth = maxOf(it.paint.measureText("$label"), it.paint.measureText("$again")).toInt() + 1 }
    val taps = SecondTap()
    action.setOnClickListener {
        when (if (locked()) SecondTap.Answer.DO else taps.tap(SystemClock.uptimeMillis())) {
            SecondTap.Answer.ASK -> askAgain(action, words, again, SecondTap.inkBeside(textColor))
            SecondTap.Answer.TOO_SOON -> Unit
            SecondTap.Answer.DO -> {
                dismiss()
                onClick()
            }
        }
    }
    return action
}

private fun askAgain(action: View, words: TextView?, again: CharSequence, red: Int) {
    action.part<ImageView>()?.apply {
        imageTintList = ColorStateList.valueOf(red)
        alpha = 1f
    }
    words?.text = again
    words?.setTextColor(red)
    action.announceForAccessibility(again)
}

private inline fun <reified T : View> View.part(): T? =
    (this as? ViewGroup)?.children?.firstNotNullOfOrNull { it as? T }
