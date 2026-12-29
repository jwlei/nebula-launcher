package com.supernova.launcher.onboarding

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.data.StackedWidget
import com.supernova.launcher.onboarding.UpdateGuide.OwnWidgets
import com.supernova.launcher.onboarding.UpdateGuide.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nebula: which steps the "Finish updating" guide has, and when it is due.
class UpdateGuideTest {

    private val app = LauncherItem("app", ItemType.APP, packageName = "a.b", className = "a.b.C")
    private val laidOut = LauncherModel(items = listOf(app))
    private val locks = LauncherPrefs(gestureBindings = setOf("DOUBLE_TAP:LOCK_SCREEN"))

    private fun phone(
        isHome: Boolean = false, notifications: Boolean = false, accessibility: Boolean = false,
        blurs: Boolean = false, oldListener: Boolean = false
    ) = UpdateGuide.Phone(OWN, isHome, notifications, oldListener, accessibility, blurs)

    private fun state(
        prefs: LauncherPrefs = LauncherPrefs(),
        model: LauncherModel = laidOut,
        phone: UpdateGuide.Phone = phone()
    ) = UpdateGuide.stateAfterUpdate(prefs, model, phone)

    private fun with(item: LauncherItem) = LauncherModel(items = listOf(app, item))

    @Test
    fun `the default settings need the home app alone`() {
        assertEquals(listOf(Step.HOME), state().steps)
    }

    @Test
    fun `the home app is asked for only where it was set up and is lost`() {
        assertEquals(emptyList(), state(phone = phone(isHome = true)).steps)
        assertEquals(emptyList(), state(model = LauncherModel()).steps)
    }

    @Test
    fun `badges need notification access`() {
        val badges = LauncherPrefs(badges = true)
        assertEquals(listOf(Step.HOME, Step.NOTIFICATIONS), state(badges).steps)
        assertEquals(listOf(Step.HOME), state(badges, phone = phone(notifications = true)).steps)
    }

    @Test
    fun `an old listener still listed tells of notification access without badges`() {
        assertTrue(state(phone = phone(oldListener = true)).hadNotificationAccess)
        assertFalse(state(phone = phone(oldListener = true, notifications = true)).hadNotificationAccess)
    }

    @Test
    fun `a gesture only the service can do needs it`() {
        assertEquals(listOf(Step.HOME, Step.ACCESSIBILITY), state(locks).steps)
        assertEquals(listOf(Step.HOME), state(locks, phone = phone(accessibility = true)).steps)
        assertFalse(state(locks.copy(lockMethod = LockMethod.DEVICE_ADMIN)).hadAccessibility)
    }

    @Test
    fun `so do the Home button, an icon's own gesture and blur over the wallpaper`() {
        assertTrue(state(LauncherPrefs(homeButtonAction = "RECENTS")).hadAccessibility)
        val action = com.supernova.launcher.gesture.ActionShortcut.encode(
            com.supernova.launcher.gesture.GestureAction.QUICK_SETTINGS
        )
        assertTrue(state(model = with(app.copy(id = "swiped", swipeActionLeft = action))).hadAccessibility)
        assertTrue(state(phone = phone(blurs = true)).hadAccessibility)
    }

    private fun widget(provider: String, id: Int? = 1) =
        LauncherItem("w", ItemType.WIDGET, appWidgetId = id, widgetProvider = provider)

    private fun widgets(item: LauncherItem) = UpdateGuide.ownWidgets(with(item), OWN) { it in BOUND }

    @Test
    fun `other apps' widgets are none of Nebula's`() {
        assertEquals(OwnWidgets.NONE, widgets(app))
        assertEquals(OwnWidgets.NONE, widgets(widget("a.b/a.b.Widget", id = null)))
    }

    @Test
    fun `Nebula's own widgets are back once each has a live id`() {
        assertEquals(OwnWidgets.RESTORED, widgets(widget("$OWN/x.Clock")))
        assertEquals(OwnWidgets.WAITING, widgets(widget("$OWN/x.Clock", id = null)))
        assertEquals(OwnWidgets.WAITING, widgets(widget("$OWN/x.Clock", id = 9)))
    }

