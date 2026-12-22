package com.supernova.launcher.gesture

import org.junit.Assert.assertEquals
import org.junit.Test

class GestureBindingCodecTest {

    private fun roundTrip(binding: GestureBinding): GestureBinding? =
        GestureDefaults.decode(setOf(GestureDefaults.encode(Gesture.DOUBLE_TAP, binding)))[Gesture.DOUBLE_TAP]

    // Nebula: with nothing set. Pinch out does nothing.
    @Test
    fun pinchInOpensThePreviewsByDefault() {
        val bindings = GestureDefaults.decode(setOf("DOUBLE_TAP:LOCK_SCREEN"))
        assertEquals(GestureAction.DESKTOP_PREVIEWS, bindings[Gesture.PINCH_IN]?.action)
        assertEquals(GestureAction.NONE, bindings[Gesture.PINCH_OUT]?.action)
    }

    @Test
    fun whatWasSetForPinchInHoldsNothingIncluded() {
        for (action in listOf(GestureAction.NONE, GestureAction.OPEN_SEARCH)) {
            val stored = setOf(GestureDefaults.encode(Gesture.PINCH_IN, GestureBinding(action)))
            assertEquals(action, GestureDefaults.decode(stored)[Gesture.PINCH_IN]?.action)
        }
    }

    // Nebula: bound to a swipe it takes over from the drawer's own pull, which
    // would have the finger first; nothing is bound to it by default.
    @Test
    fun openDrawerByLetterKeepsTheDrawerPullAway() {
        val stored = setOf(GestureDefaults.encode(Gesture.SWIPE_UP, GestureBinding(GestureAction.DRAWER_LETTERS)))
        assertEquals(GestureAction.DRAWER_LETTERS, GestureDefaults.decode(stored)[Gesture.SWIPE_UP]?.action)
        assertEquals(false, GestureDefaults.swipeUpOpensDrawer(stored))
        assertEquals(true, GestureDefaults.swipeUpOpensDrawer(emptySet()))
        assert(GestureDefaults.bindings.values.none { it.action == GestureAction.DRAWER_LETTERS })
    }

    // An app's shortcut screen hands back an intent, and its URI is full of
    // ':'s - the field separator - which used to cut it short.
    @Test
    fun intentUriPayloadSurvives() {
        val binding = GestureBinding(
            GestureAction.LAUNCH_INTENT,
            payload = "intent:tel:5551234#Intent;action=android.intent.action.CALL;end",
            label = "Call: Mom"
        )
        assertEquals(binding, roundTrip(binding))
    }

    @Test
    fun percentSignsSurvive() {
        val binding = GestureBinding(GestureAction.LAUNCH_APP, payload = "com.a/com.a.Main@0", label = "100% %3A app")
        assertEquals(binding, roundTrip(binding))
    }

    // Written before payloads were escaped: a label with ':' in it (every
    // "App: Shortcut" label) was already fine, as the label is the last field.
    @Test
    fun entriesWrittenBeforeEscapingStillDecode() {
        val stored = "DOUBLE_TAP:LAUNCH_SHORTCUT:com.a|chat@s.whatsapp.net@0:Chrome: New tab"
        val decoded = GestureDefaults.decode(setOf(stored))
        assertEquals(
            GestureBinding(GestureAction.LAUNCH_SHORTCUT, "com.a|chat@s.whatsapp.net@0", "Chrome: New tab"),
            decoded[Gesture.DOUBLE_TAP]
        )
    }

    // Nothing to escape: written exactly as before, so older builds read it.
    @Test
    fun plainFieldsAreWrittenAsTheyAre() {
        val binding = GestureBinding(GestureAction.LAUNCH_APP, payload = "com.a/com.a.Main@0", label = "Calculator")
        val encoded = GestureDefaults.encode(Gesture.DOUBLE_TAP, binding)
        assertEquals("DOUBLE_TAP:LAUNCH_APP:com.a/com.a.Main@0:Calculator", encoded)
    }

    // An entry from before escaping keeps a literal "%3A" (a URL-encoded
    // shortcut id) as it was.
    @Test
    fun oldEntriesAreNotUnescaped() {
        val decoded = GestureDefaults.decode(setOf("DOUBLE_TAP:LAUNCH_SHORTCUT:com.a|id%3Ax@0:Maps"))
        assertEquals("com.a|id%3Ax@0", decoded[Gesture.DOUBLE_TAP]?.payload)
    }

    @Test
    fun aValueThatStartsWithTheMarkerSurvives() {
        val binding = GestureBinding(GestureAction.LAUNCH_APP, payload = "com.a/com.a.Main@0", label = "~tilde app")
        assertEquals(binding, roundTrip(binding))
    }

    // The Home button's action is a binding with no gesture before it (#394).
    @Test
    fun theHomeButtonOpensTheAppItWasGiven() {
        val app = GestureBinding(GestureAction.LAUNCH_APP, payload = "com.a/com.a.Main@10", label = "Work: 100%")
        assertEquals(app, HomeButtonAction.effective(GestureDefaults.encodeBinding(app)))
        val intent = GestureBinding(GestureAction.LAUNCH_INTENT, payload = "intent:tel:555#Intent;end", label = "Mom")
        assertEquals(intent, HomeButtonAction.effective(GestureDefaults.encodeBinding(intent)))
    }

    // Stores from before it could: an action's name alone. The old search
    // switch is carried in as the store opens (RetiredPrefsTest).
    @Test
    fun theHomeButtonsOldValuesStillRead() {
        assertEquals("OPEN_DRAWER", GestureDefaults.encodeBinding(GestureBinding(GestureAction.OPEN_DRAWER)))
        assertEquals(GestureBinding(GestureAction.OPEN_DRAWER), HomeButtonAction.effective("OPEN_DRAWER"))
        assertEquals(GestureBinding(GestureAction.NONE), HomeButtonAction.effective(""))
        assertEquals(GestureBinding(GestureAction.NONE), HomeButtonAction.effective("LAUNCH_APP"))
    }

    @Test
    fun pickerNeverOffersTheSavedSearchAction() {
        assert(GestureAction.SEARCH_QUERY !in GestureDefaults.pickerActions)
        assert(GestureAction.NONE !in GestureDefaults.pickerActions)
        assert(GestureAction.JUMP_TO_PAGE in GestureDefaults.pickerActions)
    }

    // The home button offers the gestures' actions (#504), the old four first,
    // lock screen (#586), recents and quick settings (#592) included.
    @Test
    fun homeButtonOffersTheGestureActions() {
        val choices = HomeButtonAction.choices
        assertEquals(GestureAction.OPEN_SEARCH, choices.first())
        assert(GestureAction.OPEN_FEED in choices)
        assert(GestureAction.JUMP_TO_PAGE in choices)
        assert(GestureAction.RECENTS in choices)
        assert(GestureAction.QUICK_SETTINGS in choices)
        assert(GestureAction.LOCK_SCREEN in choices)
        assertEquals(choices.size, choices.toSet().size)
    }
}
