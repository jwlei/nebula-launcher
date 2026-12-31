package com.jwlei.nebula.ui.backdrop

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.hardware.HardwareBuffer
import android.os.Build
import android.util.Log
import android.view.Display
import androidx.annotation.RequiresApi

// Nebula: what takes the screenshot BackdropCapture keeps (CaptureMethod).
internal interface Shutter {
    // now, once it can shoot. Where the user has to be asked first, that is
    // done in its place, and the picture is asked for anew after a yes.
    fun whenOpen(now: () -> Unit) = now()

    // The screen as it is now, on the main thread; null when none came.
    fun shoot(then: (Shot?) -> Unit)
}

// A screenshot in graphics memory, until it is closed.
internal class Shot(
    private val buffer: HardwareBuffer,
    private val colors: ColorSpace?,
    private val free: () -> Unit = {}
) : AutoCloseable {

    @RequiresApi(Build.VERSION_CODES.Q)
    fun bitmap(): Bitmap? = Bitmap.wrapHardwareBuffer(buffer, colors)

    override fun close() {
        buffer.close()
        free()
    }
}

// Through the accessibility service: nothing is asked.
@RequiresApi(Build.VERSION_CODES.R)
internal class ServiceShutter(
    private val service: AccessibilityService,
    private val activity: Activity
) : Shutter {

    override fun shoot(then: (Shot?) -> Unit) {
        val display = activity.display?.displayId ?: Display.DEFAULT_DISPLAY
        service.takeScreenshot(
            display, activity.mainExecutor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(result: AccessibilityService.ScreenshotResult) =
                    then(Shot(result.hardwareBuffer, result.colorSpace))

                override fun onFailure(errorCode: Int) {
                    Log.w("NebulaBackdrop", "No screenshot for the backdrop: error $errorCode")
                    then(null)
                }
            }
        )
    }
}
