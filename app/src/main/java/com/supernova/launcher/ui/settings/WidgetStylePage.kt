package com.supernova.launcher.ui.settings

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetScale
import com.supernova.launcher.data.ownMargins
import com.supernova.launcher.ui.settings.preview.ShownWidget
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.BlurPanels

// Nebula: one widget's page, opened from its long-press menu's Style: the
// rows every surface page has, in their order, for this widget alone (where
// its colours come from, its colours through the Style sheet, its corners
// and border, its margins and padding), then what only a widget has (its
// scale and precision, its content's blur, its shadows) and what its kind
// has (a Clock's, a stack's, one of Nebula's own widgets'). Each change is
// the widget's at once; Reset to default takes them all back, with Undo.
// Its preview is this widget as the home screen draws it (WidgetPagePreview).
internal class WidgetStylePage(private val host: ItemPage.Host, target: WidgetTarget) : ItemPage {

    private val held = HeldWidget(host, target)
    private val rows = HeldRows(host.context, host.actions.pickChoice)
    private val clock = ClockRows(held, rows)
    private val stack = StackRows(held, rows)
    private val own = OwnWidgetRows(held, rows)

    override val section: SettingsSection by lazy {
        SettingsSection(
            TITLE,
            listOf(SettingItem.Preview(PreviewKind.WIDGETS)) +
                WidgetLookRows(held, rows, host.actions).rows() +
                WidgetRoomRows(held, rows).rows() +
                WidgetEffectRows(held, rows, host.actions).rows() +
                clock.rows() + stack.rows() + own.rows() +
                SettingItem.Row(R.string.reset_to_default, onClick = ::reset).leadingCard()
        )
    }

    // "Widgets · Clock"; the widget gone, the page's own name.
    override fun title(): String {
        val name = held.name() ?: return host.context.getString(TITLE)
        return host.context.getString(R.string.widget_style_title, name)
    }

    // The preview's prefs: this widget's margins, corners and steps.
    override fun shown(prefs: LauncherPrefs): LauncherPrefs {
        val item = held.item()
        val room = WidgetRoom.margin(prefs, item?.ownMargins)
        return SurfaceSpacing.with(prefs, SurfaceId.WIDGETS) {
            it.copy(marginTop = room.top, marginBottom = room.bottom, marginSide = room.side)
        }.copy(
            widgetCornerRadius = held.look().cornerDp,
            widgetPrecision = item?.widgetPrecision ?: prefs.widgetPrecision
        )
    }

    override fun offerReset(anchor: View) =
        host.resets.offerOne(anchor, host.context.getString(R.string.reset_to_default), ::reset)

    override fun key(): String = held.target.key()

    override val widget = ShownWidget(
        held.id,
        { WidgetRoom.margin(held.prefs(), held.item()?.ownMargins) },
        { (held.item()?.let(WidgetScale::percent) ?: WidgetScale.NONE) / WidgetScale.NONE.toFloat() }
    )

    // Everything back to the default, its layout too unless the home screen
    // is locked; Undo puts back what it had.
    private fun reset() {
        val before = WidgetSnapshot.take(held)
        // A panel goes back to the panel's default, any other widget to no look.
        if (held.panel) {
            BlurPanels.save(held.context, held.id, BlurPanelConfig())
        } else {
            BlurPanels.remove(held.context, intArrayOf(held.id))
        }
        clock.reset()
        own.reset()
        if (!held.prefs().desktopLocked) {
            stack.reset()
            held.viewModel.setWidgetMargins(held.target.itemId, null)
            held.viewModel.setWidgetScale(held.target.itemId, null)
            held.viewModel.setWidgetPrecision(held.target.itemId, null)
        }
        held.refresh()
        host.resets.offerUndoOf(host.context.getString(R.string.widget_style_reset_done)) { before.restore(held) }
    }

    companion object {
        // The page's name in the catalogue's terms: kept apart from the
        // Widgets page, out of search and the main list.
        val TITLE = R.string.widget_style_page
    }
}
