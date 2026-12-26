package com.supernova.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.graphics.alpha
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.view.isVisible
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.DockBar
import com.supernova.launcher.ui.DrawerDockRow
import com.supernova.launcher.ui.SearchBarView
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShadows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// The docks and the search bar fade as the drawer opens. Their shadow lies past
// their bounds, where the system's own fade cuts it off (#16). Drawn through a
// parent, as on the home screen: it is the parent that fades them.
@RunWith(AndroidJUnit4::class)
class ShadowFadeTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun aFadedDockKeepsItsShadow() = keepsItsShadow(::DockBar)

    @Test
    fun aFadedSearchBarKeepsItsShadow() = keepsItsShadow(::SearchBarView)

    @Test
    fun aFadedDrawerDockKeepsItsShadow() =
        keepsItsShadow { context -> DrawerDockRow(context).view.apply { isVisible = true } }

    @Test
    fun aFadedDockDoesNotShowItsBackgroundThroughAnIcon() = onMain { context ->
        val dock = DockBar(context).apply {
            addView(View(context).apply { setBackgroundColor(Color.BLUE) }, ViewGroup.LayoutParams(WIDTH, HEIGHT))
        }
        val inside = picture(dock, SHADOW, HALF)[MIDDLE, MIDDLE]
        assertNear(FULL / 2, inside.alpha)
        assertEquals("the background shows through", 0, Color.green(inside))
    }

    @Test
    fun aDockWithNoShadowFadesOnce() = onMain { context ->
        assertNear(FULL / 2, picture(DockBar(context), null, HALF)[MIDDLE, MIDDLE].alpha)
    }

    private fun keepsItsShadow(make: (Context) -> View) = onMain { context ->
        val whole = picture(make(context), SHADOW, 1f)[MIDDLE, JUST_ABOVE].alpha
        val faded = picture(make(context), SHADOW, HALF)[MIDDLE, JUST_ABOVE].alpha
        assertTrue("no shadow to fade", whole > NEAR * 2)
        assertNear(whole / 2, faded)
    }

    private fun picture(view: View, shadow: SurfaceShadows.Painted?, alpha: Float): Bitmap {
        view.background = BackdropDrawable(SurfaceId.DOCK).apply {
            strength = 0
            setColor(Color.GREEN)
            this.shadow = shadow
        }
        view.alpha = alpha
        val parent = FrameLayout(view.context).apply {
            clipChildren = false
            addView(view, FrameLayout.LayoutParams(WIDTH, HEIGHT).apply { setMargins(EDGE, EDGE, EDGE, EDGE) })
        }
        val exactly = View.MeasureSpec.makeMeasureSpec(SIDE, View.MeasureSpec.EXACTLY)
        parent.measure(exactly, exactly)
        parent.layout(0, 0, SIDE, SIDE)
        // The drawer's dock places itself over what is above it.
        view.layout(EDGE, EDGE, EDGE + WIDTH, EDGE + HEIGHT)
        return createBitmap(SIDE, SIDE).also { parent.draw(Canvas(it)) }
    }

    private fun assertNear(expected: Int, actual: Int) =
        assertEquals(expected.toFloat(), actual.toFloat(), NEAR.toFloat())

    private fun onMain(test: (Context) -> Unit) =
        instrumentation.runOnMainSync { test(instrumentation.targetContext) }

    private companion object {
        const val WIDTH = 200
        const val HEIGHT = 200
        const val EDGE = 50
        const val SIDE = WIDTH + 2 * EDGE
        const val MIDDLE = SIDE / 2
        const val JUST_ABOVE = EDGE - 3
        const val HALF = 0.5f
        const val FULL = 255
        const val NEAR = 3
        val SHADOW = SurfaceShadows.Painted(Color.RED, blurPx = 20f, dxPx = 0f, dyPx = 0f)
    }
}