    @Test
    fun `one waiting in a stack of another app's counts`() {
        val stack = widget("a.b/a.b.Widget").copy(stacked = listOf(StackedWidget(9, "$OWN/x.Clock")))
        assertEquals(OwnWidgets.WAITING, widgets(stack))
    }

    @Test
    fun `waiting widgets are told of as back once they are, and nothing else changes`() {
        assertEquals(OwnWidgets.RESTORED, UpdateGuide.widgetsNow(OwnWidgets.WAITING, OwnWidgets.RESTORED))
        assertEquals(OwnWidgets.WAITING, UpdateGuide.widgetsNow(OwnWidgets.WAITING, OwnWidgets.WAITING))
        assertEquals(OwnWidgets.NONE, UpdateGuide.widgetsNow(OwnWidgets.NONE, OwnWidgets.RESTORED))
        assertEquals(OwnWidgets.RESTORED, UpdateGuide.widgetsNow(OwnWidgets.RESTORED, OwnWidgets.WAITING))
    }

    @Test
    fun `it is due after the rename until it is finished`() {
        assertTrue(UpdateGuide.isDue(updatedAcrossRename = true, setUp = true, kept = null))
        val kept = UpdateGuide.encode(UpdateGuideState(wasHome = true, later = true))
        assertTrue(UpdateGuide.isDue(updatedAcrossRename = true, setUp = true, kept = kept))
        assertFalse(UpdateGuide.isDue(updatedAcrossRename = true, setUp = true, kept = UpdateGuide.FINISHED))
    }

    @Test
    fun `it is never due without the rename or on a fresh install`() {
        assertFalse(UpdateGuide.isDue(updatedAcrossRename = false, setUp = true, kept = null))
        assertFalse(UpdateGuide.isDue(updatedAcrossRename = true, setUp = false, kept = null))
    }

    @Test
    fun `the card shows while a step is left, and not once finished or dismissed`() {
        val state = UpdateGuideState(wasHome = true, hadNotificationAccess = true)
        assertEquals(2, UpdateGuide.stepsLeft(state) { false })
        assertEquals(1, UpdateGuide.stepsLeft(state) { it == Step.HOME })
        assertEquals(0, UpdateGuide.stepsLeft(state) { true })
        // Dismissed is kept as finished, with the steps undone.
        assertEquals(0, UpdateGuide.stepsLeft(UpdateGuide.decode(UpdateGuide.FINISHED)) { false })
    }

    @Test
    fun `the restricted access help is under the first of the two access steps still to do`() {
        assertEquals(Step.NOTIFICATIONS, UpdateGuide.restrictedHelpUnder(Step.entries))
        assertEquals(Step.ACCESSIBILITY, UpdateGuide.restrictedHelpUnder(listOf(Step.HOME, Step.ACCESSIBILITY)))
        assertEquals(Step.NOTIFICATIONS, UpdateGuide.restrictedHelpUnder(listOf(Step.HOME, Step.NOTIFICATIONS)))
        assertNull(UpdateGuide.restrictedHelpUnder(listOf(Step.HOME)))
    }

    @Test
    fun `what is left is kept as it was`() {
        val some = UpdateGuideState(hadAccessibility = true, widgets = OwnWidgets.WAITING, later = true)
        val all = UpdateGuideState(true, true, true, OwnWidgets.RESTORED, true)
        for (state in listOf(UpdateGuideState(), some, all)) {
            assertEquals(state, UpdateGuide.decode(UpdateGuide.encode(state)))
        }
        assertNull(UpdateGuide.decode(null))
        assertNull(UpdateGuide.decode(UpdateGuide.FINISHED))
    }

    private companion object {
        const val OWN = "com.jwlei.nebula"
        val BOUND = setOf(1)
    }
}
