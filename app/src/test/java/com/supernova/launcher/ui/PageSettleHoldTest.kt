package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageSettleHoldTest {

    private val page = 1080

    @Test
    fun aPressNeverWaitsLongerThanADrawerTabs() {
        for (left in 1..page) assertTrue(PageSettleHold.hurryMs(left, page) in 16..80)
        assertEquals(80, PageSettleHold.hurryMs(page / 2, page))
    }

    @Test
    fun aPageComingToRestHardlyHoldsATap() {
        // 48dp, from which a page used to jump the rest of the way.
        assertTrue(PageSettleHold.hurryMs(126, page) < 40)
        assertEquals(16, PageSettleHold.hurryMs(2, page))
    }

    @Test
    fun aPagerWithNoWidthStillGetsADuration() {
        assertEquals(80, PageSettleHold.hurryMs(5, 0))
    }
}
