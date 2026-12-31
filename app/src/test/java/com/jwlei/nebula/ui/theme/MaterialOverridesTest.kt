package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A colour picked while Material You is on wins over it, and leaves the rest
// of Material You and the colours from before it alone.
class MaterialOverridesTest {

    private val red = ColorSpec(fixed = "#FF800000")
    private val white = ColorSpec(fixed = "#FFFFFFFF")
    private val before = SurfaceStyle(surface = white, text = white, alpha = 0.9f, borderWidth = 2)
    private val material = StyleConfig(
        surfaces = mapOf(SurfaceId.DOCK to before), own = setOf(SurfaceId.DOCK), material = true
    )

    private fun pick(config: StyleConfig, id: SurfaceId, change: (SurfaceStyle) -> SurfaceStyle): StyleConfig =
        MaterialOverrides.withEdited(config, id, change(MaterialOverrides.edited(config, id)))

    private fun drawn(config: StyleConfig, id: SurfaceId, night: Boolean = true): SurfaceStyle =
        MaterialSurfaces.drawn(
            config, LauncherPrefs(colors = ColorPrefs(styleConfig = config.encode())), night
        ).getValue(id)

    @Test
    fun aPickedColourWinsAndTheOthersStayMaterials() {
        val plain = drawn(material, SurfaceId.DOCK)
        val config = pick(material, SurfaceId.DOCK) { it.copy(surface = red) }

        assertEquals(plain.copy(surface = red), drawn(config, SurfaceId.DOCK))
        assertEquals(drawn(material, SurfaceId.FOLDER), drawn(config, SurfaceId.FOLDER))
    }

    @Test
    fun aBorderColourWinsToo() {
        val config = pick(material, SurfaceId.DOCK) { it.copy(borderColor = "#FF00FF00") }

        assertEquals("#FF00FF00", drawn(config, SurfaceId.DOCK).borderColor)
    }

    @Test
    fun textOnAPickedBackgroundIsReadOnThatNotOnTheMode() {
        val light = pick(material, SurfaceId.DOCK) { it.copy(surface = white) }
        val dark = pick(material, SurfaceId.DOCK) { it.copy(surface = red) }

        assertEquals(drawn(material, SurfaceId.DOCK, night = false).text, drawn(light, SurfaceId.DOCK).text)
        assertEquals(drawn(material, SurfaceId.DOCK).text, drawn(dark, SurfaceId.DOCK, night = false).text)
    }

    @Test
    fun theColoursFromBeforeAreBackOnceItIsOff() {
        val config = pick(material, SurfaceId.DOCK) { it.copy(surface = red, alpha = 0.5f) }
        val off = config.copy(material = false)

        assertEquals(before.copy(alpha = 0.5f), drawn(off, SurfaceId.DOCK))
        assertEquals(red, drawn(off.copy(material = true), SurfaceId.DOCK).surface)
    }

    @Test
    fun defaultGoesBackToMaterial() {
        val config = pick(material, SurfaceId.DOCK) { it.copy(surface = red) }
        val back = pick(config, SurfaceId.DOCK) { it.copy(surface = ColorSpec()) }

        assertTrue(MaterialOverrides.has(config, SurfaceId.DOCK, night = true))
        assertFalse(MaterialOverrides.has(back, SurfaceId.DOCK, night = true))
        assertEquals(material, back)
    }

    @Test
    fun aSurfaceFollowingItsKindKeepsItsPickUnread() {
        val config = pick(material, SurfaceId.DOCK) { it.copy(surface = red) }
        val following = config.withOwn(SurfaceId.DOCK, false)

        assertTrue(drawn(following, SurfaceId.DOCK).surface.role != null)
        assertEquals(red, drawn(following.withOwn(SurfaceId.DOCK, true), SurfaceId.DOCK).surface)
    }

