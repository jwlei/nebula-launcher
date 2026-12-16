package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// C2: the Wallpaper section's groups, and that each gradient keeps the place
// in WallpaperGradients.pairs() a stored pick names.
class WallpaperFamiliesTest {

    private val blue = 0xFF1E5AC8.toInt()
    private val red = 0xFFC83228.toInt()
    private val grey = 0xFF808080.toInt()

    @Test
    fun eachGradientSitsWithTheColoursItIsMadeOf() {
        val colors = listOf(blue, red, grey)
        val pairs = WallpaperGradients.pairs(colors)
        val families = WallpaperFamilies.of(colors) { it }

        val byColor = families.associateBy { it.color }
        // The main colour: alone, and to its opposite.
        assertEquals(listOf(blue to blue, blue to WallpaperGradients.turned(blue, 180f)),
            byColor.getValue(blue).gradients.map { pairs[it] })
        assertEquals(listOf(red to red), byColor.getValue(red).gradients.map { pairs[it] })
        // Two colours mixed: the Mixed group, last.
        val mixed = families.last()
        assertNull(mixed.color)
        assertTrue(mixed.gradients.map { pairs[it] }.all { (a, b) -> a != b })
        // Every gradient once, none lost.
        assertEquals(pairs.indices.toList(), families.flatMap { it.gradients }.sorted())
    }

    @Test
    fun groupsGoRoundTheWheelWithGreysLast() {
        val families = WallpaperFamilies.of(listOf(grey, blue, red)) { it }

        assertEquals(listOf(red, blue, grey, null), families.map { it.color })
    }

    @Test
    fun aGroupsColoursGoDarkToLight() {
        val light = 0xFF9EC0FF.toInt()
        val family = WallpaperFamilies.of(listOf(light)) { blue }.first()

        assertEquals(listOf(blue, light), family.solids)
    }

    @Test
    fun withNoColoursReadThereAreGradientsButNoSolids() {
        val families = WallpaperFamilies.of(listOf(blue), vivid = null)

        assertTrue(families.all { it.solids.isEmpty() })
        assertEquals(2, families.single().gradients.size)
    }
}
