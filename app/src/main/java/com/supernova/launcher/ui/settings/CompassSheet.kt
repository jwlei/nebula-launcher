package com.supernova.launcher.ui.settings

import android.app.Activity
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp

// Nebula: a choice of ways, laid out as they point: three by three, the
// middle one "all around" (Choice.compass; Shadow direction, ShadowRows).
// Each cell draws a tile with its shadow falling that way, on a pale plate
// so it shows in a dark theme too, and is named by its label for a screen
// reader. A short sheet that stays up, the page's preview in view over it:
// a tap picks, and another can be tried.
object CompassSheet {
    private const val SIDE = 3
    private const val CELL_DP = 72
    private const val GAP_DP = 6
    private const val FOOT_DP = 24
    private const val DIM = 0.2f

    fun show(activity: Activity, viewModel: LauncherViewModel, choice: Choice) {
        val prefs = viewModel.state.value.prefs
        val colors = SettingsContext.of(activity, prefs)
        val look = PickerLook.of(activity, prefs)
        val sheet = Sheets.open(colors)
        val column = LinearLayout(colors).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(FOOT_DP))
        }
        LayoutInflater.from(colors).inflate(R.layout.sheet_handle, column, true)
        column.addView(
            TextView(colors, null, 0, R.style.SheetTitle).apply {
                setText(choice.title)
                setTextColor(look.ink)
            },
            wide()
        )
        // The one picked, said under the grid.
        val picked = TextView(colors).apply {
            gravity = Gravity.CENTER
            setTextColor(look.muted)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.text_body))
            text = choice.labels.getOrNull(choice.selected)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val cells = choice.labels.mapIndexed { index, label ->
            Cell(colors, index % SIDE - 1, index / SIDE - 1, look.accent).apply {
                contentDescription = label
                isSelected = index == choice.selected
            }
        }
        cells.forEachIndexed { index, cell ->
            cell.setOnClickListener {
                cells.forEach { it.isSelected = it === cell }
                picked.text = choice.labels[index]
                choice.onPick(index)
            }
        }
        column.addView(grid(colors, cells), wide())
        column.addView(picked, wide())
        sheet.setContentView(column)
        look.sheet(sheet)
        sheet.window?.setDimAmount(DIM)
        sheet.show()
    }

    // Left is left whichever way the language reads.
    private fun grid(context: Context, cells: List<View>): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        val gap = dp(GAP_DP)
        setPadding(0, gap * 2, 0, gap * 2)
        cells.chunked(SIDE).forEach { three ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            three.forEach { cell ->
                val size = LinearLayout.LayoutParams(dp(CELL_DP), dp(CELL_DP))
                size.setMargins(gap, gap, gap, gap)
                row.addView(cell, size)
            }
            val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
            addView(row, LinearLayout.LayoutParams(wrap, wrap))
        }
    }

    private fun wide() =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    // x and y: the way it points, each -1, 0 or 1.
    private class Cell(context: Context, private val x: Int, private val y: Int, accent: Int) : View(context) {
        private val density = resources.displayMetrics.density
        private val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLATE }
        private val tile = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SHADE
            maskFilter = BlurMaskFilter(BLUR_DP * density, BlurMaskFilter.Blur.NORMAL)
        }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = RING_DP * density
            color = accent
        }
        private val box = RectF()

        init {
            isClickable = true
            isFocusable = true
        }

        override fun onDraw(canvas: Canvas) {
            val edge = ring.strokeWidth
            val corner = CORNER_DP * density
            box.set(edge, edge, width - edge, height - edge)
            canvas.drawRoundRect(box, corner, corner, plate)
            if (isSelected || isFocused) canvas.drawRoundRect(box, corner, corner, ring)
            val half = TILE_DP * density / 2f
            val reach = REACH_DP * density
            val round = TILE_CORNER_DP * density
            box.set(width / 2f - half, height / 2f - half, width / 2f + half, height / 2f + half)
            // All around: no way to fall, and a little past every edge.
            if (x == 0 && y == 0) box.inset(-reach / 2f, -reach / 2f) else box.offset(x * reach, y * reach)
            canvas.drawRoundRect(box, round, round, shade)
            box.set(width / 2f - half, height / 2f - half, width / 2f + half, height / 2f + half)
            canvas.drawRoundRect(box, round, round, tile)
        }

        private companion object {
            const val PLATE = 0xFFDADDE3.toInt()
            const val SHADE = 0x99000000.toInt()
            const val BLUR_DP = 5f
            const val RING_DP = 2.5f
            const val CORNER_DP = 14f
            const val TILE_DP = 28f
            const val TILE_CORNER_DP = 7f
            const val REACH_DP = 7f
        }
    }
}
