package com.supernova.launcher.ui.settings.preview

import android.os.Build
import com.supernova.launcher.ui.theme.ContrastRatio
import com.supernova.launcher.ui.theme.Styles

// Nebula: the labels of a preview that stands for the home screen are drawn
// for the wallpaper (white, its light default). On a colour sheet before
// Android 11 there is no wallpaper under them: no picture of it is drawn
// there (BackdropDrawable.drawPicture), and the sheet's page is solid, where
// the Settings window shows the real wallpaper through. There they follow
// the plate they are drawn on, the sheet's page under the surface's tint.
internal object PlateLabels {

    // Whether a preview's labels have the wallpaper behind them.
    fun wallpaperShown(framed: Boolean, sdk: Int = Build.VERSION.SDK_INT): Boolean =
        !framed || sdk >= Build.VERSION_CODES.R

    // The label's own colour where it reads on the plate, else dark or light
    // ink, whichever reads better there.
    fun on(plate: Int, label: Int): Int = ContrastRatio.readable(label, plate, dark = Styles.DARK_TEXT)
}
