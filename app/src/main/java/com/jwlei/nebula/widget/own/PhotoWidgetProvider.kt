package com.jwlei.nebula.widget.own

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.RemoteViews
import com.jwlei.nebula.R
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.widget.WidgetIntents
import java.io.File
import java.net.URLEncoder
import java.time.ZoneId

// Nebula: the Photo frame widget: one picture, or a few that take turns
// (PhotoTurns), picked in the system's photo picker, which needs no access to
// the gallery, and kept as copies (PhotoStore).
class PhotoWidgetProvider : OwnWidgetProvider(OwnWidget.PHOTO) {

    // Nebula: whose turn it is goes by the local clock.
    override val redrawOn = setOf(Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)

    override fun received(context: Context, intent: Intent) {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        when (intent.action) {
            ACTION_NEXT -> {
                val settings = OwnSettings.photo.of(context, widgetId)
                OwnSettings.photo.save(context, widgetId, settings.copy(skipped = (settings.skipped + 1) % SKIP_WRAP))
            }
            // Nebula: its turn came (wake): drawn with the next picture.
            ACTION_TURN -> Unit
            else -> return
        }
        draw(context, AppWidgetManager.getInstance(context), widgetId)
    }

    override fun deleted(context: Context, widgetIds: IntArray) {
        PhotoStore.remove(context, widgetIds)
        OwnViews.unwake(context, PhotoWidgetProvider::class.java, ACTION_TURN, widgetIds)
    }

