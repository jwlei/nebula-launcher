package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerClosing
import com.supernova.launcher.ui.DrawerCut
import com.supernova.launcher.ui.DrawerLeaving
import com.supernova.launcher.ui.DrawerMotion
import com.supernova.launcher.ui.DrawerOpenCurve
import com.supernova.launcher.ui.DrawerPose
import com.supernova.launcher.ui.DrawerRoom
import com.supernova.launcher.ui.DrawerTransition
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.RowTiming
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The drawer Transition animation picker's preview (#294): a mini home page
// whose drawer opens in the chosen style, stays a moment and closes, on a
// loop. It plays the drawer's own choreography (DrawerMotion), at the
// launcher's durations under the Animation speed pref and the system's
// animator scale, or at normal speed by the pill (SpeedPill).
// The sheet wears the drawer's colours. Built in code with its icons, never
// from a layout.
@android.annotation.SuppressLint("ViewConstructor")
class DrawerPreviewView(
    context: Context,
    prefs: LauncherPrefs,
    icons: List<Drawable>,
    columns: Int
) : FrameLayout(context), SpeedPreview {

    private val density = context.resources.displayMetrics.density
    private val home = MotionPreviewParts.page(context, icons, columns)
    private val scrim = View(context).apply { setBackgroundColor(Color.BLACK) }
    // Everything on the sheet but the search pill, which rides its top edge:
    // the apps in another order than the home page's, so the drawer reads
    // as a list of its own, closer under the pill than a page under the
    // status bar.
    private val content = MotionPreviewParts.page(context, icons.reversed(), columns).apply {
        setPadding(paddingLeft, paddingBottom, paddingRight, paddingBottom)
    }
    // The dock's plate at the foot of the home page, while the drawer comes
    // out of it or goes into it.
    private val plate = View(context).apply {
        background = GradientDrawable().apply {
            cornerRadius = DOCK_HEIGHT_DP * density / 2
            setColor(DOCK_COLOR)
        }
    }
    private val pill: View
    private val sheet: FrameLayout
    private val cut: DrawerCut
    private val dim = prefs.drawerBgDim
    private val speed = PreviewSpeed.of(context, prefs)
    private var transition = DrawerTransition.SLIDE_UP
    private val room = DrawerRoom().apply { density = context.resources.displayMetrics.density }
    private val pose = DrawerPose()
    private val open = DrawerPose()
    private var closing = DrawerClosing.SAME
    private val clock = PreviewClock(this, ::onFrame, holdsStill = { speed.shown == 0f })

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val look = Styles.resolve(context, prefs).of(SurfaceId.DRAWER)
        val corner = SHEET_CORNER_DP * density
        pill = View(context).apply {
            background = GradientDrawable().apply {
                cornerRadius = PILL_HEIGHT_DP * density / 2
                setColor(PILL_ALPHA or (look.text and RGB))
            }
        }
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val side = (PILL_MARGIN_DP * density).toInt()
            addView(
                pill,
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, (PILL_HEIGHT_DP * density).toInt())
                    .apply { setMargins(side, side, side, 0) }
            )
            addView(content, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        sheet = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                cornerRadii = floatArrayOf(corner, corner, corner, corner, 0f, 0f, 0f, 0f)
                setColor(look.surface)
            }
            addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        cut = DrawerCut(sheet)
        home.addView(
            plate, LayoutParams(LayoutParams.MATCH_PARENT, (DOCK_HEIGHT_DP * density).toInt(), Gravity.BOTTOM)
        )
        addView(home, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(sheet, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        draw(0f)
    }

    fun show(transition: DrawerTransition, closing: DrawerClosing) {
        this.transition = transition
        this.closing = closing.after(transition)
        val docked = transition == DrawerTransition.FROM_DOCK || this.closing == DrawerClosing.INTO_DOCK
        plate.visibility = if (docked) VISIBLE else INVISIBLE
        replay()
    }

    override val offersNormal: Boolean get() = speed.offersNormal

    override var atNormal: Boolean
        get() = speed.normal
        set(value) {
            speed.normal = value
            replay()
        }

    fun replay() {
        draw(0f)
        if (isAttachedToWindow) clock.restart()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        clock.restart()
    }

    override fun onDetachedFromWindow() {
        clock.stop()
        super.onDetachedFromWindow()
    }

    private fun onFrame(elapsed: Long) {
        val opening = scaled(openingMs(transition))
        val closeMs = if (closing == DrawerClosing.SAME) transition.closeMs else closing.ms
        val shutting = scaled(closeMs)
        val closeAt = IDLE_MS + opening + HOLD_MS
        val t = elapsed % (closeAt + shutting + PAUSE_MS)
        when {
            t < IDLE_MS -> draw(0f)
            t < closeAt -> {
                val into = (t - IDLE_MS) / speed.shown
                rise(into)
                draw(eased(into, transition.openMs))
            }
            t < closeAt + shutting -> draw(1f - eased((t - closeAt) / speed.shown, closeMs), closing)
            else -> draw(0f)
        }
    }

    // How long an opening moves anything.
    private fun openingMs(transition: DrawerTransition): Long =
        if (transition == DrawerTransition.ROWS_RISE) RowTiming.TOTAL_MS.toLong() else transition.openMs

    private fun eased(ms: Float, ofMs: Long): Float =
        if (ms >= ofMs) 1f else Motion.OUT.getInterpolation(ms / ofMs)

    private fun scaled(baseMs: Long): Long = (baseMs * speed.shown).toLong().coerceAtLeast(1L)

    // Rows rise's rows, this many ms into the opening; in place in the others.
    private fun rise(ms: Float) {
        val rows = content.getChildAt(0) as ViewGroup
        for (index in 0 until rows.childCount) {
            val part = if (transition == DrawerTransition.ROWS_RISE) RowTiming.part(ms, index) else 1f
            val shown = Motion.OUT.getInterpolation(part)
            rows.getChildAt(index).alpha = shown
            rows.getChildAt(index).translationY = RowTiming.RISE_DP * density * (1f - shown)
        }
    }

    // The whole picture at open progress p, as the drawer draws it.
    private fun draw(p: Float, leaving: DrawerClosing = DrawerClosing.SAME) {
        room.width = width.toFloat()
        room.height = height.toFloat()
        room.side = if (layoutDirection == LAYOUT_DIRECTION_RTL) -1 else 1
        room.startX = room.width / 2f
        room.startY = room.height * SWIPE_FROM
        room.dock.set(
            plate.left.toFloat(), plate.top.toFloat(), plate.right.toFloat(), plate.bottom.toFloat(),
            plate.height / 2f
        )
        if (leaving == DrawerClosing.SAME) {
            DrawerMotion.opening(transition, p, room, pose)
        } else {
            DrawerMotion.opening(transition, 1f, room, open)
            open.window.whole(room)
            DrawerLeaving.at(leaving, open, 1f - p, room, pose)
        }
        home.alpha = pose.home.alpha
        home.translationX = pose.home.x
        home.translationY = pose.home.y
        home.scaleX = pose.home.scale
        home.scaleY = pose.home.scale
        scrim.alpha = DrawerOpenCurve.scrimAlpha(p, dim)
        sheet.visibility = if (p > 0f) VISIBLE else INVISIBLE
        sheet.translationX = pose.x
        sheet.translationY = pose.y
        sheet.alpha = pose.alpha
        sheet.scaleX = pose.scale
        sheet.scaleY = pose.scale
        content.alpha = pose.content
        content.translationY = pose.rise
        pill.alpha = pose.field
        cut.show(pose.window)
    }

    private companion object {
        const val IDLE_MS = 700L
        const val HOLD_MS = 1000L
        const val PAUSE_MS = 300L
        // How far down the page the swipe that opens it begins.
        const val SWIPE_FROM = 0.75f
        const val DOCK_HEIGHT_DP = 28f
        const val DOCK_COLOR = 0x40FFFFFF
        // The drawer sheet's top corners (bg_drawer).
        const val SHEET_CORNER_DP = 24f
        const val PILL_HEIGHT_DP = 28f
        const val PILL_MARGIN_DP = 12f
        const val PILL_ALPHA = 0x24000000
        const val RGB = 0xFFFFFF
    }
}
