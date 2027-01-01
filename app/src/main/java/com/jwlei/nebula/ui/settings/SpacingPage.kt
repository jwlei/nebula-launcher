package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import androidx.core.view.doOnPreDraw
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.theme.SettingsColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: every distance down a screen, a page of its own: that screen in small
// over the bars (ScreenPage), which follows the one being moved and marks its
// stretch with the previews' dots (MeasureMark). Its rows stay the settings
// page's (SettingsFold.onPage), so the search, Changed settings and the page's
// reset have them as any other.
internal class SpacingPage(
    private val kind: PreviewKind,
    private val viewModel: LauncherViewModel,
    // openRow leads to a row on another page, for one greyed until that is set.
    private val actions: SettingsCatalogue.Actions
) {

    // at: the title of the row to land on, 0 for none.
    fun open(context: Context, rows: List<SettingItem>, @StringRes at: Int) {
        val page = ScreenPage(context, kind, viewModel, R.string.home_spacing)
        val previews = PreviewController(viewModel)
        val adapter = SettingsAdapter(previews)
        val list = RecyclerView(page.colors)
        list.layoutManager = LinearLayoutManager(page.colors)
        list.adapter = adapter
        list.itemAnimator = null
        list.clipToPadding = false
        list.setPadding(0, 0, 0, page.colors.dp(FOOT_DP))
        list.addItemDecoration(cards(page, adapter))
        adapter.onShowNeeded = { needed ->
            page.sheet.dismiss()
            actions.openRow(needed.page, needed.row)
        }
        adapter.holdOf = { item, prefs -> actions.holdOf(item, prefs, list) }
        previews.attach(page.sample)
        // Under a head that doesn't show, as they are nested under one there.
        val head = SettingItem.Row(0, onClick = {}, visibleIf = { false })
        adapter.submit(listOf(head) + rows, viewModel.state.value.prefs)
        follow(page, previews, adapter)
        page.show(list, LIST_SHARE)
        if (at != 0) list.doOnPreDraw { land(list, adapter, RowSpot(at)) }
    }

    // Each change as it is saved. Not while a bar is held: the sample shows
    // where that is.
    private fun follow(page: ScreenPage, previews: PreviewController, adapter: SettingsAdapter) {
        page.sheet.lifecycleScope.launch {
            viewModel.state.map { it.prefs }.distinctUntilChanged().drop(1).collect { prefs: LauncherPrefs ->
                adapter.updatePrefs(prefs)
                if (!previews.isTracking) page.sample.show(prefs)
            }
        }
    }

    private fun land(list: RecyclerView, adapter: SettingsAdapter, spot: RowSpot) {
        val position = adapter.reveal(spot)
        if (position < 0) return
        (list.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(position, list.context.dp(LANDING_DP))
        list.post { adapter.notifyItemChanged(position) }
    }

    private fun cards(page: ScreenPage, adapter: SettingsAdapter): RecyclerView.ItemDecoration =
        SettingsGroupDecoration(page.colors, adapter).apply {
            cardColor = page.look.card
            accentColor = page.look.accent
            tintFallbackColor = page.look.muted
            dividerColor = ColorUtils.setAlphaComponent(page.look.ink, SettingsColors.CARD_DIVIDER_ALPHA)
        }

    private companion object {
        // The list's part of the page: the screen over it has the larger one.
        const val LIST_SHARE = 0.42f
        const val FOOT_DP = 12
        const val LANDING_DP = 24
    }
}
