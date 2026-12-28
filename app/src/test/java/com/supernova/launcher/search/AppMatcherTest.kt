package com.supernova.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The forgiving matcher behind the search window, checked against "pla":
// Play Store, Play Console, Olauncher and Pro Launcher all match, each for
// a different reason.
class AppMatcherTest {

    private fun ranges(label: String, query: String): List<IntRange>? =
        AppMatcher.match(label, query)?.ranges

    private fun tier(label: String, query: String): Int? = AppMatcher.match(label, query)?.tier

    @Test
    fun accentedNamesRankAsPrefixesAlongsideOtherMatches() {
        val labels = listOf("Càmera", "Campercontact")
        assertEquals(labels, AppMatcher.filter(labels, "cam") { it })
        assertEquals(AppMatcher.TIER_PREFIX, tier("Càmera", "ca"))
        assertEquals(AppMatcher.TIER_PREFIX, tier("Camera", "CÀM"))
    }

    @Test
    fun searchPreservesThaiAndHindiVowels() {
        assertNull(AppMatcher.match("ทนาย", "ที่นี่"))
        assertEquals(AppMatcher.TIER_PREFIX, tier("ที่นี่", "ที่"))
        assertNull(AppMatcher.match("कुल", "केले"))
        assertEquals(AppMatcher.TIER_PREFIX, tier("केले", "के"))
    }

    @Test
    fun prefixOfTheLabelIsTheBestTier() {
        assertEquals(AppMatcher.TIER_PREFIX, tier("Play Store", "pla"))
        assertEquals(listOf(0 until 3), ranges("Play Store", "pla"))
    }

    @Test
    fun prefixOfALaterWord() {
        assertEquals(AppMatcher.TIER_WORD_PREFIX, tier("Google Calendar", "cal"))
        assertEquals(listOf(7 until 10), ranges("Google Calendar", "cal"))
    }

    @Test
    fun substringInsideAWord() {
        assertEquals(AppMatcher.TIER_SUBSTRING, tier("LocalSend", "cal"))
        assertEquals(listOf(2 until 5), ranges("LocalSend", "cal"))
    }

    @Test
    fun runsAcrossWordStarts() {
        assertEquals(AppMatcher.TIER_LOOSE, tier("Pro Launcher", "pla"))
        assertEquals(listOf(0 until 1, 4 until 6), ranges("Pro Launcher", "pla"))
        // Initials, the old rule, are the one-letter case of this.
        assertEquals(listOf(0 until 1, 8 until 9), ranges("YouTube Music", "ym"))
        // A greedy first run would eat "pl" and strand the "a"; it backtracks.
        assertEquals(listOf(0 until 1, 4 until 6), ranges("Plx Launcher", "pla"))
    }

    @Test
    fun oneTypoIsForgiven() {
        assertEquals(AppMatcher.TIER_TYPO, tier("Olauncher", "pla"))
        assertEquals(listOf(0 until 3), ranges("Olauncher", "pla"))
        assertEquals(listOf(0 until 3), ranges("Calendar", "cla"))
        // One letter too many: with nothing to substitute against, the
        // extra letter is dropped.
        assertEquals(listOf(0 until 4), ranges("Maps", "mapsx"))
        // A skipped letter: the whole word the query spelled around it.
        assertEquals(listOf(0 until 6), ranges("Chrome", "chome"))
    }

    @Test
    fun typosNeedThreeLettersAndTwoAreTooMany() {
        assertNull(AppMatcher.match("Olauncher", "pl"))
        // Dropping a letter from a three-letter query would leave two.
        assertNull(AppMatcher.match("Zeta Launcher", "pla"))
        assertNull(AppMatcher.match("Olauncher", "xya"))
        assertNull(AppMatcher.match("Chrome", "xyz"))
    }

    @Test
    fun filterKeepsTyposOnlyWhenNothingMatchesBetter() {
        val labels = listOf("Calculator", "Calendar", "Olauncher")
        assertEquals(listOf("Calculator"), AppMatcher.filter(labels, "calc") { it })
        assertEquals(listOf("Olauncher"), AppMatcher.filter(listOf("Olauncher", "Chrome"), "pla") { it })
    }

    @Test
    fun caseAndWhitespaceDoNotMatter() {
        assertTrue(AppMatcher.matches("Play Store", "  PLA "))
        assertNull(AppMatcher.match("Play Store", "   "))
    }

    // Nebula: accents aside, as contact and Settings search; the bold still
    // lands on the label's own letters.
    @Test
    fun accentsDoNotMatter() {
        assertEquals(AppMatcher.TIER_PREFIX, tier("Música", "musica"))
        assertEquals(listOf(0 until 6), ranges("Música", "musica"))
        assertEquals(AppMatcher.TIER_PREFIX, tier("Cafe", "café"))
        assertEquals(listOf(3 until 6), ranges("Mi Música", "mus"))
        assertEquals(listOf("Écran"), AppMatcher.filter(listOf("Écran", "Chrome"), "ecran") { it })
        // A Korean syllable stays whole on both sides.
        assertEquals(AppMatcher.TIER_PREFIX, tier("카카오톡", "카카"))
    }

    @Test
    fun providerRanksByTierThenLaunchesThenName() {
        val apps = listOf("Olauncher", "Play Console", "Play Store", "Pro Launcher").map {
            com.supernova.launcher.data.LaunchableApp("com.$it", "com.$it.Main", it)
        }
        val store = apps[2]
        val provider = AppSearchProvider(
            apps = { apps },
            launchCounts = { mapOf(AppSearchProvider.countKey(store) to 5) }
        )
        val results = provider.search("pla").map { it as SearchResult.App }
        assertEquals(
            listOf("Play Store", "Play Console", "Olauncher", "Pro Launcher"),
            results.map { it.app.label }
        )
        assertEquals(listOf(0 until 1, 4 until 6), results.last().highlight)
    }

