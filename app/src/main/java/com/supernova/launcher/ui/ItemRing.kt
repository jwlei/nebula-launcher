package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.cellsTall
import com.supernova.launcher.data.cellsWide
import com.supernova.launcher.data.isLargeIcon
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: a line in a home screen item's own shape round box, in the
// px of the view it is drawn on: the ring of a landing (SoftLanding), and
// what stays in the place an item is dragged from (DragOrigin). shape: the
// outline at box's size, from 0,0.
internal class ItemRing(private val shape: Path, private val box: RectF, private val density: Float) : Drawable() {

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = LINE_DP * density
        color = Color.WHITE
    }

    // Light or dark, and its shadow the other: the origin's follows the
    // labels as the drag grid does.
    var ink = GridInk.LIGHT
        set(value) {
            field = value
            line.color = value.mark
        }

    private val drawn = Path()
    private val place = Matrix()
    private var growth = 0f
    private var opacity = 0f

    init {
        // Room for all it grows to: what a view draws anew each frame.
        val room = LandingMotion.FULL_GROWTH_DP * density
        setBounds(
            floor(box.left - room).toInt(), floor(box.top - room).toInt(),
            ceil(box.right + room).toInt(), ceil(box.bottom + room).toInt()
        )
    }

    fun set(growth: Float, opacity: Float) {
        this.growth = growth
        this.opacity = opacity
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val alpha = (opacity * OPAQUE).roundToInt()
        if (alpha <= 0 || box.isEmpty) return
        val shorter = min(box.width(), box.height())
        val full = LandingMotion.FULL_GROWTH_DP * density
        val width = LandingMotion.ringSide(box.width(), shorter, growth, full)
        val height = LandingMotion.ringSide(box.height(), shorter, growth, full)
        place.setScale(width / box.width(), height / box.height())
        place.postTranslate(box.centerX() - width / 2f, box.centerY() - height / 2f)
        shape.transform(place, drawn)
        line.alpha = alpha
        // For the other half of a wallpaper, as the drag grid has it. A shadow that is see-
        // through itself doesn't fade with the line.
        line.setShadowLayer(SHADOW_DP * density, 0f, 0f, ink.casing((SHADOW * opacity).roundToInt()))
        canvas.drawPath(drawn, line)
    }

    override fun setAlpha(alpha: Int) = set(growth, alpha / OPAQUE)

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        private const val LINE_DP = 3f
        private const val SHADOW_DP = 2f
        private const val SHADOW = 70
        private const val OPAQUE = 255f

        // Whether the place an icon or folder leaves is the cells it takes, as
        // a widget's is, and not its icon's own shape (#19): one resized to
        // other than a square, whose icon stands in a part of them, and one
        // on a Tile background, which fills them.
        fun leavesCells(item: LauncherItem?): Boolean =
            item != null && item.isLargeIcon && (item.cellsWide != item.cellsTall || item.tileBackground)

        // Round the cells box covers, as a widget's are outlined.
        fun ofCells(prefs: LauncherPrefs, box: RectF, density: Float): ItemRing =
            ItemRing(cellsShape(prefs, box, density), box, density)

        private fun cellsShape(prefs: LauncherPrefs, box: RectF, density: Float): Path {
            val round = prefs.widgetCornerRadius * density
            return Path().apply { addRoundRect(0f, 0f, box.width(), box.height(), round, round, Path.Direction.CW) }
        }

        // payload's item, over box.
        fun of(payload: DragPayload, model: LauncherModel, prefs: LauncherPrefs, box: RectF, density: Float): ItemRing {
            val item = (payload as? DragPayload.ExistingItem)?.let { dragged ->
                model.items.firstOrNull { it.id == dragged.itemId }
            }
            val shape = if (item?.itemType == ItemType.WIDGET) {
                cellsShape(prefs, box, density)
            } else {
                val folder = item?.itemType == ItemType.FOLDER || payload is DragPayload.DrawerFolder
                val own = if (folder) {
                    FolderIconDrawable.plateShape(prefs.folderIconShape, prefs)
                } else {
                    item?.let { ownShape(it, model) } ?: prefs.iconShape
                }
                IconOutlines.path(own, CustomShapeSpec.decode(prefs.iconShapeCustom), box.width().roundToInt())
            }
            return ItemRing(shape, box, density)
        }

        // Its own Edit's shape, else the one its app has in the drawer.
        private fun ownShape(item: LauncherItem, model: LauncherModel): IconShape? {
            val drawer = model.appOverrides["${item.userSerial}/${item.packageName}/${item.className}"]
                ?.takeIf { item.itemType == ItemType.APP }
            return (item.ownEdit?.iconShape ?: drawer?.iconShape)?.let(IconShape::fromName)
        }
    }
}
