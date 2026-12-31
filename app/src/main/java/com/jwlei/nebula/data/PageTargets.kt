package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding

// Nebula: Jump to page keeps the number of its page, so one made for page 3
// opened whatever became page 3 as pages were moved, put in front of it or
// taken away. This gives each one the number its page has now, and the name
// the page picker gave it with it. Pure, for tests.
// pages: how many there are to jump to; a number past them is no page's, and
// stays. moved: a page's new number. holder: what keeps the target, the same
// each time, so that an Undo knows it again (RemovedPage).
internal class PageTargets(
    private val pages: Int,
    private val pageName: (page: Int) -> String,
    private val moved: (holder: String, page: Int) -> Int
) : BoundTargets() {

    override fun followed(holder: String, bound: GestureBinding): GestureBinding {
        val page = bound.payload?.takeIf { bound.action == GestureAction.JUMP_TO_PAGE }?.toIntOrNull()
        if (page == null || page !in 0 until pages) return bound
        val to = moved(holder, page)
        // One renamed by hand keeps its name.
        val label = if (bound.label == pageName(page)) pageName(to) else bound.label
        return if (to == page) bound else bound.copy(payload = to.toString(), label = label)
    }
}
