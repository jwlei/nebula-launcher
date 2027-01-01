package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.DragWaits
import com.jwlei.nebula.ui.HoldDelay
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: General settings' Touch and hold: how long a hold takes to open a
// menu, to start a drag and to open a padlock, and the waits of a drag (HoldDelay). Gestures and
// Long-press menu lead here too (SeeAlso).
internal class HoldRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {
    fun all(): List<SettingItem> = listOf(SettingItem.Header(R.string.group_hold), menu(), drag(), unlock(), waits())

    fun menu(): SettingItem = SettingItem.Slider(
        R.string.hold_menu, min = 0, max = HoldSteps.LAST,
        get = { HoldSteps.of(it.gestures.holdMenuMs) },
        set = { viewModel.set(Pref.holdMenuMs, HoldSteps.ms(it)) },
        display = { time(it, R.string.hold_menu_android) },
        note = { context.getString(R.string.hold_menu_note) }
    ).searchableBy(R.string.hold_keywords)

    private fun drag(): SettingItem = SettingItem.Slider(
        R.string.hold_drag, min = 0, max = HoldSteps.LAST,
        get = { HoldSteps.of(it.gestures.holdDragMs) },
        set = { viewModel.set(Pref.holdDragMs, HoldSteps.ms(it)) },
        display = { time(it, R.string.hold_drag_with_menu) },
        note = { context.getString(R.string.hold_drag_note) }
    ).searchableBy(R.string.hold_keywords)

    private fun unlock(): SettingItem = SettingItem.Slider(
        R.string.hold_unlock, min = 0, max = UnlockSteps.LAST,
        get = { UnlockSteps.of(it.gestures.holdUnlockMs) },
        set = { viewModel.set(Pref.holdUnlockMs, UnlockSteps.ms(it)) },
        display = { ms(UnlockSteps.ms(it)) },
        note = { context.getString(R.string.hold_unlock_note) }
    ).searchableBy(R.string.hold_keywords)

    private fun waits(): SettingItem = SettingsCatalogue.Rows(context, viewModel, actions).choice(
        R.string.drag_waits, DragWaits.entries, { it.gestures.dragWaits }, { EnumLabels.of(it) },
        subtitle = {
            val now = context.getString(EnumLabels.of(it.gestures.dragWaits))
            context.getString(R.string.drag_waits_summary, now)
        }
    ) { viewModel.set(Pref.dragWaits, it) }

    private fun time(step: Int, unset: Int): String =
        if (step == 0) context.getString(unset) else ms(HoldSteps.ms(step))

    private fun ms(time: Int): String = context.getString(R.string.hold_ms, time)
}

// The bar's steps: the first is no time of its own, the rest go up from
// HoldDelay.MIN_MS to HoldDelay.MAX_MS.
internal object HoldSteps {
    private const val STEP_MS = 5
    const val LAST = (HoldDelay.MAX_MS - HoldDelay.MIN_MS) / STEP_MS + 1

    fun ms(step: Int): Int = if (step <= 0) HoldDelay.DEFAULT else HoldDelay.MIN_MS + (step - 1) * STEP_MS

    fun of(ms: Int): Int =
        if (ms <= HoldDelay.DEFAULT) 0 else ((ms - HoldDelay.MIN_MS) / STEP_MS + 1).coerceIn(1, LAST)
}

// A padlock's bar, which always has a time: from HoldDelay.UNLOCK_MIN_MS to
// HoldDelay.UNLOCK_MAX_MS.
internal object UnlockSteps {
    private const val STEP_MS = 50
    const val LAST = (HoldDelay.UNLOCK_MAX_MS - HoldDelay.UNLOCK_MIN_MS) / STEP_MS

    fun ms(step: Int): Int = HoldDelay.UNLOCK_MIN_MS + step * STEP_MS

    fun of(ms: Int): Int = ((ms - HoldDelay.UNLOCK_MIN_MS) / STEP_MS).coerceIn(0, LAST)
}
