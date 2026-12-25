package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.util.Size
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.ui.FolderArrow
import com.supernova.launcher.ui.FolderPlacement
import com.supernova.launcher.ui.backdrop.Pointed
import com.supernova.launcher.ui.dp

// Nebula: the folder in the Folders page's preview, at its own size: its icon
// on a strip of the home screen and its window, as much of both as the shot
// asks for (FolderShot). Where it shows how the window opens, a card stands
// where the launcher's own rules put it (FolderPlacement): over the icon, or
// on the row above it (the icon in the lower half), centred on the icon or on
// the strip. With Show arrow the card's own drawable draws the arrow at the
// icon (FolderArrow.still); none over the icon. The strip is wider than the
// card where the screen is, so a card centred on the screen stands apart from
// one centred on its icon; one that fills the screen looks the same either
// way, as it does there. A window that opens in one place whatever its icon
// (look null) stands beside it, a static one at the edge it keeps to. Beside
// the window it opens at itself, Show arrow's arrow is on the window's side
// (FolderArrow.beside).
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderStage(
    context: Context,
    private val icon: View,
    private val card: View,
    // The window's rows of apps, in it.
    private val rows: List<View>,
    private val look: Look?,
    private val edge: FolderGrow?
) : ViewGroup(context) {

    class Look(val direction: FolderDirection?, val centred: Boolean, val arrow: Boolean)

    var shot = FolderShot.WHOLE
        set(value) {
            if (field == value) return
            field = value
            rows.forEachIndexed { at, row -> row.isVisible = at < (value.rows ?: rows.size) }
            icon.isInvisible = value.icon == FolderShot.Icon.NONE
            card.isInvisible = value.icon == FolderShot.Icon.ALONE
            requestLayout()
        }

    // The card's corner radius in px, which the arrow keeps clear of.
    var cornerPx = 0
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // How large the folder's icon is where the window opens from it, in px:
    // with the window it is as large as there, and shrinks with it.
    var homeIconPx = context.dp(ICON_DP)
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    private val iconPx get() = boxOf(shot.icon)
    private fun boxOf(icon: FolderShot.Icon): Int =
        if (icon == FolderShot.Icon.ALONE) context.dp(ICON_DP) else homeIconPx

    private val margin = context.dp(MARGIN_DP)
    private val gap = context.dp(GAP_DP)
    private val onIcon get() = look?.direction == FolderDirection.ON_ICON

    init {
        clipChildren = false
        clipToPadding = false
        // The icon first: a card over it hides it, as on the home screen.
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(card, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    // Whether its window stands beside its icon in a shot, not where it opens
    // from it.
    fun beside(shot: FolderShot): Boolean =
        shot.icon == FolderShot.Icon.BESIDE || (look == null && shot.icon == FolderShot.Icon.OPENS)

    // Its size with the whole window, as last measured: the rows left out are
    // as tall as the first.
    val whole: Size
        get() {
            val left = rows.count { !it.isVisible } * (rows.firstOrNull()?.measuredHeight ?: 0)
            return sizeOf(FolderShot.Icon.OPENS, card.measuredHeight + left)
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        card.measure(unspecified, unspecified)
        val exact = MeasureSpec.makeMeasureSpec(iconPx, MeasureSpec.EXACTLY)
        icon.measure(exact, exact)
        val size = sizeOf(shot.icon, card.measuredHeight)
        setMeasuredDimension(size.width, size.height)
    }

    private fun sizeOf(icon: FolderShot.Icon, cardHeight: Int): Size {
        val wide = card.measuredWidth + 2 * margin
        val iconPx = boxOf(icon)
        return when {
            icon == FolderShot.Icon.ALONE -> Size(iconPx + 2 * margin, iconPx + 2 * margin)
            icon == FolderShot.Icon.NONE -> Size(wide, cardHeight + 2 * margin)
            icon == FolderShot.Icon.BESIDE -> Size(wide + iconPx + margin, maxOf(cardHeight, iconPx))
            look == null -> Size(wide + iconPx + margin, maxOf(cardHeight + edgeRoom, iconPx) + 2 * gap)
            else -> {
                val screen = resources.displayMetrics.widthPixels
                val height = if (onIcon) maxOf(cardHeight, iconPx) else cardHeight + gap + iconPx
                Size(FolderBackdrop.stripWidth(wide, screen, context.dp(SPARE_DP)), height + 2 * margin)
            }
        }
    }

    private val edgeRoom = if (edge == null) 0 else context.dp(FolderBackdrop.EDGE_ROOM_DP)

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        val height = b - t
        val opens = look?.takeIf { shot.icon == FolderShot.Icon.OPENS }
        val box = if (opens == null) boxBeside(width, height) else iconBox(width, height)
        icon.layout(box.left, box.top, box.left + iconPx, box.top + iconPx)
        val (left, top) = if (opens == null) cardBeside(width, height) else cardAt(opens, width, height, box)
        card.layout(left, top, left + card.measuredWidth, top + card.measuredHeight)
        (card.background as? Pointed)?.arrow = when {
            look?.arrow != true -> null
            opens != null -> FolderArrow.still(card, left, top, box, cornerPx)
            shot.icon == FolderShot.Icon.BESIDE && !onIcon -> FolderArrow.beside(card, left, top, box, cornerPx)
            else -> null
        }
    }

    // At the start of the strip, or alone in its middle.
    private fun boxBeside(width: Int, height: Int): FolderPlacement.Box {
        val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - margin - iconPx else margin
        return FolderPlacement.Box(left, (height - iconPx) / 2, iconPx, iconPx)
    }

    // At the end of it, away from the edge a static one keeps to.
    private fun cardBeside(width: Int, height: Int): Pair<Int, Int> {
        val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) margin else width - margin - card.measuredWidth
        val spare = height - card.measuredHeight
        val room = if (shot.icon == FolderShot.Icon.OPENS) edgeRoom else 0
        val over = edge?.let { FolderBackdrop.roomAround(it, room).first } ?: 0
        return left to (spare - room) / 2 + over
    }

    // Where the launcher's own rules put the card for an icon at box.
    private fun cardAt(look: Look, width: Int, height: Int, box: FolderPlacement.Box): Pair<Int, Int> {
        val size = FolderPlacement.Card(card.measuredWidth, card.measuredHeight)
        val open = if (look.centred) FolderOpen.SAME_ROW else FolderOpen.WINDOW
        val room = FolderPlacement.Room(width, height, margin, gap, height)
        return FolderPlacement.place(open, FolderLook(direction = look.direction), room, size, box)
    }

    // A glass card takes its plate later (the preview's tick): the arrow
    // goes on whichever plate it wears.
    fun point() = requestLayout()

    // Off the strip's middle, so an arrow points at it and not at the
    // card's centre: in the lower half, its row's foot, or the middle of
    // the strip for a card over it.
    private fun iconBox(width: Int, height: Int): FolderPlacement.Box {
        val left = ((width * ICON_AT).toInt() - iconPx / 2).coerceAtLeast(0)
        val top = if (onIcon) (height - iconPx) / 2 else height - margin - iconPx
        return FolderPlacement.Box(left, top, iconPx, iconPx)
    }

    companion object {
        // opening: its own way over the Folders page's (FolderLooks.opening).
        // Null for full screen or static, which open in one place whatever
        // the icon.
        fun of(prefs: com.supernova.launcher.data.LauncherPrefs, opening: FolderLook): Look? {
            val extras = com.supernova.launcher.data.DrawerExtras.of(prefs)
            return Look(opening.direction, extras.folderCentred, extras.folderArrow).takeIf {
                com.supernova.launcher.ui.settings.FolderOpenRows.pageOpen(opening, prefs) == FolderOpen.WINDOW
            }
        }

        // On its own.
        private const val ICON_DP = 64
        private const val MARGIN_DP = 12
        private const val GAP_DP = 8
        private const val ICON_AT = 0.3f
        private const val SPARE_DP = 64
    }
}
