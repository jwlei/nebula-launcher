package com.jwlei.nebula.ui

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Nebula: the Edit sheet's row of shapes: on every width the edge cuts a shape
// in half, so the row is seen to go on.
class SwatchPeekTest {

    private fun gap(width: Int, density: Float, count: Int = SHAPES): Int = SwatchPeek.gap(
        (width * density).toInt(), (INSET * density).toInt(), (SIZE * density).toInt(), (LEAST * density).toInt(), count
    )

    // How much of the swatch at the edge is in view, 0 to 1.
    private fun shownAtEdge(width: Int, density: Float): Float {
        val gap = gap(width, density)
        val size = (SIZE * density).toInt()
        val past = (width * density).toInt() - (INSET * density).toInt()
        return ((past % (size + gap * 2)) - gap) / size.toFloat()
    }

    @Test
    fun `half a shape shows at the edge on phones and tablets`() {
        for (density in listOf(1.5f, 2f, 2.625f, 3f, 3.5f)) for (width in 280..900) {
            val shown = shownAtEdge(width, density)
            // The gaps are whole pixels: a few are over or short, most where
            // the screen is coarse and the row long.
            assertTrue(abs(shown - 0.5f) < 0.2f, "$width dp at $density: $shown")
            assertTrue(gap(width, density) >= (LEAST * density).toInt())
        }
    }

    @Test
    fun `a row that fits keeps its gaps`() {
        assertEquals(LEAST, gap(width = 360, density = 1f, count = 3))
        assertEquals(LEAST, gap(width = 1200, density = 1f))
    }

    // Default and every IconShape, in sheet_app_edit's row.
    private companion object {
        const val SHAPES = 18
        const val INSET = 12
        const val SIZE = 52
        const val LEAST = 4
    }
}
