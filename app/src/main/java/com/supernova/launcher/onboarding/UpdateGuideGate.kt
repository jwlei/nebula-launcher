package com.supernova.launcher.onboarding

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationManagerCompat
import com.supernova.launcher.HomeRole
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.settings.BackdropSettings
import kotlinx.coroutines.flow.first

// Nebula: the "Finish updating" guide between its rules (UpdateGuide), its
// store and the phone. The update that renames the classes turns it on by
// setting UsageKeys.updatedAcrossRename in its migration, and nothing else.
internal object UpdateGuideGate {

    // What the guide is to show, or null while there is nothing to finish.
    // The first call after the update works it out and keeps it.
    suspend fun pending(context: Context, viewModel: LauncherViewModel): UpdateGuideState? {
        val kept = viewModel.updateGuide()
        if (!UpdateGuide.isDue(viewModel.updatedAcrossRename(), viewModel.onboardingDone(), kept)) return null
        val state = UpdateGuide.decode(kept) ?: worked(context, viewModel)
        val left = UpdateGuide.stepsLeft(state) { isDone(context, it) }
        val keep = if (left == 0) UpdateGuide.FINISHED else UpdateGuide.encode(state)
        if (keep != kept) viewModel.keepUpdateGuide(keep)
        return state.takeIf { left > 0 }
    }

    private suspend fun worked(context: Context, viewModel: LauncherViewModel): UpdateGuideState {
        val now = viewModel.state.first { it.loaded }
        return UpdateGuide.stateAfterUpdate(now.prefs, now.model, phone(context, now.prefs))
            .copy(widgets = ownWidgets(context, now.model))
    }

    fun isDone(context: Context, step: UpdateGuide.Step): Boolean = when (step) {
        UpdateGuide.Step.HOME -> !HomeRole.isNeeded(context) && !HomeRole.isHeldButUnset(context)
        UpdateGuide.Step.NOTIFICATIONS -> SupernovaNotificationListener.isEnabled(context)
        UpdateGuide.Step.ACCESSIBILITY -> SupernovaAccessibilityService.isEnabled(context)
    }

    private fun phone(context: Context, prefs: LauncherPrefs) = UpdateGuide.Phone(
        packageName = context.packageName,
        isHome = isDone(context, UpdateGuide.Step.HOME),
        notificationAccess = SupernovaNotificationListener.isEnabled(context),
        oldListenerListed = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context),
        accessibility = SupernovaAccessibilityService.isEnabled(context),
        blursWallpaper = BackdropSettings.blurs(prefs) && Backdrop.saved(context) != null
    )

    fun ownWidgets(context: Context, model: LauncherModel): UpdateGuide.OwnWidgets {
        val manager = AppWidgetManager.getInstance(context)
        return UpdateGuide.ownWidgets(model, context.packageName) { id ->
            runCatching { manager.getAppWidgetInfo(id) }.getOrNull() != null
        }
    }
}

// Nebula: the home screen's way into the guide.
internal class UpdateGuideEntry(private val activity: ComponentActivity, private val viewModel: LauncherViewModel) {

    // As the launcher starts, until the guide is finished or put off. That
    // covers a yes to the home app too, where the system starts the home
    // screen in a task of its own and the guide is left behind in the old one.
    suspend fun openIfDue(): Boolean {
        val state = UpdateGuideGate.pending(activity, viewModel)
        val opens = state != null && (!state.later || askedForHome)
        if (opens) open()
        return opens
    }

    // The same yes with the home screen already up: it comes to the front
    // over the guide that asked.
    fun reopenAsHome() {
        if (askedForHome && UpdateGuideGate.isDone(activity, UpdateGuide.Step.HOME)) open()
    }

    private fun open() {
        askedForHome = false
        activity.startActivity(Intent(activity, UpdateGuideActivity::class.java))
    }

    companion object {
        // The guide is waiting on Android's home app question.
        var askedForHome = false
    }
}
