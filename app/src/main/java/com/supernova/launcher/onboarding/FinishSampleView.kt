package com.supernova.launcher.onboarding

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import com.supernova.launcher.R
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.onboarding.OnboardingChoices.Finish
import kotlin.math.roundToInt

// Nebula: what a finish does, drawn rather than named: a corner of a home
// screen, two icons and the search bar over a sharp-edged wallpaper, so
// clear glass shows its edges and the blurred one melts them. The icons
// alone, each in its finish, didn't say what was being picked.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class FinishSampleView(
    context: Context,
    private val finish: Finish,
    private val shape: IconShape,
    private val wallpaper: Pair<Int, Int>,
    accent: Int
) : View(context) {

    private val tintPlate = ColorUtils.blendARGB(accent, Color.BLACK, TINT_DARK)
    private val tintGlyph = ColorUtils.blendARGB(accent, Color.WHITE, TINT_LIGHT)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = RIM
    }
    private val whole = RectF()
    private val bar = RectF()
    private val frame = Path()
    private val barPath = Path()
    private var icon = Path()
    private var blurred: Bitmap? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        whole.set(0f, 0f, w.toFloat(), h.toFloat())
        frame.rewind()
        frame.addRoundRect(whole, dp(RADIUS_DP), dp(RADIUS_DP), Path.Direction.CW)
        val edge = dp(EDGE_DP)
        bar.set(edge, h - edge - dp(BAR_DP), w - edge, h - edge)
        barPath.rewind()
        barPath.addRoundRect(bar, dp(BAR_DP), dp(BAR_DP), Path.Direction.CW)
        icon = shapeMask(shape, dp(ICON_DP))
        blurred = if (finish == Finish.BLURRED && w > 0 && h > 0) blurredWallpaper() else null
    }

    override fun onDraw(canvas: Canvas) {
        canvas.withClip(frame) {
            drawWallpaper(this)
            val edge = dp(EDGE_DP)
            drawIcon(this, edge, APP_ONE)
            drawIcon(this, width - edge - dp(ICON_DP), APP_TWO)
            drawPlate(this, barPath, 0f, 0f, BAR_PLAIN)
            val dot = dp(BAR_DP) / 2
            paint.color = if (finish == Finish.ORIGINAL) BAR_GLYPH else glyph()
            drawCircle(bar.left + dot, bar.centerY(), dot * BAR_GLYPH_SHARE, paint)
        }
    }

    private fun drawIcon(canvas: Canvas, left: Float, app: Int) {
        val top = dp(EDGE_DP)
        val half = dp(ICON_DP) / 2
        drawPlate(canvas, icon, left, top, app)
        paint.color = glyph()
        canvas.drawCircle(left + half, top + half, half * ICON_GLYPH_SHARE, paint)
    }

    private fun glyph(): Int = if (finish == Finish.TINTED) tintGlyph else Color.WHITE

    // One icon's plate or the bar's, at left and top, in the finish; plain:
    // its colour as its app has it.
    private fun drawPlate(canvas: Canvas, path: Path, left: Float, top: Float, plain: Int) {
        canvas.withTranslation(left, top) {
            blurred?.let { picture ->
                withClip(path) {
                    translate(-left, -top)
                    paint.color = Color.BLACK
                    drawBitmap(picture, null, whole, paint)
                }
            }
            paint.color = when (finish) {
                Finish.ORIGINAL -> plain
                Finish.TINTED -> tintPlate
                Finish.GLASS -> CLEAR_VEIL
                Finish.BLURRED -> FROST_VEIL
            }
            drawPath(path, paint)
            if (finish.glass) drawPath(path, rim)
        }
    }

    // The wallpaper's two colours, with a disc and a slope in hard edges.
    private fun drawWallpaper(canvas: Canvas) {
        val (w, h) = whole.width() to whole.height()
        paint.color = Color.BLACK
        paint.shader = LinearGradient(0f, 0f, w, h, wallpaper.first, wallpaper.second, Shader.TileMode.CLAMP)
        canvas.drawRect(whole, paint)
        paint.shader = null
        paint.color = DISC
        canvas.drawCircle(w * DISC_X, h * DISC_Y, w * DISC_RADIUS, paint)
        paint.color = SLOPE
        canvas.drawPath(Path().apply {
            moveTo(0f, h * SLOPE_LEFT)
            lineTo(w, h * SLOPE_RIGHT)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }, paint)
    }

    // The same wallpaper on a few pixels, which the filter smears as it is
    // drawn back to size: enough of a blur at this one.
    private fun blurredWallpaper(): Bitmap {
        val share = BLUR_PIXELS / whole.width()
        val small = createBitmap(BLUR_PIXELS.toInt(), (whole.height() * share).roundToInt().coerceAtLeast(1))
        Canvas(small).apply {
            scale(share, share)
            drawWallpaper(this)
        }
        return small
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    companion object {
        private const val WIDTH_DP = 58
        private const val HEIGHT_DP = 66
        private const val RADIUS_DP = 10f
        private const val EDGE_DP = 6f
        private const val ICON_DP = 20f
        private const val BAR_DP = 14f
        private const val ICON_GLYPH_SHARE = 0.38f
        private const val BAR_GLYPH_SHARE = 0.4f

        private const val APP_ONE = com.supernova.launcher.ui.theme.SampleAppColors.BLUE
        private const val APP_TWO = com.supernova.launcher.ui.theme.SampleAppColors.RED
        private const val BAR_PLAIN = 0xFFF4F4F6.toInt()
        private const val BAR_GLYPH = 0xFF5A5F6A.toInt()
        private const val CLEAR_VEIL = 0x26FFFFFF
        private const val FROST_VEIL = 0x4DFFFFFF
        private const val RIM = 0x99FFFFFF.toInt()
        private const val TINT_DARK = 0.65f
        private const val TINT_LIGHT = 0.55f

        private const val DISC = 0xB3FFFFFF.toInt()
        private const val DISC_X = 0.52f
        private const val DISC_Y = 0.3f
        private const val DISC_RADIUS = 0.2f
        private const val SLOPE = 0x80000000.toInt()
        private const val SLOPE_LEFT = 0.92f
        private const val SLOPE_RIGHT = 0.62f
        private const val BLUR_PIXELS = 6f

        private const val PAD_DP = 8
        private const val GAP_DP = 10
        private const val NAME_SP = 14f
        private const val ABOUT_SP = 12f

        // A finish tile's inside: the sample, and beside it the finish's
        // name and what it does.
        fun tileContent(sample: FinishSampleView): View {
            val context = sample.context
            val density = context.resources.displayMetrics.density
            fun px(value: Int) = (value * density).roundToInt()
            fun line(textRes: Int, size: Float, ink: Int) = TextView(context).apply {
                setText(textRes)
                textSize = size
                setTextColor(ink)
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            val words = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(line(sample.finish.labelRes, NAME_SP, Color.WHITE))
                addView(line(sample.finish.aboutRes, ABOUT_SP, context.getColor(R.color.onboardingSummary)))
            }
            return LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(PAD_DP), px(PAD_DP), px(PAD_DP), px(PAD_DP))
                addView(sample, LinearLayout.LayoutParams(px(WIDTH_DP), px(HEIGHT_DP)))
                addView(
                    words,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        .apply { marginStart = px(GAP_DP) }
                )
            }
        }
    }
}
