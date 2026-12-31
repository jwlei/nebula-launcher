package com.jwlei.nebula.ui

import com.jwlei.nebula.R
import com.jwlei.nebula.ui.settings.EnumLabels
import kotlin.test.Test
import kotlin.test.assertEquals

// What marks the drawer's selected tab, as it is stored and as it is called.
class DrawerTabStyleTest {

    // Line was a second, short line: whoever had it keeps a line.
    @Test
    fun theShortLineThatWasReadsAsTheLine() {
        assertEquals(DrawerTabStyle.CLASSIC, DrawerTabStyle.fromName("LINE"))
        assertEquals(DrawerTabStyle.CLASSIC, DrawerTabStyle.fromName("CLASSIC"))
    }

    @Test
    fun eachIsCalledWhatItLooksLike() = assertEquals(
        listOf(
            R.string.tab_mark_line_below, R.string.tab_mark_line_above, R.string.tab_style_bubble,
            R.string.tab_mark_outline, R.string.tab_mark_dot, R.string.tab_mark_text
        ),
        DrawerTabStyle.entries.map { EnumLabels.of(it) }
    )
}
