package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.settings.PreviewKind
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: a Settings preview on the sample wallpaper says so; one on the
// person's own picture, or on no picture at all, does not.
class SampleLabelTest {

    @Test
    fun aPreviewOnTheSampleIsLabelled() {
        assertTrue(SampleLabel.shows(PreviewKind.HOME, pictured = true, kept = false))
        assertTrue(SampleLabel.shows(PreviewKind.THEME, pictured = true, kept = false))
    }

    @Test
    fun aPreviewOnTheOwnWallpapersPictureIsNot() {
        assertFalse(SampleLabel.shows(PreviewKind.HOME, pictured = true, kept = true))
    }

    // Before Android 11 the window's own wallpaper shows through instead.
    @Test
    fun aPhoneThatTakesNoPictureShowsNoLabel() {
        assertFalse(SampleLabel.shows(PreviewKind.HOME, pictured = false, kept = false))
    }

    @Test
    fun previewsThatDrawNoWallpaperShowNoLabel() {
        assertFalse(SampleLabel.shows(PreviewKind.DRAWER, pictured = true, kept = false))
        assertFalse(SampleLabel.shows(PreviewKind.SETTINGS, pictured = true, kept = false))
        assertFalse(SampleLabel.shows(null, pictured = true, kept = false))
    }
}
