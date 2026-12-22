package com.supernova.launcher.ui

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.core.view.children
import com.supernova.launcher.R

// What a screen reader is told of a long-press menu (SupernovaPopupMenu).
internal object MenuSpeech {

    // A menu opening takes the screen reader into it, and one closed with
    // back puts it back on the item, as any menu does: the reader would
    // otherwise stay on the item behind the menu, and after back on
    // nothing (#604).
    @android.annotation.SuppressLint("AccessibilityFocus")
    fun focus(view: View) {
        view.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
    }

    // The menu's first row, where the screen reader starts.
    fun firstRow(content: ViewGroup): View? =
        if (content.isShown) content.children.firstNotNullOfOrNull(::rowIn) else null

    private fun rowIn(view: View): View? = when {
        !view.isShown -> null
        view.isClickable -> view
        else -> (view as? ViewGroup)?.children?.firstNotNullOfOrNull(::rowIn)
    }

    // What a screen reader calls the menu as it opens: the item's own name
    // with "options", as in "Chrome options".
    fun title(anchor: View): CharSequence {
        val name = nameOf(anchor)?.toString()?.trim()
        return if (name.isNullOrEmpty()) {
            anchor.context.getString(R.string.group_popup)
        } else {
            anchor.context.getString(R.string.popup_menu_title, name)
        }
    }

    private fun nameOf(view: View): CharSequence? =
        view.contentDescription?.takeIf { it.isNotBlank() }
            ?: (view as? TextView)?.text?.takeIf { it.isNotBlank() }
            ?: (view as? ViewGroup)?.children?.firstNotNullOfOrNull(::nameOf)
}

// A notification's line in the menu: its title in bold, then its text.
internal fun notificationLabel(title: String, text: String): CharSequence = SpannableStringBuilder().apply {
    if (title.isNotBlank()) {
        append(title)
        setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    if (title.isNotBlank() && text.isNotBlank()) append("  —  ")
    if (text.isNotBlank()) append(text)
}
