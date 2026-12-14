package com.supernova.launcher

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

// Upstream's navy is in no surface of Nebula's: an upstream sync that brings
// one back fails here.
class NebulaPaletteTest {

    private val navy = listOf("0D1117", "1A2230", "1E2735", "263142", "161D29")

    @Test
    fun `no file still has upstream's dark surfaces`() {
        val main = listOf("src/main", "app/src/main").map(::File).first(File::isDirectory)
        val found = main.walkTopDown()
            .filter { it.extension == "kt" || it.extension == "xml" }
            .flatMap { file ->
                val text = file.readText()
                navy.filter { text.contains(it, ignoreCase = true) }.map { "${file.name}: $it" }
            }.toList()
        assertEquals(emptyList<String>(), found)
    }
}
