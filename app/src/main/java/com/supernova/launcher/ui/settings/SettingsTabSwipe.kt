package com.supernova.launcher.ui.settings

import android.view.View
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.databinding.ActivitySettingsBinding
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.TabSwipeDrag
import kotlin.math.abs

// Both tabs use the same live list. Slide the other tab's first rows in
// beside it, then let the usual tab selection take over on landing.
internal class SettingsTabSwipe(
    binding: ActivitySettingsBinding,
    private val previews: PreviewController,
    private val cards: SettingsGroupDecoration,
    // Nebula: the live list's rows, whose open groups the other tab's open too.
    private val live: SettingsAdapter,
    private val other: () -> Page
) : TabSwipeDrag.Host {
    // Nebula: a tab's rows, with the page they are of (SettingsAdapter.submit).
    class Page(val items: List<SettingItem>, @StringRes val title: Int = 0)

    private val tabs = binding.settingsTabs
    private val list = binding.settingsRecycler
    private val incoming = binding.tabPreview
    private val rows = SettingsAdapter(previews)
    private val background = SettingsGroupDecoration(list.context, rows)
    private val drag = TabSwipeDrag(list, this)
    private var from = 0
    private var side = 1
    var enabled = false

    // Nebula: the other tab has slid in and its page is being shown.
    var landing = false
        private set

    init {
        incoming.layoutManager = LinearLayoutManager(list.context)
        incoming.itemAnimator = null
        incoming.adapter = rows
        incoming.addItemDecoration(background)
        list.addOnItemTouchListener(drag)
    }

    // Finish before the next press is hit-tested, even if the live list
    // is still off to one side.
    fun finishSettle() = drag.settle.end()

    override fun swipeable() = enabled && list.scrollState != RecyclerView.SCROLL_STATE_DRAGGING

    override fun animate() = Animations.enabled(previews.latestPrefs)

    override fun hasTab(delta: Int) = delta == side

    override fun onMoving(moving: Boolean) {
        if (!moving) {
            incoming.isVisible = false
            return
        }
        from = tabs.current
        val rtl = tabs.layoutDirection == View.LAYOUT_DIRECTION_RTL
        side = if ((from == 0) != rtl) 1 else -1
        background.cardColor = cards.cardColor
        background.dividerColor = cards.dividerColor
        // Nebula: open groups look on the way in as they do once landed.
        background.tintFallbackColor = cards.tintFallbackColor
        background.accentColor = cards.accentColor
        rows.openFolds = live.openFolds
        val page = other()
        rows.submit(page.items, previews.latestPrefs, page = page.title, tiled = true)
        incoming.translationX = side * list.width.toFloat()
        incoming.isVisible = true
    }

    override fun onOffset(offset: Float) {
        incoming.translationX = side * list.width + offset
        val progress = (-side * offset / list.width.coerceAtLeast(1)).coerceIn(0f, 1f)
        tabs.follow(abs(from - progress))
    }

    override fun onLanded(delta: Int) {
        list.translationX = 0f
        incoming.isVisible = false
        if (enabled && tabs.current == from) {
            landing = animate()
            tabs.onPick(1 - from)
            landing = false
        } else {
            // Another page came while it slid.
            tabs.follow(tabs.current.toFloat())
        }
    }
}
