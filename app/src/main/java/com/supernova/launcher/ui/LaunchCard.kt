package com.supernova.launcher.ui

import android.app.ActivityOptions
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

// Nebula: the App animations that cover the home screen with a card in the
// icon's main colour, the icon in it, before the app is started: Icon to card
// and Rising card. LaunchPrelude.card plays them, as it plays Circle.
internal enum class LaunchCard {
    // From the icon's place and corners to the whole screen, the icon riding
    // to the screen's middle.
    GROWS {
        override fun place(q: Float, icon: CardSpot, width: Float, height: Float, round: Float, out: CardPlace) {
            out.left = between(icon.left, 0f, q)
            out.top = between(icon.top, 0f, q)
            out.right = between(icon.left + icon.width, width, q)
            out.bottom = between(icon.top + icon.height, height, q)
            out.corner = between(minOf(icon.width, icon.height) * ICON_CORNER, 0f, q)
            out.iconX = between(icon.left + icon.width / 2f, width / 2f, q)
            out.iconY = between(icon.top + icon.height / 2f, height / 2f, q)
            out.iconScale = between(maxOf(icon.width, icon.height) / icon.grown, 1f, q)
        }
    },

    // Whole from the start, up from the foot of the screen with the icon in
    // its middle.
    RISES {
        override fun place(q: Float, icon: CardSpot, width: Float, height: Float, round: Float, out: CardPlace) {
            val down = height * (1f - q)
            out.left = 0f
            out.top = down
            out.right = width
            out.bottom = height + down
            out.corner = round * (1f - q)
            out.iconX = width / 2f
            out.iconY = height / 2f + down
            out.iconScale = 1f
        }
    };

    // Where everything is at q, 0 at the tap and 1 with the screen full, on a
    // screen of that size. round: RISING_CORNER_DP in pixels.
    @Suppress("LongParameterList")
    abstract fun place(q: Float, icon: CardSpot, width: Float, height: Float, round: Float, out: CardPlace)

    companion object {
        // How long the card takes at normal speed, on Motion.OUT.
        const val FILL_MS = 240L

        // How full the screen is when the app is asked for: about 90 ms before
        // the end of a curve that ends slowly. What is left, at most a line of
        // a hundredth of the screen, is gone before any app can show.
        const val ASKS_AT = 0.99f
        const val ICON_DP = 96f
        const val RISING_CORNER_DP = 28f

        // An icon's own corner, as a part of its size.
        private const val ICON_CORNER = 17f / 54f

        // Null for a style that has no card.
        fun of(style: LaunchAnimation): LaunchCard? = when (style) {
            LaunchAnimation.ICON_CARD -> GROWS
            LaunchAnimation.RISING_CARD -> RISES
            else -> null
        }

        // The icon drawn anew at the size it grows to: a picture of the one on
        // screen, stretched, would be soft.
        fun picture(icon: View): Bitmap {
            val size = ICON_DP * icon.resources.displayMetrics.density
            val scale = size / maxOf(icon.width, icon.height)
            val bitmap = createBitmap((icon.width * scale).roundToInt(), (icon.height * scale).roundToInt())
            Canvas(bitmap).apply { scale(scale, scale) }.let(icon::draw)
            return bitmap
        }

        // For what LauncherApps alone can start (a work app, a shortcut): the
        // system's scale-up from the whole screen, which leaves only its fade.
        // Android 17 plays its own opening over the card instead, so the rest
        // is started with no transition (LauncherActivity.opensStill).
        fun handOver(root: View): Bundle =
            ActivityOptions.makeScaleUpAnimation(root, 0, 0, root.width, root.height).toBundle()
    }
}

// The tapped icon's place, and the size its longer side grows to.
internal class CardSpot(val left: Float, val top: Float, val width: Float, val height: Float, val grown: Float)

// The card at one moment, and its icon: the middle it is at and its size
// against the one it grows to.
internal class CardPlace {
    var left = 0f
    var top = 0f
    var right = 0f
    var bottom = 0f
    var corner = 0f
    var iconX = 0f
    var iconY = 0f
    var iconScale = 1f
}

private fun between(from: Float, to: Float, q: Float): Float = from + (to - from) * q

internal class LaunchCardDrawable(
    private val card: LaunchCard,
    icon: RectF,
    private val picture: Bitmap,
    color: Int,
    density: Float
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val spot = CardSpot(icon.left, icon.top, icon.width(), icon.height(), LaunchCard.ICON_DP * density)
    private val round = LaunchCard.RISING_CORNER_DP * density
    private val place = CardPlace()
    private val target = RectF()

    var progress = 0f
        set(value) {
            field = value
            invalidateSelf()
        }

    override fun draw(canvas: Canvas) {
        card.place(progress, spot, bounds.width().toFloat(), bounds.height().toFloat(), round, place)
        canvas.drawRoundRect(place.left, place.top, place.right, place.bottom, place.corner, place.corner, fill)
        val halfWidth = picture.width * place.iconScale / 2f
        val halfHeight = picture.height * place.iconScale / 2f
        target.set(
            place.iconX - halfWidth, place.iconY - halfHeight, place.iconX + halfWidth, place.iconY + halfHeight
        )
        canvas.drawBitmap(picture, null, target, iconPaint)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        iconPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        iconPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
