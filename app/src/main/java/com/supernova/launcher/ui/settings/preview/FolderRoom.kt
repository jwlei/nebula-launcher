package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.PreviewFold
import kotlin.math.roundToInt

// Nebula: the Folders preview's folder in the room its card has. At rest it
// fills that room whatever it shows, so going from row to row, or a bar that
// makes the window larger, never moves the rows under it. With more room, and
// on a colour sheet, it is as tall as the whole of it is.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderRoom(
    context: Context,
    private val stage: FolderStage,
    private val fullScreen: Boolean,
    private val limits: Limits
) : ViewGroup(context) {

    // The most it is tall, in px, at rest and enlarged. labelled: the card
    // says that it stands on the sample wallpaper, in its top corner.
    class Limits(val rest: Int, val large: Int, val labelled: Boolean)

    private val inset = context.dp(INSET_DP)

    var lead = FolderLead.FOLDER
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // How much taller the whole of it would be.
    var cutOff = 0
        private set

    init {
        clipChildren = false
        clipToPadding = false
        addView(stage, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val told = PreviewRoom.inSpec(heightMeasureSpec) ?: Int.MAX_VALUE
        val resting = told <= limits.rest
        val shot = if (resting) FolderShot.of(lead, fullScreen) else FolderShot.WHOLE
        stage.shot = shot
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        stage.measure(unspecified, unspecified)
        // On its way between its two sizes it is as large as it will be, and
        // cut off by its card's foot.
        val scale = if (shot.corner != null) 1f else fit(width, if (resting) told else limits.large)
        stage.pivotX = 0f
        stage.pivotY = 0f
        stage.scaleX = scale
        stage.scaleY = scale
        val height = if (resting) told else minOf(told, stage.measuredHeight.by(scale) + 2 * inset)
        val whole = stage.whole
        val tall = whole.height.by(minOf(1f, wide(width, FolderShot.WHOLE) / whole.width.toFloat())) + 2 * inset
        cutOff = (tall - height).coerceAtLeast(0)
        setMeasuredDimension(width, height)
    }

    private fun fit(width: Int, height: Int): Float {
        val tall = height - 2 * inset
        val wide = wide(width, stage.shot)
        return minOf(wide / stage.measuredWidth.toFloat(), tall / stage.measuredHeight.toFloat(), stage.shot.most)
    }

    // A window beside its icon keeps clear of the card's arrow button, in its
    // bottom end corner.
    private fun wide(width: Int, shot: FolderShot): Int =
        if (stage.beside(shot)) width - context.dp(PreviewFold.ROOM_DP) else width

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val spareX = r - l - stage.measuredWidth.by(stage.scaleX)
        val spareY = b - t - stage.measuredHeight.by(stage.scaleY)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val corner = stage.shot.corner
        val x = if (corner == null && !stage.beside(stage.shot)) spareX / 2 else if (rtl) spareX else 0
        val y = when (corner) {
            FolderShot.Corner.TOP -> context.dp(if (limits.labelled) UNDER_LABEL_DP else UNDER_TOP_DP)
            FolderShot.Corner.FOOT -> spareY
            null -> maxOf(spareY / 2, inset)
        }
        stage.layout(x, y, x + stage.measuredWidth, y + stage.measuredHeight)
    }

    private fun Int.by(scale: Float): Int = (this * scale).roundToInt()

    private companion object {
        const val INSET_DP = 8

        // Over a window's top corner, besides the stage's own margin: two of
        // its rows and no more show under it, or the label is clear of it.
        const val UNDER_TOP_DP = 4
        const val UNDER_LABEL_DP = 28
    }
}
