package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.DrawerClosing
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.OpenFromIcon
import com.jwlei.nebula.ui.editDrawerExtras
import com.jwlei.nebula.ui.editHomeScreens
import com.jwlei.nebula.ui.settings.LauncherSettingsPage.phoneAnimationsOff

// Nebula: the Animations page, a section for each place things move. With the
// phone's animations off, the scroll effects still play under the finger
// (Animations.pageEffects); the rest do nothing, and say so. Settings' own
// follow these.
internal class AnimationRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {
    private val rows = SettingsCatalogue.Rows(context, viewModel, actions)
    private val motionRows = MotionChoiceSheet.Rows(context, viewModel, actions.pickChoice)
    private val noAnimations: (LauncherPrefs) -> Boolean = { it.screen.disableAnimations }

    fun all(): List<SettingItem> = general() + openingApps() + pagesAndDrawer() + searchFoldersMenus()

    // The two that govern every other row here.
    private fun general(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_animations_general),
        // On is animations on; what is stored says the opposite, as Supernova's does.
        SettingItem.Toggle(
            R.string.play_animations,
            get = { !it.screen.disableAnimations },
            set = { viewModel.set(Pref.disableAnimations, !it) }
        ),
        rows.choice(
            R.string.animation_speed, com.jwlei.nebula.ui.AnimationSpeed.entries,
            { it.screen.animationSpeed }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.animationSpeed, it) }.waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff)
    )

    private fun openingApps(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_animations_apps),
        motionRows.choice(
            R.string.launch_animation, ChoicePreview.Launch,
            { it.screen.launchAnimation }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.launchAnimation, it) }.waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff),
        openFromIcon(),
        ReturnRows.homeStepsBack(viewModel).waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff),
        ReturnRows.returningHome(viewModel, motionRows).waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff),
        ReturnRows.onlyUnlocked(viewModel).waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff)
    )

    private fun pagesAndDrawer(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_animations_pages),
        homePageTransition(),
        // Nebula: the drawer's swipes, between its pages and its tabs,
        // right under the home screen's they follow until set apart.
        motionRows.choice(
            R.string.drawer_page_transition, ChoicePreview.DrawerPage,
            { it.drawer.drawerPageEffect },
            { effect -> effect.own?.let { EnumLabels.of(it) } ?: R.string.drawer_effect_same_as_home }
        ) { viewModel.set(Pref.drawerPageEffect, it) }.waitsOn(R.string.play_animations, noAnimations)
            .searchableBy(R.string.drawer_swipe_keywords),
        drawerOpening(),
        drawerClosing()
    )

    // Home screen's Pages leads here too (SeeAlso), and App drawer's Opening
    // and search to the next.
    fun homePageTransition(): SettingItem = motionRows.choice(
        R.string.home_page_transition, ChoicePreview.PageEffect,
        { it.home.scrollEffect }, { EnumLabels.of(it) }
    ) { viewModel.setScrollEffect(it) }.waitsOn(R.string.play_animations, noAnimations)

    fun drawerOpening(): SettingItem = motionRows.choice(
        R.string.drawer_opening, ChoicePreview.Drawer,
        { it.drawer.drawerTransition }, { EnumLabels.of(it) }
    ) { viewModel.set(Pref.drawerTransition, it) }.waitsOn(R.string.play_animations, noAnimations)
        .blockedWhen(phoneAnimationsOff)

    private fun searchFoldersMenus(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_animations_windows),
        SearchAnimationRow.row(context, viewModel, rows),
        FolderAnimationRow.of(context, viewModel, actions.pickChoice)
            .waitsOn(R.string.play_animations, noAnimations).blockedWhen(phoneAnimationsOff),
        MenuAnimationRow.of(context, viewModel, rows).waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff)
    )

    // Nebula: with the opening on None the drawer is gone at once.
    private fun drawerClosing(): SettingItem =
        motionRows.choice(
            R.string.drawer_closing, ChoicePreview.DrawerShut,
            { DrawerExtras.of(it).drawerClosing }, { EnumLabels.of(it) }
        ) { viewModel.editDrawerExtras { copy(drawerClosing = it) } }
            .waitsOn(R.string.drawer_opening) { !DrawerClosing.offered(it) }
            .waitsOn(R.string.play_animations, noAnimations)
            .blockedWhen(phoneAnimationsOff)

    // Nebula: whether the app opens out of the icon tapped and settles back
    // on it (ui/OpenFromIcon), which only Adaptive icon can: an option of App
    // animation, so it goes on from that row, which always shows.
    private fun openFromIcon(): SettingItem = SettingItem.Toggle(
        R.string.open_from_icon,
        get = OpenFromIcon::isOn,
        set = { on -> viewModel.editHomeScreens { OpenFromIcon.with(it, on) } },
        subtitle = R.string.open_from_icon_summary
    ).searchableBy(R.string.open_from_icon_keywords)
        .waitsOn(R.string.launch_animation) { !OpenFromIcon.applies(it) }
        .waitsOn(R.string.play_animations, noAnimations)
        .blockedWhen(phoneAnimationsOff)
        .apply { goesOn = true }
}
