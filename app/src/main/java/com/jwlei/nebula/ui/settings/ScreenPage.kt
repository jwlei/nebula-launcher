package com.jwlei.nebula.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.annotation.StringRes
import com.jwlei.nebula.databinding.SheetScreenPageBinding
import com.jwlei.nebula.ui.AppTraySheet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.SettingsContext
import com.jwlei.nebula.ui.Sheets
import com.jwlei.nebula.ui.settings.preview.ScreenSample

// Nebula: a settings page about a whole screen, the home screen or the app
// drawer: that screen in small, as large as there is room for, and what is set
// on it under it. Its order is dragged there (ArrangementPage) and its
// distances are (SpacingPage).
internal class ScreenPage(context: Context, kind: PreviewKind, viewModel: LauncherViewModel, @StringRes title: Int) {

    private val prefs = viewModel.state.value.prefs
    val look = PickerLook.of(context, prefs)

    // The settings' colours, for what is made for the page.
    val colors = SettingsContext.of(context, prefs)
    val sheet = Sheets.open(colors)
    val sample = ScreenSample.of(colors, kind, viewModel, sheet)
    private val binding = SheetScreenPageBinding.inflate(LayoutInflater.from(colors))

    init {
        binding.screenTitle.setText(title)
        binding.screenTitle.setTextColor(look.ink)
        binding.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
        binding.screenStage.addView(
            sample.view, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER)
        )
        sample.show(prefs)
    }

    // under: what is set, as tall as it is, or with a share the part of the
    // page's height it has while the screen has the rest. Beside each other on
    // a phone on its side: under it a low screen would leave the sample none.
    fun show(under: View, share: Float = 0f) {
        val sideBySide = colors.resources.displayMetrics.run { widthPixels > heightPixels }
        binding.screenBody.orientation = if (sideBySide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        binding.screenStage.layoutParams = when {
            sideBySide -> LinearLayout.LayoutParams(0, MATCH_PARENT, 1f)
            else -> LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f - share)
        }
        val params = when {
            sideBySide -> LinearLayout.LayoutParams(0, if (share > 0f) MATCH_PARENT else WRAP_CONTENT, 1f)
            share > 0f -> LinearLayout.LayoutParams(MATCH_PARENT, 0, share)
            else -> LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        }
        binding.screenBody.addView(under, params.apply { gravity = Gravity.CENTER_VERTICAL })

        sheet.setContentView(binding.root)
        look.sheet(sheet)
        Sheets.fullPage(sheet)
        AppTraySheet.fillBars(sheet, look)
        sheet.show()
    }
}
