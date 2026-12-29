package com.jwlei.nebula.ui.backdrop

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.HardwareBuffer
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import com.jwlei.nebula.runLogged

// Nebula: the screenshot for blur's picture without the accessibility service,
// through Android's screen capture. Android asks the user each time, and the
// yes is good for one capture, which ends with the picture: BackdropCapture
// stops it, ScreenCaptureService does after a few seconds whatever happens.
// ready: allowed, and the screen can be shot. off: declined, or ended from
// outside. Neither comes after stop().
@RequiresApi(Build.VERSION_CODES.R)
internal class ScreenCapture(
    private val activity: ComponentActivity,
    private val ready: () -> Unit,
    private val off: () -> Unit
) : Shutter {

    private val main = Handler(Looper.getMainLooper())
    private var asking = false
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    // The screen draws no frame while nothing on it moves, so the last one is
    // kept: it is the screen as it is now.
    private var last: Image? = null

    val running: Boolean get() = display != null

    private val consent = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(), ::answered
    )

    private val ended = object : MediaProjection.Callback() {
        override fun onStop() {
            if (projection == null) return
            stop()
            off()
        }
    }

    // A new try by hand: an ask closed by a Home press never answered.
    fun forgetAsk() {
        asking = false
    }

    override fun whenOpen(now: () -> Unit) = if (running) now() else ask()

    // What Android is about to ask, the first time, then Android's own.
    private fun ask() {
        if (asking) return
        asking = true
        ScreenCaptureNote.explain(activity, onDeclined = ::declined) {
            val manager = activity.getSystemService(MediaProjectionManager::class.java)
            runCatching { consent.launch(request(manager)) }.onFailure { declined() }
        }
    }

    // The whole screen: a single app, which Android 14 offers beside it, would
    // not have the wallpaper in it.
    private fun request(manager: MediaProjectionManager): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            manager.createScreenCaptureIntent()
        }

    private fun declined() {
        asking = false
        off()
    }

    private fun answered(result: ActivityResult) {
        val data = result.data
        if (result.resultCode != Activity.RESULT_OK || data == null) return declined()
        ScreenCaptureService.start(activity, result.resultCode, data) { granted ->
            asking = false
            if (granted == null || !open(granted)) {
                stop()
                off()
            } else {
                ready()
            }
        }
    }

    private fun open(granted: MediaProjection): Boolean {
        projection = granted
        granted.registerCallback(ended, main)
        val size = BackdropAge.screen(activity)
        runLogged("capture the screen for blur") {
            val frames = ImageReader.newInstance(
                size.width, size.height, PixelFormat.RGBA_8888, FRAMES, HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE
            ).also { reader = it }
            frames.setOnImageAvailableListener({ from ->
                from.acquireLatestImage()?.let {
                    last?.close()
                    last = it
                }
            }, main)
            display = granted.createVirtualDisplay(
                "Nebula blur", size.width, size.height, activity.resources.configuration.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, frames.surface, null, null
            )
        }
        return running
    }

    override fun shoot(then: (Shot?) -> Unit) {
        val image = last
        last = null
        val buffer = image?.hardwareBuffer
        if (buffer == null) image?.close()
        then(buffer?.let { Shot(it, null, image::close) })
    }

    fun stop() {
        val was = projection ?: return
        projection = null
        display?.release()
        display = null
        last?.close()
        last = null
        reader?.close()
        reader = null
        was.unregisterCallback(ended)
        was.stop()
        ScreenCaptureService.stop(activity)
    }

    private companion object {
        // The last frame, the one being kept, and two for acquireLatestImage.
        const val FRAMES = 4
    }
}
