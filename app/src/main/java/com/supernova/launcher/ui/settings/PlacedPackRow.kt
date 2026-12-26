package com.supernova.launcher.ui.settings

import android.graphics.drawable.Drawable
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.isInvisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.PlacedIcons
import com.supernova.launcher.databinding.ItemPlacedPackBinding
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.ownCopy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: one pack in Icons on the home screen (PlacedIconsSheet): how many of
// the apps it has an icon for, and the first few of those. Only the pictures
// shown are ever decoded: every app's in every pack was tens of MB.
internal class PlacedPackRow(
    private val views: ItemPlacedPackBinding,
    private val scope: CoroutineScope,
    // An icon of the pack's by its name, off the main thread.
    private val draw: (String) -> Drawable?
) {
    // The pack's icon for each app, by AppItemEdits.appKey; null until it is read.
    var names: Map<String, String>? = null

    private var shown: List<String> = emptyList()
    private val pictures = HashMap<String, Drawable>()
    private var drawing: Job? = null

    fun mark(picked: Boolean) {
        views.packSelected.isInvisible = !picked
        views.root.isSelected = picked
    }

    // For the apps in the ticked places. The strip is made again only when it
    // is to show other icons than it does.
    fun show(apps: List<LauncherItem>) {
        val covered = PlacedIcons.covered(apps, names ?: return)
        views.packCovers.text = views.root.context.getString(R.string.placed_icons_covers, covered.size, apps.size)
        val wanted = covered.distinct().take(PREVIEWS)
        if (wanted == shown) return
        shown = wanted
        drawing?.cancel()
        drawing = scope.launch {
            val missing = wanted - pictures.keys
            pictures += withContext(Dispatchers.Default) {
                missing.mapNotNull { name -> draw(name)?.let { name to it } }
            }
            fill(wanted.mapNotNull(pictures::get))
        }
    }

    private fun fill(icons: List<Drawable>) {
        val context = views.root.context
        views.packPreview.removeAllViews()
        icons.forEach { icon ->
            val size = LinearLayout.LayoutParams(context.dp(PREVIEW_DP), context.dp(PREVIEW_DP))
            size.marginEnd = context.dp(PREVIEW_GAP_DP)
            views.packPreview.addView(ImageView(context).apply { setImageDrawable(icon.ownCopy()) }, size)
        }
    }

    private companion object {
        const val PREVIEWS = 6
        const val PREVIEW_DP = 32
        const val PREVIEW_GAP_DP = 8
    }
}
