package com.supernova.launcher.ui

import com.supernova.launcher.notification.BadgeState
import com.supernova.launcher.notification.BadgeTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BadgePopTest {

    private var now = 1000L
    private val chat = BadgeTarget("0/com.chat")
    private val mail = BadgeTarget("0/com.mail")
    private val ann = BadgeTarget("0/com.chat", "ann")

    private fun counts(vararg of: Pair<BadgeTarget, Int>) = BadgeState(
        counts = of.filter { it.first.shortcutId == null }.associate { it.first.appKey to it.second },
        shortcutCounts = of.filter { it.first.shortcutId != null }.toMap(),
        read = true
    )

    private fun clock(factor: Float = 1f) = BadgeClock(factor) { now }

    // What one app's icon, or a folder of them, does as before turns to after.
    private fun pop(before: BadgeState, after: BadgeState, vararg on: BadgeTarget) =
        BadgeMoment(before, after, clock()).of(on.toList(), after.sum(on.toList()))

    @Test
    fun aBadgeThatNewlyComesGrowsIn() {
        val pop = pop(counts(mail to 1), counts(mail to 1, chat to 1), chat)
        assertNotNull(pop)
        assertNull(pop.was)
    }

    @Test
    fun oneThatWasThereDoesNot() {
        assertNull(pop(counts(mail to 1), counts(mail to 1, chat to 1), mail))
    }

    @Test
    fun aCountThatChangesDoesNot() {
        assertNull(pop(counts(chat to 1), counts(chat to 2), chat))
        assertNull(pop(counts(chat to 3), counts(chat to 1), chat))
    }

    @Test
    fun severalComingAtOnceStandStill() {
        val after = counts(mail to 1, chat to 1)
        assertNull(pop(counts(), after, chat))
        assertNull(pop(counts(), after, mail))
    }

    @Test
    fun oneThatGoesShrinksWithTheCountItHad() {
        assertEquals(4, pop(counts(chat to 4), counts(), chat)?.was)
        // Several do too: cleared together, they go together.
        assertEquals(1, pop(counts(chat to 4, mail to 1), counts(), mail)?.was)
    }

    @Test
    fun aFoldersBadgeIsNewOnlyWithItsFirstApp() {
        assertNotNull(pop(counts(), counts(chat to 1), chat, mail))
        assertNull(pop(counts(mail to 1), counts(mail to 1, chat to 1), chat, mail))
        assertNull(pop(counts(mail to 1, chat to 1), counts(mail to 1), chat, mail))
        assertEquals(1, pop(counts(mail to 1), counts(), chat, mail)?.was)
    }

    // One chat's icon, of an app that has a badge already (#388).
    @Test
    fun aChatsBadgeIsItsOwn() {
        val before = counts(chat to 1)
        val after = counts(chat to 2, ann to 1)
        assertNotNull(pop(before, after, ann))
        assertNull(pop(before, after, chat))
    }

    @Test
    fun theClockStartsAsTheFirstIsDrawn() {
        val clock = clock()
        now += 200
        assertEquals(0f, clock.drawn())
        now += 100
        assertEquals(100f, clock.drawn())
        assertTrue(!clock.over)
        now += 140
        assertTrue(clock.over)
    }

    // A page turned to later, or a tile drawn again: the badge is at rest.
    @Test
    fun oneNotDrawnInTimeIsAtRest() {
        val moment = BadgeMoment(counts(), counts(chat to 1), clock())
        val early = assertNotNull(moment.of(listOf(chat), 1))
        now += 501
        assertTrue(!early.running)
        assertNull(moment.of(listOf(chat), 1))
        assertTrue(clock().also { now += 501 }.drawn() > BadgePopMath.COMES_MS)
    }

    @Test
    fun fastTakesHalfTheTime() {
        val clock = clock(factor = 0.5f)
        clock.drawn()
        now += 60
        assertEquals(120f, clock.drawn())
        now += 60
        assertTrue(clock.over)
    }

    @Test
    fun itGrowsUnderOneRingAndShrinksWithNone() {
        val even: (Float) -> Float = { it }
        assertEquals(BadgePopMath.Look(size = 0f), BadgePopMath.coming(0f, even))
        val half = BadgePopMath.coming(140f, even)
        assertEquals(1.7f, half.ring, 0.001f)
        assertEquals(0.35f, half.ringShade, 0.001f)
        assertEquals(1f, BadgePopMath.coming(180f, even).size)
        assertEquals(0f, BadgePopMath.coming(240f, even).ringShade)
        assertEquals(1f, BadgePopMath.coming(Float.MAX_VALUE, even).size)
        assertEquals(BadgePopMath.Look(size = 0.5f), BadgePopMath.going(60f, even))
        assertEquals(BadgePopMath.Look(size = 0f), BadgePopMath.going(Float.MAX_VALUE, even))
    }
}
