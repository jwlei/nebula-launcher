package com.supernova.launcher.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.Size
import android.view.Gravity
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDialog
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.google.android.material.button.MaterialButton
import com.supernova.launcher.R

// Nebula: the one window every widget setting opens in (Clock style, Stack
// settings, Scale, Padding): full screen, a bar with Back, the title,
// Default and Save, a live picture of the widget, and the setting's rows
// below. The widget itself takes each change where it stands, behind this
// window, and the picture is taken again whenever it draws, so what shows
// is the widget as it will be. The picture stays put while the rows scroll
// (pinned, the default) or scrolls away with them; the choice is kept.
class WidgetOptionsScreen(
    private val activity: AppCompatActivity,
    private val title: CharSequence,
    private val widgetView: View,
    // The box the widget is drawn inside, outlined in the picture: its cell,
    // which the Padding setting shows the widget moving in from.
    private val cell: Size = Size(widgetView.width, widgetView.height)
) {
    val rows = DialogRows(activity)

    private val snapshot = WidgetSnapshotView(activity)
    private val previewCard = FrameLayout(activity)
    private val pinnedSlot = FrameLayout(activity)
    private val scrollColumn = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val pin = ImageButton(activity)
    private var captured: Bitmap? = null
    private var capturePosted = false
    private val onWidgetDrawn = ViewTreeObserver.OnDrawListener { postCapture() }

    // committed: Save or Default was tapped; otherwise onCancel runs once
    // the window is gone, by Back, the arrow or the system.
    fun show(onSave: () -> Unit, onDefault: () -> Unit, onCancel: () -> Unit) {
        val dialog = AppCompatDialog(activity, R.style.Theme_Supernova_WidgetOptions)
        var committed = false
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(activity.getColor(R.color.surface))
        }
        root.addView(bar(
            onBack = { dialog.cancel() },
            onDefault = { committed = true; onDefault(); dialog.dismiss() },
            onSave = { committed = true; onSave(); dialog.dismiss() }
        ))
        buildPreview()
        root.addView(pinnedSlot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, previewHeight()))
        val scroll = ScrollView(activity).apply { isFillViewport = true }
        scroll.addView(scrollColumn)
        scrollColumn.addView(rows.column)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        place(pinned(activity))

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        dialog.setContentView(root)
        dialog.window?.let { window ->
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !night
                isAppearanceLightNavigationBars = !night
            }
        }
        widgetView.viewTreeObserver.addOnDrawListener(onWidgetDrawn)
        dialog.setOnDismissListener {
            widgetView.viewTreeObserver.takeIf { it.isAlive }?.removeOnDrawListener(onWidgetDrawn)
            if (!committed) onCancel()
        }
        OpenDialogs.track(dialog)
        dialog.show()
        capture()
    }

    private fun bar(onBack: () -> Unit, onDefault: () -> Unit, onSave: () -> Unit): View {
        val ink = activity.getColor(R.color.textPrimary)
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = activity.dp(BAR_DP)
            setPadding(activity.dp(EDGE_DP / 2), 0, activity.dp(EDGE_DP), 0)
            addView(ImageButton(activity).apply {
                setImageResource(R.drawable.ic_back)
                imageTintList = android.content.res.ColorStateList.valueOf(ink)
                background = null
                contentDescription = activity.getString(R.string.cancel)
                setOnClickListener { onBack() }
            }, LinearLayout.LayoutParams(activity.dp(BUTTON_DP), activity.dp(BUTTON_DP)))
            addView(TextView(activity).apply {
                text = title
                setTextColor(ink)
                setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(MaterialButton(activity, null, androidx.appcompat.R.attr.borderlessButtonStyle).apply {
                setText(R.string.option_default)
                setOnClickListener { onDefault() }
            })
            addView(MaterialButton(activity).apply {
                setText(R.string.save)
                setOnClickListener { onSave() }
            })
        }
    }

    // The widget's picture on a dark card, readable for widgets made to sit
    // on a wallpaper, with the pin in its corner, as on a settings page.
    private fun buildPreview() {
        previewCard.background = GradientDrawable().apply {
            cornerRadius = activity.dp(CARD_RADIUS_DP).toFloat()
            setColor(PREVIEW_FILL)
        }
        previewCard.clipToOutline = true
        previewCard.addView(snapshot, FrameLayout.LayoutParams(MATCH, MATCH))
        pin.apply {
            setBackgroundResource(R.drawable.bg_preview_pin)
            val inset = activity.dp(PIN_INSET_DP)
            setPadding(inset, inset, inset, inset)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            imageTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            setOnClickListener {
                place(!isPinned)
                savePinned(activity, isPinned)
            }
        }
        val pinSize = activity.dp(PIN_DP)
        previewCard.addView(pin, FrameLayout.LayoutParams(pinSize, pinSize, Gravity.TOP or Gravity.END).apply {
            setMargins(activity.dp(EDGE_DP / 2), activity.dp(EDGE_DP / 2), activity.dp(EDGE_DP / 2), 0)
        })
    }

    private var isPinned = true

    // Pinned: the card in its own slot above the scrolling rows. Unpinned:
    // the card heads the rows, and scrolls away with them.
    private fun place(pinned: Boolean) {
        isPinned = pinned
        (previewCard.parent as? ViewGroup)?.removeView(previewCard)
        val margin = activity.dp(EDGE_DP)
        if (pinned) {
            pinnedSlot.visibility = View.VISIBLE
            pinnedSlot.addView(previewCard, FrameLayout.LayoutParams(MATCH, MATCH).apply {
                setMargins(margin, 0, margin, margin / 2)
            })
        } else {
            pinnedSlot.visibility = View.GONE
            scrollColumn.addView(previewCard, 0, LinearLayout.LayoutParams(MATCH, previewHeight()).apply {
                setMargins(margin, 0, margin, margin / 2)
            })
        }
        pin.setImageResource(if (pinned) R.drawable.ic_pin_on else R.drawable.ic_pin)
        pin.contentDescription = activity.getString(if (pinned) R.string.preview_unpin else R.string.preview_pin)
    }

    private fun previewHeight(): Int = (activity.resources.displayMetrics.heightPixels * PREVIEW_OF_SCREEN).toInt()

    // Once per frame at most: the widget drew, so its picture is taken again.
    private fun postCapture() {
        if (capturePosted) return
        capturePosted = true
        widgetView.post {
            capturePosted = false
            capture()
        }
    }

    // The widget drawn into a picture; a widget whose drawing can't be done
    // off screen (a hardware bitmap in it) is copied from the window instead.
    private fun capture() {
        val width = widgetView.width
        val height = widgetView.height
        if (width <= 0 || height <= 0) return
        val bitmap = captured?.takeIf { it.width == width && it.height == height }
            ?: createBitmap(width, height).also { captured = it }
        bitmap.eraseColor(Color.TRANSPARENT)
        val drawn = runCatching { widgetView.draw(Canvas(bitmap)) }.isSuccess
        if (drawn) snapshot.show(bitmap, cell) else copyFromWindow(width, height)
    }

    private fun copyFromWindow(width: Int, height: Int) {
        val window = activity.window ?: return
        val at = IntArray(2).also(widgetView::getLocationInWindow)
        val copy = createBitmap(width, height)
        PixelCopy.request(window, Rect(at[0], at[1], at[0] + width, at[1] + height), copy, { result ->
            if (result == PixelCopy.SUCCESS) snapshot.show(copy, cell)
        }, Handler(Looper.getMainLooper()))
    }

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val BAR_DP = 64
        private const val BUTTON_DP = 48
        private const val EDGE_DP = 16
        private const val CARD_RADIUS_DP = 20
        private const val PIN_DP = 36
        private const val PIN_INSET_DP = 8
        private const val PREVIEW_OF_SCREEN = 0.34f
        private const val PREVIEW_FILL = 0xFF16161C.toInt()
        private const val FILE = "nebula_widget_options"
        private const val KEY_PINNED = "preview_pinned"

        // Pinned unless the pin was tapped off.
        fun pinned(context: Context): Boolean =
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_PINNED, true)

        private fun savePinned(context: Context, pinned: Boolean) =
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean(KEY_PINNED, pinned) }
    }
}

