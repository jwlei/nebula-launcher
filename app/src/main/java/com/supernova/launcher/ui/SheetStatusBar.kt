package com.supernova.launcher.ui

import android.app.Dialog
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.shape.MaterialShapeDrawable
import com.supernova.launcher.ui.theme.ContrastRatio
import com.google.android.material.R as MaterialR

// Nebula: the status bar's icons over a sheet, dark or white, whichever reads
// on what is behind them.
//
// Material sets them too, but from inside a layout as the sheet opens, and
// the system doesn't take it in then (seen on Android 14): the window says
// dark icons and the screen shows white ones, on a light sheet that reaches
// the top.
object SheetStatusBar {

    // The sheet's own plate where it reaches up under the bar. Below it the
    // bar is over the dimmed screen, which takes white icons, or over a sheet
    // this one was opened from.
    fun darkIcons(sheetTop: Int, barHeight: Int, lightPlate: Boolean, darkIconsBelow: Boolean): Boolean =
        if (sheetTop < barHeight) lightPlate else darkIconsBelow

    // For as long as the sheet is up: the keyboard and what is typed or
    // unfolded in it move its top.
    fun follow(dialog: BottomSheetDialog) {
        val decor = dialog.window?.decorView ?: return
        val below = OpenDialogs.ownerOf(dialog.context)?.let(OpenDialogs::showingOver).orEmpty()
        var told = false
        fun tell(again: Boolean) {
            val dark = darkIcons(dialog, below)
            val bars = bars(dialog)
            if (dark == null || bars == null) return
            if (!again && dark == told && dark == bars.isAppearanceLightStatusBars) return
            told = dark
            // The window may say so already and the system not know, and the
            // same again is no change to send.
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightStatusBars = dark
        }
        decor.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> decor.post { tell(again = false) } }
        // Once more as the sheet gets the focus, its opening done.
        decor.viewTreeObserver.addOnWindowFocusChangeListener { focused ->
            if (focused) decor.post { tell(again = true) }
        }
    }

    // null before the sheet and the bar have their places.
    private fun darkIcons(dialog: BottomSheetDialog, below: List<Dialog>): Boolean? {
        val sheet = dialog.findViewById<View>(MaterialR.id.design_bottom_sheet)?.takeIf { it.isLaidOut }
        val insets = sheet?.let(ViewCompat::getRootWindowInsets) ?: return null
        val plate = sheet.backgroundTintList ?: (sheet.background as? MaterialShapeDrawable)?.fillColor
        // A full page (Sheets.fullPage) can stop just under the bar: what is
        // behind the bar there has the page's colour too.
        val fullPage = sheet.layoutParams.height == ViewGroup.LayoutParams.MATCH_PARENT
        return darkIcons(
            if (fullPage) 0 else sheet.top,
            insets.getInsets(WindowInsetsCompat.Type.statusBars()).top,
            plate != null && ContrastRatio.isLight(plate.defaultColor),
            below.any { it.isShowing && bars(it)?.isAppearanceLightStatusBars == true }
        )
    }

    private fun bars(dialog: Dialog): WindowInsetsControllerCompat? =
        dialog.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
}
