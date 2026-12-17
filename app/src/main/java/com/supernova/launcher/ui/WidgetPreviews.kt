package com.supernova.launcher.ui

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.view.View
import android.util.AttributeSet
import android.widget.FrameLayout
import android.widget.RemoteViews

// A widget's preview drawn from the provider's own views, as the system's
// widget picker draws it: the preview the app generated (Android 15+),
// else its preview layout (Android 12+). Apps that have neither hand over
// a picture (previewImage), and the picker falls back to that.
object WidgetPreviews {

    // The views to draw, or null when the provider has none. Off the main
    // thread: a generated preview comes over binder.
    fun remoteViews(context: Context, info: AppWidgetProviderInfo): RemoteViews? =
        generated(context, info) ?: layout(info)

    private fun generated(context: Context, info: AppWidgetProviderInfo): RemoteViews? {
        val home = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM ||
            info.generatedPreviewCategories and home == 0
        ) {
            return null
        }
        return runCatching {
            AppWidgetManager.getInstance(context).getWidgetPreview(info.provider, info.profile, home)
        }.getOrNull()
    }

    private fun layout(info: AppWidgetProviderInfo): RemoteViews? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || info.previewLayout == Resources.ID_NULL) return null
        return runCatching { RemoteViews(info.provider.packageName, info.previewLayout) }.getOrNull()
    }

    // How far a widget laid out at its full size shrinks to fit a box:
    // never grown, and the same both ways so it keeps its shape.
    fun fitScale(width: Int, height: Int, boxWidth: Int, boxHeight: Int): Float {
        if (width <= 0 || height <= 0) return 1f
        return minOf(1f, boxWidth.toFloat() / width, boxHeight.toFloat() / height)
    }
}

// Holds one widget's views laid out at the widget's size on the home grid
// and shown shrunk into the preview's box, so text and padding keep their
// proportions instead of reflowing into a small cell. Live rather than a
// snapshot: a TextClock (Nebula's Clock) only shows the time once attached.
class ScaledWidgetPreview @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private var fullWidth = 0
    private var fullHeight = 0
    private var boxWidth = 0
    private var boxHeight = 0
    private var scale = 1f

    // `content`: the applied views. Sizes in pixels.
    fun show(content: View, width: Int, height: Int, maxWidth: Int, maxHeight: Int) {
        removeAllViews()
        fullWidth = width
        fullHeight = height
        boxWidth = maxWidth
        boxHeight = maxHeight
        content.pivotX = 0f
        content.pivotY = 0f
        addView(content, LayoutParams(width, height))
        requestLayout()
    }

    fun clear() {
        removeAllViews()
        fullWidth = 0
        fullHeight = 0
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val content = getChildAt(0)
        if (content == null || fullWidth <= 0 || fullHeight <= 0) {
            setMeasuredDimension(0, 0)
            return
        }
        // The cell's own width caps the box as well.
        val room = MeasureSpec.getSize(widthMeasureSpec)
        val widthCap = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) boxWidth
        else minOf(boxWidth, room)
        scale = WidgetPreviews.fitScale(fullWidth, fullHeight, widthCap, boxHeight)
        content.measure(
            MeasureSpec.makeMeasureSpec(fullWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(fullHeight, MeasureSpec.EXACTLY)
        )
        content.scaleX = scale
        content.scaleY = scale
        setMeasuredDimension((fullWidth * scale).toInt(), (fullHeight * scale).toInt())
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        getChildAt(0)?.layout(0, 0, fullWidth, fullHeight)
    }

    // A preview takes no touches: the cell around it is what is tapped and
    // long-pressed, and a widget's own buttons would swallow them.
    // Not clickable itself, so the touch it keeps from them goes on to the
    // cell.
    override fun onInterceptTouchEvent(ev: android.view.MotionEvent?): Boolean = true

    init {
        clipChildren = true
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }
}
