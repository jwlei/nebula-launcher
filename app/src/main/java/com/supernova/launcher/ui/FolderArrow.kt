package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import com.supernova.launcher.ui.backdrop.Pointed
import com.supernova.launcher.ui.backdrop.PointedDrawable
import java.util.WeakHashMap
import kotlin.math.roundToInt

// Nebula: Folder settings' Show arrow. A small arrow on the edge of an open
// folder's card, pointing at the icon the folder opened from, for a card on
// the row above or below its icon (a card over its icon has nothing to point
// at, FolderPlacement.arrow). It is part of the card's own plate, as the
// long-press menu's is (PointedDrawable; GlassPillDrawable for a glass
// card), so the card's colour, blur, border and shadow run through it. This
// says where on the card it stands, each frame: the card moves by
// translation as it opens and rests again when it resizes.
internal class FolderArrow private constructor(
    private val card: View,
    private val plate: Pointed,
    // How near the card's side it can stand: past the round corner.
    private val inset: Int,
    private val heightPx: Float,
    // Whether it grows out of the card as it shows; a glass card paints its
    // plate once per shape, so there it is whole at once.
    private val grows: Boolean
) : ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {

    // The icon's box in the card's window, known once the card is placed.
    var icon: FolderPlacement.Box? = null

    // Where the card rests (its translationY), known once it is placed. Lifted
    // off it, over the keyboard, it has no arrow: that would point at the keys.
    var restingY: Float? = null

    private var shown = false
    private var settling = false
    private var grown = 0f
    private var growing: ValueAnimator? = null

    init {
        card.addOnAttachStateChangeListener(this)
        if (card.isAttachedToWindow) card.viewTreeObserver.addOnPreDrawListener(this)
    }

    // Once the card has its shape. settling: it is still coming to rest
    // (the opening's spring), so a card off its rest is no lifted one, until
    // rested().
    fun show(growMs: Long, settling: Boolean = false) {
        this.settling = settling
        shown = true
        growing?.cancel()
        if (!grows || growMs <= 0L) {
            grown = 1f
            point()
            return
        }
        growing = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = growMs
            addUpdateListener {
                grown = it.animatedValue as Float
                point()
            }
            start()
        }
    }

    // The opening is over: from here a card off its rest is lifted.
    fun rested() {
        settling = false
        point()
    }

    // As the card starts to close.
    fun hide() {
        shown = false
        settling = false
        growing?.cancel()
        grown = 0f
        plate.arrow = null
    }

    private fun release() {
        hide()
        card.removeOnAttachStateChangeListener(this)
        card.viewTreeObserver.removeOnPreDrawListener(this)
    }

    override fun onViewAttachedToWindow(view: View) {
        view.viewTreeObserver.addOnPreDrawListener(this)
    }

    override fun onViewDetachedFromWindow(view: View) {
        view.viewTreeObserver.removeOnPreDrawListener(this)
    }

    override fun onPreDraw(): Boolean {
        point()
        return true
    }

    // The plate's arrow for where the card is now; the plate draws again
    // only when it differs.
    private fun point() {
        val left = (card.left + card.translationX).roundToInt()
        val resting = settling || FolderPlacement.atRest(card.translationY, restingY)
        val at = icon?.takeIf { shown && resting }?.let {
            FolderPlacement.arrow(
                left, (card.top + card.translationY).roundToInt(),
                FolderPlacement.Card(card.width, card.height), it, inset
            )
        }
        plate.arrow = at?.let { FolderPlacement.onCard(it, left, heightPx * grown) }
    }

    companion object {
        private const val HEIGHT_DP = 8

        // A card's views are used again by the next folder: the one that
        // points for a card now.
        private val pointing = WeakHashMap<View, FolderArrow>()

        // The last folder's arrow goes first, whether or not this one has an
        // arrow.
        fun clear(card: View) {
            pointing.remove(card)?.release()
            (card.background as? Pointed)?.arrow = null
        }

        // The arrow, whole, for a card laid out at left and top that stands
        // still (the Folders page's preview), as its plate takes it; null
        // where a card there has none (FolderPlacement.arrow).
        fun still(card: View, left: Int, top: Int, icon: FolderPlacement.Box, corner: Int): PointedDrawable.Arrow? {
            val height = card.context.dp(HEIGHT_DP).toFloat()
            val inset = corner + PointedDrawable.halfWidth(height).roundToInt()
            val at = FolderPlacement.arrow(left, top, FolderPlacement.Card(card.width, card.height), icon, inset)
            return at?.let { FolderPlacement.onCard(it, left, height) }
        }

        // The same for a card that stands beside its icon there
        // (FolderPlacement.besideArrow).
        fun beside(card: View, left: Int, top: Int, icon: FolderPlacement.Box, corner: Int): PointedDrawable.Arrow? {
            val height = card.context.dp(HEIGHT_DP).toFloat()
            val inset = corner + PointedDrawable.halfWidth(height).roundToInt()
            val from = FolderPlacement.Box(icon.left - left, icon.top - top, icon.width, icon.height)
            return FolderPlacement.besideArrow(FolderPlacement.Card(card.width, card.height), from, inset, height)
        }

        // For a card whose background can carry it, else null. corner: the
        // card's corner radius in px, which the arrow keeps clear of. The
        // arrow stands outside the card, so the card's parent must let it
        // draw there.
        fun on(card: View, corner: Int): FolderArrow? {
            val plate = card.background as? Pointed ?: return null
            (card.parent as? ViewGroup)?.clipChildren = false
            val height = card.context.dp(HEIGHT_DP).toFloat()
            val inset = corner + PointedDrawable.halfWidth(height).roundToInt()
            return FolderArrow(card, plate, inset, height, grows = plate is PointedDrawable)
                .also { pointing[card] = it }
        }
    }
}
