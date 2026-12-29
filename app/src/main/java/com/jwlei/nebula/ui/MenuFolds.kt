package com.jwlei.nebula.ui

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.jwlei.nebula.R

// Nebula: the long-press menu's rows that open others under them, by a chevron
// at their end or as an icon (wireIcon), and close them again. opensUp: the
// menu stands over what it was opened on, so it grows upwards. menu: what the
// rows scroll in. onChanged: the menu's height is another.
internal class MenuFolds(
    private val tint: Int,
    private val speed: Float,
    private val menu: MenuScroller,
    private val opensUp: () -> Boolean,
    private val onChanged: () -> Unit
) {
    // A fold just opened or closed. last: the last of its rows that show, the
    // head itself once closed. from: how far down the menu stood before it opened.
    class Turned(val head: View, val last: View, val from: Int)

    private val chevrons = mutableListOf<ImageView>()

    // head opens inner, which start closed and set in under it. onOpen: before
    // they show, each time.
    fun wire(head: LinearLayout, inner: List<View>, onOpen: () -> Unit = {}) {
        val chevron = addChevron(head)
        turnBy(head, inner, onOpen) { open ->
            chevron.animate().rotation(turn(open)).setDuration((TURN_MS * speed).toLong()).setInterpolator(Motion.OUT)
        }
    }

    // The same by an icon among the menu's icons, which has no room for a
    // chevron: it stands on a round plate while its rows show.
    fun wireIcon(head: View, inner: List<View>, plate: Int) = turnBy(head, inner) { open ->
        head.background = if (open) {
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(plate)
            }
        } else {
            null
        }
    }

    // mark: draws on the head whether its rows show.
    private fun turnBy(head: View, inner: List<View>, onOpen: () -> Unit = {}, mark: (Boolean) -> Unit) {
        inner.forEach {
            it.visibility = View.GONE
            it.setPaddingRelative(
                it.paddingStart + it.context.dp(INDENT_DP), it.paddingTop, it.paddingEnd, it.paddingBottom
            )
        }
        SpokenRole.folds(head, expanded = false)
        var from = 0
        head.setOnClickListener {
            val open = inner.first().visibility != View.VISIBLE
            if (open) {
                from = menu.scrollY
                onOpen()
            }
            inner.forEach { it.visibility = if (open) View.VISIBLE else View.GONE }
            SpokenRole.folds(head, open)
            mark(open)
            menu.folds.turned = Turned(head, if (open) inner.last() else head, from)
            onChanged()
        }
    }

    // Once the menu knows which way it opens.
    fun point() = chevrons.forEach { it.rotation = turn(open = false) }

    // It points the way the card grows: up for a menu over its icon.
    private fun turn(open: Boolean): Float = if (open != opensUp()) HALF_TURN else 0f

    private fun addChevron(head: LinearLayout): ImageView {
        val chevron = ImageView(head.context).apply {
            setImageResource(R.drawable.ic_chevron_down)
            imageTintList = ColorStateList.valueOf(tint)
        }
        // The label takes the room left, not a spacer: a bare View measured
        // "at most" claims all of it, and stretched the menu to the screen.
        head.getChildAt(1).layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        head.addView(
            chevron,
            LinearLayout.LayoutParams(head.context.dp(CHEVRON_DP), head.context.dp(CHEVRON_DP)).apply {
                marginStart = head.context.dp(CHEVRON_GAP_DP)
            }
        )
        chevrons += chevron
        return chevron
    }

    private companion object {
        const val CHEVRON_DP = 18
        const val CHEVRON_GAP_DP = 12
        const val INDENT_DP = 16
        const val TURN_MS = Motion.SHORT_MS
        const val HALF_TURN = 180f
    }
}
