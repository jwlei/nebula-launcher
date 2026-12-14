package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.theme.SurfaceGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What is open on the settings pages is remembered, each fold on its own.
class OpenFoldsTest {

    private val names = mapOf(1 to "theme", 2 to "panels", 3 to "windows", 4 to "border", 5 to "advanced")
    private val ids = names.entries.associate { (id, name) -> name to id }

    private fun toggle(title: Int) = SettingItem.Toggle(title, get = { false }, set = {})

    @Test
    fun aTitleThePageRepeatsIsToldApartByItsCard() {
        val panels = toggle(4)
        val windows = toggle(4)
        val advanced = SettingItem.Accordion(5)
        val page = listOf(SettingItem.Header(2), panels, SettingItem.Header(3), windows, advanced)

        val keys = FoldKey.of(1, page) { it !is SettingItem.Header }

        assertEquals(FoldKey(1, 2, 4), keys[panels])
        assertEquals(FoldKey(1, 3, 4), keys[windows])
        assertEquals(FoldKey(1, 0, 5), keys[advanced])
    }

    @Test
    fun aKindsRowTellsItsCardApartWithoutALabelOverIt() {
        fun kind(title: Int, group: SurfaceGroup) =
            SettingItem.StyleTarget(title, group.sample, onClick = {}, group = group)
        val panels = toggle(4)
        val windows = toggle(4)
        val page = listOf(kind(2, SurfaceGroup.PANELS), panels, kind(3, SurfaceGroup.WINDOWS), windows)

        val keys = FoldKey.of(1, page) { true }

        assertEquals(FoldKey(1, 2, 4), keys[panels])
        assertEquals(FoldKey(1, 3, 4), keys[windows])
    }

    @Test
    fun foldsComeBackFromIdsAndNames() {
        val open = setOf(FoldKey(1, 2, 4), FoldKey(1, 0, 5), FoldKey(0, 0, 5))

        assertEquals(open, OpenFolds.fromIds(OpenFolds.toIds(open)))
        assertEquals(open, open.map { OpenFolds.parse(OpenFolds.nameOf(it, names::get)!!, ids::get)!! }.toSet())
    }

    @Test
    fun aFoldSavedBeforeCardsWereToldApartStillOpens() {
        assertEquals(FoldKey(1, 0, 5), OpenFolds.parse("theme/advanced", ids::get))
    }

    @Test
    fun aNameTheAppNoLongerHasIsDropped() {
        assertNull(OpenFolds.parse("theme/gone", ids::get))
        assertNull(OpenFolds.parse("theme/gone/border", ids::get))
        assertNull(OpenFolds.parse("advanced", ids::get))
    }
}
