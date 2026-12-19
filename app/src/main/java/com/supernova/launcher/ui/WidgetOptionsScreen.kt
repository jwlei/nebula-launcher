package com.supernova.launcher.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.Size
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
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
// settings, Blur panel, Scale, Padding): full screen over the wallpaper, a
// bar with Back, the title, Default and Save, a live picture of the widget
// standing on the wallpaper, and the setting's rows on a card below. The
// home screen is hidden while it is up, so the wallpaper shows through the
// top of this window; the widget itself takes each change where it stands,
// and its picture is taken again a few times a second, so what shows is
// the widget as it will be; while a row is touched, and for a moment after,
// it is taken at every frame, so a slider's change shows under the finger.
// The picture stays put while the rows scroll (pinned, the default) or
// scrolls away under them; the choice is kept.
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
    private val rowsCard = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val pin = ImageButton(activity)
    private var captured: Bitmap? = null
    private var capturedBack: Bitmap? = null
    private var isPinned = true
    private var showing = false
    private val refresh = object : Runnable {
        override fun run() {
            if (!showing) return
            capture()
            widgetView.postDelayed(this, REFRESH_MS)
        }
    }

    // Until when the picture is taken at every frame, and whether that is
    // under way: a touch on the rows starts it or keeps it going.
    private var busyUntil = 0L
    private var framing = false
    private val frame = object : Runnable {
        override fun run() {
            framing = showing && SystemClock.uptimeMillis() < busyUntil
            if (!framing) return
            capture()
            snapshot.postOnAnimation(this)
        }
    }

    private var save: () -> Unit = {}

    // As Save: what a row of a setting's own (a picker's Done) can ask for.

    // committed: Save or Default was tapped. Otherwise onCancel runs once
    // the window is gone by Back or the arrow, and onSave when anything
    // else closed it (a Home press): what showed live is kept.
    fun show(onSave: () -> Unit, onDefault: () -> Unit, onCancel: () -> Unit) {
        val dialog = AppCompatDialog(activity, R.style.Theme_Supernova_WidgetOptions)
        var committed = false
        // Nebula: Back and the arrow cancel the dialog; Home only dismisses it.
        var cancelled = false
        dialog.setOnCancelListener { cancelled = true }
        val root = root()
        save = {
            committed = true
            onSave()
            dialog.dismiss()
        }
        val bar = bar(
            onBack = { dialog.cancel() },
            onDefault = { committed = true; onDefault(); dialog.dismiss() },
            onSave = { save() }
        )
        root.addView(bar)
        buildPreview()
        root.addView(pinnedSlot, LinearLayout.LayoutParams(MATCH, previewHeight()))
        rowsCard.background = GradientDrawable().apply {
            val radius = activity.dp(CARD_RADIUS_DP).toFloat()
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
            setColor(activity.getColor(R.color.surface))
        }
        rowsCard.setPadding(0, activity.dp(EDGE_DP), 0, 0)
        rowsCard.addView(rows.column)
        scrollColumn.addView(rowsCard, LinearLayout.LayoutParams(MATCH, 0, 1f))
        val scroll = ScrollView(activity).apply { isFillViewport = true }
        scroll.addView(scrollColumn)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        place(pinned(activity))

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            bar.updatePadding(top = bars.top)
            root.updatePadding(left = bars.left, right = bars.right)
            rows.column.updatePadding(bottom = activity.dp(EDGE_DP) + bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        dialog.setContentView(root)
        dialog.window?.let(::fullScreen)
        val home = activity.window?.decorView
        dialog.setOnDismissListener {
            showing = false
            home?.visibility = View.VISIBLE
            when {
                committed -> Unit
                cancelled -> onCancel()
                else -> onSave()
            }
        }
        OpenDialogs.track(dialog)
        dialog.show()
        // The home screen out of the way of the wallpaper; the widget is
        // still laid out and updated, and drawn here into its picture.
        home?.visibility = View.INVISIBLE
        showing = true
        refresh.run()
    }

    // The window's column, which sees every touch on its rows on the way
    // down to them.
    private fun root(): LinearLayout = object : LinearLayout(activity) {
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            touched()
            return super.dispatchTouchEvent(ev)
        }
    }.apply { orientation = LinearLayout.VERTICAL }

    // A change may reach the widget a frame or two after the touch that
    // made it (a widget drawn by its app), so the frames go on a moment.
    private fun touched() {
        busyUntil = SystemClock.uptimeMillis() + BUSY_MS
        if (framing || !showing) return
        framing = true
        snapshot.postOnAnimation(frame)
    }

    private fun fullScreen(window: android.view.Window) {
        window.setLayout(MATCH, MATCH)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            // The status bar is over the wallpaper, the navigation bar
            // over the card.
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = !night
        }
    }

    // Light on a shade at the top of the wallpaper, as the status bar is.
    private fun bar(onBack: () -> Unit, onDefault: () -> Unit, onSave: () -> Unit): View {
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = activity.dp(BAR_DP)
            setPadding(activity.dp(EDGE_DP / 2), 0, activity.dp(EDGE_DP), 0)
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(BAR_SHADE, 0))
            addView(ImageButton(activity).apply {
                setImageResource(R.drawable.ic_back)
                imageTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
                background = null
                contentDescription = activity.getString(R.string.cancel)
                setOnClickListener { onBack() }
            }, LinearLayout.LayoutParams(activity.dp(BUTTON_DP), activity.dp(BUTTON_DP)))
            addView(TextView(activity).apply {
                text = title
                SpokenRole.heading(this)
                setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)
                setTextColor(Color.WHITE)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(MaterialButton(activity, null, androidx.appcompat.R.attr.borderlessButtonStyle).apply {
                setText(R.string.option_default)
                setTextColor(Color.WHITE)
                setOnClickListener { onDefault() }
            })
            addView(MaterialButton(activity).apply {
                setText(R.string.save)
                setOnClickListener { onSave() }
            })
        }
    }

    // The widget's picture straight on the wallpaper, with the pin in the
    // corner, as on a settings page's preview.
    private fun buildPreview() {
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
            setMargins(0, 0, activity.dp(EDGE_DP), 0)
        })
    }

    // Pinned: the picture in its own slot above the scrolling card.
    // Unpinned: the picture heads what scrolls, and the card slides over it.
    private fun place(pinned: Boolean) {
        isPinned = pinned
        (previewCard.parent as? ViewGroup)?.removeView(previewCard)
        if (pinned) {
            pinnedSlot.visibility = View.VISIBLE
            pinnedSlot.addView(previewCard, FrameLayout.LayoutParams(MATCH, MATCH))
        } else {
            pinnedSlot.visibility = View.GONE
            scrollColumn.addView(previewCard, 0, LinearLayout.LayoutParams(MATCH, previewHeight()))
        }
        pin.setImageResource(if (pinned) R.drawable.ic_pin_on else R.drawable.ic_pin)
        pin.contentDescription = activity.getString(if (pinned) R.string.preview_unpin else R.string.preview_pin)
    }

    private fun previewHeight(): Int = (activity.resources.displayMetrics.heightPixels * PREVIEW_OF_SCREEN).toInt()

    // The widget drawn into pictures: a host's background and content
    // apart, anything else (a stack) whole. A widget whose drawing can't be
    // done off screen (a hardware bitmap in it) keeps its last picture.
    private fun capture() {
        val width = widgetView.width
        val height = widgetView.height
        if (width <= 0 || height <= 0) return
        val host = widgetView as? com.supernova.launcher.widget.SupernovaWidgetHostView
        val content = reused(captured, width, height).also { captured = it }
        val background = host?.let { reused(capturedBack, width, height).also { capturedBack = it } }
        // Each apart: a background the canvas can't take (a blur drawn by
        // the GPU) leaves the content showing on the plain wallpaper.
        val back = background?.takeIf { runCatching { host.drawBackgroundTo(Canvas(it)) }.isSuccess }
        val drawn = runCatching {
            if (host != null) host.drawContentTo(Canvas(content)) else widgetView.draw(Canvas(content))
        }.isSuccess
        if (drawn) snapshot.show(back, content, cell, host?.let { WidgetSnapshotView.Effects(it) })
    }

    private fun reused(bitmap: Bitmap?, width: Int, height: Int): Bitmap =
        (bitmap?.takeIf { it.width == width && it.height == height } ?: createBitmap(width, height))
            .apply { eraseColor(Color.TRANSPARENT) }

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val BAR_DP = 64
        private const val BUTTON_DP = 48
        private const val EDGE_DP = 16
        private const val CARD_RADIUS_DP = 28
        private const val PIN_DP = 36
        private const val PIN_INSET_DP = 8
        private const val PREVIEW_OF_SCREEN = 0.34f
        private const val REFRESH_MS = 250L
        private const val BUSY_MS = 400L
        private const val BAR_SHADE = 0x66000000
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
// centred in its cell, whose box is outlined: its background, then its
// content over it, which alone takes the look's blur (Android 12 and up),
// as on the home screen.
class WidgetSnapshotView(context: Context) : FrameLayout(context) {
    private val back = Layer(context)
    private val front = Layer(context)
    private var cell = Size(1, 1)
    private var pictureSize = Size(0, 0)
    private val box = RectF()
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1f)
        color = OUTLINE
        pathEffect = DashPathEffect(floatArrayOf(context.dp(DASH_DP), context.dp(DASH_DP)), 0f)
    }

    init {
        setWillNotDraw(false)
        addView(back, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(front, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    // What the host does to the widget past its pictures: the content's
    // blur and shadow, and the shadow under its background and its corners.
    class Effects(host: com.supernova.launcher.widget.SupernovaWidgetHostView) {
        val blurPx = host.contentBlurPx
        val contentShadow = host.contentShadow
        val backShadow = host.backShadow
        val cornerPx = host.lookCornerPx ?: 0f
    }

    private var effects: Effects? = null
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.TRANSPARENT }
    private val shadowBox = RectF()

    fun show(background: Bitmap?, content: Bitmap, cell: Size, effects: Effects?) {
        pictureSize = Size(content.width, content.height)
        this.cell = Size(maxOf(cell.width, content.width, 1), maxOf(cell.height, content.height, 1))
        this.effects = effects
        back.bitmap = background
        front.bitmap = content
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val scale = fit()
            front.setRenderEffect(
                com.supernova.launcher.widget.ContentEffects.of(
                    null, effects?.contentShadow, (effects?.blurPx ?: 0f) * scale,
                    resources.displayMetrics.density * scale
                )
            )
        }
        layoutLayers()
    }

    // The background's shadow, as the outline's lift casts it: about as
    // blurred as it is high, and dropped half that.
    private fun drawBackShadow(canvas: Canvas) {
        val shadow = effects?.backShadow ?: return
        val scale = fit()
        val lift = shadow.liftPx(resources.displayMetrics.density) * scale
        shadowPaint.setShadowLayer(lift, 0f, lift / 2f, shadow.argb())
        val left = box.centerX() - pictureSize.width * scale / 2f
        val top = box.centerY() - pictureSize.height * scale / 2f
        shadowBox.set(left, top, left + pictureSize.width * scale, top + pictureSize.height * scale)
        val corner = (effects?.cornerPx ?: 0f) * scale
        canvas.drawRoundRect(shadowBox, corner, corner, shadowPaint)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        layoutLayers()
    }

    // How much the cell is shrunk to fit: never enlarged.
    private fun fit(): Float {
        val margin = context.dp(MARGIN_DP).toFloat()
        if (width == 0 || height == 0) return 1f
        return minOf(1f, (width - 2 * margin) / cell.width, (height - 2 * margin) / cell.height)
    }

    private fun layoutLayers() {
        val scale = fit()
        val boxWidth = cell.width * scale
        val boxHeight = cell.height * scale
        box.set((width - boxWidth) / 2f, (height - boxHeight) / 2f, (width + boxWidth) / 2f, (height + boxHeight) / 2f)
        val left = box.centerX() - pictureSize.width * scale / 2f
        val top = box.centerY() - pictureSize.height * scale / 2f
        listOf(back, front).forEach { it.place(left, top, scale) }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (pictureSize.width > 0) canvas.drawRoundRect(box, context.dp(CORNER_DP), context.dp(CORNER_DP), outline)
        drawBackShadow(canvas)
    }

    // One picture, drawn at the place and size the snapshot gives it.
    private class Layer(context: Context) : View(context) {
        var bitmap: Bitmap? = null
            set(value) {
                field = value
                invalidate()
            }
        private var left = 0f
        private var top = 0f
        private var scale = 1f

        fun place(left: Float, top: Float, scale: Float) {
            this.left = left
            this.top = top
            this.scale = scale
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val shown = bitmap ?: return
            canvas.withTranslation(left, top) {
                scale(scale, scale)
                drawBitmap(shown, 0f, 0f, null)
            }
        }
    }

    private companion object {
        const val MARGIN_DP = 24
        const val DASH_DP = 4f
        const val CORNER_DP = 8f
        const val OUTLINE = 0x4DFFFFFF
    }
}
