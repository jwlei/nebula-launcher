package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.LruCache
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import com.supernova.launcher.R

// The picker's widget previews, as the system's own picker shows them: the
// provider's own views drawn live and shrunk (WidgetPreviews), else its
// preview picture, else its app icon. Worked out off the main thread and
// kept for the last few dozen widgets.
class WidgetPickerPreviews {

    // One cell's two ways of showing a preview; only one is shown.
    class Slot(val preview: ImageView, val live: ScaledWidgetPreview) {
        // The one showing, which a long-press lifts.
        val shown: View get() = if (live.isVisible) live else preview
    }

    // What a cell shows: the provider's own views, or a picture.
    private sealed interface Preview {
        class Live(val views: RemoteViews) : Preview
        class Picture(val drawable: Drawable) : Preview
    }

    private val cache = LruCache<String, Preview>(CACHED)
    // Providers whose own views failed to draw here: their picture instead.
    private val liveFailed = mutableSetOf<String>()
    // What widgets' own views are made in: the system's look, day or night
    // as the device is, as on the home screen; not the sheet's ink.
    private var widgetContext: Context? = null

    // The slot's picture box (the ImageView's max size) is set first: a
    // live preview shrinks into the same box.
    fun bind(widget: WidgetPickerEntry.Widget, slot: Slot) {
        val key = keyOf(widget)
        slot.preview.tag = key
        val cached = cache.get(key)
        show(cached, widget, slot)
        if (cached == null) load(widget, slot)
    }

    // A slot left empty. A recycled one may still hold another widget's
    // picture, which would keep its cell tall and push the lone preview
    // beside it down (a row lines its cells up at the bottom).
    fun clear(slot: Slot) {
        slot.preview.tag = null
        slot.preview.setImageDrawable(null)
        slot.live.clear()
        slot.live.isVisible = false
    }

    private fun keyOf(widget: WidgetPickerEntry.Widget) = widget.info.provider.flattenToString()

    // Off the main thread: it opens the provider app's resources and decodes
    // a bitmap, which on the main thread made the picker stutter as a group
    // opened or a search matched many widgets.
    private fun load(widget: WidgetPickerEntry.Widget, slot: Slot) {
        val key = keyOf(widget)
        val appContext = slot.preview.context.applicationContext
        val tryLive = key !in liveFailed && widget.widthPx > 0 && widget.heightPx > 0
        loader.execute {
            val loaded = (if (tryLive) WidgetPreviews.remoteViews(appContext, widget.info) else null)
                ?.let { Preview.Live(it) }
                ?: picture(widget, appContext)?.let { Preview.Picture(it) }
            mainHandler.post {
                if (loaded != null) cache.put(key, loaded)
                // The slot may show another widget by now.
                if (slot.preview.tag == key) show(loaded, widget, slot)
            }
        }
    }

    private fun show(shown: Preview?, widget: WidgetPickerEntry.Widget, slot: Slot) {
        val preview = slot.preview
        val live = slot.live
        if (shown is Preview.Live) {
            val context = widgetContext
                ?: ContextThemeWrapper(live.context.applicationContext, WIDGET_THEME).also { widgetContext = it }
            val content = runCatching { shown.views.apply(context, live) }.getOrNull()
            if (content != null) {
                preview.setImageDrawable(null)
                preview.isVisible = false
                live.show(content, widget.widthPx, widget.heightPx, preview.maxWidth, preview.maxHeight)
                live.isVisible = true
                return
            }
            // The provider's views would not draw here: its picture instead.
            liveFailed.add(keyOf(widget))
            cache.remove(keyOf(widget))
            load(widget, slot)
        }
        live.clear()
        live.isVisible = false
        preview.isVisible = true
        preview.setImageDrawable((shown as? Preview.Picture)?.drawable)
    }

    // The provider's preview picture, or its app icon as the launcher draws
    // it. The cell shows a picture at its own size, so the stand-in icon is
    // drawn at a fixed one.
    private fun picture(widget: WidgetPickerEntry.Widget, appContext: Context): Drawable? =
        runCatching { widget.info.loadPreviewImage(appContext, 0) }.getOrNull()
            ?.takeIf { it.intrinsicWidth > 0 && it.intrinsicHeight > 0 }
            ?: (
                widget.appIcon
                    ?: runCatching {
                        appContext.packageManager.getApplicationIcon(widget.info.provider.packageName)
                    }.getOrNull()
                    ?: AppCompatResources.getDrawable(appContext, R.drawable.ic_widget)
                )?.let { icon ->
                val size = appContext.resources.getDimensionPixelSize(R.dimen.widget_preview_icon)
                runCatching {
                    // With room for an app icon's shadow, which a copy at
                    // its own size cut off.
                    val inner = (size / (1f + 2 * ICON_PICTURE_ROOM_FRACTION)).toInt()
                    iconPictureWithRoom(icon, inner, inner).first.toDrawable(appContext.resources)
                }.getOrNull()
            }

    private companion object {
        const val CACHED = 40

        // What a widget's views are drawn in: the device's light or dark
        // theme, as on the home screen; before Android 10, which has no
        // DayNight one, the device's default.
        val WIDGET_THEME = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            android.R.style.Theme_DeviceDefault_DayNight
        } else {
            android.R.style.Theme_DeviceDefault
        }

        // One background thread for every picker's previews, in the order
        // the cells asked for them.
        val loader: java.util.concurrent.ExecutorService by lazy {
            java.util.concurrent.Executors.newSingleThreadExecutor { task ->
                Thread(task, "widget-previews").apply { isDaemon = true }
            }
        }
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    }
}
