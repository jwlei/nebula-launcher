package com.supernova.launcher.ui.settings.preview

import kotlin.test.Test
import kotlin.test.assertEquals

// How much of the feed its page's preview shows: with the search bar, a card
// of 79 from 80, and one of 93 under it.
class FeedFitTest {
    private val cards = listOf(80..159, 171..264)

    private fun of(cards: List<IntRange>, most: Int) = FeedFit.of(cards, foot = 12, most, edge = 16..24, spare = 8)

    @Test
    fun allOfItShowsWhereItFits() {
        assertEquals(FeedFit(276), of(cards, most = 328))
        assertEquals(FeedFit(171), of(cards.take(1), most = 200))
    }

    @Test
    fun theTopOfTheNextCardShowsAtTheFoot() = assertEquals(FeedFit(195), of(cards, most = 200))

    @Test
    fun theSpaceAboveGoesWhereTheNextCardWouldShowTooLittle() {
        assertEquals(FeedFit(190), of(cards, most = 190))
        assertEquals(FeedFit(180, lift = 7), of(cards, most = 180))
        assertEquals(FeedFit(270, lift = 6), of(cards, most = 270))
    }

    @Test
    fun withNoRoomForAnyOfTheNextTheFirstShowsAlone() {
        assertEquals(FeedFit(171), of(cards, most = 174))
        assertEquals(FeedFit(171), of(cards, most = 104))
    }
}
