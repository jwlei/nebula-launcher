package com.jwlei.nebula.onboarding

// Nebula: where things stand on HomePreviewView's home screen as last drawn,
// in its px from the top, for the marks over it (HomeBands). status and nav:
// the status bar's lower edge and the navigation bar's upper one. gridFrom:
// where the room over the grid starts. bar and dock: their upper and lower
// edges, null for none.
internal data class HomeStands(
    val width: Int,
    val status: Int,
    val nav: Int,
    val gridFrom: Int,
    val grid: Pair<Int, Int>,
    val sides: Int,
    val bar: Pair<Int, Int>?,
    val dock: Pair<Int, Int>?
)
