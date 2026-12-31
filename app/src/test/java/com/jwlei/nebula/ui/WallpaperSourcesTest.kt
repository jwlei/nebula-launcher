package com.jwlei.nebula.ui

import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import com.jwlei.nebula.R
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Where the home page sits across a wallpaper that scrolls with the pages:
// the same from edit mode and from Settings, which has no pager to ask.
class WallpaperSourcesTest {

    private fun offset(mode: WallpaperScrollMode, model: LauncherModel): Float? =
        WallpaperSources.homeOffset(LauncherPrefs(home = HomePrefs(wallpaperScrollMode = mode.name)), model)

    @Test
    fun aStillWallpaperHasNoPlaceForTheHomePage() {
        assertNull(offset(WallpaperScrollMode.OFF, LauncherModel(pageCount = 3, defaultPage = 1)))
    }

    @Test
    fun theHomePageIsPlacedAmongThePages() {
        val model = LauncherModel(pageCount = 3, defaultPage = 0)

        assertEquals(0f, offset(WallpaperScrollMode.ON, model))
        assertEquals(1f, offset(WallpaperScrollMode.REVERSE, model))
        assertEquals(0.5f, offset(WallpaperScrollMode.ON, model.copy(defaultPage = 1)))
    }

    // The pager shows a page for every item, whatever pageCount says.
    @Test
    fun aPagePastThePageCountCounts() {
        val item = LauncherItem(
            id = "a", itemType = ItemType.APP, container = ContainerType.WORKSPACE, page = 2,
            packageName = "p.a", className = "c.a"
        )

        val model = LauncherModel(items = listOf(item), pageCount = 1, defaultPage = 1)

        assertEquals(0.5f, offset(WallpaperScrollMode.ON, model))
    }

    @Test
    fun aHomePageThatIsGoneIsTheLastOne() {
        assertEquals(1f, offset(WallpaperScrollMode.ON, LauncherModel(pageCount = 2, defaultPage = 7)))
    }

    @Test
    fun eachChoiceOpensItsOwnPicker() {
        val opened = mutableListOf<String>()
        val choices = WallpaperSources.choices({ opened += "apps" }, { opened += "photos" }, { opened += "files" })

        choices.forEach { (_, open) -> open() }

        assertEquals(
            listOf(R.string.wallpaper_apps, R.string.photo_from_gallery, R.string.wallpaper_from_files),
            choices.map { it.first }
        )
        assertEquals(listOf("apps", "photos", "files"), opened)
    }

    @Test
    fun aGalleryAppStandsInOnlyWhereThePhoneHasNoPhotoPicker() {
        assertTrue(WallpaperPhotoPicker.prefersGallery(Intent.ACTION_OPEN_DOCUMENT) { true })
        assertFalse(WallpaperPhotoPicker.prefersGallery(Intent.ACTION_OPEN_DOCUMENT) { false })
        assertFalse(WallpaperPhotoPicker.prefersGallery("android.provider.action.PICK_IMAGES") { true })
    }

    @Test
    fun thePhotoPickerOpensOnItsAlbums() {
        assertEquals(PickVisualMedia.DefaultTab.AlbumsTab, WallpaperPhotoPicker.ALBUMS.defaultTab)
        assertEquals(PickVisualMedia.ImageOnly, WallpaperPhotoPicker.ALBUMS.mediaType)
    }
}
