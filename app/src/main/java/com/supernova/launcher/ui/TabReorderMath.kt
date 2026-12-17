package com.supernova.launcher.ui

// Where a held drawer tab sits and which group tab's place it takes, worked
// out from the start of the bar, so a right-to-left bar (laid out mirrored,
// the first tab on the right) moves the same way as a left-to-right one.
internal object TabReorderMath {

    // The held tab's translationX on screen, and the index it would land on.
    data class Step(val offset: Float, val target: Int)

    // lefts and rights are the group tabs' edges on screen in tab order;
    // from is the held tab's index; dx is the finger's travel on screen.
    fun step(lefts: List<Int>, rights: List<Int>, from: Int, dx: Float, rtl: Boolean): Step {
        val sign = if (rtl) -1f else 1f
        val starts = lefts.indices.map { if (rtl) -rights[it].toFloat() else lefts[it].toFloat() }
        val ends = lefts.indices.map { if (rtl) -lefts[it].toFloat() else rights[it].toFloat() }
        // Kept within the group tabs' span. The bounds take in the held tab
        // itself, so the lower one is never above the upper one.
        val travel = (dx * sign).coerceIn(starts.min() - starts[from], ends.max() - ends[from])
        // Past a tab's middle with its leading edge, the held tab takes
        // that tab's place: a wide tab passes a narrow one, too.
        var target = from
        for (i in from + 1 until starts.size) {
            if (ends[from] + travel > (starts[i] + ends[i]) / 2f) target = i
        }
        for (i in from - 1 downTo 0) {
            if (starts[from] + travel < (starts[i] + ends[i]) / 2f) target = i
        }
        return Step(travel * sign, target)
    }
}
