package com.jwlei.nebula.ui

import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.View
import com.jwlei.nebula.data.LaunchableApp

// Nebula: an app or folder held in a drawer folder's card and moved. In the card
// it is the folder's own drag (FolderReorderDrag). Taken out of the card, the
// card goes, with what it darkens and blurs, and an app is the drawer's to move
// (DrawerReorderDrag.enter): let go in the list it leaves the folder for the tab
// showing, and held or let go on the plate at the drawer's top (HomeDropMark) it
// goes to the home screen. Let go where nothing takes it, it goes back, and the
// card with it; so does a folder from inside this one, which only goes home.
// Nothing of this is the home screen's, so Lock home is asked for on the plate
// alone, and Lock drawer in the list.
//
// Over the home screen itself (Out.home null: a folder a gesture or search
// opened) there is no drawer to cross, and the card's edge is the way out, as it
// is for a home folder.
@Suppress("TooManyFunctions")
internal class DrawerFolderDrag(
    private val inside: FolderReorderDrag,
    private val out: Out
) : LiveDragController.WindowDrag {

    // wholeScreen: the card has no edge, so moving at all takes the item out.
    // homeLocked: Lock home, for a card over the home screen.
    class Out(
        val home: HomeDropMark?,
        val card: FolderWindow,
        val wholeScreen: Boolean,
        val homeLocked: Boolean,
        // Under Lock drawer: let go over another app's place, which it keeps
        // the item from. Null unlocked.
        val onRefused: (() -> Unit)?,
        val list: InList? = null
    )

    // The drawer's list under the card. enter: the drag that goes on in it with
    // an app, null while the drawer is locked. refused: let go there then.
    class InList(
        val enter: (app: LaunchableApp, rawX: Float, rawY: Float) -> DrawerReorderDrag?,
        val refused: (LaunchableApp) -> Unit
    )

    private val home = out.home
    private val handler = Handler(Looper.getMainLooper())
    private val leave = Runnable(::leaveCard)
    private var waiting = false
    private var left = false
    private var app: LaunchableApp? = null
    private var inList: DrawerReorderDrag? = null
    private var lastX = 0f
    private var lastY = 0f

    override val besideHomeLock: Boolean get() = true
    override val homeLocked: Boolean get() = home?.locked ?: out.homeLocked
    override val leavesOnRelease: Boolean get() = home == null
    override val exitDelayMs: Long get() = if (home == null) super.exitDelayMs else HomeDropMark.holdMs
    override val startsAfterDp: Int
        get() = if (out.onRefused == null) super.startsAfterDp else LiveDragController.LOCKED_PULL_DP

    override fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean {
        waiting = false
        left = false
        val began = inside.begin(anchor, grabRawX, grabRawY, rawX, rawY)
        if (began) {
            app = inside.held?.toLaunchableApp()
            lastX = rawX
            lastY = rawY
            if (out.wholeScreen && home != null) leaveCard()
        }
        return began
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        lastX = rawX
        lastY = rawY
        if (left) inside.carry(rawX, rawY)
        return inList?.move(rawX, rawY) ?: moveByCard()
    }

    // In the card, on its way out of it, or out with only the way home.
    private fun moveByCard(): Boolean {
        val inCard = !left && inside.move(lastX, lastY)
        if (home == null) return inCard
        if (inCard) stay() else if (!left) waitToLeave()
        return !(left && atHome())
    }

    private fun stay() {
        handler.removeCallbacks(leave)
        waiting = false
    }

    // Past the edge for a moment, as on the way out of a home folder; at once
    // where it is on the plate already.
    private fun waitToLeave() {
        when {
            home?.holds(lastY) == true -> leaveCard()
            !waiting -> {
                waiting = true
                handler.postDelayed(leave, super.exitDelayMs)
            }
        }
    }

    private fun leaveCard() {
        stay()
        left = true
        inside.carry(lastX, lastY)
        out.card.aside(true)
        inList = app?.let { out.list?.enter?.invoke(it, lastX, lastY) }
        if (inList == null) home?.show()
    }

    private fun atHome(): Boolean {
        val on = home?.holds(lastY) == true
        home?.armed(on)
        return on
    }

    override fun drop() {
        val refused = if (left) refusedInList() else out.onRefused?.takeIf { inside.overAnother() }
        when {
            inList?.letGo() == true -> {
                inList = null
                handOff()
                out.card.dismissForAction(animate = false)
            }
            refused != null -> {
                cancel()
                refused()
            }
            left || waiting -> {
                // The list has said so itself.
                if (inList == null) Haptics.drop(out.card.contentView, landed = false)
                inList = null
                cancel()
            }
            else -> inside.drop()
        }
    }

    // Only a locked drawer has a list and no drag in it.
    private fun refusedInList(): (() -> Unit)? {
        val held = app ?: return null
        return out.list?.takeIf { inList == null }?.let { { it.refused(held) } }
    }

    override fun cancel() {
        inList?.cancel()
        inside.cancel()
        if (left) out.card.aside(false)
        end()
    }

    override fun pictureRect(): RectF? = inside.pictureRect()

    // The card stays out of sight, and closes with the drop.
    override fun handOff() {
        inList?.handOff()
        inside.handOff()
        end()
    }

    private fun end() {
        stay()
        left = false
        inList = null
        home?.hide()
    }
}
