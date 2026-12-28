package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.ui.theme.BorderSides

// Nebula: where a border's line runs, for a surface with these corners: along
// its edge, half its own width inside, so its outer side is on the edge round
// the corners as along the sides, where the surface's blur ends and its shadow
// starts. GradientDrawable's stroke doesn't: it keeps the edge's radius that
// much further in and comes away from each round corner. Kept by what draws
// one (SideOutlineDrawable, EdgeLine), as it is laid again on every frame.
internal class BorderLine {

    // The surface's corners as it draws them, x and y for each.
    private val edge = FloatArray(RoundCorners.COUNT)

    // The line's own, about the same centres.
    val corners = FloatArray(RoundCorners.COUNT)

    // How far inside the edge the line's middle is.
    var inset = 0f
        private set

    private var line = 0f
    private var width = 0f
    private var height = 0f

    // radii, or radius for every corner without them, as set on a surface so
    // wide and high; line: the line's width.
    fun lay(radii: FloatArray?, radius: Float, line: Float, width: Float, height: Float) {
        this.line = line
        this.width = width
        this.height = height
        inset = line / 2
        RoundCorners.grow(radii, radius, 0f, edge)
        RoundCorners.fit(edge, width, height)
        RoundCorners.inside(edge, inset, corners)
    }

    // A part of the surface, from its top left corner.
    data class Cut(val left: Float, val top: Float, val right: Float, val bottom: Float)

    // The parts the line is drawn in for a border along these sides: each as
    // far in as the corners it has curve, and out to the tip of an arrow on
    // that side. None for all of them: the line is then drawn once, whole, as the
    // parts share the corners and would paint a see-through colour twice there.
    fun cuts(sides: BorderSides, arrow: PointedDrawable.Arrow? = null): List<Cut> {
        if (sides == BorderSides.ALL) return emptyList()
        fun out(edge: PointedDrawable.Edge) = arrow?.out(edge) ?: 0f
        val left = 0f - out(PointedDrawable.Edge.LEFT)
        val right = width + out(PointedDrawable.Edge.RIGHT)
        val top = 0f - out(PointedDrawable.Edge.TOP)
        val bottom = height + out(PointedDrawable.Edge.BOTTOM)
        return listOfNotNull(
            Cut(0f, top, width, deepest(RoundCorners.TL_Y, RoundCorners.TR_Y)).takeIf { sides.top },
            Cut(0f, height - deepest(RoundCorners.BR_Y, RoundCorners.BL_Y), width, bottom)
                .takeIf { sides.bottom },
            Cut(left, 0f, deepest(RoundCorners.TL_X, RoundCorners.BL_X), height).takeIf { sides.left },
            Cut(width - deepest(RoundCorners.TR_X, RoundCorners.BR_X), 0f, right, height).takeIf { sides.right }
        )
    }

    private fun deepest(one: Int, other: Int): Float = maxOf(edge[one], edge[other], line)
}
