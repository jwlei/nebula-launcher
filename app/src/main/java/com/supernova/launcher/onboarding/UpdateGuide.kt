package com.supernova.launcher.onboarding

import com.supernova.launcher.data.IconGesture
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetStacks
import com.supernova.launcher.data.gestureTarget
import com.supernova.launcher.gesture.ActionShortcut
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.ActionNeeds
import com.supernova.launcher.ui.settings.GestureServiceRow

// Nebula: what the update that renamed Nebula's classes took from this phone.
// Android keeps the home app, notification access and the accessibility service
// by class name. Worked out once, as the guide first comes up, and kept: a step
// done since stays on the page, ticked, where asking again would leave it out.
internal data class UpdateGuideState(
    val wasHome: Boolean = false,
    val hadNotificationAccess: Boolean = false,
    val hadAccessibility: Boolean = false,
    val widgets: UpdateGuide.OwnWidgets = UpdateGuide.OwnWidgets.NONE,
    // Left with Later or Back: only the card in Settings opens it from then on.
    val later: Boolean = false
) {
    val steps: List<UpdateGuide.Step>
        get() = listOfNotNull(
            UpdateGuide.Step.HOME.takeIf { wasHome },
            UpdateGuide.Step.NOTIFICATIONS.takeIf { hadNotificationAccess },
            UpdateGuide.Step.ACCESSIBILITY.takeIf { hadAccessibility }
        )
}

// Nebula: the "Finish updating" guide's rules, apart from its screen
// (UpdateGuideActivity) and its store (UpdateGuideGate).
internal object UpdateGuide {

    enum class Step { HOME, NOTIFICATIONS, ACCESSIBILITY }

    // Nebula's widgets on its own home screen. They come back by themselves
    // where Android was once told to always allow it; elsewhere each waits as
    // a placeholder, and a tap on one brings them all back.
    enum class OwnWidgets { NONE, RESTORED, WAITING }

    // What the phone says now, beside the settings and the layout.
    class Phone(
        val packageName: String,
        val isHome: Boolean,
        val notificationAccess: Boolean,
        // Android lists a listener of Nebula's that is on and is not today's:
        // it keeps the old name after the update.
        val oldListenerListed: Boolean,
        val accessibility: Boolean,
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
    // under one of them: the accessibility service while that is to do.
    fun restrictedHelpUnder(toDo: Collection<Step>): Step? =
        listOf(Step.ACCESSIBILITY, Step.NOTIFICATIONS).firstOrNull { it in toDo }

    // No release before the rename noted what it was allowed, so this reads it
    // off what Android still lists and what was set up. Of the settings, only
    // those that are off until someone turns them on count: notifications in
    // the long-press menu and the media card are on for everyone, and would
    // send people to an access they never gave.
    fun stateAfterUpdate(prefs: LauncherPrefs, model: LauncherModel, phone: Phone) = UpdateGuideState(
        wasHome = !phone.isHome && model.items.isNotEmpty(),
        hadNotificationAccess = !phone.notificationAccess && (phone.oldListenerListed || prefs.badges),
        hadAccessibility = !phone.accessibility && usesService(prefs, model, phone)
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
    private const val RESTORED = "restored"
    private const val WAITING = "waiting"
    private const val LATER = "later"

    private val FLAGS: Map<String, (UpdateGuideState) -> Boolean> = mapOf(
        HOME to { it.wasHome },
        NOTIFICATIONS to { it.hadNotificationAccess },
        ACCESSIBILITY to { it.hadAccessibility },
        RESTORED to { it.widgets == OwnWidgets.RESTORED },
        WAITING to { it.widgets == OwnWidgets.WAITING },
        LATER to { it.later }
    )
}
