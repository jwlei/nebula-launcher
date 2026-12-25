package com.supernova.launcher.ui

import com.supernova.launcher.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Nebula (Supernova #687): which dot of the page indicator is the home page's,
// how the mark gliding over it becomes the house, and what is said of it.
class HomePageDotTest {
    private val delta = 0.001f

    @Test
    fun `the home page's dot is its page's`() {
        assertEquals(0, PageIndicatorMath.homeDot(0, 1))
        assertEquals(2, PageIndicatorMath.homeDot(2, 5))
        assertEquals(4, PageIndicatorMath.homeDot(4, 5))
    }

    @Test
    fun `no dot where no page is home, or the pages are not in yet`() {
        assertNull(PageIndicatorMath.homeDot(null, 5))
        assertNull(PageIndicatorMath.homeDot(5, 5))
        assertNull(PageIndicatorMath.homeDot(-1, 5))
    }

    @Test
    fun `the current mark is the house on the home page and round a page away`() {
        assertEquals(1f, PageIndicatorMath.homeShare(2f, 2), delta)
        assertEquals(0.75f, PageIndicatorMath.homeShare(2.25f, 2), delta)
        assertEquals(0.75f, PageIndicatorMath.homeShare(1.75f, 2), delta)
        assertEquals(0f, PageIndicatorMath.homeShare(3f, 2), delta)
        assertEquals(0f, PageIndicatorMath.homeShare(0f, 2), delta)
    }

    // Looping, the pager goes from the last page on to the first: the mark
    // comes in from before the first dot, and is the house as it lands on it.
    @Test
    fun `round the loop the mark turns into the house at the end it comes in at`() {
        fun share(scroll: Float, home: Int) =
            PageIndicatorMath.homeShare(PageIndicatorMath.wrapped(scroll, 4), home)

        assertEquals(0f, share(3.25f, home = 0), delta)
        assertEquals(0.75f, share(3.75f, home = 0), delta)
        assertEquals(1f, share(4f, home = 0), delta)
        assertEquals(0.75f, share(3.25f, home = 3), delta)
        assertEquals(0f, share(3.75f, home = 3), delta)
    }

    @Test
    fun `only the home page is said to be it`() {
        assertEquals(R.string.page_desc_home, pageDescriptionRes(page = 1, home = 1))
        assertEquals(R.string.page_desc, pageDescriptionRes(page = 0, home = 1))
        // The drawer's pages and a folder's have none.
        assertEquals(R.string.page_desc, pageDescriptionRes(page = 0, home = null))
    }
}
