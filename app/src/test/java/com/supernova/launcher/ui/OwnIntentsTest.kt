package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the home screen takes the wallpaper capture and Add widget only
// from Nebula itself, by the secret its own intents carry (OwnIntents).
class OwnIntentsTest {

    @Test
    fun theSameSecretMatches() {
        assertTrue(OwnIntents.matches("b5c1e0f2-secret", "b5c1e0f2-secret"))
    }

    @Test
    fun anIntentWithoutTheSecretDoesNot() {
        assertFalse(OwnIntents.matches(null, "b5c1e0f2-secret"))
        assertFalse(OwnIntents.matches("", "b5c1e0f2-secret"))
    }

    @Test
    fun anotherOrAPartSecretDoesNot() {
        assertFalse(OwnIntents.matches("b5c1e0f2-secreT", "b5c1e0f2-secret"))
        assertFalse(OwnIntents.matches("b5c1e0f2", "b5c1e0f2-secret"))
    }
}
