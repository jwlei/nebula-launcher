package com.supernova.launcher.data

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.util.DisplayMetrics
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import com.supernova.launcher.runLogged
import java.util.Collections
import java.util.WeakHashMap

// The system's mark for another profile (work, a dual app) on a rendered
// icon.
//
// The system badges a copy of the icon cut to the icon's own size, which
// loses the shadow that falls outside it (ShadowedIconDrawable), or, when
// it can, draws on the icon's own bitmap, which the disk cache may be
// saving just then. So it badges an empty picture instead, and that goes
// over a copy of the icon's bitmap, where the icon is in it.
class ProfileBadge(private val context: Context) {

    // Nebula: a badged picture's colour from before its badge, for as long as
    // the picture is kept (LaunchIcon).
    private val under = Collections.synchronizedMap(WeakHashMap<Bitmap, Int>())

    fun colorUnder(badged: Drawable): Int? = IconRenderer.bitmapOf(badged)?.let(under::get)

    // The icon as it is for this profile's own apps, or if badging fails.
    // Nebula: a transparent icon too (BlankIcon). A badge on it would show, and
    // the system would make a picture of it, with its mark as it was just then.
    fun on(icon: Drawable, user: UserHandle): Drawable {
        if (user == Process.myUserHandle() || BlankIcon.isIn(icon)) return icon
        return runLogged("badge icon for its profile") {
            when (icon) {
                is ShadowedIconDrawable ->
                    ShadowedIconDrawable(badged(icon.bitmap, icon.margin, user), icon.margin)
                is BitmapDrawable -> badged(icon.bitmap, 0, user).toDrawable(context.resources)
                else -> context.packageManager.getUserBadgedIcon(icon, user)
            }
        }.getOrNull()?.also { remember(icon, it) } ?: icon
    }

    private fun remember(icon: Drawable, badged: Drawable) {
        val picture = IconRenderer.bitmapOf(badged) ?: return
        DominantColor.of(IconRenderer.bitmapOf(icon))?.let { under[picture] = it }
    }

    // margin: what `bitmap` has around the icon on every side.
    private fun badged(bitmap: Bitmap, margin: Int, user: UserHandle): Bitmap {
        val size = bitmap.width - 2 * margin
        val empty = createBitmap(size, size).toDrawable(context.resources)
        val badge = context.packageManager.getUserBadgedIcon(empty, user).toBitmap(size, size)
        return bitmap.copy(Bitmap.Config.ARGB_8888, true).also {
            Canvas(it).drawBitmap(badge, margin.toFloat(), margin.toFloat(), null)
        }
    }
}

// An app's own icon, with no profile's badge on it yet. With no density
// asked for, One UI hands over a dual app's flattened with its badge on: it
// was drawn as a legacy icon, small on a plate, and badged again. Asked for
// at one, it is the app's own.
//
// Nebula: `scale`, how many times its own size it is rendered at (a large
// icon, or the icon size settings). Its art is then asked for at the density
// that size needs, up to the densest apps ship: a picture drawn for this
// screen and stretched is soft, where the app has a larger one.
fun LauncherActivityInfo.unbadgedIcon(context: Context, scale: Float = 1f): Drawable? {
    val screen = context.resources.displayMetrics.densityDpi
    val sharper = IconDensity.forScale(screen, scale)
    return getIcon(sharper ?: if (user == Process.myUserHandle()) 0 else screen)
}

// Nebula: the density an icon enlarged `scale` times is asked for at; null
// where the screen's own is enough.
object IconDensity {
    private val SHIPPED = listOf(
        DisplayMetrics.DENSITY_XHIGH, DisplayMetrics.DENSITY_XXHIGH, DisplayMetrics.DENSITY_XXXHIGH
    )

    fun forScale(screenDpi: Int, scale: Float): Int? {
        if (scale <= 1f) return null
        val needed = screenDpi * scale
        return (SHIPPED.firstOrNull { it >= needed } ?: SHIPPED.last()).takeIf { it > screenDpi }
    }
}
