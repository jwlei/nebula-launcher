package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import androidx.core.graphics.withScale
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.notification.BadgeState
import com.supernova.launcher.notification.BadgeTarget

// Nebula: a badge as it comes and goes (Animate notification dots). Pure, for
// tests. ms: since it began, at normal speed. ease: Motion.OUT.
internal object BadgePopMath {
    const val COMES_MS = 240f
    const val GOES_MS = 120f
    private const val GROWN_MS = 180f
    private const val RING_FROM_MS = 40f
    private const val RING_SIZE = 2.4f
    private const val RING_SHADE = 0.7f

    // size: the badge's, of its own. ring: how far the ring round it has
    // spread, of the badge's size, and how solid it is.
    data class Look(val size: Float, val ring: Float = 1f, val ringShade: Float = 0f)

    fun coming(ms: Float, ease: (Float) -> Float): Look {
        val spread = ((ms - RING_FROM_MS) / (COMES_MS - RING_FROM_MS)).coerceIn(0f, 1f)
        return Look(
            size = ease((ms / GROWN_MS).coerceIn(0f, 1f)),
            ring = 1f + (RING_SIZE - 1f) * ease(spread),
            // None before the badge is there for it to spread from.
            ringShade = if (ms <= 0f) 0f else RING_SHADE * (1f - spread)
        )
    }

    fun going(ms: Float, ease: (Float) -> Float): Look = Look(size = 1f - ease((ms / GOES_MS).coerceIn(0f, 1f)))
}

// The time of one change of badges, the same for every icon that shows it. It
// starts as the first of them is drawn, and not at all once that is too late:
// a tile first drawn as its page is turned to shows its badge at rest.
// factor: Animations.factor and the system's own scale.
internal class BadgeClock(private val factor: Float, private val now: () -> Long = SystemClock::uptimeMillis) {
    private val marked = now()
    private var started: Long? = null

    fun drawn(): Float {
        if (started == null && now() - marked <= WAITS_MS) started = now()
        return since()
    }

    // Past its end where it never started.
    private fun since(): Float = started?.let { (now() - it) / factor } ?: Float.MAX_VALUE

    val over: Boolean
        get() = if (started == null) now() - marked > WAITS_MS else since() >= BadgePopMath.COMES_MS

    private companion object {
        const val WAITS_MS = 500L
    }
}

// How one icon's badge is to come or go. was: the count a going one had, null
// for one that comes. before: the badges it was among.
internal class BadgePop(private val clock: BadgeClock, val was: Int?, val before: BadgeState) {

    // Scales the canvas for the badge of the moment, over the one ring that
    // spreads from it, inside the badge's own edge. corner: how round it is,
    // of its radius. What to restore the canvas to.
    fun scale(canvas: Canvas, badge: RectF, radius: Float, corner: Float, paint: Paint): Int {
        val look = look()
        if (look.ringShade > 0f) {
            val line = Paint(paint).apply {
                style = Paint.Style.STROKE
                strokeWidth = radius * RING_WIDTH
                alpha = (paint.alpha * look.ringShade).toInt()
            }
            val inset = line.strokeWidth / 2f
            val round = (radius * corner - inset).coerceAtLeast(0f)
            val edge = RectF(badge).apply { inset(inset, inset) }
            canvas.withScale(look.ring, look.ring, badge.centerX(), badge.centerY()) {
                drawRoundRect(edge, round, round, line)
            }
        }
        val still = canvas.save()
        canvas.scale(look.size, look.size, badge.centerX(), badge.centerY())
        return still
    }

    private fun look(): BadgePopMath.Look {
        val ms = clock.drawn()
        val ease = Motion.OUT::getInterpolation
        return if (was == null) BadgePopMath.coming(ms, ease) else BadgePopMath.going(ms, ease)
    }

    val running: Boolean get() = !clock.over

    private companion object {
        const val RING_WIDTH = 1 / 3f
    }
}

// What an icon's badge is to show. among: the badges it is one of, a going
// one's those before it went.
internal class BadgeShown(val count: Int, val pop: BadgePop?, val among: BadgeState)

// One change of the badges while they are in view, and what of it moves: a
// badge that newly comes, if one app's alone does, and any that goes. A count
// that only changes is no new badge.
internal class BadgeMoment(
    private val before: BadgeState,
    private val after: BadgeState,
    private val clock: BadgeClock
) {

    private val comes: Boolean

    init {
        val apps = after.counts.filter { (app, count) -> count > 0 && (before.counts[app] ?: 0) <= 0 }.keys
        val chats = after.shortcutCounts.filter { (chat, count) -> count > 0 && before.count(chat) <= 0 }.keys
        comes = (apps + chats.map { it.appKey }).size == 1
    }

    // targets: what the badge counts, a folder's more than one. now: its count.
    fun of(targets: List<BadgeTarget>, now: Int): BadgePop? {
        if (clock.over) return null
        val was = before.sum(targets)
        return when {
            was <= 0 && now > 0 -> BadgePop(clock, was = null, before).takeIf { comes && after.sum(targets) > 0 }
            was > 0 && now <= 0 -> BadgePop(clock, was, before)
            else -> null
        }
    }
}

// The last such change, for every icon drawn again for it (ItemIcons),
// wherever it is. An icon drawn again for any other reason, or later, finds
// none. Main thread only.
internal object BadgePops {
    private var moment: BadgeMoment? = null

    // before: null for badges that were there before the screen was in view.
    fun mark(context: Context, prefs: LauncherPrefs, before: BadgeState?, after: BadgeState) {
        val factor = Animations.factor(prefs) * Animations.systemScale(context)
        // Nor what the listener reads as it connects, after a restart, or
        // takes back as it lets go.
        val plays = DrawerExtras.of(prefs).badgePops && factor > 0f && before?.read == true && after.read
        moment = if (plays && before != null) BadgeMoment(before, after, BadgeClock(factor)) else null
    }

    // targets: what the badge counts, a folder's more than one, or none.
    fun shown(targets: List<BadgeTarget>, now: BadgeState): BadgeShown {
        val count = now.sum(targets)
        val pop = moment?.of(targets, count)
        return if (pop?.was == null) BadgeShown(count, pop, now) else BadgeShown(pop.was, pop, pop.before)
    }
}
