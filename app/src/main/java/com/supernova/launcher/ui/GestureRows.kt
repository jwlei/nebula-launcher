package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import android.view.View
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.GesturePick
import com.supernova.launcher.data.IconGesture
import com.supernova.launcher.databinding.SheetAppEditBinding

// Nebula: an Edit sheet's gesture rows (swipe up, down, left, right and
// double tap), each showing what the gesture does and opening the host's
// action picker on a tap. The picks are kept here (GestureDraft): an app's
// sheet writes changes() with its Save, and a folder's, whose host stores
// each pick at once, can't read it back right after, as the model is written
// asynchronously.
class GestureRows(
    private val binding: SheetAppEditBinding,
    labelOf: (IconGesture) -> String?,
    private val onEdit: (IconGesture, onPicked: (label: String?, target: String?) -> Unit) -> Unit,
    targetOf: (IconGesture) -> String? = { null },
    // The icon of an app a gesture opens, shown before its name.
    private val iconOf: (String?) -> Drawable? = { null }
) {
    private val draft = GestureDraft { GesturePick(targetOf(it), labelOf(it)) }

    // Run after a pick, once its row shows it.
    var onPicked: () -> Unit = {}

    // What a row shows in place of its label (a swipe-to-open folder's swipe
    // up), and whether it can be picked then; checked on every render.
    var override: (IconGesture) -> String? = { null }

    fun show(visible: Boolean) {
        val shown = if (visible) View.VISIBLE else View.GONE
        // Nebula: a line between what the icon is and what it does.
        binding.gestureDivider.visibility = shown
        IconGesture.entries.forEach { gesture ->
            val (row, _) = rowOf(gesture)
            row.visibility = shown
            row.setOnClickListener {
                onEdit(gesture) { picked, target ->
                    draft[gesture] = GesturePick(target, picked)
                    render()
                    onPicked()
                }
            }
        }
        render()
    }

    fun changes(): Map<IconGesture, GesturePick> = draft.changes()

    // The sheet's Reset: every gesture back to nothing.
    fun clear() {
        draft.clear()
        render()
    }

    fun render() {
        val none = binding.root.context.getString(R.string.swipe_none)
        IconGesture.entries.forEach { gesture ->
            val (row, value) = rowOf(gesture)
            val shown = override(gesture)
            value.text = shown ?: draft[gesture].label ?: none
            val icon = iconOf(draft[gesture].target.takeIf { shown == null })
            val size = TargetIcon.sizeFor(value.textSize)
            icon?.setBounds(0, 0, size, size)
            val end = value.compoundDrawablesRelative[2]
            value.setCompoundDrawablesRelative(icon, null, end, null)
            row.isEnabled = shown == null
            row.alpha = if (shown == null) 1f else DISABLED_ALPHA
        }
    }

    private fun rowOf(gesture: IconGesture): Pair<View, TextView> = when (gesture) {
        IconGesture.UP -> binding.swipeUpRow to binding.swipeUpValue
        IconGesture.DOWN -> binding.swipeDownRow to binding.swipeDownValue
        IconGesture.LEFT -> binding.swipeLeftRow to binding.swipeLeftValue
        IconGesture.RIGHT -> binding.swipeRightRow to binding.swipeRightValue
        IconGesture.DOUBLE_TAP -> binding.doubleTapRow to binding.doubleTapValue
    }

    private companion object {
        const val DISABLED_ALPHA = 0.5f
    }
}
