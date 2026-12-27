package com.supernova.launcher.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Which of what other apps put on a contact gets a button (#27).
class ContactAppsTest {

    private fun kind(name: String) = ContactApps.KIND + name

    @Test
    fun aCallIsToldFromAChatByItsKind() {
        listOf("com.whatsapp.voip.call", "com.whatsapp.video.call", "com.viber.voip.viber_number_call").forEach {
            assertTrue(ContactApps.isCall(kind(it)), it)
        }
        // "voip" is only where the app's name has it.
        listOf(
            "com.whatsapp.profile", "org.thoughtcrime.securesms.contact",
            "org.telegram.messenger.android.profile", "com.viber.voip.viber_number_message"
        ).forEach { assertFalse(ContactApps.isCall(kind(it)), it) }
    }

    private data class Entry(val app: String, val number: Int, val call: Boolean = false)

    private fun buttons(vararg entries: Entry) = ContactApps.buttons(entries.toList(), { it.app }, { it.call })

    @Test
    fun oneChatOfEachAppAndNoMoreThanTwo() {
        val chat = Entry("whatsapp", 1)
        val signal = Entry("signal", 1)
        assertEquals(
            listOf(chat, signal),
            buttons(Entry("whatsapp", 1, call = true), chat, Entry("whatsapp", 2), signal, Entry("telegram", 1))
        )
    }

    @Test
    fun anAppThatOnlyCallsHasNoButton() = assertEquals(emptyList(), buttons(Entry("duo", 1, call = true)))
}
