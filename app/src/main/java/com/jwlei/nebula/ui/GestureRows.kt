package com.jwlei.nebula.ui

import android.graphics.drawable.Drawable
import android.view.View
import android.widget.TextView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.GesturePick
import com.jwlei.nebula.data.IconGesture
import com.jwlei.nebula.databinding.SheetAppEditBinding

// Nebula: an Edit sheet's gesture rows, each showing what the gesture does and
// opening the host's action picker on a tap. The picks are kept here
// (GestureDraft), as the model is written asynchronously and can't be read back
// right after: an app's page stores take() after each, a folder's host does by
// itself.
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

    // Nebula: Lock home, for an icon on the home screen (SheetLock). Set before show.
    internal var lock: SheetLock? = null

    fun show(visible: Boolean) {
        val shown = if (visible) View.VISIBLE else View.GONE
        binding.gestureLabel.visibility = shown
        binding.gestureCard.visibility = shown
        IconGesture.entries.forEach { gesture ->
            val (row, _) = rowOf(gesture)
            row.visibility = shown
            row.setOnClickListener {
                lock?.ask(row) { edit(gesture) } ?: edit(gesture)
            }
        }
        render()
        if (!visible) return
        IconGesture.entries.map(::rowOf).forEach { (row, value) -> lock?.markValue(row, value) }
    }

    private fun edit(gesture: IconGesture) = onEdit(gesture) { picked, target ->
        draft[gesture] = GesturePick(target, picked)
        render()
        onPicked()
    }

    // For Reset, which clears the gestures too: with any set, it waits for the
    // lock as their rows do. from: the button.
    fun onceOpen(from: View, action: () -> Unit) {
        val asks = lock.takeIf { IconGesture.entries.any { draft[it] != GesturePick.NONE } }
        asks?.ask(from, action) ?: action()
    }

    fun take(): Map<IconGesture, GesturePick> = draft.take()

    fun held(): Map<IconGesture, GesturePick> = draft.held()

    fun restore(picks: Map<IconGesture, GesturePick>) {
        draft.restore(picks)
        render()
    }

    // The page's Reset: every gesture back to nothing.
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
            val size = TargetIcon.sizeFor(value.textSize)
            // A copy: the catalog's icon is the one the home screen and the
            // drawer show, and it shrank there with this row's (#12).
            val icon = iconOf(draft[gesture].target.takeIf { shown == null })?.ownCopy()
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
