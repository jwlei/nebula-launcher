package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.IconGesture
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.data.gestureTarget
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.ActionNeeds
import com.jwlei.nebula.ui.settings.GestureServiceRow

// Nebula: what the update that renamed Nebula's classes took from this phone.
// Android keeps the home app, notification access, the accessibility service and
// the device admin by class name. Worked out once, as the guide first comes up, and kept: a step
// done since stays on the page, ticked, where asking again would leave it out.
internal data class UpdateGuideState(
    val wasHome: Boolean = false,
    val hadNotificationAccess: Boolean = false,
    val hadAccessibility: Boolean = false,
    val hadDeviceAdmin: Boolean = false,
    val widgets: UpdateGuide.OwnWidgets = UpdateGuide.OwnWidgets.NONE,
    // Left with Later or Back: only the card in Settings opens it from then on.
    val later: Boolean = false
) {
    val steps: List<UpdateGuide.Step>
        get() = listOfNotNull(
            UpdateGuide.Step.HOME.takeIf { wasHome },
            UpdateGuide.Step.NOTIFICATIONS.takeIf { hadNotificationAccess },
            UpdateGuide.Step.ACCESSIBILITY.takeIf { hadAccessibility },
            UpdateGuide.Step.DEVICE_ADMIN.takeIf { hadDeviceAdmin }
        )

    // Whether the home screen opens the guide by itself. Put off, it does only
    // for the yes to the home app the guide asked for. The one-time tips wait
    // for it (UpdateGuideEntry.holdsTips).
    fun opensItself(askedForHome: Boolean): Boolean = !later || askedForHome
}

// Nebula: the "Finish updating" guide's rules, apart from its screen
// (UpdateGuideActivity) and its store (UpdateGuideGate).
internal object UpdateGuide {

    enum class Step { HOME, NOTIFICATIONS, ACCESSIBILITY, DEVICE_ADMIN }

    // Nebula's widgets on its own home screen. They come back by themselves
    // where Android was once told to always allow it; elsewhere each waits as
    // a placeholder, and a tap on one brings them all back.
    enum class OwnWidgets { NONE, RESTORED, WAITING }

    // What the phone says now, beside the settings and the layout.
    class Phone(
        val packageName: String,
        // The steps with nothing to do here.
        val done: Set<Step>,
        // The steps whose access Android's own lists had under an old name:
        // at the first start after the update (OldGrants), or still.
        val listed: Set<Step>,
        // Blur is on over a picture of the wallpaper, which only the
        // accessibility service can have taken.
        val blursWallpaper: Boolean
    )

    // What is kept once the guide is finished, or its card dismissed.
    const val FINISHED = "finished"
    private const val OPEN = "open"

    // Whether the guide is waiting to be finished. Never on a fresh install:
    // it didn't come across the rename, and its first run isn't done.
    fun isDue(updatedAcrossRename: Boolean, setUp: Boolean, kept: String?): Boolean =
        setUp && kept != FINISHED && (kept != null || updatedAcrossRename)

    // How many steps the card in Settings counts, and it shows while there is
    // one: none once the guide is finished or the card dismissed (state null).
    fun stepsLeft(state: UpdateGuideState?, isDone: (Step) -> Boolean): Int =
        state?.steps.orEmpty().count { !isDone(it) }

    // The step that has the help with Android's restricted settings. Android
    // blocks both switches the same way and one yes allows both, so it is
    // under the first of them still to do, where people meet the block.
    fun restrictedHelpUnder(toDo: Collection<Step>): Step? =
        listOf(Step.NOTIFICATIONS, Step.ACCESSIBILITY).firstOrNull { it in toDo }

