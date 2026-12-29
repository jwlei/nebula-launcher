package com.supernova.launcher

import android.graphics.Rect
import android.view.View.MeasureSpec
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.view.drawToBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.DrawerTabStyle
import com.supernova.launcher.ui.DrawerTabs
import com.supernova.launcher.ui.TabLine
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the line of the Tab type Line as the drawer's tab bar draws it.
@RunWith(AndroidJUnit4::class)
class TabLineTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun itsMiddleIsAtThePlaceGiven() {
        assertEquals(Rect(88, 45, 112, 48), TabLine.at(100f, 45, density = 1f))
        assertEquals(Rect(264, 90, 336, 99), TabLine.at(300f, 90, density = 3f))
    }

    // At the start, in the middle and at the end of a swipe, whichever way.
    @Test
    fun itGoesFromTabToTabAsLongAllTheWay() = instrumentation.runOnMainSync {
        val tabs = tabs()
        val middles = List(tabs.tabCount) { tabs.getTabAt(it)!!.view.run { (left + right) / 2f } }
        val length = TabLine.WIDTH_DP * tabs.resources.displayMetrics.density
        for (first in 0 until tabs.tabCount - 1) for (offset in listOf(0f, 0.25f, 0.5f, 0.75f)) {
            tabs.setScrollPosition(first, offset, false)
            val line = lineIn(tabs)
            val wanted = middles[first] + (middles[first + 1] - middles[first]) * offset
            assertEquals("length at $first and $offset", length, line.count().toFloat(), ROUNDING)
            assertEquals("middle at $first and $offset", wanted, (line.first + line.last) / 2f, ROUNDING)
        }
    }

    private fun tabs(): DrawerTabs {
        val context = ContextThemeWrapper(instrumentation.targetContext, R.style.Theme_Supernova)
        val tabs = DrawerTabs(context)
        listOf("All", "Photography", "Go").forEach { tabs.addTab(tabs.newTab().setText(it)) }
        tabs.mark(DrawerTabStyle.LINE, ACCENT)
        tabs.measure(MeasureSpec.makeMeasureSpec(WIDTH, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, 0))
        tabs.layout(0, 0, tabs.measuredWidth, tabs.measuredHeight)
        return tabs
    }

    // The accent's pixels in the row through the line's middle.
    private fun lineIn(tabs: DrawerTabs): IntRange {
        val shown = tabs.drawToBitmap()
        val y = tabs.height - (TabLine.HEIGHT_DP * tabs.resources.displayMetrics.density / 2).toInt() - 1
        val accent = (0 until shown.width).filter { shown.getPixel(it, y) == ACCENT }
        return accent.first()..accent.last()
    }

    private companion object {
        const val WIDTH = 1080
        const val ACCENT = 0xFF2E8BFF.toInt()
        const val ROUNDING = 2f
    }
}
