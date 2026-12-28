package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderBehindEffect
import com.supernova.launcher.ui.FolderBehindParts
import com.supernova.launcher.ui.FolderOver
import kotlin.test.Test
import kotlin.test.assertEquals

// Whose shade and blur the Folders page's preview shows.
class PreviewFolderPlaceTest {

    private val prefs = LauncherPrefs(folderDim = 40, folderBehindBlur = 50)

    @Test
    fun itIsTheDrawersWhileItsBarsMoveAndTheHomeScreensAfterAnyOtherChange() {
        val place = PreviewFolderPlace()
        assertEquals(FolderOver.HOME, place.follow(prefs))
        val dragged = FolderBehindEffect.BLUR.set(prefs, FolderOver.DRAWER, 70)
        assertEquals(FolderOver.DRAWER, place.follow(dragged))
        // Let go: the same, stored and drawn again.
        assertEquals(FolderOver.DRAWER, place.follow(dragged))
        // The home screen's first bar to move leaves the drawer's where it was.
        assertEquals(FolderOver.HOME, place.follow(FolderBehindEffect.DARKEN.set(dragged, FolderOver.HOME, 10)))
        place.follow(dragged)
        assertEquals(FolderOver.HOME, place.follow(dragged.copy(folderBadges = !dragged.folderBadges)))
        assertEquals(FolderOver.HOME, place.follow(FolderBehindParts.NOTHING.picked(prefs)))
    }

    @Test
    fun thePageStartsOverTheHomeScreen() {
        val place = PreviewFolderPlace()
        place.follow(prefs)
        val dimmed = FolderBehindEffect.DARKEN.set(prefs, FolderOver.DRAWER, 70)
        assertEquals(FolderOver.DRAWER, place.follow(dimmed))
        place.leave()
        assertEquals(FolderOver.HOME, place.follow(dimmed))
    }
}
