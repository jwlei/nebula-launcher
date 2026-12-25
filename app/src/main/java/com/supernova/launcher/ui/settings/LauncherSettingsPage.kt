package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.AppLanguage
import com.supernova.launcher.HomeRole
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DrawerClosing
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.OpenFromIcon
import com.supernova.launcher.ui.editDrawerExtras
import com.supernova.launcher.ui.editHomeScreens
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: what belongs to the launcher as a whole rather than to one of its
// surfaces: the language, the default launcher, a restart, how the app
// behaves and how Settings looks, in the main list's Nebula card; and every
// animation, on a page of its own under Customize.
object LauncherSettingsPage {

    // Rows elsewhere that do nothing while the launcher's animations are off
    // say so.
    val animationsOff: (LauncherPrefs) -> Int? = {
        R.string.needs_animations_off.takeIf { _ -> it.disableAnimations }
    }

    // The phone's own animations are off (#555), and so the launcher's,
    // whatever its switch says: a row that only times or styles them says why
    // it does nothing. Read at each bind; the page binds again on every return
    // to it. With the launcher's switch on too, the row waits on that instead.
    val phoneAnimationsOff: (LauncherPrefs) -> Int? = {
        R.string.needs_phone_animations.takeIf { _ ->
            !it.disableAnimations && !android.animation.ValueAnimator.areAnimatorsEnabled()
        }
    }

    private val noAnimations: (LauncherPrefs) -> Boolean = { it.disableAnimations }

