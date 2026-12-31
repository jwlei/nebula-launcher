package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.theme.ColorSpec
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.ModeColors
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.inMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// An imported folder colour is the colour the folder is drawn in, whatever
// coloured it before: the Windows and menus style, Material You, or a style
// of its own.
class FolderImportStyleTest {

    private val imported = ColorSpec(fixed = "#FF203040")
    private val window = ForeignFolderWindow(color = ForeignColor.Fixed(0xCC203040.toInt()))

    // As a phone on one of Nebula's presets: nothing has a style of its own.
    private val windows = SurfaceStyle(
        surface = ColorSpec(fixed = "#FF111111"), text = ColorSpec(fixed = "#FFEEEEEE"),
        alpha = 0.5f, borderWidth = 2, blur = 120
    )
    private val following = StyleConfig(general = mapOf(SurfaceGroup.WINDOWS to windows), own = emptySet())

    private fun prefs(config: StyleConfig) = LauncherPrefs(colors = ColorPrefs(styleConfig = config.encode()))

    private fun after(config: StyleConfig, brought: ForeignFolderWindow = window) =
        StyleConfig.decode(brought.appliedTo(prefs(config)).colors.styleConfig)

    @Test
    fun `a folder that followed Windows and menus is drawn in the imported colour`() {
        val config = after(following)
        val drawn = MaterialOverrides.worn(config, SurfaceId.FOLDER)
        assertEquals(imported, drawn.surface)
        assertEquals(0.8f, drawn.alpha!!, 0.001f)
        // The rest is as it was drawn, and the menus still follow.
        assertEquals(windows.text to windows.borderWidth, drawn.text to drawn.borderWidth)
        assertEquals(windows, MaterialOverrides.worn(config, SurfaceId.POPUP))
    }

    @Test
    fun `the folder keeps the blur it was drawn with`() {
        val before = prefs(following)
        assertEquals(120, BackdropStrength.of(before, SurfaceId.FOLDER))
        assertEquals(120, BackdropStrength.of(window.appliedTo(before), SurfaceId.FOLDER))
    }

    @Test
    fun `corners alone leave the folder following`() {
        val config = after(following, ForeignFolderWindow(cornerDp = 8))
        assertFalse(config.isOwn(SurfaceId.FOLDER))
        assertEquals(List(4) { 8f }, config.styleFor(SurfaceId.FOLDER).cornerRadii)
    }

    @Test
    fun `under Material You the colour is one picked over it`() {
        val config = after(following.copy(material = true))
        assertEquals(imported, MaterialOverrides.worn(config, SurfaceId.FOLDER).surface)
        assertTrue(MaterialOverrides.has(config, SurfaceId.FOLDER, night = false))
    }

    @Test
    fun `a style with colours by night takes it in both modes`() {
        val split = SurfaceStyle(
            surface = ColorSpec(fixed = "#FFFFFFFF"), night = ModeColors(surface = ColorSpec(fixed = "#FF000000"))
        )
        val drawn = MaterialOverrides.worn(
            after(StyleConfig(surfaces = mapOf(SurfaceId.FOLDER to split), own = setOf(SurfaceId.FOLDER))),
            SurfaceId.FOLDER
        )
        assertEquals(listOf(imported, imported), listOf(false, true).map { drawn.inMode(it).surface })
    }

    @Test
    fun `a folder drawn as another surface shows the colour in its own style`() {
        val same = following.copy(own = setOf(SurfaceId.FOLDER), sameAs = mapOf(SurfaceId.FOLDER to SurfaceId.DOCK))
        assertEquals(imported, MaterialOverrides.worn(after(same), SurfaceId.FOLDER).surface)
    }

    @Test
    fun `the folder icon's colour goes where one picked for it goes`() {
        val look = ForeignFolderLook(matchWindow = false, plate = ForeignColor.Fixed(0xFF41A446.toInt()))
        listOf(following, following.copy(material = true)).forEach {
            assertEquals("#FF41A446", MaterialOverrides.folderIcon(look.appliedTo(prefs(it))))
        }
    }
}
