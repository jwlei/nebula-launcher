package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R
import com.supernova.launcher.data.BlankIcon

// Nebula: a private app's icon while the lock is open (AppLock): a small
// padlock in its bottom end corner, so an unlocked private app doesn't pass
// for an ordinary one. Drawn over the icon without touching the shared,
// cached drawable underneath, as PausedIcon is.
object LockBadge {

    // mark: the glyph on the plate, the padlock unless another mark borrows
    // the plate (HiddenMark).
    fun of(context: Context, icon: Drawable?, @DrawableRes mark: Int = R.drawable.ic_padlock): Drawable? {
        val glyph = AppCompatResources.getDrawable(context, mark)?.mutate()
            ?.apply { setTint(Color.WHITE) }
        return if (icon == null || glyph == null) icon else LockBadgeDrawable(icon, glyph)
    }
}

private class LockBadgeDrawable(private val icon: Drawable, private val glyph: Drawable) :
    Drawable(), Drawable.Callback, BlankIcon.IconHolder {

    override val held: List<Drawable> get() = listOf(icon)

    // A badge under the mark is this icon's own, and its picture can come in
    // late (BadgeDrawable.face): it redraws this. The catalog's shared
    // instance is left to the views it is in.
    init {
        if (icon is BadgeDrawable) icon.callback = this
    }

    override fun invalidateDrawable(who: Drawable) = invalidateSelf()

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) = scheduleSelf(what, `when`)

    override fun unscheduleDrawable(who: Drawable, what: Runnable) = unscheduleSelf(what)

    private val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLATE_COLOR }

    override fun draw(canvas: Canvas) {
        // The icon may be the catalog's shared instance, drawn elsewhere at
        // other bounds: borrow them for this draw only.
        val layer = if (badgeAlpha < FULL_ALPHA) canvas.saveLayerAlpha(null, badgeAlpha) else canvas.save()
        val saved = icon.copyBounds()
        icon.bounds = bounds
        icon.draw(canvas)
        icon.bounds = saved
        val size = (bounds.width() * BADGE_FRACTION).toInt()
        val right = if (layoutDirection == android.util.LayoutDirection.RTL) bounds.left + size else bounds.right
        val left = right - size
        val top = bounds.bottom - size
        val radius = size / 2f
        canvas.drawCircle(left + radius, top + radius, radius, plate)
        val inset = (size * GLYPH_INSET).toInt()
        glyph.setBounds(left + inset, top + inset, right - inset, bounds.bottom - inset)
        glyph.draw(canvas)
        canvas.restoreToCount(layer)
    }

    override fun getIntrinsicWidth(): Int = icon.intrinsicWidth

    override fun getIntrinsicHeight(): Int = icon.intrinsicHeight

    // Through a layer, so the shared icon's own alpha is left alone.
    private var badgeAlpha = FULL_ALPHA

    override fun setAlpha(alpha: Int) {
        badgeAlpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val BADGE_FRACTION = 0.36f
        const val GLYPH_INSET = 0.2f
        const val PLATE_COLOR = 0xCC202124.toInt()
        const val FULL_ALPHA = 255
    }
}
