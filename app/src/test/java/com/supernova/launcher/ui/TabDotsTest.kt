package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Which drawer tabs have the dot of a new app.
class TabDotsTest {

    private val lists = mapOf(
        null to listOf("chess", "maps", "bank"), "Games" to listOf("chess"), "Travel" to listOf("maps")
    )
    private val tabs = listOf(null, "Games", "Travel")

    private fun on(vararg unopened: String) = TabDots.on(tabs, unopened.toSet()) { lists.getValue(it as String?) }

    @Test
    fun theTabThatListsANewAppHasTheDotAndAllHasNot() {
        assertEquals(setOf(1), on("chess"))
        assertEquals(setOf(1, 2), on("chess", "maps"))
    }

    @Test
    fun allHasItForAnAppNoOtherTabLists() {
        assertEquals(setOf(0), on("bank"))
        assertEquals(setOf(0, 1), on("bank", "chess"))
    }

    @Test
    fun noneHasItOnceEveryAppIsOpenedOrForOneNoTabLists() {
        assertEquals(emptySet<Int>(), on())
        assertEquals(emptySet<Int>(), on("hidden"))
    }
}
