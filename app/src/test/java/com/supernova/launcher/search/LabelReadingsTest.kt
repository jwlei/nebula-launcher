package com.supernova.launcher.search

import com.supernova.launcher.data.LaunchableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Pinyin and romaji matching, with a fixed table standing in for ICU and the
// background read run in place.
class LabelReadingsTest {

    // As ICU gives them after Latin-ASCII: tone marks gone.
    private val table = mapOf("微信" to "wei xin", "QQ音乐" to "QQ yin yue", "ライン" to "rain")

    private fun readings(calls: MutableList<String> = mutableListOf()) =
        LabelReadings(
            { label ->
                calls.add(label)
                table.getValue(label)
            },
            background = { it.run() }
        )

    @Test
    fun formsAreSpacedJoinedAndInitials() {
        assertEquals(listOf("wei xin", "weixin", "wx"), LabelReadings.forms("Wei Xin"))
        assertEquals(listOf("rain", "r"), LabelReadings.forms("rain"))
        assertEquals(emptyList<String>(), LabelReadings.forms(" - "))
    }

    @Test
    fun onlyChineseAndJapaneseNeedReading() {
        assertTrue(LabelReadings.needsReading("微信"))
        assertTrue(LabelReadings.needsReading("ライン"))
        assertFalse(LabelReadings.needsReading("Play Store"))
        assertTrue(LabelReadings.hasKana("ライン"))
        assertFalse(LabelReadings.hasKana("微信"))
    }

    @Test
    fun chineseMatchesByFullPinyinAndInitials() {
        val r = readings()
        r.prefetch(listOf("微信"))
        assertEquals(AppMatcher.TIER_PREFIX, r.match("微信", "weixin")?.tier)
        assertEquals(AppMatcher.TIER_PREFIX, r.match("微信", "wx")?.tier)
        assertEquals(AppMatcher.TIER_WORD_PREFIX, r.match("微信", "xin")?.tier)
        assertEquals(emptyList<IntRange>(), r.match("微信", "wx")?.ranges)
    }

    @Test
    fun kanaMatchesByRomaji() {
        val r = readings()
        r.prefetch(listOf("ライン"))
        assertEquals(AppMatcher.TIER_PREFIX, r.match("ライン", "rai")?.tier)
    }

    @Test
    fun aTypoInAReadingDoesNotCount() {
        val r = readings()
        r.prefetch(listOf("微信"))
        assertNull(r.match("微信", "weizin"))
    }

    @Test
    fun eachLabelIsReadOnceAndLatinOnesNever() {
        val calls = mutableListOf<String>()
        val r = readings(calls)
        r.prefetch(listOf("微信", "Play Store"))
        r.prefetch(listOf("微信", "Play Store"))
        assertEquals(listOf("微信"), calls)
    }

    @Test
    fun withoutReadingsOnlyTheLabelMatches() {
        assertNull(LabelReadings.NONE.match("微信", "wx"))
        assertEquals(AppMatcher.TIER_PREFIX, LabelReadings.NONE.match("Play Store", "pla")?.tier)
    }

    @Test
    fun appSearchFindsAChineseAppByPinyin() {
        val apps = listOf("微信", "QQ音乐", "Play Store").map { LaunchableApp("p.$it", "c", it) }
        val provider = AppSearchProvider(apps = { apps }, readings = readings())
        val found = provider.search("qqyy").map { (it as SearchResult.App).app.label }
        assertEquals(listOf("QQ音乐"), found)
    }
}
