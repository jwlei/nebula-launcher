package com.supernova.launcher.ui.settings

import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.ShadowDirection
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.WidgetBorder
import com.supernova.launcher.widget.WidgetShadow

// Nebula: what a widget's look does besides its colours, on its page: a blur
// on its content (from Android 12), a shadow under its background and one
// under its content (a Clock's text, anything else's from Android 12), each
// with its colour while it is on. A Blur panel has none of them: it has no content, and
// nothing lifts it.
internal class WidgetEffectRows(
    private val held: HeldWidget,
    private val rows: HeldRows,
    private val actions: SettingsCatalogue.Actions
) {
    private val context: Context get() = held.context

    fun rows(): List<SettingItem> {
        if (held.panel) return emptyList()
        // What Android draws effects on a view with (SupernovaWidgetHostView).
        val effects = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val contentShadow = held.clockDefault != null || effects
        val blur = rows.lookSlider(
            R.string.widget_look_content_blur, 0..BlurPanelConfig.BLUR_MAX, { held.look().contentBlur },
            { if (it == 0) context.getString(R.string.mode_off) else blurLabel(it) }
        ) { blur -> held.edit { it.copy(contentBlur = blur) } }.takeIf { effects }
        // No background casts none, and a faded border leaves no edge to
        // cast one from (WidgetLooks.apply).
        val back = shadow(R.string.widget_look_back_shadow, { it.backShadow }) { l, s -> l.copy(backShadow = s) }
            .map { row -> row.hiddenWhen { bare() ?: faded() } }
        val content = shadow(R.string.widget_look_content_shadow, { it.contentShadow }) { l, s ->
            l.copy(contentShadow = s)
        }.takeIf { contentShadow }.orEmpty()
        return listOfNotNull(SettingItem.Header(R.string.widget_effects), blur) + back + content
    }

    // How strong, 0 for none, and its colour (its opacity how dark) while on.
    private fun shadow(
        @StringRes title: Int,
        get: (BlurPanelConfig) -> WidgetShadow,
        put: (BlurPanelConfig, WidgetShadow) -> BlurPanelConfig
    ): List<SettingItem> = listOf(
        rows.lookSlider(
            title, 0..WidgetShadow.MAX, { get(held.look()).strength },
            { if (it == 0) context.getString(R.string.mode_off) else rows.percent(it) }
        ) { strength -> held.edit { put(it, get(it).copy(strength = strength)) } },
        SettingItem.Row(
            R.string.widget_look_shadow_color,
            subtitle = { SettingsCatalogue.colorLabel(context, get(held.look()).color, 0) },
            onClick = {
                val pick = ColorPick(R.string.widget_look_shadow_color, get(held.look()).color, DEFAULT_ARGB)
                actions.pickColor(pick) { hex ->
                    held.edit { put(it, get(it).copy(color = hex.ifEmpty { WidgetShadow.DEFAULT_COLOR })) }
                }
            },
            look = SettingItem.RowLook(swatch = { get(held.look()).argb() })
        ).hiddenWhen { off(title, get) }.nested(),
        direction(get, put).hiddenWhen { off(title, get) }.nested()
    )

    private fun bare(): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.surface_colors, SettingItem.HiddenBy.Needs.OTHER)
            .takeUnless { held.look().hasBackground }

    private fun faded(): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.border_type, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { WidgetBorder.outline(held.worn(), held.followedOutline()).fades }

    private fun off(@StringRes title: Int, get: (BlurPanelConfig) -> WidgetShadow): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(title, SettingItem.HiddenBy.Needs.ON).takeIf { !get(held.look()).shown }

    // The way it falls, picked on the grid a surface's shadow has
    // (CompassSheet); down is stored as none set.
    private fun direction(
        get: (BlurPanelConfig) -> WidgetShadow,
        put: (BlurPanelConfig, WidgetShadow) -> BlurPanelConfig
    ): SettingItem = SettingItem.Row(
        R.string.shadow_direction,
        subtitle = { context.getString(directionLabel(get(held.look()).way)) },
        onClick = {
            val ways = ShadowDirection.COMPASS
            actions.pickChoice(
                Choice(
                    R.string.shadow_direction,
                    ways.map { context.getString(directionLabel(it)) },
                    ways.indexOf(get(held.look()).way),
                    onPick = { index ->
                        val way = ways[index].name.takeIf { ways[index] != ShadowDirection.DOWN }
                        held.edit { put(it, get(it).copy(direction = way)) }
                    }
                ).apply { compass = true }
            )
        }
    )

    // As the surfaces' Background blur reads.
    private fun blurLabel(blur: Int): String =
        BackdropSettings.label(context, BlurPanelConfig.strength(blur))

    private companion object {
        val DEFAULT_ARGB = WidgetShadow().argb()
    }
}
