package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.FolderPreviewStyle
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula (#13): the page of pictures a folder icon's arrangement is picked on.
class PictureChoiceTest {

    @Test
    fun aPickOnTheFoldersPageIsWhatEveryFolderIsArrangedAs() {
        val fan = LauncherPrefs(folders = FolderPrefs(folderPreviewStyle = FolderPreviewStyle.FAN))
        val first = fan.withFolders { copy(folderPrioritizeFirst = true) }
        FolderArrangement.CHOICES.forEach { pick ->
            listOf(fan, first).forEach { before ->
                val after = LauncherPreferences.applied(before, FolderIconRows.writes(pick))
                assertEquals(pick, FolderArrangement.of(after))
            }
        }
    }

    // The style is there again in a backup read by a launcher with a switch.
    @Test
    fun firstAppLargerLeavesTheStyleUnderIt() {
        val fan = LauncherPrefs(folders = FolderPrefs(folderPreviewStyle = FolderPreviewStyle.FAN))
        val after = LauncherPreferences.applied(fan, FolderIconRows.writes(FolderArrangement.FIRST_LARGER))
        assertEquals(FolderPreviewStyle.FAN, after.folders.folderPreviewStyle)
        assertEquals(true, after.folders.folderPrioritizeFirst)
    }

    @Test
    fun threeTilesAcrossOnAPhoneAndMoreOnAWiderScreen() {
        assertEquals(3, PictureTiles.columns(widthDp = 320))
        assertEquals(3, PictureTiles.columns(widthDp = 412))
        assertEquals(6, PictureTiles.columns(widthDp = 800))
    }
}
