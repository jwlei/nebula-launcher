package com.supernova.launcher.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OwnFontTest {

    @Test
    fun offeredOnlyOnceThereIsAFile() {
        assertFalse(LabelFont.OWN in OwnFont.offered(isSet = false))
        assertEquals(LabelFont.entries, OwnFont.offered(isSet = true))
    }

    @Test
    fun copiedWholeUpToTheLimit() {
        val bytes = ByteArray(20_000) { it.toByte() }
        val file = File.createTempFile("font", null)
        try {
            assertTrue(OwnFont.copy(bytes.inputStream(), file, limit = 20_000))
            assertContentEquals(bytes, file.readBytes())
            assertFalse(OwnFont.copy(bytes.inputStream(), file, limit = 19_999))
        } finally {
            file.delete()
        }
    }
}