    companion object {

        private const val ACTION_NEXT = "com.jwlei.nebula.widget.PHOTO_NEXT"
        private const val ACTION_TURN = "com.jwlei.nebula.widget.PHOTO_TURN"
        private const val ACTION_NOTHING = "com.jwlei.nebula.widget.PHOTO_NOTHING"
        // Any multiple of every count a frame can have keeps the turn in
        // step; this only keeps the number small.
        private const val SKIP_WRAP = 27_720
        private const val MAX_PX = 900f

        fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val settings = OwnSettings.photo.of(context, widgetId)
            val files = PhotoStore.files(context, widgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_photo)
            val size = OwnViews.size(context, manager, widgetId)
            val density = context.resources.displayMetrics.density
            val scale = minOf(1f, MAX_PX / (maxOf(size.widthDp, size.heightDp) * density))
            val circle = settings.shape == PhotoSettings.Shape.CIRCLE
            val side = minOf(size.widthDp, size.heightDp)
            val width = ((if (circle) side else size.widthDp) * density * scale).toInt().coerceAtLeast(1)
            val height = ((if (circle) side else size.heightDp) * density * scale).toInt().coerceAtLeast(1)
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val turn = PhotoTurns.index(now, settings.every, settings.skipped, files.size, zone)
            // Nebula: woken on the turn itself, the only thing that changes it.
            PhotoTurns.nextAt(now, settings.every, files.size, zone)?.let {
                OwnViews.wake(context, PhotoWidgetProvider::class.java, ACTION_TURN, widgetId, it)
            }
            val file = files.getOrNull(turn)
            val picture = file?.let { WidgetBitmaps.read(it, width, height) }

            OwnViews.show(views, R.id.widgetPhotoImage, picture != null)
            OwnViews.show(views, R.id.widgetPhotoEmpty, picture == null)
            val choose = WidgetIntents.activity(context, widgetId, PhotoPickActivity.intent(context, widgetId))
            if (picture == null) {
                views.setOnClickPendingIntent(R.id.widgetPhotoRoot, choose)
            } else {
                val radius = when (settings.shape) {
                    PhotoSettings.Shape.ROUNDED -> context.resources.getDimension(R.dimen.widget_corner_radius) * scale
                    PhotoSettings.Shape.SQUARE -> 0f
                    PhotoSettings.Shape.CIRCLE -> width / 2f
                }
                views.setImageViewBitmap(R.id.widgetPhotoImage, WidgetBitmaps.filled(picture, width, height, radius))
                val own = PhotoWidgetProvider::class.java
                val tap = when (settings.tap) {
                    PhotoSettings.Tap.NEXT -> OwnViews.broadcast(context, own, ACTION_NEXT, widgetId)
                    PhotoSettings.Tap.CHOOSE -> choose
                    // A widget's views can't take a tap back, only be given another.
                    PhotoSettings.Tap.NOTHING -> OwnViews.broadcast(context, own, ACTION_NOTHING, widgetId)
                }
                views.setOnClickPendingIntent(R.id.widgetPhotoRoot, tap)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}

// Nebula: a Photo frame's pictures: copies, shrunk to what a widget can
// show, in the app's own storage under the widget's id. A copy, so the frame
// keeps its picture whatever happens to the original, and Nebula needs no
// access to the gallery to draw it again later. They go with the widget.
object PhotoStore {

    const val MAX_PHOTOS = 12
    private const val DIR = "widget_photos"
    private const val WAITING = "waiting-"
    private const val LONG_EDGE_PX = 1280
    private const val QUALITY = 88

    fun files(context: Context, widgetId: Int): List<File> =
        dir(context, widgetId).listFiles().orEmpty().filter { it.isFile && it.extension == "jpg" }.sortedBy { it.name }

    // The picked pictures in place of the ones it had. A picture that can't
    // be read is left out; with none readable, the old ones stay. Off the
    // main thread. The number kept.
    fun replace(context: Context, widgetId: Int, picked: List<Uri>): Int {
        val target = dir(context, widgetId)
        val fresh = File(target.parentFile, "${target.name}.new").apply {
            deleteRecursively()
            mkdirs()
        }
        var kept = 0
        picked.take(MAX_PHOTOS).forEach { uri ->
            val copied = runLogged("copy a picture for the photo widget") {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longEdge = maxOf(info.size.width, info.size.height)
                    if (longEdge > LONG_EDGE_PX) {
                        val scale = LONG_EDGE_PX.toFloat() / longEdge
                        decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                    }
                }
                File(fresh, "%02d.jpg".format(kept)).outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it)
                }
            }
            if (copied.isSuccess) kept++
        }
        if (kept > 0) {
            target.deleteRecursively()
            fresh.renameTo(target)
        } else {
            fresh.deleteRecursively()
        }
        return kept
    }

    fun remove(context: Context, widgetIds: IntArray) = widgetIds.forEach { dir(context, it).deleteRecursively() }

    // Nebula: the pictures of a widget whose id Android dropped: to the id
    // that took its place, or to wait for one by its place in the layout
    // (KeptLooks). Copied, whole or not at all, so it can be done again.
    fun copy(context: Context, from: Int, to: Int) = copy(dir(context, from), dir(context, to))

    fun wait(context: Context, widgetId: Int, place: String) = copy(dir(context, widgetId), waiting(context, place))

    // True when some waited there.
    fun adopt(context: Context, place: String, widgetId: Int): Boolean {
        val target = dir(context, widgetId)
        val waited = waiting(context, place).takeIf { it.isDirectory } ?: return false
        target.deleteRecursively()
        return waited.renameTo(target)
    }

    fun dropWaiting(context: Context) {
        File(context.filesDir, DIR).listFiles().orEmpty()
            .filter { it.name.startsWith(WAITING) }.forEach { it.deleteRecursively() }
    }

    internal fun copy(from: File, to: File) {
        if (!from.isDirectory) return
        val fresh = File(to.parentFile, "${to.name}.new").apply { deleteRecursively() }
        from.copyRecursively(fresh)
        to.deleteRecursively()
        fresh.renameTo(to)
    }

    private fun dir(context: Context, widgetId: Int) = File(File(context.filesDir, DIR), widgetId.toString())

    // A place can hold any character: a backup may come from anywhere.
    private fun waiting(context: Context, place: String) =
        File(File(context.filesDir, DIR), WAITING + URLEncoder.encode(place, "UTF-8"))
}
