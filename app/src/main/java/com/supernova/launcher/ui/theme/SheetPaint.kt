package com.supernova.launcher.ui.theme

import android.graphics.drawable.GradientDrawable
import android.view.View

// Nebula: the drawer's sheet, or Search by index's, painted from its style:
// its colour (or the wallpaper gradient picked for it) and its border, on
// the sides it runs along. Shared by the sheet (DrawerController) and its
// settings previews, so the two never paint it apart.
object SheetPaint {

    // view: the one whose background is the sheet's shape. The colour goes
    // into that shape rather than a new one, so its corners survive.
    fun paint(view: View, resolved: ResolvedSurface, surface: SurfaceId) {
        SurfaceGradients.fill(view.background?.mutate() as? GradientDrawable, surface, resolved.surface)
        SurfaceBorder.apply(view, resolved.outline, view.resources.displayMetrics.density)
    }
}
