package com.jwlei.nebula.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.SheetOrderPageBinding
import com.jwlei.nebula.ui.AppTraySheet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.SettingsContext
import com.jwlei.nebula.ui.Sheets
import com.jwlei.nebula.ui.settings.preview.ScreenSample

// Nebula: what stands down a screen dragged into order, a page of its own:
// that screen in small over the rows, drawn anew at each drop. The home
// screen's order (HomeBarOrderRow) and the app drawer's (DrawerBarOrderRow).
internal class OrderPage<T>(
    private val kind: PreviewKind,
    private val pieces: Pieces<T>,
    private val write: (LauncherPrefs) -> Unit,
    // A line under the rows, 0 for none.
    private val note: (LauncherPrefs) -> Int
) {

    // What is put in order: how each is named, those there are as they stand
    // now, and the settings with one moved to a place among them.
    class Pieces<T>(
        val label: (T) -> Int,
        val icon: (T) -> Int,
        val shown: (LauncherPrefs) -> List<T>,
        val moved: (LauncherPrefs, T, Int) -> LauncherPrefs
    )

    fun open(context: Context, viewModel: LauncherViewModel) {
        // Kept here: what a move stores comes back only once it is written.
        var prefs = viewModel.state.value.prefs
        val look = PickerLook.of(context, prefs)
        val colors = SettingsContext.of(context, prefs)
        val binding = SheetOrderPageBinding.inflate(LayoutInflater.from(colors))
        val sheet = Sheets.open(colors)
        binding.orderTitle.setText(R.string.drawer_bar_order)
        binding.orderTitle.setTextColor(look.ink)
        binding.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
        note(prefs).takeIf { it != 0 }?.let(binding.orderNote::setText)
        binding.orderNote.isVisible = note(prefs) != 0
        binding.orderNote.setTextColor(look.muted)
        place(binding, sideBySide = colors.resources.displayMetrics.run { widthPixels > heightPixels })

        val sample = ScreenSample.of(colors, kind, viewModel, sheet)
        binding.orderStage.addView(sample.view, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        sample.show(prefs)
        binding.orderRows.background = look.plate(look.card, CARD_RADIUS_DP)
        OrderRows(binding.orderRows, pieces.label, pieces.icon) { piece, to ->
            prefs = pieces.moved(prefs, piece, to)
            write(prefs)
            sample.show(prefs)
            pieces.shown(prefs)
        }.draw(pieces.shown(prefs))

        sheet.setContentView(binding.root)
        look.sheet(sheet)
        Sheets.fullPage(sheet)
        AppTraySheet.fillBars(sheet, look)
        sheet.show()
    }

    // The preview has what the rows leave. Under each other they would leave a
    // low screen none.
    private fun place(binding: SheetOrderPageBinding, sideBySide: Boolean) {
        binding.orderStage.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f)
        if (!sideBySide) return
        binding.orderBody.orientation = LinearLayout.HORIZONTAL
        binding.orderStage.layoutParams = LinearLayout.LayoutParams(0, MATCH_PARENT, 1f)
        binding.orderScroll.layoutParams =
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { gravity = Gravity.CENTER_VERTICAL }
    }

    private companion object {
        const val CARD_RADIUS_DP = 20
    }
}
