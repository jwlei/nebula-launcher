package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.settings.BorderLayer.layered
import com.jwlei.nebula.ui.theme.BorderPart
import com.jwlei.nebula.ui.theme.BorderType
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: a border's type, under its switch (BorderSettings): a line, or
// Faded blur, for a surface with blur to fade. A fade has no colour.
object BorderTypeRow {

    private val LABELS = mapOf(
        BorderType.LINE to R.string.border_type_line,
        BorderType.FADE to R.string.border_type_fade
    )

    fun row(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        pick: (Choice) -> Unit,
        group: SurfaceGroup? = null
    ): SettingItem {
        require(surface in SurfaceBorder.FADING) { "No fade for $surface" }
        val types = BorderType.entries
        return SettingItem.Row(
            R.string.border_type,
            subtitle = { context.getString(LABELS.getValue(typeOf(it, surface, group))) },
            onClick = {
                pick(
                    Choice(
                        R.string.border_type, types.map { context.getString(LABELS.getValue(it)) },
                        types.indexOf(typeOf(viewModel.state.value.prefs, surface, group)),
                        { i ->
                            val picked = types[i].takeIf { it != BorderType.LINE }?.name
                            BorderSettings.edit(viewModel, surface, group, { it.copy(type = types[i].name) }) {
                                it.copy(borderType = picked)
                            }
                        }
                    )
                )
            }
        ).resettable(
            BorderLayer.partReset(viewModel, surface, group, { BorderType.of(it.borderType) }) { style, then ->
                style.copy(borderType = then.borderType)
            }
        ).hiddenWhen { BorderSettings.needsBorder(it, surface, group) ?: needsBlur(it, surface, group) }
            .layered(viewModel, surface, group, BorderPart.TYPE)
            .unlessSameLook(surface, group)
    }

    // Why a line's own row (its colour) isn't there: the border is a fade.
    fun needsLine(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.border_type, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { surface in SurfaceBorder.FADING && typeOf(prefs, surface, group) == BorderType.FADE }

    // Offered with blur on; a fade already picked stays there to be changed.
    private fun needsBlur(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SettingItem.HiddenBy? {
        val blur = group?.let { BackdropStrength.of(prefs, it) } ?: BackdropStrength.of(prefs, surface)
        val sheet = when {
            group != null -> EnumLabels.of(group)
            surface == SurfaceId.CARDS -> R.string.feed_card_colors
            else -> R.string.surface_colors
        }
        return SettingItem.HiddenBy(sheet, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { blur == 0 && typeOf(prefs, surface, group) == BorderType.LINE }
    }

    private fun typeOf(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): BorderType =
        BorderType.of(BorderSettings.styleOf(prefs, surface, group).borderType)
}
