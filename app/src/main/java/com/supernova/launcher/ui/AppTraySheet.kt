package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.databinding.SheetAppTrayBinding

// Nebula: how an AppChecklist's page looks and sits; what is listed and
// picked is the checklist's own.
object AppTraySheet {

    fun show(dialog: BottomSheetDialog, views: SheetAppTrayBinding, look: PickerLook) {
        paint(views, look)
        dialog.setContentView(views.root)
        look.sheet(dialog)
        Sheets.fullPage(dialog)
        fillBars(dialog, look)
        fit(dialog, views)
        dialog.show()
    }

    // Which of the two lists shows.
    fun mark(views: SheetAppTrayBinding, look: PickerLook, short: Boolean) {
        fun mark(choice: TextView, chosen: Boolean) {
            choice.setTextColor(look.ink)
            choice.background = look.plate(if (chosen) look.tinted else Color.TRANSPARENT, CHOICE_RADIUS_DP)
            choice.isSelected = chosen
        }
        mark(views.appTrayFew, short)
        mark(views.appTrayAll, !short)
    }

    // The page's colour behind the system bars too, where the launcher would
    // show, with bar icons that read on it.
    private fun fillBars(dialog: BottomSheetDialog, look: PickerLook) {
        dialog.findViewById<View>(com.google.android.material.R.id.container)?.setBackgroundColor(look.page)
        val window = dialog.window ?: return
        window.statusBarColor = look.page
        val light = ColorUtils.calculateLuminance(look.page) > LIGHT_PAGE
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }

    // Above the keyboard.
    private fun fit(dialog: BottomSheetDialog, views: SheetAppTrayBinding) {
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        // Where the window isn't resized for the keyboard, it is left room;
        // the sheet itself already clears the navigation bar.
        ViewCompat.setOnApplyWindowInsetsListener(views.root) { root, insets ->
            val bar = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            root.updatePadding(bottom = (keyboard - bar).coerceAtLeast(0))
            insets
        }
    }

    private fun paint(views: SheetAppTrayBinding, look: PickerLook) {
        views.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
        views.appTrayTitle.setTextColor(look.ink)
        views.appTrayName.setTextColor(look.ink)
        views.appTrayName.setHintTextColor(look.muted)
        views.appTrayPencil.imageTintList = ColorStateList.valueOf(look.muted)
        views.appTrayEmpty.setTextColor(look.muted)
        look.search(views.appTraySearch)
        views.appTrayCancel.setTextColor(look.ink)
        views.appTrayCancel.backgroundTintList = ColorStateList.valueOf(look.card)
        views.appTraySave.setTextColor(look.onAccent)
        views.appTraySave.backgroundTintList = ColorStateList.valueOf(look.accent)
        views.appTray.look = look
    }

    private const val LIGHT_PAGE = 0.5
    private const val CHOICE_RADIUS_DP = 24
}
