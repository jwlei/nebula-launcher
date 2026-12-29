package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.FeedPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFeed
import com.jwlei.nebula.data.withPrivacy
import com.jwlei.nebula.feed.CardAction
import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.feed.FeedOrder
import com.jwlei.nebula.ui.AppLock
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

// The Feed page's preview follows the cards' switches and their order.
class FeedPreviewCardsTest {

    private val mail = FeedCard(id = "mail", name = "Mail")
    private val maps = FeedCard(id = "maps", name = "Maps")
    private val noneReadyMade =
        LauncherPrefs(feed = FeedPrefs(feedShowMedia = false, feedShowCalendar = false, feedShowContacts = false))

    @Before
    fun lock() = AppLock.relock()

    private fun keys(prefs: LauncherPrefs, order: List<String>, vararg cards: FeedCard) =
        FeedPreviewCards.shown(prefs, order, cards.toList()).map { it.key }

    @Test
    fun theFirstTwoThatAreOnInTheFeedsOrder() {
        val media = noneReadyMade.withFeed { copy(feedShowMedia = true) }
        val order = listOf("maps", FeedOrder.MEDIA, "mail")
        assertEquals(listOf("maps", FeedOrder.MEDIA), keys(media, order, mail, maps))
        assertEquals(listOf(FeedOrder.MEDIA, "mail"), keys(media, order, mail, maps.copy(enabled = false)))
    }

    @Test
    fun aReadyMadeCardGoesWithItsSwitch() {
        assertEquals(
            listOf(FeedOrder.CALENDAR), keys(noneReadyMade.withFeed { copy(feedShowCalendar = true) }, emptyList())
        )
        assertEquals(emptyList<String>(), keys(noneReadyMade, emptyList()))
    }

    // As in the feed: its name can give the app away.
    @Test
    fun aCardOfPrivateAppsAloneIsLeftOut() {
        val chat = FeedCard(id = "chat", actions = listOf(CardAction("APP", "org.chat/org.chat.Main@0")))
        val locked = noneReadyMade.withPrivacy { copy(lockedApps = setOf("0/org.chat/org.chat.Main")) }
        assertEquals(listOf("mail"), keys(locked, emptyList(), chat, mail))
        assertEquals(listOf("chat", "mail"), keys(noneReadyMade, emptyList(), chat, mail))
    }
}
