package com.jwlei.nebula.ui

import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.drawToBitmap
import com.jwlei.nebula.runLogged

// Nebula: an app or folder held in a locked drawer and moved. Nothing in the
// drawer makes room for it or takes it, but the way on to the home screen is
// the unlocked drawer's: held at the drawer's top for as long (HomeDropMark).
// Locked or not, a move alone takes nothing out of the drawer. onRefused: let go
// somewhere else in the drawer, which the lock keeps it from; back on its own
// place it asked for nothing. It starts later than in an unlocked one:
// until then the menu is open, and a finger that only shifts leaves it so.
internal class DrawerHomeDrag(
    // Where the picture is drawn: the drawer's root.
    private val host: ViewGroup,
    private val home: HomeDropMark,
    private val onRefused: () -> Unit
) : LiveDragController.WindowDrag {

    private var picture: BitmapDrawable? = null
    private var held: View? = null
    private var start: HeldPlace? = null
    private var back = true
    private var grabX = 0f
    private var grabY = 0f

    override val startsAfterDp: Int get() = LiveDragController.LOCKED_PULL_DP

    override fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean {
        PressScale.release(anchor)
        val lifted = runLogged("draw locked drawer drag picture") { anchor.drawToBitmap() }.getOrNull() ?: return false
        val at = IntArray(2).also(anchor::getLocationOnScreen)
        grabX = grabRawX - at[0]
        grabY = grabRawY - at[1]
        picture = lifted.toDrawable(host.resources).also { host.overlay.add(it) }
        held = anchor.also { it.alpha = 0f }
        start = HeldPlace(at[0], at[1], anchor.width, anchor.height)
        place(rawX, rawY)
        home.show()
        return true
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        place(rawX, rawY)
        back = start?.has(rawX, rawY) == true
        val atTop = home.holds(rawY)
        home.armed(atTop)
        return !atTop
    }

    override fun drop() {
        Haptics.drop(host, landed = false)
        end()
        if (!back) onRefused()
    }

    override fun cancel() = end()

    override fun handOff() = end()

    // On to the home screen after a hold on the plate (HomeDropMark).
    override val exitDelayMs: Long get() = HomeDropMark.holdMs
    override val leavesOnRelease: Boolean get() = false
    override val leavesWindow: Boolean get() = home.open
    override val homeLocked: Boolean get() = home.locked

    override fun pictureRect(): RectF? {
        val bounds = picture?.bounds ?: return null
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        return RectF(bounds).apply { offset(hostAt[0].toFloat(), hostAt[1].toFloat()) }
    }

    private fun end() {
        picture?.let(host.overlay::remove)
        picture = null
        home.hide()
        held?.alpha = 1f
        held = null
    }

    // The picture at the finger, held where it was grabbed, a touch larger.
    private fun place(rawX: Float, rawY: Float) {
        val drawable = picture ?: return
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val left = (rawX - hostAt[0] - grabX * LIFT).toInt()
        val top = (rawY - hostAt[1] - grabY * LIFT).toInt()
        val (w, h) = drawable.bitmap.run { (width * LIFT).toInt() to (height * LIFT).toInt() }
        drawable.bounds = Rect(left, top, left + w, top + h)
        host.invalidate()
    }

    private companion object {
        const val LIFT = 1.08f
    }
}

// Where a held item was picked up, on the screen. Pure, for tests.
internal class HeldPlace(private val left: Int, private val top: Int, private val wide: Int, private val high: Int) {
    fun has(x: Float, y: Float): Boolean = x >= left && x < left + wide && y >= top && y < top + high
}
