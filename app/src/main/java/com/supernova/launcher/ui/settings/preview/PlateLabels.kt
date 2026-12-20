package com.supernova.launcher.ui.settings.preview

import android.os.Build
import com.supernova.launcher.ui.theme.ContrastRatio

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
    fun on(plate: Int, label: Int): Int = when {
        ContrastRatio.of(label, plate) >= MIN_CONTRAST -> label
        ContrastRatio.of(DARK_INK, plate) >= ContrastRatio.of(LIGHT_INK, plate) -> DARK_INK
        else -> LIGHT_INK
    }

    // As much as a label's text needs to be made out at its small size.
    private const val MIN_CONTRAST = 3.0
    private const val DARK_INK = com.supernova.launcher.ui.theme.Styles.DARK_TEXT
    private const val LIGHT_INK = 0xFFFFFFFF.toInt()
}
