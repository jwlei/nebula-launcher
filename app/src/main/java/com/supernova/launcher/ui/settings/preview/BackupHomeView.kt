package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.data.BackupHomePage
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.dp

// Nebula: a backup's home page in small, on its card under Automatic backups:
// each app and folder at its cell, each widget as a plate of its size with its
// app's icon, and the dock on a strip under them, on the wallpaper in use, as a
// backup holds none (CardWallpaper). The icons are drawn as the
// launcher draws them now (BackupIcons), not in the backup's own look, and
// without names, which could not be read at this size. A home screen that
// isn't the grid is its pieces, plates too.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class BackupHomeView(context: Context, look: PickerLook) : View(context) {

    // What it shows, and each item's icon by its id; one with none is a plain
    // plate.
    class Picture(val page: BackupHomePage, val icons: Map<String, Drawable>)

    var picture: Picture? = null
        set(value) {
            field = value
            invalidate()
        }

    private val screen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = look.tinted }
    private val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(look.card, PLATE_ALPHA)
    }
    private val area = RectF()
    private val spot = RectF()

    init {
        // The card says in words what it shows.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) screen.shader = CardWallpaper.shader(context, w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val radius = context.dp(SCREEN_RADIUS_DP).toFloat()
        val pad = context.dp(PAD_DP).toFloat()
        area.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(area, radius, radius, screen)
        val shown = picture ?: return
        val page = shown.page
        var foot = height - pad
        if (page.dock.isNotEmpty()) {
            val dockHeight = minOf((width - 2 * pad) / page.dockCols, context.dp(DOCK_ROW_DP).toFloat()) * page.dockRows
            area.set(pad, foot - dockHeight, width - pad, foot)
            canvas.drawRoundRect(area, radius - pad, radius - pad, plate)
            page.dock.forEach { draw(canvas, shown, it, page.dockCols, page.dockRows) }
            foot = area.top - pad
        }
        area.set(pad, pad, width - pad, foot)
        page.tiles.forEach { draw(canvas, shown, it, page.cols, page.rows) }
    }

    // One item in area, laid out in that many cells.
    private fun draw(canvas: Canvas, shown: Picture, tile: BackupHomePage.Tile, cols: Int, rows: Int) {
        place(tile.rect, area.width() / cols, area.height() / rows)
        val icon = shown.icons[tile.item.id]
        val widget = tile.item.itemType == ItemType.WIDGET
        val cell = minOf(area.width() / cols, area.height() / rows)
        val size = if (widget) minOf(cell, spot.width(), spot.height()) else minOf(spot.width(), spot.height())
        if (widget) {
            val gap = context.dp(GAP_DP).toFloat()
            val radius = context.dp(WIDGET_RADIUS_DP).toFloat()
            spot.inset(gap, gap)
            canvas.drawRoundRect(spot, radius, radius, plate)
        }
        val half = size * ICON_SHARE / 2
        if (icon != null) {
            icon.setBounds(
                (spot.centerX() - half).toInt(), (spot.centerY() - half).toInt(),
                (spot.centerX() + half).toInt(), (spot.centerY() + half).toInt()
            )
            icon.draw(canvas)
        } else if (!widget) {
            canvas.drawCircle(spot.centerX(), spot.centerY(), half, plate)
        }
    }

    private fun place(rect: WorkspaceGeometry.CellRect, cellWidth: Float, cellHeight: Float) = spot.set(
        area.left + rect.left * cellWidth, area.top + rect.top * cellHeight,
        area.left + rect.right * cellWidth, area.top + rect.bottom * cellHeight
    )

    private companion object {
        const val SCREEN_RADIUS_DP = 14
        const val PAD_DP = 5
        const val DOCK_ROW_DP = 26
        const val GAP_DP = 1
        const val WIDGET_RADIUS_DP = 5
        const val PLATE_ALPHA = 0x8C
        const val ICON_SHARE = 0.82f
    }
}
