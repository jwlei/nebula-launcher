package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.BlurSupport
import com.supernova.launcher.ui.FolderBehind
import com.supernova.launcher.ui.FolderBehindIn
import com.supernova.launcher.ui.FolderBehindParts
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: Folders' Behind an open folder (ui/FolderBehindParts), over the
// rows of each part it is set to: how much (ui/FolderBehind), and on which
// folders (ui/FolderBehindIn).
internal class FolderBehindRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    fun all(): List<SettingItem> = listOf(head()) +
        listOf(dim(), place(R.string.folder_behind_dim_in, FolderBehindIn::ofDim) { copy(folderDimIn = it) })
            .onEach { it.under(FolderBehindParts::darkens) } +
        listOf(
            blur(),
            place(R.string.folder_behind_blur_in, FolderBehindIn::ofBlur) { copy(folderBlurIn = it) }
                .blockedWhen { cantBlur() }
        ).onEach { it.under(FolderBehindParts::blurs) }

    private fun head(): SettingItem = rows.choice(
        R.string.folder_behind, FolderBehindParts.entries, FolderBehindParts::of, { EnumLabels.of(it) },
        subtitle = { prefs ->
            val now = FolderBehindParts.of(prefs)
            joined(EnumLabels.of(now), cantBlur().takeIf { now.blurs })
        }
    ) { picked -> viewModel.setAll(picked.writes(viewModel.state.value.prefs)) }
        // With the amounts: the parts read from them as well.
        .resettable(
            RowReset({ a, b -> stored(a) != stored(b) }) {
                viewModel.setAll(FolderBehindParts.restored(viewModel.state.value.prefs, from = it))
            }
        ).searchableBy(R.string.folder_behind_keywords)

    // Unset, the shade is the way of opening's own, and a reset puts that
    // back rather than the number it reads as. Off is the row's over it.
    private fun dim(): SettingItem = SettingItem.Slider(
        R.string.folder_behind_dim,
        min = 1, max = FolderBehind.DIM_MAX,
        get = { FolderBehind.dimOf(it) },
        set = { viewModel.set(Pref.folderDim, it) },
        display = { offOrPercent(context, it) },
        preview = { p, v -> p.copy(folderDim = v) }
    ).resettable(
        RowReset({ a, b -> a.folderDim != b.folderDim }) { viewModel.set(Pref.folderDim, it.folderDim) }
    ).searchableBy(R.string.folder_behind_keywords)

    private fun blur(): SettingItem = SettingItem.Slider(
        R.string.folder_behind_blur,
        min = 1, max = FolderBehind.BLUR_MAX,
        get = { it.folderBehindBlur },
        set = { viewModel.set(Pref.folderBehindBlur, it) },
        display = { offOrPercent(context, it) },
        preview = { p, v -> p.copy(folderBehindBlur = v) },
        note = { BlurSupport.of(context).note?.let(context::getString) }
    ).blockedWhen { cantBlur() }.searchableBy(R.string.folder_behind_keywords)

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

    private fun SettingItem.under(part: (FolderBehindParts) -> Boolean): SettingItem =
        hiddenWhen { dependsOn(R.string.folder_behind, !part(FolderBehindParts.of(it))) }.nested()

    private fun cantBlur(): Int? =
        R.string.folder_behind_blur_unsupported.takeUnless { BlurSupport.of(context).canBlur }

    private fun joined(@StringRes value: Int, @StringRes why: Int?): String =
        listOfNotNull(value, why).joinToString(context.getString(R.string.separator)) { context.getString(it) }

    private fun stored(prefs: LauncherPrefs) = FolderBehindParts.of(prefs) to
        DrawerExtras.of(prefs).let { it.folderDimOff to it.folderBlurOff }
}
