package com.jwlei.nebula

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View.MeasureSpec
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemDrawerAppBinding
import com.jwlei.nebula.databinding.ItemIconBinding
import com.jwlei.nebula.ui.FadingTextView
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelStyler
import com.jwlei.nebula.ui.WorkspaceCanvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.ceil

@RunWith(AndroidJUnit4::class)
class IconLabelTest {
    @Test
    fun homeAndDrawerGiveTheSecondLineRoomAfterSingleLineIsTurnedOff() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val inflater = LayoutInflater.from(instrumentation.targetContext)
            checkLabel(ItemIconBinding.inflate(inflater).label, LabelContext.DESKTOP)
            checkLabel(ItemDrawerAppBinding.inflate(inflater).appLabel, LabelContext.DRAWER)
        }
    }

    // Nebula: "Firefox Nightly" beside the drawer's letters lost its y to the
    // fade for a few pixels. Its letters close up instead (LabelSqueeze).
    @Test
    fun aNameJustTooWideShowsItsLastLetterAndALongerOneStillFades() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val name = "Firefox Nightly"
            assertTrue("fits as it is", inkAtTheEnd(name, share = 1.1f) > SOLID)
            assertTrue("a little too wide", inkAtTheEnd(name, share = 0.96f) > SOLID)
            assertTrue("far too wide", inkAtTheEnd(name, share = 0.7f) < FAINT)
        }
    }

    // Nebula: the tile's own padding took 8dp of a cell that is 45dp wide in a
    // grid of eight, and short names faded out beside empty room.
    @Test
    fun aHomeIconsLabelHasItsCellsWidthAndTheIconKeepsItsPlace() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val tile = homeIcon(column = 1)
            val resources = tile.root.resources
            val pad = resources.getDimensionPixelSize(R.dimen.space_xs)
            val gap = resources.getDimensionPixelSize(R.dimen.icon_label_gap)
            val labelPad = resources.getDimensionPixelSize(R.dimen.space_xxs)
            val (label, icon) = tile.label to tile.icon

            assertEquals(CELL_PX, tile.root.width)
            assertEquals(CELL_PX - 2 * labelPad, label.width - label.compoundPaddingLeft - label.compoundPaddingRight)

            // As large as its cell less the padding it keeps there, in the
            // middle of the cell, with the label under it.
            assertEquals(CELL_PX - 2 * pad, icon.width)
            assertEquals(icon.width, icon.height)
            assertEquals(CELL_PX * 1.5f, tile.root.left + (icon.left + icon.right) / 2f, 1f)
            val under = gap + label.height
            assertEquals((CELL_HEIGHT_PX - under) / 2f, tile.root.top + (icon.top + icon.bottom) / 2f, 1f)
        }
    }

    // An icon with a one-line label, larger than its cell, on a page of one
    // row of eight, set in its cell as LauncherActivity.desktopIconFit does.
    private fun homeIcon(column: Int): ItemIconBinding {
        val context = ContextThemeWrapper(
            InstrumentationRegistry.getInstrumentation().targetContext, R.style.Theme_Nebula
        )
        val tile = ItemIconBinding.inflate(LayoutInflater.from(context))
        tile.label.text = "Calculator"
        tile.label.maxLines = 1
        val pad = context.resources.getDimensionPixelSize(R.dimen.space_xs)
        val fit = WorkspaceCanvas.IconFit(CELL_PX * 2, pad) { size, _, _ ->
            tile.icon.layoutParams = tile.icon.layoutParams.apply { width = size; height = size }
        }
        val page = WorkspaceCanvas(context)
        page.addView(
            tile.root,
            WorkspaceCanvas.IconParams((column + WorkspaceCanvas.HALF_CELL) / COLUMNS, 0.5f, COLUMNS, 1, fit)
        )
        page.measure(
            MeasureSpec.makeMeasureSpec(CELL_PX * COLUMNS, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(CELL_HEIGHT_PX, MeasureSpec.EXACTLY)
        )
        page.layout(0, 0, page.measuredWidth, page.measuredHeight)
        return tile
    }

    // How solid (0 to 255) the last letters of a one-line label come out, in
    // the last pixels its text reaches or has room for; share: its room, of
    // the width its name takes.
    private fun inkAtTheEnd(name: String, share: Float): Int {
        val label = FadingTextView(InstrumentationRegistry.getInstrumentation().targetContext)
        label.text = name
        label.maxLines = 1
        label.setTextColor(Color.WHITE)
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, TEXT_PX)
        val natural = label.paint.measureText(name)
        val width = (natural * share).toInt()
        label.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        label.layout(0, 0, label.measuredWidth, label.measuredHeight)
        val drawn = Bitmap.createBitmap(label.width, label.height, Bitmap.Config.ARGB_8888)
        label.draw(Canvas(drawn))
        val end = minOf(width, ceil(natural).toInt())
        return (end - END_PX until end).maxOf { x ->
            (0 until drawn.height).maxOf { y -> Color.alpha(drawn.getPixel(x, y)) }
        }
    }

    private companion object {
        const val TEXT_PX = 40f
        const val END_PX = 6
        const val SOLID = 200
        const val FAINT = 60

        const val COLUMNS = 8
        const val CELL_PX = 159
        const val CELL_HEIGHT_PX = 400
    }

    @Test
    fun fixedDrawerRowsKeepShortAndWrappedIconsLevel() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val parent = android.widget.FrameLayout(context)
            fun iconTop(name: String): Int {
                val tile = ItemDrawerAppBinding.inflate(LayoutInflater.from(context), parent, false)
                tile.appLabel.text = name
                LabelStyler.apply(
                    tile.appLabel, LauncherPrefs(labels = LabelPrefs(labelSingleLine = false)), false,
                    LabelContext.DRAWER
                )
                // Nebula: the grid gives every tile the same top (DrawerTileFit.topPx).
                val fit = com.jwlei.nebula.ui.DrawerTileFit(0, false, 1f, topPx = 40)
                com.jwlei.nebula.ui.DrawerTileFit.apply(tile, 500, 120, fit)
                tile.root.measure(MeasureSpec.makeMeasureSpec(220, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(500, MeasureSpec.EXACTLY))
                tile.root.layout(0, 0, 220, 500)
                return tile.appIcon.top
            }
            assertEquals(iconTop("A"), iconTop("A\nB"))
        }
    }

    private fun checkLabel(label: FadingTextView, surface: LabelContext) {
        label.text = "Proton VPN"
        fun measure(single: Boolean, height: Int = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)) {
            LabelStyler.apply(
                label, LauncherPrefs(labels = LabelPrefs(labelSingleLine = single)), surface == LabelContext.DESKTOP,
                surface
            )
            val width = ceil(label.paint.measureText("Proton ")).toInt() +
                label.compoundPaddingLeft + label.compoundPaddingRight
            label.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), height)
        }
        measure(true)
        val compact = label.measuredHeight
        measure(false)
        assertEquals(2, label.maxLines)
        assertEquals(2, label.lineCount)
        assertTrue(label.measuredHeight > compact)
        assertTrue(label.measuredHeight >= label.compoundPaddingTop + label.layout.getLineTop(2) +
            label.compoundPaddingBottom)
        measure(false, MeasureSpec.makeMeasureSpec(compact, MeasureSpec.AT_MOST))
        assertEquals(compact, label.measuredHeight)
        measure(true)
        assertEquals(1, label.maxLines)
        assertEquals(compact, label.measuredHeight)
    }
}