    // No release before the rename noted what it was allowed, so this reads it
    // off what Android listed after the update and, as newer versions of it
    // list nothing by then, what was set up. Of the settings, only
    // those that are off until someone turns them on count: notifications in
    // the long-press menu and the media card are on for everyone, and would
    // send people to an access they never gave. Device admin is a method for
    // Lock screen that only became the one in use once Android had turned it on.
    fun stateAfterUpdate(prefs: LauncherPrefs, model: LauncherModel, phone: Phone) = UpdateGuideState(
        wasHome = Step.HOME !in phone.done && model.items.isNotEmpty(),
        hadNotificationAccess = Step.NOTIFICATIONS !in phone.done &&
            (Step.NOTIFICATIONS in phone.listed || prefs.badge.badges),
        hadAccessibility = Step.ACCESSIBILITY !in phone.done &&
            (Step.ACCESSIBILITY in phone.listed || usesService(prefs, model, phone)),
        hadDeviceAdmin = Step.DEVICE_ADMIN !in phone.done && prefs.gestures.lockMethod == LockMethod.DEVICE_ADMIN
    )

    // isBound: whether a widget's id still leads to a widget.
    fun ownWidgets(model: LauncherModel, packageName: String, isBound: (Int) -> Boolean): OwnWidgets {
        val own = model.items.filter { it.itemType == ItemType.WIDGET }
            .flatMap(WidgetStacks::of)
            .filter { it.provider?.substringBefore('/') == packageName }
        return when {
            own.isEmpty() -> OwnWidgets.NONE
            own.all { widget -> widget.appWidgetId?.let(isBound) == true } -> OwnWidgets.RESTORED
            else -> OwnWidgets.WAITING
        }
    }

    // The home screen puts widgets back after the guide has looked, so a
    // waiting one is looked at again. Nothing else changes what is told.
    fun widgetsNow(kept: OwnWidgets, now: OwnWidgets): OwnWidgets =
        if (kept == OwnWidgets.WAITING && now == OwnWidgets.RESTORED) now else kept

    private fun usesService(prefs: LauncherPrefs, model: LauncherModel, phone: Phone): Boolean {
        val home = HomeScreens.onHome(prefs)
        return GestureServiceRow.waiting(home).isNotEmpty() ||
            model.items.any { it.gestureUsesService(home) } ||
            phone.blursWallpaper
    }

    private fun LauncherItem.gestureUsesService(prefs: LauncherPrefs): Boolean = IconGesture.entries.any {
        val action = ActionShortcut.decode(gestureTarget(it))?.action
        action != null && ActionNeeds.service(action, prefs)
    }

    fun encode(state: UpdateGuideState): String =
        (listOf(OPEN) + FLAGS.filter { (_, isOn) -> isOn(state) }.keys).joinToString(",")

    // Null for nothing kept, and for a finished guide.
    fun decode(kept: String?): UpdateGuideState? {
        val on = kept?.split(',').orEmpty()
        if (OPEN !in on) return null
        return UpdateGuideState(
            wasHome = HOME in on,
            hadNotificationAccess = NOTIFICATIONS in on,
            hadAccessibility = ACCESSIBILITY in on,
            hadDeviceAdmin = DEVICE_ADMIN in on,
            widgets = when {
                RESTORED in on -> OwnWidgets.RESTORED
                WAITING in on -> OwnWidgets.WAITING
                else -> OwnWidgets.NONE
            },
            later = LATER in on
        )
    }

    private const val HOME = "home"
    private const val NOTIFICATIONS = "notifications"
    private const val ACCESSIBILITY = "accessibility"
    private const val DEVICE_ADMIN = "device_admin"
    private const val RESTORED = "restored"
    private const val WAITING = "waiting"
    private const val LATER = "later"

    private val FLAGS: Map<String, (UpdateGuideState) -> Boolean> = mapOf(
        HOME to { it.wasHome },
        NOTIFICATIONS to { it.hadNotificationAccess },
        ACCESSIBILITY to { it.hadAccessibility },
        DEVICE_ADMIN to { it.hadDeviceAdmin },
        RESTORED to { it.widgets == OwnWidgets.RESTORED },
        WAITING to { it.widgets == OwnWidgets.WAITING },
        LATER to { it.later }
    )
}
