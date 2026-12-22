package com.supernova.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View.MeasureSpec
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ItemDrawerAppBinding
import com.supernova.launcher.databinding.ItemIconBinding
import com.supernova.launcher.ui.FadingTextView
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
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
    }

    private fun checkLabel(label: FadingTextView, surface: LabelContext) {
        label.text = "Proton VPN"
        fun measure(single: Boolean, height: Int = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)) {
            LabelStyler.apply(label, LauncherPrefs(labelSingleLine = single), surface == LabelContext.DESKTOP, surface)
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
