package com.supernova.launcher.search

import kotlin.test.Test
import kotlin.test.assertEquals

class FolderSearchProviderTest {

    private fun found(query: String, vararg names: String): List<String> {
        val hits = names.map { FolderSearchProvider.Hit(itemId = it, groupId = null, label = it) }
        return FolderSearchProvider(hits = { hits }, icon = { null }).search(query)
            .map { (it as SearchResult.Folder).label }
    }

    @Test
    fun aNameIsFoundWithoutItsAccents() {
        assertEquals(listOf("Música"), found("musica", "Música", "Work"))
        assertEquals(listOf("Cafe"), found("café", "Cafe"))
    }

    @Test
    fun aNameThatBeginsWithTheQueryComesFirst() {
        assertEquals(listOf("École", "Mon école"), found("ecole", "Mon école", "École", ""))
    }
}
