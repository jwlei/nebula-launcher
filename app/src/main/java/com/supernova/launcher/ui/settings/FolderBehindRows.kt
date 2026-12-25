package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.BlurSupport
import com.supernova.launcher.ui.FolderBehind
import com.supernova.launcher.ui.FolderBehindIn
import com.supernova.launcher.ui.FolderBehindParts
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: Folders' Behind an open folder (ui/FolderBehindParts), over the two
// bars it goes by, how dark and how blurred (ui/FolderBehind), and on which
// folders each is (ui/FolderBehindIn). The bars are always there: one at 0 is
// what turns its part off, and it must not go from under the finger.
internal class FolderBehindRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    fun all(): List<SettingItem> = listOf(head()) + listOf(
        dim(),
        place(R.string.folder_behind_dim_in, FolderBehindIn::ofDim) { copy(folderDimIn = it) }
            .waitsOn(R.string.folder_behind_dim) { !FolderBehindParts.of(it).darkens },
        blur(),
        // Where the phone has no blur, that is the reason it gives.
        place(R.string.folder_behind_blur_in, FolderBehindIn::ofBlur) { copy(folderBlurIn = it) }
            .waitsOn(R.string.folder_behind_blur) { !FolderBehindParts.of(it).blurs && cantBlur() == null }
            .blockedWhen { cantBlur() }
    ).onEach { it.nested(partOf = R.string.folder_behind) }

    private fun head(): SettingItem = rows.choice(
        R.string.folder_behind, FolderBehindParts.entries, FolderBehindParts::of, { EnumLabels.of(it) },
        subtitle = { prefs ->
            val now = FolderBehindParts.of(prefs)
            joined(EnumLabels.of(now), cantBlur().takeIf { now.blurs })
        }
    ) { parts -> store { parts.picked(it) } }
        // As its bars go back, amounts and all.
        .resettable(
            RowReset({ a, b -> FolderBehindParts.of(a) != FolderBehindParts.of(b) }) { from ->
                store { FolderBehindParts.blurFrom(FolderBehindParts.dimFrom(it, from), from) }
            }
        ).searchableBy(R.string.folder_behind_keywords)

    // Unset, the shade is the way of opening's own, and a reset puts that
    // back rather than the number it reads as.
    private fun dim(): SettingItem = SettingItem.Slider(
        R.string.folder_behind_dim,
        min = 0, max = FolderBehind.DIM_MAX,
        get = { FolderBehind.dimOf(it) },
        set = { amount -> store { FolderBehindParts.withDim(it, amount) } },
        display = { offOrPercent(context, it) },
        preview = FolderBehindParts::withDim
    ).resettable(
        RowReset({ a, b -> storedDim(a) != storedDim(b) }) { from -> store { FolderBehindParts.dimFrom(it, from) } }
    ).searchableBy(R.string.folder_behind_keywords)

    private fun blur(): SettingItem = SettingItem.Slider(
        R.string.folder_behind_blur,
        min = 0, max = FolderBehind.BLUR_MAX,
        get = { FolderBehind.blurOf(it) },
        set = { amount -> store { FolderBehindParts.withBlur(it, amount) } },
        display = { offOrPercent(context, it) },
        preview = FolderBehindParts::withBlur,
        note = { BlurSupport.of(context).note?.let(context::getString) }
    ).resettable(
        RowReset({ a, b -> storedBlur(a) != storedBlur(b) }) { from -> store { FolderBehindParts.blurFrom(it, from) } }
    ).blockedWhen { cantBlur() }.searchableBy(R.string.folder_behind_keywords)

    // Goes on from the bar over it, which it says the place of.
    private fun place(
        @StringRes title: Int,
        current: (LauncherPrefs) -> FolderBehindIn,
        put: DrawerExtras.(FolderBehindIn) -> DrawerExtras
    ): SettingItem = rows.choice(
        title, FolderBehindIn.entries, current, { EnumLabels.of(it) },
        // The preview's folder is on the home screen, and goes without here.
        subtitle = { prefs ->
            val now = current(prefs)
            joined(EnumLabels.of(now), R.string.folder_behind_in_not_home.takeIf { now == FolderBehindIn.DRAWER })
        }
    ) { picked -> viewModel.editDrawerExtras { put(picked) } }
        .searchableBy(R.string.folder_behind_keywords).searchableBy(R.string.folder_behind_in_keywords)
        .apply { goesOn = true }

    private fun store(change: (LauncherPrefs) -> LauncherPrefs) =
        viewModel.setAll(FolderBehindParts.writes(change(viewModel.state.value.prefs)))

    private fun cantBlur(): Int? =
        R.string.folder_behind_blur_unsupported.takeUnless { BlurSupport.of(context).canBlur }

    private fun joined(@StringRes value: Int, @StringRes why: Int?): String =
        listOfNotNull(value, why).joinToString(context.getString(R.string.separator)) { context.getString(it) }

    private companion object {
        fun storedDim(prefs: LauncherPrefs) = prefs.folderDim to DrawerExtras.of(prefs).folderDimOff
        fun storedBlur(prefs: LauncherPrefs) = prefs.folderBehindBlur to DrawerExtras.of(prefs).folderBlurOff
    }
}
