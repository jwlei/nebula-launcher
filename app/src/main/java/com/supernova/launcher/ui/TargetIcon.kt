package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
import com.supernova.launcher.gesture.ActionShortcut

// Nebula: the icon of the app or shortcut a stored target opens
// ("pkg/cls@serial", "pkg|id@serial"), shown beside its name wherever an
// app is assigned (an icon's swipes, the home gestures, the Home button).
// An action, a page or an intent has none.
object TargetIcon {

    fun of(viewModel: LauncherViewModel, target: String?): Drawable? = target
        ?.takeUnless { it.startsWith(ActionShortcut.PREFIX) || it.startsWith(INTENT) || INTENT_MARK in it }
        ?.let { CustomCardEditorSheet.iconForTarget(viewModel, it) }

    // [text] with [icon] before it at [sizePx], for a value set as text (a
    // Settings row's), where a compound drawable can't go.
    fun prefixed(icon: Drawable?, text: CharSequence, sizePx: Int): CharSequence {
        if (icon == null) return text
        val drawn = (icon.constantState?.newDrawable()?.mutate() ?: icon).apply { setBounds(0, 0, sizePx, sizePx) }
        return SpannableStringBuilder("  ").append(text).apply {
            setSpan(ImageSpan(drawn, ALIGN), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    // A compound drawable's size: the value's text, a little larger.
    fun sizeFor(textSizePx: Float): Int = (textSizePx * ICON_TO_TEXT).toInt()

    private val ALIGN = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        ImageSpan.ALIGN_CENTER
    } else {
        ImageSpan.ALIGN_BOTTOM
    }
    private const val INTENT = "intent:"
    private const val INTENT_MARK = "#Intent"
    private const val ICON_TO_TEXT = 1.4f
}
