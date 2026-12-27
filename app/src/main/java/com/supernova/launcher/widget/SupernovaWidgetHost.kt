package com.supernova.launcher.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.graphics.Outline
import android.os.Bundle
import android.text.TextUtils
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import com.supernova.launcher.data.WidgetIdSources
import com.supernova.launcher.ui.PendingStarts
import com.supernova.launcher.ui.theme.ShadowDirection
import com.supernova.launcher.ui.theme.SurfaceShadows
import android.widget.TextView
import androidx.core.graphics.withClip
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

// Host returning our own host-view subclass so every created widget gets the
// corner clip and the long-press interception.
// Nebula: live, the launcher's, whose views a widget's page in Settings
// finds (LiveWidgets); that page's own host, which never listens, is not.
class SupernovaWidgetHost(
    context: Context,
    hostId: Int,
    private val live: Boolean = true
) : AppWidgetHost(context, hostId) {

    companion object {
        // The launcher's one host id. Shared with SettingsActivity's reset flow
        // and PinRequestActivity, which free or allocate widget ids through a
        // host addressed by this same id.
        const val HOST_ID = 0xBEE
    }

    // Nebula: an id just given out is no widget's yet, so a look kept under
    // it isn't its own: one Android's restore brought from another phone,
    // where the id was another widget's (KeptLooks).
    private val app = context.applicationContext

    // Nebula: what a Folder widget's view holds (FolderWidgetView), from
    // whoever this host shows its widgets for.
    var folderContent: ((SupernovaWidgetHostView) -> HostedContent)? = null

    // Nebula: the ids the layout has, which no new widget may get
    // (WidgetIdSources.newId), from whoever adds widgets through this host.
    var heldIds: () -> Set<Int> = { emptySet() }

    override fun allocateAppWidgetId(): Int =
        WidgetIdSources.newId(heldIds(), { super.allocateAppWidgetId() }, ::deleteAppWidgetId)
            .also { KeptLooks.forget(app, listOf(it)) }

    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        val clicks = WidgetClickContext(context)
        return SupernovaWidgetHostView(clicks).also {
            clicks.widget = WeakReference(it)
            it.folderContent = folderContent
            if (live) LiveWidgets.add(it)
        }
    }
}

// The context every hosted widget's content sees. A widget click - a plain
// button, or a list row's fill-in on its template - is started by the
// framework through the clicked view's context, which wraps this one, with
// options that no longer pass the launcher's right to start activities on
// Android 17: the tap then did nothing, though scrolling still worked (#519).
// The public API has no click handler for a host to set, so the options are
// completed here instead.
private class WidgetClickContext(base: Context) : ContextWrapper(base) {

    // Nebula: the widget's view, which knows the launcher it is in
    // (WidgetTapLock); this context is the application's.
    var widget: WeakReference<View>? = null

    override fun startIntentSender(
        intent: IntentSender,
        fillInIntent: Intent?,
        flagsMask: Int,
        flagsValues: Int,
        extraFlags: Int
    ) = startIntentSender(intent, fillInIntent, flagsMask, flagsValues, extraFlags, null)

    override fun startIntentSender(
        intent: IntentSender,
        fillInIntent: Intent?,
        flagsMask: Int,
        flagsValues: Int,
        extraFlags: Int,
        options: Bundle?
    ) {
        val start = {
            super.startIntentSender(
                intent, fillInIntent, flagsMask, flagsValues, extraFlags, PendingStarts.widgetOptions(options)
            )
        }
        // Nebula: a private app's widget opens the app after the phone's lock.
        if (!WidgetTapLock.guard(widget?.get(), intent, start)) start()
    }
}

// Jobs the stock AppWidgetHostView can't do:
//
// 1. Corner clip that survives updates. On API 31+ the framework re-runs its
//    own rounded-corner enforcement on every RemoteViews apply, replacing any
//    outline set once at creation - so the radius is re-asserted after every
//    update instead.
// 2. Long-press through interactive widgets. List/button children consume the
//    touch stream, so a listener on the host never fires; a timeout watcher on
//    the intercept pass performs the long-click and then steals the stream
//    (the children receive a cancel), mirroring Launcher3's helper.
// 3. Reporting when the hosted content is driving the gesture, so the home
//    swipe gestures can stay off a widget the user is scrolling.
// Each job above is a framework override or two.
@Suppress("TooManyFunctions")
class SupernovaWidgetHostView(context: Context) : AppWidgetHostView(context) {

