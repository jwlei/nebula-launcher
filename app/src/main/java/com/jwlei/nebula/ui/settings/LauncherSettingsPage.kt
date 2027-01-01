package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.AppLanguage
import com.jwlei.nebula.HomeRole
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: what belongs to the launcher as a whole rather than to one of its
// surfaces: the language, the default launcher, a restart, how the app
// behaves and how Settings looks, in the main list's Nebula card; and every
// animation, on a page of its own under Customize (AnimationRows).
object LauncherSettingsPage {

    // Rows elsewhere that do nothing while the launcher's animations are off
    // say so.
    val animationsOff: (LauncherPrefs) -> Int? = {
        R.string.needs_animations_off.takeIf { _ -> it.screen.disableAnimations }
    }

    // The phone's own animations are off (#555), and so the launcher's,
    // whatever its switch says: a row that only times or styles them says why
    // it does nothing. Read at each bind; the page binds again on every return
    // to it. With the launcher's switch on too, the row waits on that instead.
    val phoneAnimationsOff: (LauncherPrefs) -> Int? = {
        R.string.needs_phone_animations.takeIf { _ ->
            !it.screen.disableAnimations && !android.animation.ValueAnimator.areAnimatorsEnabled()
        }
    }

    fun section(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        SettingsSection(
            R.string.launcher_settings,
            // The page's old name finds its rows, as the one it has does: it
            // has no row of its own that OldNames could give it to.
            listOf(SettingItem.Preview(PreviewKind.SETTINGS), LockButtons(viewModel, onMainList = false)) +
                (app(context, actions) + behavior(context, viewModel) +
                    locks(context, viewModel, actions) +
                    HoldRows(context, viewModel, actions).all() +
                    look(context, viewModel, actions))
                    .onEach { it.searchableBy(R.string.was_launcher_settings) }
        )

    private fun locks(
        context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions
    ): List<SettingItem> {
        val rows = SettingsCatalogue.Rows(context, viewModel, actions)
        val shown = SeeAlso(context, actions).row(LockRows.shown(viewModel, rows), R.string.group_popup)
        return LockRows.group(viewModel, rows, shown)
    }

    // Nebula: a row of the main list's Customize card.
    fun animationsSection(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        SettingsSection(R.string.group_animations, AnimationRows(context, viewModel, actions).all())

    // Every surface's removals follow it (UndoBar.afterRemove). Home screen's
    // Editing leads here too (SeeAlso).
    internal fun undo(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.undo_offer,
        get = { it.home.undoRemove },
        set = { viewModel.set(Pref.undoRemove, it) },
        subtitle = R.string.undo_offer_summary
    )

    private fun behavior(context: Context, viewModel: LauncherViewModel) =
        listOf(
            SettingItem.Header(R.string.group_app_behavior),
            undo(viewModel),
            // This and the next are kept with Settings' own state, not the
            // launcher's (PreviewFold, ResultsKeyboard).
            SettingItem.Toggle(
                R.string.preview_auto_collapse,
                get = { PreviewFold.autoCollapse(context) },
                set = { PreviewFold.setAutoCollapse(context, it) },
                subtitle = R.string.preview_auto_collapse_summary
            ).withoutReset(),
            SettingItem.Toggle(
                R.string.results_keyboard,
                get = { ResultsKeyboard.stays(context) },
                set = { ResultsKeyboard.setStays(context, it) },
                subtitle = R.string.results_keyboard_summary
            ).withoutReset(),
            HoldToReset.row(viewModel)
        )

    private fun look(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        listOf(
            SettingItem.Header(R.string.settings_look),
            SettingsColorsRow.row(viewModel, SettingsCatalogue.Rows(context, viewModel, actions)),
            SettingItem.StyleTarget(
                R.string.settings_own_colors, SurfaceId.SETTINGS, { actions.openStylePicker(SurfaceId.SETTINGS) }
            ).waitsOn(R.string.settings_palette, MaterialSurfaces::inSettings)
                .resettable(ColorResets.surface(viewModel, SurfaceId.SETTINGS))
        )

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
