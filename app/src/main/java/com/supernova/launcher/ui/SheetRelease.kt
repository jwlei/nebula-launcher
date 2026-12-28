package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.ViewCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior

// Nebula: a swipe on a sheet let go with animations off. The behavior brings
// the sheet to rest on a scroller of its own, which no animation setting
// reaches, and doesn't say where it is heading: the first step it takes does,
// before that step is drawn. The sheet goes straight there instead.
//
// Only what a finger let go counts: a sheet the launcher itself sends
// somewhere settles too.
internal class SheetRelease {
    enum class End { OPEN, CLOSED }

    private var dragged = false

    fun onState(state: Int) {
        dragged = state == BottomSheetBehavior.STATE_DRAGGING ||
            (dragged && state == BottomSheetBehavior.STATE_SETTLING)
    }

    // from, to: how open the sheet was and is now (0..1). Null leaves the
    // sheet to the behavior; an end is given once for each release.
    fun end(state: Int, from: Float, to: Float, animated: Boolean): End? {
        val letGo = dragged && state == BottomSheetBehavior.STATE_SETTLING
        if (animated || !letGo || to == from) return null
        dragged = false
        return if (to < from) End.CLOSED else End.OPEN
    }
}

// The sheet settles on a scroller, which the system's animation scale doesn't
// reach: with animations off (instant) it is put where the state rests first,
// so the state lands at once. A layout pending puts it back and the behaviour
// settles after that, from a post: so it is put in place again from a post
// queued just ahead of that one.
internal fun BottomSheetBehavior<*>.settle(sheet: View, target: Int, instant: Boolean) {
    if (instant && sheet.isLaidOut) {
        placeSheet(sheet, target)
        sheet.post { if (state != target) placeSheet(sheet, target) }
    }
    state = target
}

private fun BottomSheetBehavior<*>.placeSheet(sheet: View, target: Int) {
    val parent = sheet.parent as? View ?: return
    val top = when (target) {
        BottomSheetBehavior.STATE_HIDDEN -> parent.height
        BottomSheetBehavior.STATE_COLLAPSED -> parent.height - peekHeight
        BottomSheetBehavior.STATE_EXPANDED -> expandedOffset
        else -> return
    }
    ViewCompat.offsetTopAndBottom(sheet, top - sheet.top)
}