    @Test
    fun searchByIndexTakesTheDrawersPickAndStartsFromIt() {
        val config = pick(material.withOwn(SurfaceId.DRAWER, true), SurfaceId.DRAWER) { it.copy(surface = red) }

        assertEquals(red, drawn(config, SurfaceId.INDEX).surface)
        assertEquals(red, drawn(config.withOwn(SurfaceId.INDEX, true), SurfaceId.INDEX).surface)
    }

    @Test
    fun aFolderIconPickedOverItWinsOverTheOneFromBefore() {
        val on = LauncherPrefs(
            folders = FolderPrefs(folderPlateColor = "#FF123456"),
            colors = ColorPrefs(styleConfig = StyleConfig(material = true).encode())
        )
        val picked = MaterialOverrides.withFolderIcon(on, "#FF800000")

        assertTrue(MaterialSurfaces.folderIconMatches(on))
        assertFalse(MaterialSurfaces.folderIconMatches(picked))
        assertEquals("#FF800000", MaterialOverrides.folderIcon(picked))
        assertEquals("#FF123456", picked.folders.folderPlateColor)
        assertEquals(on, MaterialOverrides.withFolderIcon(picked, ""))
    }

    // Any of its colours takes the icons' glass off a folder's icon.
    @Test
    fun aFolderIconsOwnColourIsTheWindowsOrItsPick() {
        assertFalse(folderIconColored(LauncherPrefs()))
        assertTrue(folderIconColored(LauncherPrefs(folders = FolderPrefs(folderMatchWindowColor = true))))
        assertTrue(folderIconColored(LauncherPrefs(folders = FolderPrefs(folderPlateColor = "#FF123456"))))
        val material = LauncherPrefs(colors = ColorPrefs(styleConfig = StyleConfig(material = true).encode()))
        assertFalse(folderIconColored(material))
        assertTrue(folderIconColored(MaterialOverrides.withFolderIcon(material, "#FF800000")))
    }

    @Test
    fun theyAreStoredAndReadBack() {
        val config = pick(material, SurfaceId.DOCK) { it.copy(surface = red) }.copy(folderIconOver = "#FF800000")

        assertEquals(config, StyleConfig.decode(config.encode()))
    }

    private fun pickKind(config: StyleConfig, group: SurfaceGroup, change: (SurfaceStyle) -> SurfaceStyle) =
        MaterialOverrides.withEditedGeneral(config, group, change(MaterialOverrides.editedGeneral(config, group)))

    // The search bars' colour and border picked together over Material You;
    // a bar with a style of its own keeps its own.
    @Test
    fun aKindsPickIsWornByEachOfItsSurfacesButOneOfItsOwn() {
        val on = StyleConfig(material = true)
        val bars = pickKind(on, SurfaceGroup.BARS) { it.copy(surface = red, borderColor = "#FF00FF00") }

        for (id in listOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR)) {
            assertEquals(red, drawn(bars, id).surface, "$id")
            assertEquals("#FF00FF00", drawn(bars, id).borderColor, "$id")
        }
        assertEquals(drawn(on, SurfaceId.DOCK), drawn(bars, SurfaceId.DOCK))
        val own = pick(bars.withOwn(SurfaceId.DRAWER_SEARCH_BAR, true), SurfaceId.DRAWER_SEARCH_BAR) {
            it.copy(surface = white)
        }
        assertEquals(white, drawn(own, SurfaceId.DRAWER_SEARCH_BAR).surface)
        assertEquals(red, drawn(own, SurfaceId.SEARCH_BAR).surface)
        // Kept apart from the colours from before, as a surface's are.
        assertEquals(bars.general, on.general)
        assertEquals(red, MaterialOverrides.editedGeneral(bars, SurfaceGroup.BARS).surface)
        assertEquals(bars, StyleConfig.decode(bars.encode()))
    }

    @Test
    fun resetColorsTakesAKindsPickToo() {
        val bars = pickKind(StyleConfig(material = true), SurfaceGroup.BARS) { it.copy(surface = red) }

        assertEquals(emptyMap(), bars.withoutColors().generalOver)
    }
}
