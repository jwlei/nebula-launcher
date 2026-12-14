package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.modes.HomePieceLabels
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.StyleGestures
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PermissionPrompts
import com.supernova.launcher.ui.settings.SettingItem.HiddenBy

private val OTHER_STYLE = HiddenBy(R.string.launcher_mode, HiddenBy.Needs.OTHER)

private fun SettingItem.shownFor(vararg modes: LauncherMode): SettingItem =
    hiddenWhen { shown -> OTHER_STYLE.takeIf { HomeScreens.mode(shown) !in modes } }

// Nebula: Launcher style on the main menu: which home screen shows, and what
// only that one has: its page, its gestures, its pieces. On the menu once
// Labs' switch is on.
class LauncherStylePage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {

    private val prefs: LauncherPrefs get() = viewModel.state.value.prefs

    fun section(): SettingsSection = SettingsSection(R.string.launcher_style, style() + home() + gestures())

    // Labs only turns the styles on.
    fun labs(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.launcher_styles),
        SettingItem.Toggle(
            R.string.launcher_styles_use,
            get = { HomeScreens.of(it).experimental },
            set = { on -> viewModel.setLauncherMode(on, HomeScreens.of(prefs).mode) },
            subtitle = R.string.launcher_styles_summary
        )
    )

    private fun style(): List<SettingItem> = listOf(
        SettingItem.Row(
            R.string.launcher_mode,
            subtitle = { context.getString(HomePieceLabels.of(HomeScreens.of(it).mode)) },
            onClick = ::pickStyle
        ).hiddenWhen { shown ->
            HiddenBy(R.string.launcher_styles_use, HiddenBy.Needs.ON, R.string.labs)
                .takeUnless { HomeScreens.of(shown).experimental }
        },
        SettingItem.Row(R.string.home_list_settings, onClick = { actions.openSection(R.string.home_list) })
            .shownFor(LauncherMode.LIST),
        SettingItem.Row(
            R.string.mode_index_settings, onClick = { actions.openSection(R.string.action_index_search) }
        ).shownFor(LauncherMode.INDEX),
        SettingItem.Row(
            R.string.mode_restore,
            subtitle = { context.getString(R.string.mode_restore_summary) },
            onClick = viewModel::restorePieces,
            look = SettingItem.RowLook(end = 0)
        ).shownFor(LauncherMode.LIST, LauncherMode.INDEX)
    )

    private fun pickStyle() {
        val styles = LauncherMode.entries
        actions.pickChoice(
            Choice(
                R.string.launcher_mode, styles.map { context.getString(HomePieceLabels.of(it)) },
                styles.indexOf(HomeScreens.of(prefs).mode), { viewModel.setLauncherMode(true, styles[it]) }
            )
        )
    }

    private fun home(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_home_button).shownFor(LauncherMode.LIST, LauncherMode.INDEX),
        homeRow(R.string.style_home_list).shownFor(LauncherMode.LIST),
        homeRow(R.string.style_home_index).shownFor(LauncherMode.INDEX)
    )

    private fun homeRow(title: Int): SettingItem = SettingItem.Row(
        title,
        subtitle = { bindingLabel(context, StyleGestures.home(it, HomeScreens.mode(it))) },
        onClick = {
            actions.pickAction(title, HomeButtonAction.choices) { binding ->
                write { mode -> StyleGestures.withHome(this, mode, binding) }
            }
        }
    )

    private fun gestures(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.gestures).shownFor(LauncherMode.LIST, LauncherMode.INDEX),
        SettingItem.Toggle(
            R.string.style_gestures_own,
            get = { StyleGestures.of(it, HomeScreens.mode(it)).own },
            set = { on -> write { mode -> StyleGestures.withOwn(this, mode, on) } },
            subtitle = R.string.style_gestures_own_summary
        ).shownFor(LauncherMode.LIST, LauncherMode.INDEX),
        SettingItem.Row(
            R.string.gestures_need_accessibility,
            subtitle = { context.getString(R.string.gestures_need_accessibility_summary) },
            onClick = actions.explainAccessibility,
            look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
            visibleIf = {
                HomeScreens.mode(it) != LauncherMode.GRID && !SupernovaAccessibilityService.isEnabled(context) &&
                    PermissionPrompts.gesturesNeedAccessibility(HomeScreens.onHome(it))
            }
        )
    ) + Gesture.entries.map(::gestureRow)

    private fun gestureRow(gesture: Gesture): SettingItem {
        val title = EnumLabels.of(gesture)
        fun bound(prefs: LauncherPrefs) =
            StyleGestures.bindings(prefs, HomeScreens.mode(this.prefs)).getValue(gesture)
        fun set(binding: GestureBinding) =
            write { mode -> StyleGestures.with(this, mode, gesture, binding) }
        return SettingItem.Row(
            title,
            subtitle = { bindingLabel(context, bound(it)) },
            onClick = { actions.pickAction(title, GestureDefaults.pickerActions, ::set) }
        ).resettable(RowReset({ a, b -> bound(a) != bound(b) }) { set(bound(it)) })
            .hiddenWhen { whyHidden(gesture, it) }
    }

    private fun whyHidden(gesture: Gesture, shown: LauncherPrefs): HiddenBy? {
        val mode = HomeScreens.mode(shown)
        val sideways = gesture == Gesture.SWIPE_LEFT || gesture == Gesture.SWIPE_RIGHT
        return when {
            mode == LauncherMode.GRID -> OTHER_STYLE
            !StyleGestures.of(shown, mode).own -> HiddenBy(R.string.style_gestures_own, HiddenBy.Needs.ON)
            // Every sideways swipe turns the page then.
            sideways && shown.infiniteScroll ->
                HiddenBy(R.string.infinite_scroll, HiddenBy.Needs.OFF, R.string.settings_section_home)
            else -> null
        }
    }

    private fun write(change: LauncherPrefs.(LauncherMode) -> LauncherPrefs) =
        viewModel.set(Pref.homeScreens, prefs.change(HomeScreens.mode(prefs)).homeScreens)

    companion object {
        // On the Gestures page, while the style on the home screen has its own.
        fun elsewhere(context: Context, actions: SettingsCatalogue.Actions): SettingItem = SettingItem.Row(
            R.string.style_gestures_elsewhere,
            subtitle = { context.getString(R.string.style_gestures_elsewhere_summary) },
            onClick = { actions.openSection(R.string.launcher_style) },
            visibleIf = { prefs ->
                val mode = HomeScreens.mode(prefs)
                val gestures = StyleGestures.of(prefs, mode)
                mode == LauncherMode.LIST || mode != LauncherMode.GRID && (gestures.own || gestures.home.isNotEmpty())
            }
        )
    }
}
