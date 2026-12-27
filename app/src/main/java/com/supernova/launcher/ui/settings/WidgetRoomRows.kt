package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.OwnRoom
import com.supernova.launcher.data.WidgetScale
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.ownMargins
import com.supernova.launcher.data.takesFinePositioning
import com.supernova.launcher.ui.FinePositionAsk
import com.supernova.launcher.ui.WidgetPrecisionText
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.widget.BlurPanelConfig

// Nebula: one widget's Layout on its page: the Padding and margins fold of
// every surface page (its margin out from it in its cells, kept on its item,
// and its padding in to what it shows, kept in its look), each side the
// Widgets surface's until it is set (a Folder widget's padding: its folder's
// card's); a Blur panel's own margins in place of the padding, which it has
// no content for; then its scale and precision, and the way to its Fine
// positioning at home. The rows kept on the item wait while the home screen
// is locked, and in a stack say that they are the whole stack's.
internal class WidgetRoomRows(private val held: HeldWidget, private val rows: HeldRows) {

    private val context: Context get() = held.context

    fun rows(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_layout),
        SettingsFold.head(R.string.padding_margins, summary = ::summary),
        SettingsFold.label(R.string.widget_margin) { !held.stacked() },
        SettingsFold.label(R.string.widget_margin_stack) { held.stacked() },
        margin(R.string.surface_margin_top, { it.top }, { r, v -> r.copy(top = v) }) { s, v -> s.copy(marginTop = v) },
        margin(R.string.surface_margin_bottom, { it.bottom }, { r, v -> r.copy(bottom = v) }) { s, v ->
            s.copy(marginBottom = v)
        },
        margin(R.string.surface_margin_side, { it.side }, { r, v -> r.copy(side = v) }) { s, v ->
            s.copy(marginSide = v)
        }
    ) + inside() + listOfNotNull(scale(), precision(), held.finePosition())

    // Its margin on one side: its own, else the surface's.
    private fun margin(
        @StringRes title: Int,
        side: (WidgetRoom) -> Int,
        put: (OwnRoom, Int) -> OwnRoom,
        shown: (com.supernova.launcher.ui.theme.Spacing, Int) -> com.supernova.launcher.ui.theme.Spacing
    ): SettingItem = rows.slider(
        title, 0..SurfaceSpacing.MARGIN_MAX, { side(margins(held.prefs())) },
        HeldRows.Shown(rows::dp) { prefs, dp -> SurfaceSpacing.with(prefs, SurfaceId.WIDGETS) { shown(it, dp) } }
    ) { dp ->
        val own = held.item()?.ownMargins ?: OwnRoom()
        held.viewModel.setWidgetMargins(held.target.itemId, put(own, dp))
    }.blockedWhen(held.locked).nested()

    // Its padding, or a panel's own margins round its blur.
    private fun inside(): List<SettingItem> = if (held.panel) {
        listOf(
            SettingsFold.label(R.string.blur_panel_title),
            panelMargin(R.string.blur_panel_margin_x, { it.marginXDp }) { l, v -> l.copy(marginXDp = v) },
            panelMargin(R.string.blur_panel_margin_y, { it.marginYDp }) { l, v -> l.copy(marginYDp = v) }
        )
    } else {
        listOf(
            SettingsFold.label(R.string.padding),
            padding(R.string.surface_padding_top, { it.top }) { r, v -> r.copy(top = v) },
            padding(R.string.surface_padding_bottom, { it.bottom }) { r, v -> r.copy(bottom = v) },
            padding(R.string.surface_padding_side, { it.side }) { r, v -> r.copy(side = v) }
        )
    }

    private fun padding(@StringRes title: Int, side: (WidgetRoom) -> Int, put: (OwnRoom, Int) -> OwnRoom) =
        rows.lookSlider(title, 0..BlurPanelConfig.PADDING_MAX_DP, { side(paddings(held.prefs())) }, rows::dp) { dp ->
            held.edit { it.withPadding(put(it.ownPadding() ?: OwnRoom(), dp)) }
        }.nested()

    private fun panelMargin(
        @StringRes title: Int,
        get: (BlurPanelConfig) -> Int,
        put: (BlurPanelConfig, Int) -> BlurPanelConfig
    ) = rows.lookSlider(title, 0..BlurPanelConfig.MARGIN_MAX_DP, { get(held.look()) }, rows::dp) { dp ->
        held.edit { put(it, dp) }
    }.nested()

    // The content's zoom; none for a panel, which has no content.
    private fun scale(): SettingItem? = if (held.panel) {
        null
    } else {
        rows.slider(
            R.string.widget_scale, WidgetScale.MIN..WidgetScale.MAX step WidgetScale.STEP,
            { held.item()?.let(WidgetScale::percent) ?: WidgetScale.NONE },
            HeldRows.Shown(rows::percent, note = held::wholeStack)
        ) { held.viewModel.setWidgetScale(held.target.itemId, it) }.blockedWhen(held.locked)
    }

    // Its own steps for moves and resizes (WidgetUnits); Default follows
    // Grid precision, its step in brackets. One for a stack.
    private fun precision(): SettingItem {
        val levels: List<Int?> = listOf(null) + WidgetUnits.LEVELS.filter { it > 1 }
        val row = rows.choiceText(
            R.string.widget_precision, levels,
            { level ->
                val prefs = held.prefs()
                if (level == null) {
                    context.getString(
                        R.string.widget_precision_default,
                        WidgetPrecisionText.step(context, prefs, prefs.widgetPrecision)
                    )
                } else {
                    WidgetPrecisionText.step(context, prefs, level)
                }
            },
            { held.item()?.widgetPrecision }
        ) { held.viewModel.setWidgetPrecision(held.target.itemId, it) }
        return SettingItem.Row(
            row.title,
            subtitle = { prefs ->
                val said = listOfNotNull(row.subtitle(prefs), held.wholeStack())
                said.joinToString(context.getString(R.string.separator))
            },
            onClick = row.onClick
        ).blockedWhen(held.locked)
    }

    // The room it has: its own sides over the surface's.
    fun margins(prefs: LauncherPrefs): WidgetRoom = WidgetRoom.margin(prefs, held.item()?.ownMargins)

    private fun paddings(prefs: LauncherPrefs): WidgetRoom =
        if (held.panel) WidgetRoom.NONE else held.basePadding(prefs).over(held.look().ownPadding())

    private fun summary(prefs: LauncherPrefs): String {
        val margin = margins(prefs)
        val padding = paddings(prefs)
        return SettingsFold.pair(context, R.string.widget_margin, margin.side, margin.top) +
            context.getString(R.string.separator) +
            SettingsFold.pair(context, R.string.padding, padding.side, padding.top)
    }
}

// Its long-press menu's Fine positioning, at home on the widget itself, for one
// behind the status bar, which no finger can hold.
private fun HeldWidget.finePosition(): SettingItem = SettingItem.Row(
    R.string.fine_position,
    subtitle = { wholeStack() },
    onClick = { FinePositionAsk.send(context, target.itemId) },
    visibleIf = { item()?.takesFinePositioning == true }
).blockedWhen(locked)