    init {
        // The framework insets widget content with a default padding, which
        // parks the drawn card well inside the host - the corner clip at the
        // host bounds then never reaches visible pixels. The launcher supplies
        // its own spacing (the widgetPadding pref), so the host stays
        // edge-to-edge.
        setPadding(0, 0, 0, 0)
        // 4. Scrolling text. A widget's marquee runs only while its TextView
        //    holds focus (RemoteViews can't select it), and the launcher's
        //    window has one focus: a page change, the drawer search or a
        //    re-attach took it away and the text stopped at "..." (#325).
        //    Selected also runs a marquee, and every widget's can at once,
        //    so each marquee TextView that took focus (see requestChildFocus)
        //    is selected whenever content lands (applies may finish later,
        //    on the inflation executor), and selected again after a
        //    re-attach, which stops a running one. Marquee text that never
        //    asked for focus stays at "...", as in any other host (#370).
        setOnHierarchyChangeListener(object : OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) {
                post {
                    WidgetMarquees.select(this@SupernovaWidgetHostView, marqueeHolders, restart = false)
                    decorateClock()
                }
            }

            override fun onChildViewRemoved(parent: View?, child: View?) = Unit
        })
        addOnAttachStateChangeListener(object : OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                post { WidgetMarquees.select(v, marqueeHolders, restart = true) }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
    }

    // 10. Nebula: lists that answer a tap on a row once the widget is back in
    //     the window: its page left and come back to, or with infinite scroll
    //     another copy of the page in view (WidgetLists).
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        WidgetLists.layOutAgain(this)
    }

    // Marquee TextViews that took focus in this widget: the ones a widget
    // marks with <requestFocus/>, which hold focus (and scroll) in a stock
    // host. A request made during inflation reaches here when the focused
    // view is added, before onChildViewAdded; list rows bubble up the same
    // way. Weak, so replaced content drops out.
    private val marqueeHolders: MutableSet<TextView> = Collections.newSetFromMap(WeakHashMap())

    override fun requestChildFocus(child: View?, focused: View?) {
        if (focused is TextView && focused.ellipsize == TextUtils.TruncateAt.MARQUEE) {
            marqueeHolders.add(focused)
        }
        super.requestChildFocus(child, focused)
    }

    // 6. Nebula: the content's zoom (LauncherItem.widgetScale). The content is
    //    laid out in this view's box divided by it and drawn enlarged by it
    //    from the top left, so it fills the box; touches are mapped back by
    //    the framework, as for any scaled child. The widget is told the
    //    smaller box (WidgetSizing.laidOutSize).
    var contentScale: Float = 1f
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (contentScale == 1f) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        // The room inside the padding (a look's), at the content's zoom.
        val roomWidth = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val roomHeight = (height - paddingTop - paddingBottom).coerceAtLeast(0)
        val inner = MeasureSpec.makeMeasureSpec((roomWidth / contentScale).roundToInt(), MeasureSpec.EXACTLY)
        val innerHeight = MeasureSpec.makeMeasureSpec((roomHeight / contentScale).roundToInt(), MeasureSpec.EXACTLY)
        for (index in 0 until childCount) getChildAt(index).measure(inner, innerHeight)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        for (index in 0 until childCount) {
            getChildAt(index).apply {
                pivotX = 0f
                pivotY = 0f
                scaleX = contentScale
                scaleY = contentScale
            }
        }
        applyContentBlur()
    }

    // 8. Nebula: a look's tint on the content (not its background): the
    //    children drawn into a layer whose paint lays the colour over them,
    //    at the colour's alpha. Drawn so in software too, for the preview.
    var contentTint: Int? = null
        set(value) {
            if (field == value) return
            field = value
            tintPaint.colorFilter = value?.let {
                android.graphics.PorterDuffColorFilter(it, android.graphics.PorterDuff.Mode.SRC_ATOP)
            }
            applyContentBlur()
            invalidate()
        }
    private val tintPaint = android.graphics.Paint()

    // And its shadow under the content (ContentEffects), from Android 12;
    // the tint then goes in the same effect, so the shadow keeps its colour.
    var contentShadow: WidgetShadow? = null
        set(value) {
            if (field == value) return
            field = value
            applyContentBlur()
            invalidate()
        }

    // And its shadow under the background: the look's outline lifted, its
    // shadow in the shadow's colour. A lift only falls down, so one that falls
    // another way is painted round the outline instead (BackShadow).
    var backShadow: WidgetShadow? = null
        set(value) {
            if (field == value) return
            field = value
            val density = resources.displayMetrics.density
            painted.shadow = value?.takeIf { it.way != ShadowDirection.DOWN }
                ?.let { SurfaceShadows.painted(it, density, it.way) }
            elevation = value?.takeIf { painted.shadow == null }?.liftPx(density) ?: 0f
            val color = value?.argb() ?: android.graphics.Color.BLACK
            outlineSpotShadowColor = color
            outlineAmbientShadowColor = color
            applyCornerClip()
            invalidate()
        }
    private val painted = BackShadow()

    // A painted shadow lies outside the outline, so the view isn't cut at
    // it then: the content is, as it is drawn.
    override fun draw(canvas: android.graphics.Canvas) {
        val shape = painted.under(canvas, this, outline) ?: return super.draw(canvas)
        canvas.withClip(shape) { super.draw(this) }
    }

    private val tintInEffect: Boolean
        get() = contentShadow != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    // And its blur on the content, in px: Android 12's RenderEffect on each
    // child, so the background stays sharp. None before Android 12.
    var contentBlurPx: Float = 0f
        set(value) {
            if (field == value) return
            field = value
            applyContentBlur()
        }

    // A look's corners, over the launcher's radius for every widget.
    var lookCornerPx: Float? = null
        set(value) {
            if (field == value) return
            field = value
            applyCornerClip()
        }

    private fun applyContentBlur() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return
        val effect = ContentEffects.of(
            contentTint.takeIf { tintInEffect }, contentShadow, contentBlurPx, resources.displayMetrics.density
        )
        for (index in 0 until childCount) getChildAt(index).setRenderEffect(effect)
    }

    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        if (contentTint == null || tintInEffect) super.dispatchDraw(canvas) else drawTinted(canvas)
    }

    private fun drawTinted(canvas: android.graphics.Canvas) {
        val saved = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), tintPaint)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(saved)
    }

    var cornerRadiusPx: Float = 0f
        set(value) {
            if (field == value) return
            field = value
            applyCornerClip()
        }

    // A "Fullscreen" card's widget is the whole screen, which has no
    // corners to round: the launcher pins a square outline and keeps the
    // framework's own rounding out, the way a chosen radius does.
    var squareCorners: Boolean = false
        set(value) {
            field = value
            applyCornerClip()
        }

    // How far inside its own bounds a fullscreen widget is drawn, and how
    // round, while the page it fills is pulled down: it takes the gaps a
    // card has as it comes down and gives them back as it snaps to the
    // screen again. A clip, not a layout, so every frame of the pull is
    // cheap.
    data class CardInset(val x: Float = 0f, val y: Float = 0f, val radius: Float = 0f) {
        val inUse: Boolean get() = x > 0f || y > 0f || radius > 0f
    }

    var cardInset: CardInset = CardInset()
        set(value) {
            if (field == value) return
            val was = field
            field = value
            // The inset carries its own radius while it lasts; the card's
            // own (WidgetController's, from the user's setting) is left
            // alone, so a card that stops being fullscreen keeps it.
            if (was.inUse != value.inUse) applyCornerClip() else invalidateOutline()
        }

    private val outline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val inset = cardInset
            val radius = when {
                inset.inUse -> inset.radius
                squareCorners -> 0f
                else -> lookCornerPx ?: cornerRadiusPx
            }
            outline.setRoundRect(
                inset.x.toInt(), inset.y.toInt(),
                (view.width - inset.x).toInt(), (view.height - inset.y).toInt(),
                radius
            )
        }
    }

    // The S+ host applies RemoteViews asynchronously and finishes each apply
    // by installing or resetting its own corner enforcement through these two
    // public setters - long after any synchronous re-assertion. While the
    // launcher owns a radius, competing writes are ignored.
    override fun setOutlineProvider(provider: ViewOutlineProvider?) {
        if (pinned && provider !== outline) return
        super.setOutlineProvider(provider)
    }

    override fun setClipToOutline(clip: Boolean) {
        if (pinned) return
        super.setClipToOutline(clip)
    }

    // 7. Nebula: a Clock widget's style beyond its own views (ClockDecor),
    //    put on whenever content lands: a new layout (the child added above)
    //    or an update applied to the views it has, which may finish after
    //    this call returns; ClockDecor's settings outlast an update either way.
    override fun updateAppWidget(remoteViews: android.widget.RemoteViews?) {
        if (holdsOwnContent()) return
        super.updateAppWidget(remoteViews)
        post { decorateClock() }
        LiveWidgets.updated(this, remoteViews)
    }

    // 9. Nebula: a widget Nebula draws itself (HostedContent), a Folder
    //    widget's open folder: made once, and nothing its provider sends for
    //    other launchers replaces it.
    internal var folderContent: ((SupernovaWidgetHostView) -> HostedContent)? = null
    var hosted: HostedContent? = null
        private set

    private fun holdsOwnContent(): Boolean {
        if (!FolderWidgetProvider.isFolder(appWidgetInfo)) return false
        if (hosted == null) {
            hosted = folderContent?.invoke(this)?.also {
                addView(it.view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            }
        }
        return hosted != null
    }

    private fun decorateClock() {
        if (!ClockDecor.isClock(context, appWidgetInfo)) return
        getChildAt(0)?.let { ClockDecor.decorate(it, appWidgetId) }
    }

    override fun setAppWidget(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        super.setAppWidget(appWidgetId, info)
        // setAppWidget is where the framework applies its default padding.
        setPadding(0, 0, 0, 0)
        // Before its look, which colours its words.
        holdsOwnContent()
        // 5. Nebula: a Blur panel has no content of its own; the host draws
        //    it, blurred wallpaper and all (BlurPanelDrawable). Any widget
        //    can have such a background, padding, and a tint and blur on its
        //    content: its look (WidgetLooks), which sets the padding again.
        WidgetLooks.apply(this)
        applyCornerClip()
    }

    // The launcher owns the shape: a radius it was given, or the square
    // of a full-page widget. Otherwise the framework keeps its own.
    private val pinned: Boolean get() = cornerRadiusPx > 0f || squareCorners || cardInset.inUse || lookCornerPx != null

    private fun applyCornerClip() {
        if (pinned) {
            super.setOutlineProvider(outline)
            super.setClipToOutline(painted.shadow == null)
            invalidateOutline()
        } else {
            super.setOutlineProvider(ViewOutlineProvider.BACKGROUND)
            super.setClipToOutline(false)
        }
    }

    private var longPressFired = false
    private var downX = 0f
    private var downY = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressCheck = Runnable {
        val waiting = parent != null && hasWindowFocus() && !longPressFired
        // Nebula: held on an icon in an open folder, that icon has its own.
        if (waiting && hosted?.holdsPress != true) longPressFired = performLongClick()
    }

    // Nebula: on the home screen, a tap on an empty spot waits for a second
    // while two do something there; null off it.
    var tapHold: WidgetTapHold? = null
        private set

    fun holdTaps(where: (x: Int, y: Int) -> Boolean) {
        if (tapHold == null) tapHold = WidgetTapHold(this, { super.dispatchTouchEvent(it) }, where)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean =
        tapHold?.onTouch(ev) ?: super.dispatchTouchEvent(ev)

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressFired = false
                contentOwnsTouch = false
                downX = ev.x
                downY = ev.y
                postDelayed(longPressCheck, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE ->
                if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
                    removeCallbacks(longPressCheck)
                }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(longPressCheck)
        }
        return longPressFired
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            // A press no child took comes here directly, past the intercept
            // above, so the slop check has to be made here too: without it a
            // slow swipe starting on a bare part of a widget opened the
            // widget's menu part way and picked the widget up.
            MotionEvent.ACTION_MOVE ->
                if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
                    removeCallbacks(longPressCheck)
                }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressCheck)
                longPressFired = false
            }
        }
        // Consume the stolen stream so an intercepted gesture doesn't fall
        // through to the workspace beneath the widget.
        return true
    }

    // True while the hosted content is driving the current gesture: a child
    // asked its parents to stop intercepting - what AbsListView, ScrollView
    // and the stack/flipper widgets all do the moment they start moving. The
    // launcher reads this so a scroll inside a widget isn't also read as a
    // home swipe (see WidgetController.trackWidgetScroll).
    // Nebula: not from the press on for content that could scroll: a list
    // that goes up and down has no use for a swipe to the side.
    var contentOwnsTouch = false
        private set

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        // Requests bubble up from any depth, so this covers grandchildren too.
        if (disallowIntercept) contentOwnsTouch = true
        super.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    // Scrollable content announces itself up front, before the finger has
    // moved far enough for anything to claim the stream: the swipes up and
    // down are its own from the press (WidgetController.swipeClaims).
    fun hasScrollableContent(): Boolean = scrollsVertically(this)

    // The workspace pager calls this on children when it takes over the
    // gesture for a page swipe.
    override fun cancelLongPress() {
        super.cancelLongPress()
        removeCallbacks(longPressCheck)
        longPressFired = false
    }
}

// Nebula: a text cut off at its last line says it can scroll too, but no
// finger scrolls one without a movement method: counted, it kept the swipe up
// for the drawer from working over any widget with a long text in it.
internal fun scrollsVertically(view: View): Boolean =
    (view.canScrollVertically(1) || view.canScrollVertically(-1)) &&
        (view !is TextView || view.movementMethod != null) ||
        view is ViewGroup && (0 until view.childCount).any { i ->
            val child = view.getChildAt(i)
            child.visibility == View.VISIBLE && scrollsVertically(child)
        }

// Keeps the marquees of a widget's focus-taking TextViews running by
// selecting them.
private object WidgetMarquees {
    fun select(view: View, holders: Set<TextView>, restart: Boolean) {
        if (view is TextView) {
            if (view in holders && view.ellipsize == TextUtils.TruncateAt.MARQUEE) {
                if (restart && view.isSelected) view.isSelected = false
                view.isSelected = true
            }
            return
        }
        if (view !is ViewGroup) return
        for (i in 0 until view.childCount) select(view.getChildAt(i), holders, restart)
    }
}
