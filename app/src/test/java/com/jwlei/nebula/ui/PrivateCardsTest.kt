package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import com.jwlei.nebula.feed.CardAction
import com.jwlei.nebula.feed.FeedCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Nebula: a custom card doesn't show a private app or its shortcuts while
// they are locked (PrivateCards).
class PrivateCardsTest {

    private val prefs = LauncherPrefs(privacy = PrivacyPrefs(lockedApps = setOf("0/org.chat/org.chat.Main")))
    private val chat = "org.chat/org.chat.Main@0"
    private val alice = "org.chat|alice@s.chat.net@0"
    private val mail = CardAction("APP", "org.mail/org.mail.Main@0")

    @Before
    fun lock() = AppLock.relock()

    @Test
    fun aPrivateAppAndItsShortcutsAreHidden() {
        assertTrue(PrivateCards.hides(prefs, chat))
        assertTrue(PrivateCards.hides(prefs, alice))
    }

    @Test
    fun otherAppsAndOtherProfilesAreNot() {
        assertFalse(PrivateCards.hides(prefs, mail.target))
        assertFalse(PrivateCards.hides(prefs, "org.chat/org.chat.Main@10"))
        assertFalse(PrivateCards.hides(LauncherPrefs(), chat))
    }

    @Test
    fun aCardOfPrivateAppsAloneIsLeftOut() {
        val alone = FeedCard(id = "a", name = "Alice", featuredType = "SHORTCUT", featuredTarget = alice)
        val mixed = alone.copy(id = "b", actions = listOf(mail))
        assertEquals(listOf(mixed), PrivateCards.shown(prefs, listOf(alone, mixed)))
        assertEquals(listOf(alone, mixed), PrivateCards.shown(LauncherPrefs(), listOf(alone, mixed)))
    }

    @Test
    fun aWidgetCardAndAnEmptyOneStay() {
        val widget = FeedCard(
            id = "w", featuredType = "WIDGET", featuredTarget = "42", appWidgetId = 42,
            actions = listOf(CardAction("APP", chat))
        )
        val cards = listOf(widget, FeedCard(id = "e", name = "Notes"))
        assertEquals(cards, PrivateCards.shown(prefs, cards))
    }
}
