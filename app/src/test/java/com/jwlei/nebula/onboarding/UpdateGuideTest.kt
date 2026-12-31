package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.BadgePrefs
import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.StackedWidget
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.onboarding.UpdateGuide.OwnWidgets
import com.jwlei.nebula.onboarding.UpdateGuide.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nebula: which steps the "Finish updating" guide has, and when it is due.
class UpdateGuideTest {

    private val app = LauncherItem("app", ItemType.APP, packageName = "a.b", className = "a.b.C")
    private val laidOut = LauncherModel(items = listOf(app))
    private val locks = LauncherPrefs(gestures = GesturePrefs(gestureBindings = setOf("DOUBLE_TAP:LOCK_SCREEN")))

    private fun phone(vararg done: Step, blurs: Boolean = false, listed: Step? = null) =
        UpdateGuide.Phone(OWN, done.toSet(), setOfNotNull(listed), blurs)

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
        assertEquals(emptyList(), state(phone = phone(Step.HOME)).steps)
        assertEquals(emptyList(), state(model = LauncherModel()).steps)
    }

    @Test
    fun `badges need notification access`() {
        val badges = LauncherPrefs(badge = BadgePrefs(badges = true))
        assertEquals(listOf(Step.HOME, Step.NOTIFICATIONS), state(badges).steps)
        assertEquals(listOf(Step.HOME), state(badges, phone = phone(Step.NOTIFICATIONS)).steps)
    }

    @Test
    fun `an old listener still listed tells of notification access without badges`() {
        assertTrue(state(phone = phone(listed = Step.NOTIFICATIONS)).hadNotificationAccess)
        assertFalse(state(phone = phone(Step.NOTIFICATIONS, listed = Step.NOTIFICATIONS)).hadNotificationAccess)
    }

    @Test
    fun `a gesture only the service can do needs it`() {
        assertEquals(listOf(Step.HOME, Step.ACCESSIBILITY), state(locks).steps)
        assertEquals(listOf(Step.HOME), state(locks, phone = phone(Step.ACCESSIBILITY)).steps)
        assertFalse(state(locks.withGestures { copy(lockMethod = LockMethod.DEVICE_ADMIN) }).hadAccessibility)
    }

    @Test
    fun `device admin is asked for only where it locked the screen and is lost`() {
        val admin = locks.withGestures { copy(lockMethod = LockMethod.DEVICE_ADMIN) }
        assertEquals(listOf(Step.HOME, Step.DEVICE_ADMIN), state(admin).steps)
        assertEquals(listOf(Step.HOME), state(admin, phone = phone(Step.DEVICE_ADMIN)).steps)
        for (other in LockMethod.entries - LockMethod.DEVICE_ADMIN) {
            assertFalse(state(locks.withGestures { copy(lockMethod = other) }).hadDeviceAdmin)
        }
        assertFalse(state().hadDeviceAdmin)
    }

    @Test
    fun `the steps come in one order, device admin after accessibility`() {
        val all = LauncherPrefs(
            badge = BadgePrefs(badges = true),
            gestures = GesturePrefs(homeButtonAction = "RECENTS", lockMethod = LockMethod.DEVICE_ADMIN)
        )
        assertEquals(listOf(Step.HOME, Step.NOTIFICATIONS, Step.ACCESSIBILITY, Step.DEVICE_ADMIN), state(all).steps)
    }

    @Test
    fun `so do the Home button, an icon's own gesture and blur over the wallpaper`() {
        assertTrue(state(LauncherPrefs(gestures = GesturePrefs(homeButtonAction = "RECENTS"))).hadAccessibility)
        val action = com.jwlei.nebula.gesture.ActionShortcut.encode(
            com.jwlei.nebula.gesture.GestureAction.QUICK_SETTINGS
        )
        assertTrue(state(model = with(app.copy(id = "swiped", swipeActionLeft = action))).hadAccessibility)
        assertTrue(state(phone = phone(blurs = true)).hadAccessibility)
    }

    @Test
    fun `a service Android had listed is asked for, whatever Nebula's settings use`() {
        val listed = phone(listed = Step.ACCESSIBILITY)
        assertEquals(listOf(Step.HOME, Step.ACCESSIBILITY), state(phone = listed).steps)
        assertEquals(listOf(Step.HOME, Step.ACCESSIBILITY), state(locks, phone = listed).steps)
        assertFalse(state(phone = phone(Step.ACCESSIBILITY, listed = Step.ACCESSIBILITY)).hadAccessibility)
        // Neither listed nor used: nothing tells, and nobody is sent there.
        assertFalse(state().hadAccessibility)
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
        assertNull(UpdateGuide.restrictedHelpUnder(listOf(Step.HOME, Step.DEVICE_ADMIN)))
    }

    // And with it the home screen's one-time tips wait.
    @Test
    fun `the guide opens itself until put off, then only for the yes to the home app`() {
        val due = UpdateGuideState(hadAccessibility = true)
        assertTrue(due.opensItself(askedForHome = false))
        assertFalse(due.copy(later = true).opensItself(askedForHome = false))
        assertTrue(due.copy(later = true).opensItself(askedForHome = true))
    }

    @Test
    fun `what is left is kept as it was`() {
        val some = UpdateGuideState(hadAccessibility = true, widgets = OwnWidgets.WAITING, later = true)
        val all = UpdateGuideState(true, true, true, true, OwnWidgets.RESTORED, true)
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
