package com.supernova.launcher.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingColumnsTest {

    @Test
    fun `a phone turned sideways shows the preview beside the choices`() {
        assertTrue(OnboardingColumns.twoColumns(widthDp = 800, heightDp = 360))
    }

    @Test
    fun `a tablet in landscape shows the preview beside the choices`() {
        assertTrue(OnboardingColumns.twoColumns(widthDp = 1280, heightDp = 800))
    }

    @Test
    fun `a phone or tablet held upright keeps one column`() {
        assertFalse(OnboardingColumns.twoColumns(widthDp = 411, heightDp = 860))
        assertFalse(OnboardingColumns.twoColumns(widthDp = 800, heightDp = 1280))
    }

    @Test
    fun `a narrow window wider than tall keeps one column, the choices need the width`() {
        assertFalse(OnboardingColumns.twoColumns(widthDp = 500, heightDp = 300))
    }

    @Test
    fun `a phone turned sideways previews its home upright, as the home stays`() {
        assertEquals(1080 to 2340, OnboardingColumns.homeSize(width = 2340, height = 1080, wide = false))
    }

    @Test
    fun `a wide screen previews its home in the window's own shape`() {
        assertEquals(2560 to 1600, OnboardingColumns.homeSize(width = 2560, height = 1600, wide = true))
    }

    @Test
    fun `an upright phone previews the window as it is`() {
        assertEquals(1080 to 2340, OnboardingColumns.homeSize(width = 1080, height = 2340, wide = false))
    }
}
