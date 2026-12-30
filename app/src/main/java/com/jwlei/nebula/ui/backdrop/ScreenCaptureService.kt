package com.jwlei.nebula.ui.backdrop

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.core.content.IntentCompat
import com.jwlei.nebula.Diagnostics
import com.jwlei.nebula.runLogged

// Nebula: Android gives out a screen capture only while a foreground service
// of its kind runs. This one does nothing else, and ends the capture itself
// after LIMIT_MS, so none is ever left running.
class ScreenCaptureService : Service() {

    private val timer = Handler(Looper.getMainLooper())
    private var projection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val then = granted
        granted = null
        if (intent == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            stopSelf()
            return START_NOT_STICKY
        }
        val given = runCatching { capture(intent) }
            .onFailure { Diagnostics.caught("start the screen capture for blur", it) }
            .getOrNull()
        projection = given
        // With nothing to capture, or nobody to do it, there is nothing to wait
        // for. That goes for a refused startForeground too: Android takes the
        // refusal for the start it waits for, and staying on would leave a
        // service that never came to the foreground.
        if (given == null || then == null) stopSelf() else timer.postDelayed(::stopSelf, LIMIT_MS)
        then?.invoke(given)
        return START_NOT_STICKY
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun capture(intent: Intent): MediaProjection? {
        startForeground(
            NOTIFICATION_ID, WallpaperNotice.capturing(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        )
        val data = IntentCompat.getParcelableExtra(intent, EXTRA_DATA, Intent::class.java) ?: return null
        return getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(intent.getIntExtra(EXTRA_CODE, 0), data)
    }

    // Stopped already where ScreenCapture was first; it hears of it otherwise.
    override fun onDestroy() {
        timer.removeCallbacksAndMessages(null)
        projection?.stop()
        projection = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val NOTIFICATION_ID = 0x5D
        // Room for every try a picture gets (DropLimit).
        private const val LIMIT_MS = 15_000L

        // Who asked, from the start until the service runs.
        private var granted: ((MediaProjection?) -> Unit)? = null

        // then: the capture, or null when Android gave none.
        internal fun start(context: Context, code: Int, data: Intent, then: (MediaProjection?) -> Unit) {
            granted = then
            val intent = Intent(context, ScreenCaptureService::class.java)
                .putExtra(EXTRA_CODE, code)
                .putExtra(EXTRA_DATA, data)
            runCatching { context.startForegroundService(intent) }.onFailure {
                Diagnostics.caught("start the screen capture for blur", it)
                granted = null
                then(null)
            }
        }

        internal fun stop(context: Context) {
            runLogged("stop the screen capture") {
                context.stopService(Intent(context, ScreenCaptureService::class.java))
            }
        }
    }
}
