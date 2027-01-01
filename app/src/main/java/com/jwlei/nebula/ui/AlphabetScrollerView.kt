package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.accessibility.AccessibilityNodeInfo
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.withTranslation
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import java.util.EnumMap
import kotlin.math.roundToInt

// Nebula: the drawer's letter column, the fast scroller's other style
// (DrawerScrollStyle.ALPHABET). The letters the list has apps under ("#" and
// the device language's alphabet) run down one edge, on a share of the screen's
// height, centred. A touch takes the list to the letter under the finger, and
// sliding carries it on; the letters near the finger swell out over the list in
// a wave. The letter the list is at stands out in the highlight colour.
// AlphabetLook sets the rest: hidden until touched, a tick per letter, the
// letter in a circle beside the finger. The parts of the list no letter stands
// for (SectionMark) have an icon in the column, which acts as a letter does.
// Most of its functions are a view's touch, drawing and screen reader overrides.
@Suppress("TooManyFunctions")
class AlphabetScrollerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // The list's letter sections (AppDrawerAdapter.fastScrollSections).
    internal var sections: () -> List<FastScrollMath.Section> = { emptyList() }

    // Nebula: the sections, by label, with an app not opened since it was
    // installed: each has a dot, as the app and its tab do (TabDots).
    internal var withNew: () -> Set<String> = { emptySet() }
    private var dotted: Set<String> = emptySet()
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // A touch on the column begins: the list moves without a drag of its
    // own, so its owner hears of it here (the keyboard goes).
    internal var onDragStart: () -> Unit = {}

    // The A-Z list's letters (LettersPiece), which have no list to
    // move: the letter a finger reaches, and how far down it is. True when
    // the owner tells a screen reader of it, for the column not to as well.
    internal var onLetter: ((String, Float) -> Boolean)? = null
    private var saidByOwner = false

    // A duration under the launcher's animation settings; 0 for no animation.
    internal var animationMs: (Long) -> Long = { it }

    var onLeft = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    var look = AlphabetLook()
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    // A settings preview's, with room for a few letters only: they keep the
    // drawer's own size, the rest are left out, and the first stands out, as
    // with the list at its top.
    var cropped = false
        set(value) {
            field = value
            // A picture of the column, not one to use.
            importantForAccessibility =
                if (value) IMPORTANT_FOR_ACCESSIBILITY_NO else IMPORTANT_FOR_ACCESSIBILITY_YES
        }

    // The letter last asked for, by a finger or a screen reader's step (-1: none
    // since the list was last scrolled). The list's ends can stop short of its
    // place: it still stands out, and the next step goes on from it.
    private var stepped = -1

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private val density = resources.displayMetrics.density
    private val stripWidth: Float get() = look.stripDp * density
    internal val strip: ClosedFloatingPointRange<Float>
        get() = if (onLeft) 0f..stripWidth else (width - stripWidth)..width.toFloat()
    private val edgeInset: Float get() = look.edgeDp * density
    // How far out over the list the letter under the finger rides.
    private val waveShift = WAVE_SHIFT_DP * density
    private val maxTextSize = TEXT_SP * resources.displayMetrics.scaledDensity
    private val bubbleOffset = BUBBLE_OFFSET_DP * density
    private val bubbleRadius = BUBBLE_RADIUS_DP * density

    private val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        // Nebula: the letter is in sp and the circle in dp, so at a large
        // font size the letter outgrew the circle; it stops at the circle.
        textSize = minOf(BUBBLE_TEXT_SP * resources.displayMetrics.scaledDensity, bubbleRadius * BUBBLE_TEXT_OF_RADIUS)
    }

    private var list: RecyclerView? = null
    private var sectionList: List<FastScrollMath.Section> = emptyList()
    // The column's labels, top to bottom, and the mark at each place that has
    // one: its label is a name for the code, never drawn or spoken.
    private var letters: List<String> = emptyList()
    private var marks: List<SectionMark?> = emptyList()
    private var targets = IntArray(0)
    private val icons = EnumMap<SectionMark, Drawable>(SectionMark::class.java)

    // The letter the list is at, and while a finger is on the column, its
    // place there (in letters) and the letter under it.
    private var current = -1
    private var finger = 0f
    private var touched = -1
    private var touching = false
    // 0 at rest, 1 with the wave fully out.
    private var swell = 0f
    private var swellAnimator: ValueAnimator? = null

    fun attach(recycler: RecyclerView) {
        list = recycler
        recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (!touching) followList()
            }

            // The list was scrolled by hand (a letter's jump leaves it idle).
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) stepped = -1
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) endSpotlight()
            }
        })
        // The list's letters change as it fills and refilters; every layout
        // pass catches that, as the scrollbar's thumb does. Only while the
        // column shows: the window is the home screen's too, and each of its
        // layouts went through every app in the drawer.
        val everyLayout = ViewTreeObserver.OnGlobalLayoutListener { if (isShown) refresh() }
        watchTreeWhileInWindow(
            add = { addOnGlobalLayoutListener(everyLayout) },
            remove = { removeOnGlobalLayoutListener(everyLayout) }
        )
    }

    // Come into sight, it takes in what it passed over meanwhile.
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible && list != null) refresh()
    }

    fun setColors(letter: Int, highlight: Int, bubbleText: Int, dot: Int = highlight) {
        dotPaint.color = dot
        letterPaint.color = letter
        highlightPaint.color = highlight
        bubblePaint.color = highlight
        bubbleTextPaint.color = bubbleText
        invalidate()
    }

    // Takes in the list's letters, when they have changed.
    fun refresh() {
        val new = withNew()
        if (new != dotted) {
            dotted = new
            invalidate()
        }
        val now = sections()
        if (now == sectionList && letters.isNotEmpty()) return
        sectionList = now
        stepped = -1
        letters = AlphabetMath.places(LabelSections.alphabet(), now)
        targets = AlphabetMath.targets(letters, now.map { it.label })
        marks = letters.map { label -> now.firstOrNull { it.label == label }?.mark }
        // Nebula: letters can go while a finger rests on the column (an app
        // uninstalled): the bubble then drew one past the last, and crashed.
        touched = touched.coerceAtMost(letters.lastIndex)
        followList()
        invalidate()
    }

    // The letter that stands out, for an owner with no list here (onLetter);
    // null for none.
    internal var marked: String?
        get() = letters.getOrNull(current)
        set(value) {
            current = letters.indexOf(value)
            // The owner knows where its list is: a step made before is over.
            stepped = -1
            invalidate()
        }

    // The list was sent to its top, which is no scroll it would tell of: the
    // letter asked for before is not what it shows now.
    fun forget() {
        stepped = -1
        endSpotlight()
        followList()
    }

    // The letter asked for stands out for as long as it is in sight, then the
    // one the list is at: its top row's, or that of the row where a picked
    // letter comes to stand (LetterPlace).
    private fun followList() {
        val list = list ?: return
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        val asked = sectionAt(stepped)?.position
        val inSight = manager.findFirstVisibleItemPosition()..manager.findLastVisibleItemPosition()
        val index = if (asked != null && asked in inSight) {
            stepped
        } else {
            val room = list.height - list.paddingTop - list.paddingBottom
            letters.indexOf(FastScrollMath.label(list.itemAtLine(list.paddingTop + look.place.line(room)), sectionList))
        }
        if (index != current) {
            current = index
            invalidate()
        }
    }

    // The column: a share of the screen's height, centred on the track.
    internal val column: FloatArray
        get() = AlphabetMath.column(
            paddingTop.toFloat(), (height - paddingBottom).toFloat(),
            resources.displayMetrics.heightPixels.toFloat(), look.heightFraction
        )
    private val litAtRest: Int get() = if (cropped || list == null) 0 else current
    private val centreX: Float get() = if (onLeft) edgeInset else width - edgeInset

    override fun onDraw(canvas: Canvas) {
        val (top, bottom) = column
        if (letters.isEmpty() || bottom <= top) return
        val whole = resources.displayMetrics.heightPixels * look.heightFraction
        val count = if (cropped) AlphabetMath.fitting(bottom - top, whole, letters.size) else letters.size
        // Hidden at rest, the column comes in with the wave.
        val alpha = ((if (look.hideAtRest) swell else 1f) * OPAQUE).toInt()
        if (alpha == 0) return
        val step = (bottom - top) / count
        // No wider than a narrow strip has room for, at a large font size.
        val size = minOf(maxTextSize, step * TEXT_OF_STEP, edgeInset * 2)
        val toward = if (onLeft) 1f else -1f
        val lit = if (touching) touched else litAtRest
        for (index in 0 until count) {
            val rise = swell * AlphabetMath.wave(index + HALF - finger)
            val paint = if (index == lit) highlightPaint else letterPaint
            paint.textSize = size * (1f + rise * WAVE_GROWTH)
            paint.alpha = alpha
            val x = centreX + toward * rise * waveShift
            val y = top + step * (index + HALF)
            drawPlace(canvas, index, x, y, paint)
            if (letters[index] in dotted) drawDot(canvas, x, y, paint)
        }
        if (look.bubble && lit >= 0 && swell > 0f) {
            // The letter in a circle out beside the finger, kept on the column.
            val x = centreX + toward * bubbleOffset
            val y = (top + finger * step).coerceIn(top + bubbleRadius, (bottom - bubbleRadius).coerceAtLeast(top))
            bubblePaint.alpha = (swell * OPAQUE).toInt()
            bubbleTextPaint.alpha = bubblePaint.alpha
            canvas.drawCircle(x, y, bubbleRadius, bubblePaint)
            drawPlace(canvas, lit, x, y, bubbleTextPaint)
        }
    }

    // At the letter's top right, and as large as it: never off the view, in a
    // strip too narrow for it.
    private fun drawDot(canvas: Canvas, x: Float, y: Float, letter: Paint) {
        val radius = letter.textSize * DOT_OF_TEXT
        dotPaint.alpha = letter.alpha
        val right = (x + letter.textSize * DOT_ASIDE).coerceAtMost(width - radius)
        canvas.drawCircle(right, y - letter.textSize * DOT_ABOVE, radius, dotPaint)
    }

    // The letter or the icon at `index`, centred on x and y.
    private fun drawPlace(canvas: Canvas, index: Int, x: Float, y: Float, paint: Paint) {
        val mark = marks[index]
        if (mark == null) {
            canvas.drawText(letters[index], x, y - (paint.ascent() + paint.descent()) * HALF, paint)
        } else {
            drawMark(canvas, mark, x, y, paint)
        }
    }

    // In the letter's colour, which has the column's fade in it. The icon's
    // box is the text's size: with the margin inside it, the icon itself comes
    // out about as tall as a capital.
    private fun drawMark(canvas: Canvas, mark: SectionMark, x: Float, y: Float, paint: Paint) {
        val icon = icons[mark]
            ?: AppCompatResources.getDrawable(context, mark.icon)?.mutate()?.also { icons[mark] = it }
            ?: return
        val side = paint.textSize.roundToInt()
        icon.setBounds(0, 0, side, side)
        icon.setTint(paint.color)
        canvas.withTranslation(x - side * HALF, y - side * HALF) { icon.draw(this) }
    }

    @Suppress("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> startTouch(event)
        MotionEvent.ACTION_MOVE -> touching.also { if (it) slideTo(event.y) }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> touching.also { if (it) letGo() }
        else -> false
    }

    // Whether a touch there is the letters'.
    internal fun takes(x: Float): Boolean = x in strip && letters.isNotEmpty() && sectionList.isNotEmpty()

    // A touch off the column's strip goes through to the list.
    private fun startTouch(event: MotionEvent): Boolean {
        if (!takes(event.x)) return false
        touching = true
        // Neither the drawer sheet nor the tab swipe gets this drag.
        parent?.requestDisallowInterceptTouchEvent(true)
        onDragStart()
        list?.stopScroll()
        animateSwell(1f)
        slideTo(event.y)
        return true
    }

    // The finger is gone: the list stays at its letter.
    private fun letGo() {
        if (list != null) stepped = touched
        touching = false
        touched = -1
        animateSwell(0f)
        followList()
    }

    private fun slideTo(y: Float) {
        val (top, bottom) = column
        finger = AlphabetMath.position(y, top, bottom, letters.size)
        val index = finger.toInt()
        invalidate()
        if (index == touched) return
        touched = index
        if (look.haptics) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        goTo(index, y)
    }

    // The list at that letter's apps; y: how far down the view the letter is.
    private fun goTo(index: Int, y: Float): Boolean {
        val section = sectionAt(index) ?: return false
        saidByOwner = section.mark == null && onLetter?.invoke(section.label, y) == true
        list?.let { list ->
            val privateSpace = (list.adapter as? AppDrawerAdapter)?.privateSectionPosition() ?: -1
            val until = FastScrollMath.end(section, sectionList, privateSpace, list.adapter?.itemCount ?: 0)
            // Nebula: the first letter is the list's start, with its header.
            val first = (list.adapter as? AppDrawerAdapter)?.isFirstRow(section.position) == true
            list.jumpToRowsOf(if (first) 0 else section.position, until, look.place)
            (list as? EdgeFadeRecyclerView)?.spotlight?.rows =
                FastScrollMath.itemsOf(section, sectionList, privateSpace, list.adapter?.itemCount ?: 0)
            spotlight()
        }
        return true
    }

    // The other letters' apps go faint with the wave, and stay so once the
    // finger is gone, so the letter's apps can be found and one tapped: until
    // the list is scrolled by hand, or the drawer is left for an app, a menu
    // or the home screen (endSpotlight).
    private fun spotlight() {
        val list = list as? EdgeFadeRecyclerView ?: return
        val light = list.spotlight
        val amount = when {
            !look.fadeOthers -> 0f
            touching -> maxOf(light.amount, swell)
            light.on -> 1f
            else -> 0f
        }
        if (amount == light.amount) return
        light.amount = amount
        list.invalidate()
    }

    private fun endSpotlight() {
        val list = list as? EdgeFadeRecyclerView ?: return
        if (touching || !list.spotlight.on) return
        list.spotlight.amount = 0f
        list.invalidate()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) endSpotlight()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility != VISIBLE) endSpotlight()
    }

    // The part of the list a place in the column takes it to.
    private fun sectionAt(index: Int): FastScrollMath.Section? =
        sectionList.getOrNull(targets.getOrElse(index) { -1 })

    // For a screen reader, which can't slide a finger down it, the column is one
    // control, "Letters: M", that its scroll actions move a letter at a time
    // (TalkBack: a swipe up or down, or the volume keys). It is its strip only:
    // the rest of the view lies over the list, whose rows are the list's to read.
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (letters.isEmpty()) return
        val at = if (stepped >= 0) stepped else current
        info.className = android.widget.SeekBar::class.java.name
        info.contentDescription = spokenAt(at)
            ?.let { context.getString(R.string.letters_at, it) } ?: context.getString(R.string.piece_letters)
        if (at < letters.lastIndex) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        if (at > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        val onScreen = IntArray(2).also(::getLocationOnScreen)
        val (top, bottom) = column
        info.setBoundsInScreen(
            Rect(
                onScreen[0] + strip.start.toInt(), onScreen[1] + top.toInt(),
                onScreen[0] + strip.endInclusive.toInt(), onScreen[1] + bottom.toInt()
            )
        )
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean = when (action) {
        AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> stepBy(1)
        AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> stepBy(-1)
        else -> super.performAccessibilityAction(action, arguments)
    }

    private fun stepBy(by: Int): Boolean {
        val from = if (stepped >= 0) stepped else current
        val next = AlphabetMath.step(from, by, letters.size)
        val (top, bottom) = column
        if (next == from || !goTo(next, top + (bottom - top) * (next + HALF) / letters.size)) return false
        stepped = next
        current = next
        invalidate()
        if (!saidByOwner) announceForAccessibility(spokenAt(next))
        return true
    }

    private fun spokenAt(index: Int): String? {
        val label = letters.getOrNull(index) ?: return null
        val name = marks[index]?.let { context.getString(it.spoken) } ?: label
        return resources.withNew(name, label in dotted)
    }

    // Explore by touch finds the column on its strip; off it, a finger is on
    // the list under the rest of the view.
    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (event.x in strip) return super.onHoverEvent(event)
        val left = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_HOVER_EXIT }
        super.onHoverEvent(left)
        left.recycle()
        return false
    }

    private fun animateSwell(target: Float) {
        swellAnimator?.cancel()
        val duration = animationMs(SWELL_MS)
        if (duration == 0L) {
            swell = target
            spotlight()
            invalidate()
            return
        }
        swellAnimator = ValueAnimator.ofFloat(swell, target).apply {
            this.duration = duration
            interpolator = Motion.OUT
            addUpdateListener {
                swell = it.animatedValue as Float
                spotlight()
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        swellAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val WAVE_SHIFT_DP = 40f
        const val TEXT_SP = 14f
        // The circle's centre out from the letters, its size and its letter.
        const val BUBBLE_OFFSET_DP = 84f
        const val BUBBLE_RADIUS_DP = 26f
        const val BUBBLE_TEXT_SP = 26f
        // The most the letter's size may be of the circle's radius: a
        // capital's height is about 0.7 of it, which leaves a margin.
        const val BUBBLE_TEXT_OF_RADIUS = 1.2f
        // A letter's height as a share of its slot, so a short column's
        // letters don't touch.
        const val TEXT_OF_STEP = 0.8f
        // A new app's dot: its radius, and its centre's place from the
        // letter's, as shares of the letter's size.
        const val DOT_OF_TEXT = 0.16f
        const val DOT_ASIDE = 0.55f
        const val DOT_ABOVE = 0.35f
        // How much bigger the letter under the finger grows.
        const val WAVE_GROWTH = 1.2f
        const val OPAQUE = 255
        const val SWELL_MS = 180L
        const val HALF = 0.5f
    }
}

// The list's rows with the items from `from` up to `until` at their place, or
// as near as the list's ends let them come.
private fun RecyclerView.jumpToRowsOf(from: Int, until: Int, place: LetterPlace) {
    val layout = layoutManager
    if (layout is DrawerLayoutManager) {
        val scrollable = (computeVerticalScrollRange() - computeVerticalScrollExtent()).coerceAtLeast(0)
        val lead = place.lead(height - paddingTop - paddingBottom, layout.heightOf(from, until))
        layout.scrollToOffset((layout.offsetOf(from) - lead).coerceIn(0, scrollable))
    } else {
        (layout as? LinearLayoutManager)?.scrollToPositionWithOffset(from, 0)
    }
}

// Nebula: how the letter column looks and acts (the drawer's settings).
data class AlphabetLook(
    // The column's height, as a share of the screen's.
    val heightFraction: Float = DEFAULT_HEIGHT,
    // Hidden until a finger is on it.
    val hideAtRest: Boolean = false,
    // A tick as the finger reaches each letter.
    val haptics: Boolean = true,
    // The letter in a circle out beside the finger.
    val bubble: Boolean = false,
    // The strip along the edge that takes a touch, and how far in from the
    // edge the letters' centre line runs, in dp.
    val stripDp: Float = DEFAULT_STRIP_DP,
    val edgeDp: Float = stripDp * EDGE_OF_STRIP,
    // Nebula: where in the list a picked letter comes to stand.
    val place: LetterPlace = LetterPlace.TOP,
    // The other letters' apps are faint while a finger is on the column.
    val fadeOthers: Boolean = false
) {
    companion object {
        private const val DEFAULT_HEIGHT = 0.6f
        private const val DEFAULT_STRIP_DP = 32f
        // A little nearer the edge than the middle of the strip.
        private const val EDGE_OF_STRIP = 0.4375f
        // How far the strip reaches over the last column, whose own padding
        // keeps its icon and label clear of it.
        private const val OVER_LIST_DP = 6
        private const val PERCENT = 100f

        // Nebula: from the drawer's settings, for the drawer and its preview.
        fun of(prefs: com.jwlei.nebula.data.LauncherPrefs) = AlphabetLook(
            heightFraction = prefs.drawer.drawerAlphabetHeight / PERCENT,
            hideAtRest = prefs.drawer.drawerAlphabetAutoHide,
            haptics = prefs.drawer.drawerAlphabetHaptic,
            bubble = prefs.drawer.drawerAlphabetBubble,
            stripDp = prefs.drawer.drawerAlphabetWidth.toFloat(),
            place = DrawerLetters.of(prefs).place,
            fadeOthers = DrawerLetters.of(prefs).fadeOthers
        )

        // The room the list leaves beside the letters, in dp: none where they
        // aren't there, nor while they hide until touched, unless it is kept
        // for them (DrawerLetters.keepRoom).
        fun roomDp(prefs: com.jwlei.nebula.data.LauncherPrefs): Int {
            val there =
                prefs.drawer.drawerFastScroller && lettered(prefs) && prefs.drawer.drawerStyle != DrawerStyle.PAGED_GRID
            val roomy = !prefs.drawer.drawerAlphabetAutoHide || DrawerLetters.of(prefs).keepRoom
            return if (there && roomy) prefs.drawer.drawerAlphabetWidth - OVER_LIST_DP else 0
        }

        // The letter column picked, over a list in name order (or dragged into
        // its own from there) or grouped by letter. Else, sorted by date or use,
        // the list has no letters to go by, and the scrollbar stands in.
        fun lettered(prefs: com.jwlei.nebula.data.LauncherPrefs): Boolean =
            prefs.drawer.drawerScrollStyle == DrawerScrollStyle.ALPHABET && DrawerLetters.lettered(prefs)
    }
}
