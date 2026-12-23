package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: the packages a widget of the launcher's own must not name.
class PrivateAppsTest {

    @Test
    fun aPrivateAppsPackageIsPrivateInEveryProfile() {
        val locked = setOf("0/com.bank/com.bank.Main", "10/com.mail/com.mail.Inbox", "0/com.bank/com.bank.Pay", "odd")
        assertEquals(setOf("com.bank", "com.mail"), PrivateApps.packages(locked))
        assertEquals(emptySet<String>(), PrivateApps.packages(emptySet()))
    }
}