    fun section(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        SettingsSection(
            R.string.launcher_settings,
            // The page's old name finds its rows, as the one it has does: it
            // has no row of its own that OldNames could give it to.
            listOf(SettingItem.Preview(PreviewKind.SETTINGS)) +
                (app(context, actions) + behavior(context, viewModel) + look(context, viewModel, actions))
                    .onEach { it.searchableBy(R.string.was_launcher_settings) }
        )

    // Nebula: a row of the main list's Customize card.
    fun animationsSection(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        SettingsSection(R.string.group_animations, animations(context, viewModel, actions))

    private fun behavior(context: Context, viewModel: LauncherViewModel) =
        listOf(
            SettingItem.Header(R.string.group_app_behavior),
            // Every surface's removals follow it (UndoBar.afterRemove).
            SettingItem.Toggle(
                R.string.undo_offer,
                get = { it.undoRemove },
                set = { viewModel.set(Pref.undoRemove, it) },
                subtitle = R.string.undo_offer_summary
            ),
            // This and the next are kept with Settings' own state, not the
            // launcher's (PreviewFold, ResultsKeyboard).
            SettingItem.Toggle(
                R.string.preview_auto_collapse,
                get = { PreviewFold.autoCollapse(context) },
                set = { PreviewFold.setAutoCollapse(context, it) },
                subtitle = R.string.preview_auto_collapse_summary
            ),
            SettingItem.Toggle(
                R.string.results_keyboard,
                get = { ResultsKeyboard.stays(context) },
                set = { ResultsKeyboard.setStays(context, it) },
                subtitle = R.string.results_keyboard_summary
            )
        )

    private fun look(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        listOf(
            SettingItem.Header(R.string.settings_look),
            SettingsColorsRow.row(viewModel, SettingsCatalogue.Rows(context, viewModel, actions)),
            SettingItem.StyleTarget(
                R.string.settings_own_colors, SurfaceId.SETTINGS, { actions.openStylePicker(SurfaceId.SETTINGS) }
            ).waitsOn(R.string.settings_palette, MaterialSurfaces::inSettings)
        )

    private fun animations(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions
    ): List<SettingItem> {
        val rows = SettingsCatalogue.Rows(context, viewModel, actions)
        val motionRows = MotionChoiceSheet.Rows(context, viewModel, actions.pickChoice)
        return listOf(
            // With the phone's animations off, the scroll effects still play
            // under the finger (Animations.pageEffects); the rest do nothing,
            // and say so. Settings' own follow these.
            SettingItem.Header(R.string.group_animations),
            SettingItem.Toggle(
                R.string.disable_animations,
                get = { it.disableAnimations },
                set = { viewModel.set(Pref.disableAnimations, it) }
            ),
            rows.choice(
                R.string.animation_speed, com.supernova.launcher.ui.AnimationSpeed.entries,
                { it.animationSpeed }, { EnumLabels.of(it) }
            ) { viewModel.set(Pref.animationSpeed, it) }.waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
            motionRows.choice(
                R.string.launch_animation, ChoicePreview.Launch,
                { it.launchAnimation }, { EnumLabels.of(it) }
            ) { viewModel.set(Pref.launchAnimation, it) }.waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
            openFromIcon(viewModel),
            ReturnRows.homeStepsBack(viewModel).waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
            ReturnRows.returningHome(viewModel, motionRows).waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
            ReturnRows.onlyUnlocked(viewModel).waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
            motionRows.choice(
                R.string.home_page_transition, ChoicePreview.PageEffect,
                { it.scrollEffect }, { EnumLabels.of(it) }
            ) { viewModel.setScrollEffect(it) }.waitsOn(R.string.disable_animations, noAnimations),
            // Nebula: the drawer's swipes, between its pages and its tabs,
            // right under the home screen's they follow until set apart.
            motionRows.choice(
                R.string.drawer_page_transition, ChoicePreview.DrawerPage,
                { it.drawerPageEffect },
                { effect -> effect.own?.let { EnumLabels.of(it) } ?: R.string.drawer_effect_same_as_home }
            ) { viewModel.set(Pref.drawerPageEffect, it) }.waitsOn(R.string.disable_animations, noAnimations)
                .searchableBy(R.string.drawer_swipe_keywords),
            motionRows.choice(
                R.string.drawer_opening, ChoicePreview.Drawer,
                { it.drawerTransition }, { EnumLabels.of(it) }
            ) { viewModel.set(Pref.drawerTransition, it) }.waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
            drawerClosing(viewModel, motionRows),
            SearchAnimationRow.row(context, viewModel, rows),
            FolderAnimationRow.of(context, viewModel, actions.pickChoice)
                .waitsOn(R.string.disable_animations, noAnimations).blockedWhen(phoneAnimationsOff),
            MenuAnimationRow.of(context, viewModel, rows).waitsOn(R.string.disable_animations, noAnimations)
                .blockedWhen(phoneAnimationsOff),
        )
    }

    // Nebula: with the opening on None the drawer is gone at once.
    private fun drawerClosing(viewModel: LauncherViewModel, rows: MotionChoiceSheet.Rows): SettingItem =
        rows.choice(
            R.string.drawer_closing, ChoicePreview.DrawerShut,
            { DrawerExtras.of(it).drawerClosing }, { EnumLabels.of(it) }
        ) { viewModel.editDrawerExtras { copy(drawerClosing = it) } }
            .waitsOn(R.string.drawer_opening) { !DrawerClosing.offered(it) }
            .waitsOn(R.string.disable_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff)

    // Nebula: whether the app opens out of the icon tapped and settles back
    // on it (ui/OpenFromIcon), which only Adaptive icon can.
    private fun openFromIcon(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.open_from_icon,
        get = OpenFromIcon::isOn,
        set = { on -> viewModel.editHomeScreens { OpenFromIcon.with(it, on) } },
        subtitle = R.string.open_from_icon_summary
    ).searchableBy(R.string.open_from_icon_keywords)
        .waitsOn(R.string.launch_animation) { !OpenFromIcon.applies(it) }
        .waitsOn(R.string.disable_animations, noAnimations)
        .blockedWhen(phoneAnimationsOff)

    private fun app(context: Context, actions: SettingsCatalogue.Actions) =
        listOfNotNull(
            SettingItem.Row(
                R.string.app_language,
                subtitle = {
                    AppLanguage.current()?.let(AppLanguage::nameOf)
                        ?: context.getString(R.string.app_language_system)
                },
                onClick = actions.pickLanguage,
                look = SettingItem.RowLook(icon = R.drawable.ic_settings_language)
            ).searchableBy(R.string.app_language_keywords).leadingCard(),
            // Nebula: only while the app is in a language translated in part
            // with AI (AppLanguage.AI_ASSISTED): it says so, and its tap opens
            // how to send a correction. A change of language makes the page
            // anew, so it is there or not from the start.
            SettingItem.Row(
                R.string.translation_ai_title,
                subtitle = { context.getString(R.string.translation_ai_summary) },
                onClick = { AboutLinks.open(context, AboutLinks.translatingUrl(context)) },
                look = SettingItem.RowLook(icon = R.drawable.ic_settings_about)
            ).describedBy(R.string.translation_ai_summary).takeIf { AppLanguage.aiAssisted(context) },
            SettingItem.Row(
                R.string.default_launcher,
                subtitle = { HomeRole.defaultHomeLabel(context) },
                onClick = actions.openDefaultLauncher,
                look = SettingItem.RowLook(icon = R.drawable.ic_settings_default)
            ),
            SettingItem.Row(
                R.string.restart_link,
                subtitle = { context.getString(R.string.restart_launcher_subtitle) },
                onClick = actions.restartLauncher,
                look = SettingItem.RowLook(icon = R.drawable.ic_settings_restart, end = 0)
            )
        )
}
