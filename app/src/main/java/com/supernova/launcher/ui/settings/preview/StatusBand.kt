package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SystemBarIcons
import java.util.Calendar

// Nebula: the status bar across the top of the Home strip, as the home
// screen's System bars settings leave it: gone when hidden, on the
// wallpaper when see-through or on its black band (statusBarBand) when not,
// its clock and icons dark or light as the home screen asks the system
// for (SystemBarIcons.lightStatusBar). A picture: a sample time, signal and
// battery.
internal class StatusBand(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_SP, TEXT_SP, resources.displayMetrics
        )
    }
    private val signal = Path()
    private val battery = RectF()
    // In the app's own language, as its other times are (AppFormat).
    private val time = com.supernova.launcher.AppFormat.time(
        context,
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, SAMPLE_HOUR)
            set(Calendar.MINUTE, SAMPLE_MINUTE)
        }.timeInMillis
    )

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun show(prefs: LauncherPrefs) {
        visibility = if (prefs.hideStatusBar) INVISIBLE else VISIBLE
        setBackgroundColor(if (prefs.transparentStatus) Color.TRANSPARENT else Color.BLACK)
        ink.color = if (SystemBarIcons.lightStatusBar(context, prefs)) DARK_ICONS else LIGHT_ICONS
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = SIDE_DP * density
        val middle = height / 2f
        ink.style = Paint.Style.FILL
        canvas.drawText(time, side, middle - (ink.descent() + ink.ascent()) / 2f, ink)
        // The battery at the end, and the signal's wedge before it.
        val icon = ICON_DP * density
        battery.set(width - side - icon / 2f, middle - icon / 2f, width - side, middle + icon / 2f)
        canvas.drawRoundRect(battery, density, density, ink)
        val wedgeEnd = battery.left - GAP_DP * density
        signal.reset()
        signal.moveTo(wedgeEnd, battery.top)
        signal.lineTo(wedgeEnd, battery.bottom)
        signal.lineTo(wedgeEnd - icon, battery.bottom)
        signal.close()
        canvas.drawPath(signal, ink)
    }

    companion object {
        // The status bar's usual height.
        const val HEIGHT_DP = 24
        private const val TEXT_SP = 12f
        private const val SIDE_DP = 16
        private const val ICON_DP = 11
        private const val GAP_DP = 6
        private const val SAMPLE_HOUR = 12
        private const val SAMPLE_MINUTE = 30
        // The system's dark and light status bar icons.
        private const val DARK_ICONS = -0x23000000
        private const val LIGHT_ICONS = Color.WHITE
    }
}
