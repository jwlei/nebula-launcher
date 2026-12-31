package com.jwlei.nebula.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.isVisible
import com.jwlei.nebula.ui.dp

// Nebula: the drawer's preview from top to bottom (SettingsPreviewView
// .buildDrawer), with as much of it as a page's room at rest holds: the
// apps, the part the page or the row being changed is about, and what fits
// beside them (DrawerPreviewPage). With no limit, all of it.
//
// It fills that room, so that going from row to row it keeps one height, and
// what it shows stays as it is while a bar is held, however the icons grow.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class DrawerPreviewStack(context: Context) : LinearLayout(context) {

    // A page's room at rest, in px as this view counts them; null for all.
    var rest: (heightMeasureSpec: Int) -> Int? = { null }

    // Set for the whole drawer on its screen (ScreenSample): it is as tall as
    // that, between the bars there.
    var whole: ScreenSample.Window? = null

    // The parts that show whatever room they take.
    var needed: Set<DrawerPart> = emptySet()

    // How much taller the search row can still get by the sliders of its page,
    // left free while the preview is about it.
    var spare = 0

    // The views that come and go with each part, in the stack or its list.
    val parts = mutableMapOf<DrawerPart, List<View>>()

    // The list its apps stand in, under their letters.
    var list: LinearLayout? = null

    // The drawer's vertical padding goes outside the tabs, and to the list
    // without them.
    var place: () -> Unit = {}

    private var shown: Set<DrawerPart> = DrawerPart.entries.toSet()
    private var chosenFor: Pair<Int?, Set<DrawerPart>>? = null
    private var hidden = 0

    // How much taller it would be with all of it.
    var cutOff = 0
        private set

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        clipChildren = false
    }

    // The lines of apps that come after what it has room for.
    fun leaveOut(lines: List<View>) {
        if (lines.isNotEmpty()) parts[DrawerPart.MORE_APPS] = lines
    }

    fun shows(part: DrawerPart): Boolean = part in shown

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = rest(heightMeasureSpec)
        val key = room to needed
        if (key != chosenFor) {
            chosenFor = key
            choose(room, MeasureSpec.getSize(widthMeasureSpec))
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val whole = measuredHeight + hidden
        val tall = if (room == null) measuredHeight else maxOf(measuredHeight, minOf(room, whole + spare))
        setMeasuredDimension(measuredWidth, tall)
        cutOff = (whole - tall).coerceAtLeast(0)
    }

    private fun choose(room: Int?, width: Int) {
        val tall = parts.mapValues { (_, views) -> views.sumOf { heightOf(it, width) } }
        shown = if (room == null) {
            parts.keys
        } else {
            shown = emptySet()
            place()
            val padding = list?.run { paddingTop + paddingBottom } ?: 0
            val always = list?.children.orEmpty().filter { line -> parts.values.none { line in it } }
            DrawerPreviewPage.shown(tall, needed, room - spare - padding - always.sumOf { heightOf(it, width) })
        }
        parts.forEach { (part, views) -> views.forEach { it.visibility = if (part in shown) VISIBLE else GONE } }
        hidden = tall.filterKeys { it !in shown }.values.sum()
        place()
        // With no bar over them the apps would touch the card's edge.
        val bare = children.firstOrNull { it.isVisible }?.let { it === list || list?.parent === it } == true
        whole?.let { return setPadding(0, it.top, 0, it.bottom) }
        setPadding(0, if (room != null && bare) context.dp(EDGE_DP) else 0, 0, 0)
    }

    private fun heightOf(view: View, width: Int): Int {
        val inside = list?.takeIf { view.parent === it }?.run { paddingLeft + paddingRight } ?: 0
        view.measure(
            MeasureSpec.makeMeasureSpec(width - inside, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((view.layoutParams?.height ?: 0).coerceAtLeast(0), wants(view))
        )
        return view.measuredHeight
    }

    private fun wants(view: View): Int =
        if ((view.layoutParams?.height ?: 0) > 0) MeasureSpec.EXACTLY else MeasureSpec.UNSPECIFIED

    private companion object {
        const val EDGE_DP = 8
    }
}
