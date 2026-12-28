package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.children
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderScene
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.settings.FolderStyleRows
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the folder window of FolderPreviewView, small, in the folder
// window's colour and corners: its apps over their names and its own, both as
// bars.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderPreviewCard(context: Context, prefs: LauncherPrefs, icons: List<Drawable>) :
    LinearLayout(context), FolderScene.Apps {

    private val density = resources.displayMetrics.density
    private val look = Styles.resolve(context, prefs).of(SurfaceId.FOLDER)
    private val name = bar(NAME_DP)
    private val shown = icons.take(COLUMNS * ROWS)
    private val apps = shown.mapIndexed(::tile)
    private val drawn = ItemIcons.iconMembers(context, prefs, FolderStyleRows.opening(prefs, null), apps.map { it.id })

    val cornerPx = FolderBackdrop.cornerDp(look) * density * CORNER_SHARE

    // The icons of the apps the folder's icon draws, in its order.
    val iconApps: List<Drawable> = drawn.map { shown[it.toInt()].copyFor(resources) }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        elevation = ELEVATION_DP * density
        background = GradientDrawable().apply {
            cornerRadius = cornerPx
            setColor(look.surface)
        }
        val pad = px(PAD_DP)
        setPadding(pad, pad, pad, pad)
        apps.chunked(COLUMNS).forEach { chunk ->
            val row = LinearLayout(context)
            chunk.forEach { row.addView(it.view) }
            addView(row, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }
        addView(name, LayoutParams(px(NAME_DP), px(BAR_DP)).apply { topMargin = pad / 2 })
    }

    override fun tiles() = apps
    override fun holds(tile: FolderScene.Tile) = true
    override val beside: List<View> get() = listOf(name)
    override val frame: View? get() = null
    override fun inIcon() = drawn

    // Closed, with nothing left on it of the last opening.
    fun rest() {
        visibility = INVISIBLE
        translationX = 0f
        translationY = 0f
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
        outlineProvider = ViewOutlineProvider.BACKGROUND
        clipToOutline = false
        children.forEach { it.alpha = 1f }
    }

    private fun tile(index: Int, icon: Drawable): FolderScene.Tile {
        val image = ImageView(context).apply { setImageDrawable(icon.copyFor(resources)) }
        val label = bar(LABEL_DP)
        val side = px(MotionPreviewParts.ICON_DP)
        val tile = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val pad = px(TILE_PAD_DP)
            setPadding(pad, pad / 2, pad, pad / 2)
            addView(image, LayoutParams(side, side))
            addView(label, LayoutParams(px(LABEL_DP), px(BAR_DP)).apply { topMargin = px(BAR_DP) })
        }
        return FolderScene.Tile(index.toString(), tile, image, label)
    }

    private fun bar(widthDp: Int) = View(context).apply {
        background = GradientDrawable().apply {
            cornerRadius = widthDp * density
            setColor(BAR_ALPHA or (look.text and RGB))
        }
    }

    private fun px(dp: Int): Int = (dp * density).toInt()

    private companion object {
        const val COLUMNS = 3
        const val ROWS = 2
        // The window is about this much of its own size here.
        const val CORNER_SHARE = 0.75f
        const val ELEVATION_DP = 6f
        const val PAD_DP = 10
        const val TILE_PAD_DP = 10
        const val NAME_DP = 56
        const val LABEL_DP = 28
        const val BAR_DP = 5
        const val BAR_ALPHA = 0x66000000
        const val RGB = 0xFFFFFF
    }
}

// The catalogue's drawables are shared: each view gets one of its own.
internal fun Drawable.copyFor(resources: android.content.res.Resources): Drawable =
    constantState?.newDrawable(resources)?.mutate() ?: this
