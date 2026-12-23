package com.supernova.launcher.ui.settings

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.BlurPanels

// Nebula: one widget's page, opened from its long-press menu's Style: first
// what its kind has, which is what it is about (a Folder widget's folder, a
// Clock's date and font, the settings of Nebula's other widgets), then the
// rows every surface page has, in their order, for this widget alone (where
// its colours come from, its colours through the Style sheet, its corners
// and border, its margins and padding), then what only a widget has (its
// scale and precision, its content's blur, its shadows), and last what is
// not its alone, the stack it is in. Each change
// is the widget's at once; Reset to default takes them all back but that
// folder, with Undo.
// Its preview is this widget as the home screen draws it (WidgetPagePreview).
internal class WidgetStylePage(private val host: ItemPage.Host, target: WidgetTarget) : ItemPage {

    private val held = HeldWidget(host, target)
    private val rows = HeldRows(host.context, host.actions.pickChoice, held)
    private val clock = ClockRows(held, rows)
    private val stack = StackRows(held, rows)
    private val own = OwnWidgetRows(held, rows, host.actions)
    private val folderRows = FolderWidgetRows(held, rows)

    override val section: SettingsSection by lazy {
        SettingsSection(
            TITLE,
            listOf(SettingItem.Preview(PreviewKind.WIDGETS)) +
                folderRows.rows() + clock.rows() + own.rows() + look() +
                WidgetRoomRows(held, rows).rows() +
                WidgetEffectRows(held, rows, host.actions).rows() +
                stack.rows() +
                // Nebula: it runs on the tap, so no chevron (RowLook.end).
                SettingItem.Row(
                    R.string.reset_to_default, onClick = ::reset, look = SettingItem.RowLook(end = 0)
                ).leadingCard()
        )
    }

    // Its first row has no label over it, so after the kind's rows it
    // starts a card of its own.
    private fun look(): List<SettingItem> =
        WidgetLookRows(held, rows, host.actions).rows().also { it.first().leadingCard() }

    // "Widgets · Clock"; the widget gone, the page's own name.
    override fun title(): String {
        val name = held.name() ?: return host.context.getString(TITLE)
        return host.context.getString(R.string.widget_style_title, name)
    }

    // The preview's prefs: this widget's margins, corners and steps.
    override fun shown(prefs: LauncherPrefs): LauncherPrefs = held.shown(prefs)

    override fun offerReset(anchor: View) =
        host.resets.offerOne(anchor, host.context.getString(R.string.reset_to_default), ::reset)

    override fun key(): String = held.target.key()

    override fun resumed() = own.resumed()

    override val widget = held.shownWidget()

    // Everything back to the default, its layout too unless the home screen
    // is locked; Undo puts back what it had.
    private fun reset() {
        val before = WidgetSnapshot.take(held)
        val whole = held.stacked() && !held.prefs().desktopLocked
        // A panel goes back to the panel's default, any other widget to no look.
        if (held.panel) {
            BlurPanels.save(held.context, held.id, BlurPanelConfig())
        } else {
            BlurPanels.remove(held.context, intArrayOf(held.id))
        }
        clock.reset()
        own.reset()
        folderRows.reset()
        if (!held.prefs().desktopLocked) {
            stack.reset()
            held.viewModel.setWidgetMargins(held.target.itemId, null)
            held.viewModel.setWidgetScale(held.target.itemId, null)
            held.viewModel.setWidgetPrecision(held.target.itemId, null)
        }
        held.refresh()
        val done = if (whole) R.string.widget_style_reset_stack else R.string.widget_style_reset_done
        host.resets.offerUndoOf(host.context.getString(done)) { before.restore(held) }
    }

    companion object {
        // The page's name in the catalogue's terms: kept apart from the
        // Widgets page, out of search and the main list.
        val TITLE = R.string.widget_style_page
    }
}
