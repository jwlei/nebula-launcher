package com.supernova.launcher.ui.settings.preview

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.WidgetStackView
import com.supernova.launcher.ui.WorkspaceCanvas
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.widget.BlurPanelDrawable
import com.supernova.launcher.widget.BlurPanels
import com.supernova.launcher.widget.LiveWidgets
import com.supernova.launcher.widget.LookText
import com.supernova.launcher.widget.SupernovaWidgetHost
import com.supernova.launcher.widget.SupernovaWidgetHostView
import com.supernova.launcher.widget.own.OwnWidget
import kotlin.math.roundToInt

// Nebula: a widget's page's preview: that widget as the home screen draws it,
// on the wallpaper, with no grid. Its content is the system's latest, in a
// view made by a host under the launcher's id that never listens, so the
// launcher's host keeps every update; a Folder widget's is ShownWidget.folder.
// Its look is put on by WidgetLooks. Its cell is the home screen view's size
// and margins (LiveWidgets), else the size last told to the widget, else its
// smallest, in its margins as kept; a stack's background, padding and dots are
// round it (StackFrame). Shrunk to fit, never enlarged; touches are the
// page's.
@android.annotation.SuppressLint("ViewConstructor") // Only ever made in code.
internal class WidgetPagePreview private constructor(
    context: Context,
    private val shown: ShownWidget,
    private val info: AppWidgetProviderInfo,
    // The view standing for the screen, which a blurred background maps
    // the wallpaper by (BackdropDrawable.stage).
    private val screen: View
) : FrameLayout(context) {

    private val host = SupernovaWidgetHost(context.applicationContext, SupernovaWidgetHost.HOST_ID, live = false)
        .also { it.folderContent = shown.folder }
    private val stage = Stage(context)
    private val frame = StackFrame(context)
    private var copy: SupernovaWidgetHostView? = null
    private var prefs: LauncherPrefs? = null
    private var cell = WidgetFit.Box(1, 1)
    private var scale = 1f
    private val density = resources.displayMetrics.density

    // The launcher's own updates while it listens (a window beside it).
    private val updates = LiveWidgets.Listener(shown.id) { copy?.updateAppWidget(it) }

    // Nebula's own widgets draw on a thread of their own after a change
    // (OwnWidget.redraw): their content is fetched again once that is done.
    private val own = OwnWidget.of(context, info.provider.flattenToString()) != null ||
        LookText.of(info.provider.flattenToString(), context.packageName) == LookText.OWN
    private val catchUp = Runnable { if (fetch()) prefs?.let(::show) }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        // The widget's background shadow falls past the stage, which is its size.
        clipChildren = false
        clipToPadding = false
        addView(stage)
        stage.addView(frame)
    }

    // The widget's content as the system has it now, in a new view.
    private fun fetch(): Boolean {
        val next = runCatching { host.createView(context.applicationContext, shown.id, info) }.getOrNull()
            as? SupernovaWidgetHostView ?: return false
        next.contentScale = shown.scale()
        copy?.let(frame::removeView)
        copy = next
        frame.addView(next, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        return true
    }

    // Its cell on the home screen, from what can be read of it.
    private fun findCell(view: SupernovaWidgetHostView): WidgetFit.Box {
        val kept = WidgetFit.Room.of(shown.margins(), density)
        val live = LiveWidgets.find(shown.id)
        if (live != null) {
            val inset = (live.parent as? WidgetStackView)?.paddingLeft ?: 0
            val box = WidgetFit.stack(WidgetFit.Box(live.width, live.height), inset)
            return WidgetFit.cell(box, liveRoom(live) ?: kept)
        }
        val padding = WidgetFit.Box(view.paddingLeft + view.paddingRight, view.paddingTop + view.paddingBottom)
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(shown.id)
        val told = WidgetFit.reported(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
            density, view.contentScale, padding
        ) ?: WidgetFit.Box(info.minWidth + padding.width, info.minHeight + padding.height)
        return WidgetFit.cell(WidgetFit.stack(told, StackFrame.inset(shown.stack(), density)), kept)
    }

    // The margins the home screen view is laid out in, on it or its stack.
    private fun liveRoom(view: View): WidgetFit.Room? =
        generateSequence(view) { it.parent as? View }
            .firstNotNullOfOrNull { it.layoutParams as? WorkspaceCanvas.WidgetParams }
            ?.let { WidgetFit.Room(it.inset, it.insetTop, it.insetBottom) }

    // The page's margins and corners, committed or under a finger: the
    // widget takes its margins in its cell, as on the home screen.
    fun show(prefs: LauncherPrefs) {
        this.prefs = prefs
        val view = copy ?: return
        val room = WidgetFit.Room.of(WidgetRoom.margin(prefs), density)
        val size = WidgetFit.inside(cell, room)
        frame.show(shown.stack())
        frame.layoutParams = LayoutParams(size.width, size.height).apply {
            leftMargin = room.side
            topMargin = room.top
        }
        val corner = prefs.widgetCornerRadius * density
        view.cornerRadiusPx = if (BlurPanels.isPanel(info)) 0f else corner
        if (view.lookCornerPx != null) view.lookCornerPx = corner
        (view.background as? BlurPanelDrawable)?.stageOn(screen, BackdropDrawable.StageMap.CENTER)
        requestLayout()
    }

    // How much taller it would be at its full width.
    var cutOff = 0
        private set

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val edge = (EDGE_DP * density).roundToInt()
        val most = PreviewRoom.inSpec(heightMeasureSpec)
            ?: (resources.displayMetrics.heightPixels * OF_SCREEN).roundToInt()
        scale = WidgetFit.scale(cell, width - 2 * edge, most - 2 * edge)
        stage.measure(
            MeasureSpec.makeMeasureSpec(cell.width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(cell.height, MeasureSpec.EXACTLY)
        )
        setMeasuredDimension(width, (cell.height * scale).roundToInt() + 2 * edge)
        val widest = WidgetFit.scale(cell, width - 2 * edge, cell.height)
        cutOff = (cell.height * (widest - scale)).roundToInt()
    }

    // The cell at its real size, shrunk from its corner and centred: the
    // widget is laid out as on the home screen, so its text is as large.
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        stage.layout(0, 0, cell.width, cell.height)
        stage.pivotX = 0f
        stage.pivotY = 0f
        stage.scaleX = scale
        stage.scaleY = scale
        stage.translationX = (width - cell.width * scale) / 2f
        stage.translationY = (height - cell.height * scale) / 2f
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        LiveWidgets.listen(updates)
        if (own) postDelayed(catchUp, CATCH_UP_MS)
    }

    // Lets go of the launcher's updates; the view and its host go with this.
    override fun onDetachedFromWindow() {
        LiveWidgets.stop(updates)
        removeCallbacks(catchUp)
        super.onDetachedFromWindow()
    }

    // The widget's cell: a press in it is the page's, not the widget's.
    private class Stage(context: Context) : FrameLayout(context) {
        init {
            clipChildren = false
            clipToPadding = false
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true
    }

    companion object {
        private const val EDGE_DP = 16

        // Where nothing gives it its room.
        private const val OF_SCREEN = 0.4f
        private const val CATCH_UP_MS = 400L

        // Null when the widget can't be shown: gone, or its content not
        // to be had; the page then shows the Widgets sample.
        fun of(context: Context, shown: ShownWidget, screen: View): WidgetPagePreview? {
            val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(shown.id) ?: return null
            return WidgetPagePreview(context, shown, info, screen).takeIf { it.fetch() }?.also { preview ->
                preview.copy?.let { preview.cell = preview.findCell(it) }
            }
        }
    }
}