// The widget's picture, as large as fits and never above its own size,
// centred in its cell, whose box is outlined.
class WidgetSnapshotView(context: Context) : View(context) {
    private var picture: Bitmap? = null
    private var cell = Size(0, 0)
    private val box = RectF()
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1f)
        color = OUTLINE
        pathEffect = DashPathEffect(floatArrayOf(context.dp(DASH_DP), context.dp(DASH_DP)), 0f)
    }

    fun show(bitmap: Bitmap, cell: Size) {
        picture = bitmap
        this.cell = Size(maxOf(cell.width, bitmap.width), maxOf(cell.height, bitmap.height))
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val shown = picture ?: return
        val margin = context.dp(MARGIN_DP).toFloat()
        val room = minOf((width - 2 * margin) / cell.width, (height - 2 * margin) / cell.height)
        val scale = minOf(1f, room)
        val boxWidth = cell.width * scale
        val boxHeight = cell.height * scale
        box.set((width - boxWidth) / 2f, (height - boxHeight) / 2f, (width + boxWidth) / 2f, (height + boxHeight) / 2f)
        canvas.drawRoundRect(box, context.dp(CORNER_DP), context.dp(CORNER_DP), outline)
        canvas.withTranslation(box.centerX() - shown.width * scale / 2f, box.centerY() - shown.height * scale / 2f) {
            scale(scale, scale)
            drawBitmap(shown, 0f, 0f, null)
        }
    }

    private companion object {
        const val MARGIN_DP = 24
        const val DASH_DP = 4f
        const val CORNER_DP = 8f
        const val OUTLINE = 0x4DFFFFFF
    }
}
