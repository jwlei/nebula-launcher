package com.supernova.launcher.ui.settings.preview

// Nebula: how much of the feed its preview shows in the room a page has for
// it: whole cards, then the top of the next one at the foot, so it is clear
// that there is more. height: the preview's; lift: how much of the space over
// the search bar goes to make that fit.
internal data class FeedFit(val height: Int, val lift: Int = 0) {
    companion object {
        // cards: each card's top and foot. foot: the space under the last.
        // edge: the least and the most that shows of the next card. spare: the
        // most lift there is.
        fun of(cards: List<IntRange>, foot: Int, most: Int, edge: IntRange, spare: Int): FeedFit {
            val whole = cards.last().last + foot
            val next = cards.drop(1).lastOrNull { it.first + edge.first - spare <= most }
            return when {
                whole <= most -> FeedFit(whole)
                whole - spare <= most -> FeedFit(most, lift = whole - most)
                next == null -> FeedFit(cards.first().last + foot)
                else -> minOf(next.first + edge.last, most).let { shown ->
                    FeedFit(shown, lift = (next.first + edge.first - shown).coerceAtLeast(0))
                }
            }
        }
    }
}
