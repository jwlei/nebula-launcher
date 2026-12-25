package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.updatePadding
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ViewEditBarBinding
import com.supernova.launcher.modes.EditBar
import com.supernova.launcher.ui.EditBarView
import com.supernova.launcher.ui.EditPageDots
import com.supernova.launcher.ui.EditRowState
import com.supernova.launcher.ui.dp

// Nebula: the foot of edit mode on its settings page: the lower ends of the
// small home pages, their dots, and the bar of buttons itself (EditBarView),
// so what is set below shows as edit mode will have it.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class EditModePreview(context: Context, pages: Int, home: Int) : LinearLayout(context) {

    private val pageEnds = PageEnds(context)
    private val bar = EditBarView(ViewEditBarBinding.inflate(LayoutInflater.from(context), this, false))

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        // The shade edit mode puts round its pages.
        setBackgroundColor(SHADE)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(pageEnds, LayoutParams(LayoutParams.MATCH_PARENT, context.dp(PAGES_DP)))
        val dots = EditPageDots(context).apply {
            show(EditRowState(page = home, pages = pages, home = home, locked = false, maxPages = pages), Color.WHITE)
        }
        addView(dots, LayoutParams(LayoutParams.WRAP_CONTENT, context.dp(DOTS_DP)))
        val pad = context.dp(BAR_PAD_DP)
        bar.all.forEach { it.updatePadding(top = pad, bottom = pad) }
        val side = context.dp(SIDE_DP)
        addView(bar.root, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            setMargins(side, 0, side, context.dp(FOOT_DP))
        })
    }

    fun show(prefs: LauncherPrefs) {
        val set = EditBar.of(prefs)
        bar.show(set)
        pageEnds.cells = set.cells
    }

    // The page in view and a little of the one on each side, cut off by the
    // preview's top, with a row of icons on each, in its cells or not.
    private class PageEnds(context: Context) : View(context) {
        var cells = true
            set(on) {
                field = on
                invalidate()
            }

        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = context.dp(1).toFloat()
        }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val box = RectF()

        override fun onDraw(canvas: Canvas) {
            val page = width * PAGE_SHARE
            val apart = page + context.dp(PAGE_GAP_DP)
            for (place in -1..1) drawPage(canvas, width / 2f + place * apart, page, inView = place == 0)
        }

        private fun drawPage(canvas: Canvas, middle: Float, page: Float, inView: Boolean) {
            val round = context.dp(PAGE_ROUND_DP).toFloat()
            paint.color = if (inView) PAGE else PAGE_BESIDE
            box.set(middle - page / 2, -round, middle + page / 2, height.toFloat())
            canvas.drawRoundRect(box, round, round, paint)
            val cell = page / ICONS
            val icon = cell * ICON_SHARE / 2
            val centre = height - cell * ICON_FOOT
            line.color = if (inView) CELL else CELL_BESIDE
            for (i in 0 until ICONS) {
                val x = middle - page / 2 + cell * (i + HALF)
                if (cells) {
                    drawCell(canvas, x, centre, cell)
                    drawCell(canvas, x, centre - cell, cell)
                }
                box.set(x - icon, centre - icon, x + icon, centre + icon)
                canvas.drawRoundRect(box, icon * ICON_ROUND, icon * ICON_ROUND, paint)
            }
        }

        private fun drawCell(canvas: Canvas, x: Float, y: Float, cell: Float) {
            val half = cell * CELL_SHARE / 2
            box.set(x - half, y - half, x + half, y + half)
            canvas.drawRoundRect(box, half * CELL_ROUND, half * CELL_ROUND, line)
        }
    }

    private companion object {
        const val SHADE = 0x8C000000.toInt()
        const val PAGE = 0x40FFFFFF
        const val PAGE_BESIDE = 0x24FFFFFF
        const val CELL = 0x73FFFFFF
        const val CELL_BESIDE = 0x40FFFFFF
        // Tall enough for the icons to stand clear of the preview's label and pin.
        const val PAGES_DP = 76
        const val DOTS_DP = 24
        const val SIDE_DP = 12

        // Room for the preview's fold button under the bar.
        const val FOOT_DP = 44
        const val BAR_PAD_DP = 12
        const val PAGE_GAP_DP = 14
        const val PAGE_ROUND_DP = 18
        const val PAGE_SHARE = 0.62f
        const val ICONS = 4
        const val ICON_SHARE = 0.56f
        const val ICON_FOOT = 0.62f
        const val ICON_ROUND = 0.6f
        const val HALF = 0.5f
        const val CELL_SHARE = 0.92f
        const val CELL_ROUND = 0.4f
    }
}
