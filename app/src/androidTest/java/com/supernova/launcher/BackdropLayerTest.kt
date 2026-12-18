package com.supernova.launcher

import android.graphics.Color
import android.graphics.drawable.LayerDrawable
import android.widget.FrameLayout
import androidx.core.graphics.drawable.toDrawable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.SurfaceId
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

// A backdrop draws the wallpaper where its view is on the screen, so it has
// to know that view. As a layer (a colour sheet's preview lays the open
// drawer's dim over it) its callback is the LayerDrawable, not the view,
// and it drew no wallpaper at all: the drawer's opacity showed the sheet's
// own colour behind it. Nothing of the launcher's own is read or written.
@RunWith(AndroidJUnit4::class)
class BackdropLayerTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun aBackdropUnderAnotherLayerFindsTheViewItDrawsOn() {
        instrumentation.runOnMainSync {
            val frame = FrameLayout(instrumentation.targetContext)
            val backdrop = BackdropDrawable(SurfaceId.DRAWER)
            frame.background = LayerDrawable(arrayOf(backdrop, Color.BLACK.toDrawable()))
            assertSame(frame, backdrop.view)
        }
    }

    @Test
    fun aBackdropThatIsTheBackgroundDrawsOnItsView() {
        instrumentation.runOnMainSync {
            val frame = FrameLayout(instrumentation.targetContext)
            val backdrop = BackdropDrawable(SurfaceId.DRAWER)
            frame.background = backdrop
            assertSame(frame, backdrop.view)
        }
    }
}