    @Test
    fun kanaMatchInEitherScriptAndWidth() {
        for (query in listOf("かめら", "カメラ", "ｶﾒﾗ")) {
            for (label in listOf("カメラ", "かめら", "ｶﾒﾗ")) {
                assertEquals("$query in $label", AppMatcher.TIER_PREFIX, tier(label, query))
            }
        }
        assertEquals(listOf("メッセージ"), AppMatcher.filter(listOf("カメラ", "メッセージ"), "めっせーじ") { it })
        assertEquals(listOf(0 until 6), ranges("YouTube", "ｙｏｕｔｕｂ"))
        assertNull(AppMatcher.match("カメラ", "めも"))
    }

    @Test
    fun halfWidthVoicedKanaKeepTheBoldingOnTheLabel() {
        assertEquals(listOf(0 until 5), ranges("ﾊﾞﾝｸﾞ帳", "ばんぐ"))
        assertEquals(listOf(5 until 6), ranges("ﾊﾞﾝｸﾞ帳", "帳"))
        assertEquals(listOf(3 until 6), ranges("My ﾊﾟﾝ", "パン"))
        assertEquals(listOf(0 until 2), ranges("バンク", "ﾊﾞﾝ"))
    }

    @Test
    fun kanaFindKanjiByReading() {
        val names = mapOf(
            "写真" to "しゃしん", "設定" to "せってい", "時計" to "とけい", "電話" to "でんわ", "電卓" to "でんたく",
            "連絡先" to "れんらくさき", "地図" to "ちず", "天気予報" to "てんきよほう", "乗換案内" to "のりかえあんない",
            "乗り換え案内" to "のりかえあんない", "壁紙" to "かべがみ", "万歩計" to "まんぽけい", "学校" to "がっこう",
            "楽天市場" to "らくてんいちば", "日経電子版" to "にっけいでんし", "音楽" to "おんがく", "家計簿" to "かけいぼ",
            "計算機" to "けいさんき", "三井住友銀行" to "みついすみともぎんこう", "食べログ" to "たべろぐ"
        )
        for ((name, reading) in names) {
            // Every step of typing it, in either script.
            for (length in 1..reading.length) {
                val typed = reading.take(length)
                assertEquals("$typed in $name", AppMatcher.TIER_READING, tier(name, typed))
            }
        }
        assertEquals(AppMatcher.TIER_READING, tier("写真", "ｼｬｼﾝ"))
        assertEquals(listOf("写真"), AppMatcher.filter(names.keys.toList(), "しゃしん") { it })
    }

    @Test
    fun romajiFindKanaAndKanji() {
        val names = mapOf(
            "カメラ" to "kamera", "メモ" to "memo", "ﾒﾓ" to "memo", "写真" to "shashin", "設定" to "settei",
            "メッセージ" to "messe-ji", "乗換案内" to "norikaeannai", "学校" to "gakkou", "マッチ" to "matchi",
            "信用" to "shinyou", "こんにちは" to "konnichiha", "漢字" to "kanji", "電卓" to "dentaku"
        )
        for ((name, romaji) in names) {
            // Every step of typing it: no letter on the way loses the app.
            for (length in 1..romaji.length) {
                val typed = romaji.take(length)
                assertEquals("$typed in $name", AppMatcher.TIER_READING, tier(name, typed))
            }
        }
        // The other system, and a keyboard midway through a kana.
        assertEquals(AppMatcher.TIER_READING, tier("写真", "syasin"))
        assertEquals(AppMatcher.TIER_READING, tier("写真", "しゃs"))
        assertEquals(listOf(7 until 9), ranges("Google 翻訳", "honyaku"))
        // English that isn't romaji finds no Japanese name.
        assertNull(AppMatcher.match("毎日新聞", "mail"))
        assertNull(AppMatcher.match("カメラ", "calendar"))
    }

    @Test
    fun readingsInsideALabel() {
        assertEquals(AppMatcher.TIER_READING + 1, tier("Google 翻訳", "ほんやく"))
        assertEquals(listOf(7 until 9), ranges("Google 翻訳", "ほんやく"))
        assertEquals(AppMatcher.TIER_READING + 2, tier("天気予報", "よほう"))
        assertEquals(listOf(2 until 4), ranges("ﾊﾟ写真", "しゃしん"))
        assertNull(AppMatcher.match("天気予報", "よ"))
        assertNull(AppMatcher.match("写真", "でんわ"))
    }

    @Test
    fun readingsNeverCompleteOrOutrankWrittenMatches() {
        val apps = listOf("写真", "Shashin", "My Shashin").map {
            com.supernova.launcher.data.LaunchableApp(it, "Main", it)
        }
        val results = AppSearchProvider({ apps }, { mapOf(AppSearchProvider.countKey(apps.first()) to 99) })
            .search("shashin").filterIsInstance<SearchResult.App>()
        assertEquals(listOf("Shashin", "My Shashin", "写真"), results.map { it.app.label })
        assertFalse(AccentFold.goesOn("写真", "shashin"))
        assertEquals(AppMatcher.TIER_APPROXIMATE, tier("メッセージ", "messeji"))
        assertEquals(listOf(3..4), ranges("Ca\u0300写真", "shashin"))
        assertNull(AppMatcher.match("写真", "sha".repeat(1000)))
    }
}
