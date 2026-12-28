package com.supernova.launcher.ui

import android.graphics.Color
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewEditBarBinding
import com.supernova.launcher.modes.EditAction
import com.supernova.launcher.modes.EditBar

// Nebula: edit mode's bar of actions as the person has set it (EditBar): in
// their order, with or without the names under the icons. Without, a screen
// reader still says each name, and a hold on the button shows it. In edit
// mode and in the preview on its settings page.
internal class EditBarView(private val bar: ViewEditBarBinding) {

    val root get() = bar.root

    private val chips: Map<EditAction, TextView> = mapOf(
        EditAction.WIDGETS to bar.editChipWidgets,
        EditAction.WALLPAPERS to bar.editChipWallpapers,
        EditAction.SETTINGS to bar.editChipSettings,
        EditAction.LOCK to bar.editChipLock,
        EditAction.PAGES to bar.editChipPages
    )
    private val iconGap = bar.editChipWidgets.compoundDrawablePadding
    private var labels = true
    private var locked = false

    val all: Collection<TextView> get() = chips.values

    init {
        root.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) root.post(::fitLabels)
        }
    }

    fun chip(action: EditAction): TextView = chips.getValue(action)

    fun show(look: EditBar) {
        labels = look.labels
        arrange(look.actions.map(::chip))
        chips.forEach { (action, chip) -> name(chip, labelOf(action)) }
        root.post(::fitLabels)
    }

    // color: the accent where locked, else as the bar's other actions.
    fun showLock(locked: Boolean, color: Int = Color.WHITE) {
        this.locked = locked
        EditLockChip.show(bar.editChipLock, locked, color)
        name(bar.editChipLock, labelOf(EditAction.LOCK))
        root.post(::fitLabels)
    }

    private fun labelOf(action: EditAction): Int =
        if (action == EditAction.LOCK && locked) R.string.edit_layout_locked else action.label

    // In the bar's own order rather than drawn elsewhere, so a screen reader
    // and a keyboard go through them as they stand.
    private fun arrange(inOrder: List<TextView>) {
        if (inOrder == List(root.childCount, root::getChildAt)) return
        root.removeAllViews()
        inOrder.forEach(root::addView)
    }

    // An empty label keeps a line's height under the icon, which then stands
    // off the middle: at no text size it has none.
    private fun name(chip: TextView, label: Int) {
        val name = chip.context.getString(label)
        chip.text = if (labels) name else ""
        chip.contentDescription = name.takeUnless { labels }
        chip.tooltipText = name.takeUnless { labels }
        chip.compoundDrawablePadding = if (labels) iconGap else 0
        if (!labels) {
            chip.textSize = 0f
        } else if (chip.textSize == 0f) {
            chip.setTextSize(TypedValue.COMPLEX_UNIT_PX, chip.resources.getDimension(R.dimen.text_caption))
        }
    }

    // One size for the bar's labels: the largest, up to their own, at which each
    // stands whole on its two lines with no word broken in two ("Innstillinge-r"
    // on a narrow phone, or with a large font).
    fun fitLabels() {
        if (!labels) return
        // A little to spare: at a size that just fits, the last letter of a
        // long word still went to a line of its own.
        val room = (all.minOf { it.width - it.paddingLeft - it.paddingRight } * FILL).toInt()
        if (room <= 0) return
        val full = root.resources.getDimension(R.dimen.text_caption)
        val size = generateSequence(1f) { it - STEP }.takeWhile { it > SMALLEST_LABEL }.map { full * it }
            .firstOrNull { size -> all.all { fits(it, size, room) } } ?: (full * SMALLEST_LABEL)
        all.filter { it.textSize != size }.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, size) }
    }

    private fun fits(label: TextView, size: Float, room: Int): Boolean {
        val text = label.text
        val paint = TextPaint(label.paint).apply { textSize = size }
        return text.split(' ', '\n').all { paint.measureText(it) <= room } &&
            StaticLayout.Builder.obtain(text, 0, text.length, paint, room).build().lineCount <= label.maxLines
    }

    private companion object {
        const val SMALLEST_LABEL = 0.45f
        const val STEP = 0.02f
        const val FILL = 0.96f
    }
}
