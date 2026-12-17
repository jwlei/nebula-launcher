package com.supernova.launcher

import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.widget.SupernovaWidgetHostView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// The widget's Style screen draws the widget into a picture while the home
// screen is hidden, so the widget is laid out but never drawn on screen. A
// background first put on then (a first look) has no bounds yet, and drew
// nothing into the picture until Save. Nothing of the launcher's own is
// read or written.
@RunWith(AndroidJUnit4::class)
class WidgetPreviewBackgroundTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun aBackgroundNeverDrawnOnScreenStillDrawsIntoThePreview() {
        val picture = createBitmap(WIDTH, HEIGHT)
        instrumentation.runOnMainSync {
            val host = SupernovaWidgetHostView(instrumentation.targetContext)
            host.layout(0, 0, WIDTH, HEIGHT)
            host.background = Color.RED.toDrawable()
            host.drawBackgroundTo(Canvas(picture))
        }
        assertEquals(Color.RED, picture.getPixel(WIDTH / 2, HEIGHT / 2))
    }

    private companion object {
        const val WIDTH = 200
        const val HEIGHT = 100
    }
}
