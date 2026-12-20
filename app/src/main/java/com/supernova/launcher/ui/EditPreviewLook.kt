package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the Edit sheet's icon preview (AppEditSheet, FolderEditSheet)
// standing as the item does where it is: on the wallpaper for the home
// screen, on its dock's own panel in a dock (DockPlate), and its name in
// the labels' look there (LabelStyler), or none where that place shows no
// names. The sheet's hidden-label switch then only hides a name shown.
object EditPreviewLook {

    // Where the item sits: its names' context and, in a dock, which dock.
    class Place(val labels: LabelContext, val dock: SurfaceId? = null) {
        companion object {
            val HOME = Place(LabelContext.DESKTOP)
            val DOCK = Place(LabelContext.DOCK, SurfaceId.DOCK)
            val DRAWER_DOCK = Place(LabelContext.DRAWER, SurfaceId.DRAWER_DOCK)

            // A placed item's: in the dock, or on the home screen (a folder's
            // member too, its card not drawn here). None, a drawer app's:
            // as the home screen draws it.
            fun of(item: LauncherItem?): Place = if (item?.container == ContainerType.DOCK) DOCK else HOME
        }
    }

    // Once, before the preview first renders.
    fun dress(binding: SheetAppEditBinding, prefs: LauncherPrefs, place: Place) {
        val slot = binding.previewIcon.parent as? View ?: return
        val plated = place.dock?.let { DockPlate.dress(slot, prefs, it) } == true
        val pad = if (plated) slot.context.dp(PLATE_PAD_DP) else 0
        slot.setPadding(pad, pad, pad, pad)
        val label = binding.previewLabel
        val onWallpaper = !plated && place.dock != SurfaceId.DRAWER_DOCK
        LabelStyler.apply(label, prefs, onWallpaper, context = place.labels)
        // The drawer dock's names are in its own text colour (DrawerDockRow).
        if (place.dock == SurfaceId.DRAWER_DOCK) {
            label.setTextColor(Styles.resolve(label.context, prefs).of(SurfaceId.DRAWER_DOCK).text)
        }
        if (!shown(prefs, place)) label.visibility = View.GONE
    }

    // Whether the place draws names at all.
    private fun shown(prefs: LauncherPrefs, place: Place): Boolean = when (place.dock) {
        SurfaceId.DOCK -> prefs.dockLabels
        SurfaceId.DRAWER_DOCK -> prefs.drawerLabels && DrawerExtras.of(prefs).dock.labels
        else -> prefs.showLabels
    }

    // Room between the dock's panel and the icon.
    private const val PLATE_PAD_DP = 10
}
