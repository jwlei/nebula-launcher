package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.AppFormat
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.WidgetUnits
import com.jwlei.nebula.ui.IconFitRoom
import com.jwlei.nebula.ui.backdrop.BackdropDrawable
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.WidgetRoom

// Nebula: the Widgets page's preview: a few rows of the home grid at the
// desktop cells' shape, with the cells' lines, the precision's steps between
// them, and a clock widget snapped to those steps (WidgetGridSample), in the
// page's margin and corner radius scaled to the drawing. The clock wears the
// Widgets look as a widget following it does (WidgetLooks.follow).
class WidgetGridPreview(context: Context) : View(context) {

    private var prefs: LauncherPrefs? = null

    // Nebula: without the lines on a widget's own page, where the sample
    // stands in for a widget that can't be shown (WidgetPagePreview).
    var lines = true

    private val cellLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = ColorUtils.setAlphaComponent(Color.WHITE, CELL_ALPHA)
        strokeWidth = dp(CELL_LINE_DP)
    }
    private val stepLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = ColorUtils.setAlphaComponent(Color.WHITE, STEP_ALPHA)
        strokeWidth = dp(STEP_LINE_DP)
    }
    // The widget's plate in the Widgets look, its blur set by the preview's
    // tick (SettingsPreviewView.blurs).
    val plate = BackdropDrawable(SurfaceId.WIDGETS).apply { host = this@WidgetGridPreview }
    private var outline = SurfaceBorder.Outline.NONE
    private var padding = WidgetRoom.NONE
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()
    private val inner = RectF()
    private val grid = RectF()

    // Every slider frame lands here: only a new grid changes the height.
    fun show(prefs: LauncherPrefs) {
        val old = this.prefs
        this.prefs = prefs
        val look = Styles.resolve(context, prefs).of(SurfaceId.WIDGETS)
        plate.setColor(look.surface)
        text.color = look.text
        outline = look.outline
        padding = WidgetRoom.padding(prefs)
        if (old == null || old.home.gridCols != prefs.home.gridCols || old.home.gridRows != prefs.home.gridRows) {
            requestLayout()
        }
        invalidate()
    }

    // The desktop's cell, height over width; square before it is laid out.
    private fun cellShape(prefs: LauncherPrefs): Float {
        val cell = IconFitRoom.desktopCell(prefs.home.gridCols, prefs.home.gridRows) ?: return 1f
        return if (cell.first > 0) cell.second.toFloat() / cell.first else 1f
    }

    // How much taller it would be at its full width.
    var cutOff = 0
        private set

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val prefs = prefs
        val most = PreviewRoom.inSpec(heightMeasureSpec) ?: dp(MAX_HEIGHT_DP)
        val wanted = if (prefs == null) {
            most
        } else {
            val cellWidth = (width - 2 * dp(PAD_DP)) / prefs.home.gridCols.coerceAtLeast(1).toFloat()
            (cellWidth * cellShape(prefs) * WidgetGridSample.ROWS + 2 * dp(PAD_DP)).toInt()
        }
        setMeasuredDimension(width, wanted.coerceAtMost(most))
        cutOff = wanted - measuredHeight
    }

    override fun onDraw(canvas: Canvas) {
        val prefs = prefs ?: return
        val cols = prefs.home.gridCols.coerceAtLeast(1)
        val rows = WidgetGridSample.ROWS
        val shape = cellShape(prefs)
        // The grid as large as the view holds at the cells' shape, centred.
        val pad = dp(PAD_DP).toFloat()
        val roomW = width - 2 * pad
        val roomH = height - 2 * pad
        val cellW = minOf(roomW / cols, roomH / rows / shape)
        val cellH = cellW * shape
        val left = (width - cellW * cols) / 2
        val top = (height - cellH * rows) / 2
        val steps = WidgetUnits.steps(prefs.widgets.widgetPrecision, prefs.home.subgrid, cellW, cellH)

        grid.set(left, top, left + cellW * cols, top + cellH * rows)
        if (lines) drawLines(canvas, cols, rows, steps)

        // Margin and radius in the drawing's scale of the real cell.
        val realCell = IconFitRoom.desktopCell(prefs.home.gridCols, prefs.home.gridRows)?.first?.toFloat()
            ?: (resources.displayMetrics.widthPixels / cols.toFloat())
        val scale = cellW / realCell
        val room = com.jwlei.nebula.ui.theme.WidgetRoom.margin(prefs)
        val inset = dp(room.side) * scale
        val radius = dp(prefs.widgets.widgetCornerRadius) * scale
        val span = WidgetGridSample.place(cols, steps)
        rect.set(
            left + span.left * cellW + inset,
            top + span.top * cellH + dp(room.top) * scale,
            left + (span.left + span.width) * cellW - inset,
            top + (span.top + span.height) * cellH - dp(room.bottom) * scale
        )
        if (rect.width() <= 0f || rect.height() <= 0f) return
        drawPlate(canvas, radius, scale)
        drawClock(canvas)
    }

    // The plate at rect, its border and padding at the drawing's scale.
    private fun drawPlate(canvas: Canvas, radius: Float, scale: Float) {
        plate.cornerRadius = radius
        plate.setBounds(rect.left.toInt(), rect.top.toInt(), rect.right.toInt(), rect.bottom.toInt())
        SurfaceBorder.apply(plate, outline, resources.displayMetrics.density * scale)
        plate.draw(canvas)
        inner.set(
            rect.left + dp(padding.side) * scale, rect.top + dp(padding.top) * scale,
            rect.right - dp(padding.side) * scale, rect.bottom - dp(padding.bottom) * scale
        )
    }

    // Across `grid`: the cells' lines, and the steps' fainter ones between.
    private fun drawLines(canvas: Canvas, cols: Int, rows: Int, steps: WidgetUnits.Steps) {
        val stepW = grid.width() / (cols * steps.x)
        val stepH = grid.height() / (rows * steps.y)
        for (i in 0..cols * steps.x) {
            val x = grid.left + i * stepW
            canvas.drawLine(x, grid.top, x, grid.bottom, if (i % steps.x == 0) cellLine else stepLine)
        }
        for (i in 0..rows * steps.y) {
            val y = grid.top + i * stepH
            canvas.drawLine(grid.left, y, grid.right, y, if (i % steps.y == 0) cellLine else stepLine)
        }
    }

    // The time over the date, each as large as the card allows.
    private fun drawClock(canvas: Canvas) {
        val now = System.currentTimeMillis()
        val time = AppFormat.time(context, now)
        val date = AppFormat.date(context, now, DATE_SKELETON)
        if (inner.isEmpty) return
        val room = inner.width() * TEXT_WIDTH_SHARE
        text.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        text.textSize = fit(time, inner.height() * TIME_HEIGHT_SHARE, room)
        val timeSize = text.textSize
        val dateSize = fit(date, inner.height() * DATE_HEIGHT_SHARE, room)
        val gap = dateSize * LINE_GAP
        val block = timeSize + gap + dateSize
        val baseline = inner.centerY() - block / 2 + timeSize * CAP_SHARE
        canvas.drawText(time, inner.centerX(), baseline, text)
        text.typeface = Typeface.DEFAULT
        text.textSize = dateSize
        canvas.drawText(date, inner.centerX(), baseline + gap + dateSize, text)
    }

    // `wanted` text size, made smaller until `line` fits `room` across.
    private fun fit(line: String, wanted: Float, room: Float): Float {
        text.textSize = wanted
        val width = text.measureText(line)
        return if (width > room && width > 0f) wanted * room / width else wanted
    }

    private companion object {
        const val PAD_DP = 12

        // On a colour sheet; a page gives it its room.
        const val MAX_HEIGHT_DP = 200
        const val CELL_LINE_DP = 1.2f
        const val STEP_LINE_DP = 0.8f
        const val CELL_ALPHA = 0x80
        const val STEP_ALPHA = 0x38
        const val TEXT_WIDTH_SHARE = 0.86f
        const val TIME_HEIGHT_SHARE = 0.42f
        const val DATE_HEIGHT_SHARE = 0.14f
        const val LINE_GAP = 0.5f
        const val CAP_SHARE = 0.8f
        const val DATE_SKELETON = "EEEEMMMMd"
    }
}
