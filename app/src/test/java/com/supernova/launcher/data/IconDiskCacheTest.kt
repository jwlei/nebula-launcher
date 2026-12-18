package com.supernova.launcher.data

import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class IconDiskCacheTest {

    private val folder: File = Files.createTempDirectory("icons").toFile()
    private val now = TimeUnit.DAYS.toMillis(1000)

    @After
    fun cleanUp() {
        folder.deleteRecursively()
    }

    private fun icon(name: String, daysAgo: Long): File =
        File(folder, name).apply {
            writeText(name)
            setLastModified(now - TimeUnit.DAYS.toMillis(daysAgo))
        }

    @Test
    fun anIconUnusedForAMonthGoesAndTheRestStay() {
        icon("removed-app", daysAgo = 40)
        icon("in-use", daysAgo = 2)
        icon("written-today", daysAgo = 0)

        IconDiskCache.pruneUnused(folder, now)

        assertEquals(setOf("in-use", "written-today"), folder.list()!!.toSet())
    }

    @Test
    fun aReadMarksAnIconUsedAtMostOnceADay() {
        val old = icon("old", daysAgo = 40)
        val fresh = icon("fresh", daysAgo = 0)
        val freshTime = fresh.lastModified()

        IconDiskCache.keepFresh(old, now)
        IconDiskCache.keepFresh(fresh, now + TimeUnit.HOURS.toMillis(1))

        assertEquals(now, old.lastModified())
        assertEquals(freshTime, fresh.lastModified())
        IconDiskCache.pruneUnused(folder, now)
        assertEquals(setOf("old", "fresh"), folder.list()!!.toSet())
    }
}
