package com.jwlei.nebula.data

import com.jwlei.nebula.ui.SearchBarConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Each bar's own search behaviour folds into the one every search follows;
// how each bar looks stays as it was.
class SearchUnifyTest {

    @Test
    fun theHomeBarsWebSearchBecomesEverySearchs() {
        val config = """{"desktop":{"web":false},"drawer":{"web":true},"feed":{"web":true}}"""
        assertEquals(false, SearchUnify.carried(config, web = true)?.web)
        assertEquals(true, SearchUnify.carried("""{"desktop":{"web":true}}""", web = false)?.web)
    }

    @Test
    fun aHomeBarThatFollowedTheSearchPageKeepsItsValue() {
        assertEquals(false, SearchUnify.carried("""{"drawer":{"web":true}}""", web = false)?.web)
        assertEquals(true, SearchUnify.carried("""{"drawer":{"globalOnTap":true}}""", web = true)?.web)
    }

    @Test
    fun theLookStaysAndTheBehaviourGoes() {
        val config = """{"desktop":{"web":false,"radius":12},"drawer":{"globalOnTap":true,"placement":"BOTTOM"},""" +
            """"feed":{"web":true},"finds":{"actions":false}}"""
        val carried = SearchUnify.carried(config, web = true)!!

        val decoded = SearchBarConfig.decode(carried.config)
        assertEquals(12, decoded.desktop.radius)
        assertEquals("BOTTOM", decoded.drawer.placement)
        assertFalse(decoded.finds.actions)
        listOf("\"web\"", "globalOnTap", "\"feed\"").forEach { assertFalse(it in carried.config, it) }
        // Carried once: nothing left to carry.
        assertNull(SearchUnify.carried(carried.config, carried.web))
    }

    @Test
    fun aConfigWithOnlyBehaviourBecomesTheDefault() {
        val carried = SearchUnify.carried("""{"drawer":{"web":false},"feed":{"web":false}}""", web = true)!!
        assertEquals("", carried.config)
        assertTrue(carried.web)
    }

    @Test
    fun nothingToCarryIsLeftAlone() {
        assertNull(SearchUnify.carried("", web = true))
        assertNull(SearchUnify.carried("""{"drawer":{"placement":"BOTTOM"}}""", web = false))
        assertNull(SearchUnify.carried("not json", web = true))
        val prefs = LauncherPrefs(
            search = SearchPrefs(searchBarConfig = """{"desktop":{"radius":4}}""", searchWeb = false)
        )
        assertEquals(prefs, SearchUnify.carried(prefs))
    }

    @Test
    fun aBackupIsCarriedAsTheStoreIs() {
        val backup = LauncherPrefs(
            search = SearchPrefs(searchBarConfig = """{"desktop":{"web":false,"radius":4}}""", searchWeb = true)
        )
        val carried = SearchUnify.carried(backup)
        assertFalse(carried.search.searchWeb)
        assertEquals(4, SearchBarConfig.decode(carried.search.searchBarConfig).desktop.radius)
    }
}
