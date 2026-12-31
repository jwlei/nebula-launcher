package com.jwlei.nebula

import android.graphics.Color
import android.graphics.Rect
import android.view.View.MeasureSpec
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.view.drawToBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.ui.DrawerTabStyle
import com.jwlei.nebula.ui.DrawerTabs
import com.jwlei.nebula.ui.TabDot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the dot under the drawer's selected tab as its tab bar draws it.
@RunWith(AndroidJUnit4::class)
class TabDotTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun itsMiddleIsAtThePlaceGiven() {
        assertEquals(Rect(97, 45, 103, 51), TabDot.at(100f, 45, density = 1f))
        assertEquals(Rect(291, 90, 309, 108), TabDot.at(300f, 90, density = 3f))
    }

    // At the start, in the middle and at the end of a swipe, whichever way.
    @Test
    fun itGoesFromTabToTabAsRoundAllTheWay() = instrumentation.runOnMainSync {
        val tabs = tabs()
        val middles = List(tabs.tabCount) { tabs.getTabAt(it)!!.view.run { (left + right) / 2f } }
        val width = TabDot.SIZE_DP * tabs.resources.displayMetrics.density
        for (first in 0 until tabs.tabCount - 1) for (offset in listOf(0f, 0.25f, 0.5f, 0.75f)) {
            tabs.setScrollPosition(first, offset, false)
            val dot = dotIn(tabs)
            val wanted = middles[first] + (middles[first + 1] - middles[first]) * offset
            assertEquals("width at $first and $offset", width, dot.count().toFloat(), ROUNDING)
            assertEquals("middle at $first and $offset", wanted, (dot.first + dot.last) / 2f, ROUNDING)
        }
    }

    private fun tabs(): DrawerTabs {
        val context = ContextThemeWrapper(instrumentation.targetContext, R.style.Theme_Nebula)
        val tabs = DrawerTabs(context)
        listOf("All", "Photography", "Go").forEach { tabs.addTab(tabs.newTab().setText(it)) }
        tabs.dress(DrawerTabStyle.DOT, text = Color.WHITE, accent = ACCENT)
        tabs.measure(MeasureSpec.makeMeasureSpec(WIDTH, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, 0))
        tabs.layout(0, 0, tabs.measuredWidth, tabs.measuredHeight)
        return tabs
    }

    // The accent's pixels in the row through the dot's middle.
    private fun dotIn(tabs: DrawerTabs): IntRange {
        val shown = tabs.drawToBitmap()
        val y = tabs.height - (TabDot.SIZE_DP * tabs.resources.displayMetrics.density / 2).toInt() - 1
        val accent = (0 until shown.width).filter { shown.getPixel(it, y) == ACCENT }
        return accent.first()..accent.last()
    }

    private companion object {
        const val WIDTH = 1080
        const val ACCENT = 0xFF2E8BFF.toInt()
        const val ROUNDING = 2f
    }
}
