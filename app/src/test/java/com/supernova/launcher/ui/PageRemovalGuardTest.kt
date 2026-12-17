package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageRemovalGuardTest {

    private var now = 10_000L
    private val guard = PageRemovalGuard { now }

    @Test
    fun aSecondTapBeforeThePagesChangeIsIgnored() {
        assertTrue(guard.tryStart(pageCount = 3))
        now += 50
        assertFalse(guard.tryStart(pageCount = 3))
        assertTrue(guard.busy(pageCount = 3))
    }

    @Test
    fun theNextRemovalWaitsForThePreviewsEvenOnceTheCountChanged() {
        guard.tryStart(pageCount = 3)
        now += 100
        assertTrue(guard.busy(pageCount = 2))
        now = 10_000L + PageRemovalGuard.MIN_HOLD_MS
        assertTrue(guard.tryStart(pageCount = 2))
    }

    @Test
    fun aRemovalThatChangedNothingFreesPageEditsAfterAWhile() {
        guard.tryStart(pageCount = 3)
        now += PageRemovalGuard.MAX_WAIT_MS - 1
        assertTrue(guard.busy(pageCount = 3))
        now += 1
        assertFalse(guard.busy(pageCount = 3))
    }

    @Test
    fun nothingWaitsBeforeTheFirstRemoval() {
        assertFalse(guard.busy(pageCount = 1))
    }
}
