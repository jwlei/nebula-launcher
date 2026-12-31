package com.jwlei.nebula.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.view.ViewGroup
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.settings.Measure
import kotlin.math.roundToInt

// Nebula: an end of the home screen, which the Home strip shows in its place
// while a spacing bar that sets a stretch there moves (MeasureMark): the strip
// itself has only a row of icons, and no dock, search bar or room over and
// under the grid to light.
internal enum class HomeEnd {
    // The dock and the search bar as the home screen has them, the
    // navigation bar's room under them and the grid's last row over them.
    FOOT,

    // The status bar, a search bar under it and the grid's first row.
    HEAD;

    companion object {
        // The end a measure's stretch is at; null for the sides, which the
        // strip has itself.
        fun of(measure: Measure): HomeEnd? = when (measure) {
            Measure.GRID_SIDES -> null
            // Each on its own page's picture (BarBands).
            Measure.BAR_WIDTH, Measure.BAR_HEIGHT, Measure.DRAWER_SIDES, Measure.DRAWER_TOP,
            Measure.DRAWER_BOTTOM, Measure.DRAWER_TABS, Measure.DRAWER_DOCK, Measure.DRAWER_BAR -> null
            Measure.GRID_TOP, Measure.BAR_TOP -> HEAD
            Measure.GRID_BOTTOM, Measure.DOCK_TO_BAR, Measure.BOTTOM_EDGE -> FOOT
        }
    }
}

// How large a thing is, in px.
internal class Box(val wide: Int, val tall: Int)

// Nebula: how an end's picture goes into a card that keeps its size: at its
// real size where the card is tall enough and smaller where it is not, in the
// middle from side to side, the foot standing on the card's bottom and the top
// hanging from its top. Shrunk from its top left corner, which left and top
// place.
internal class EndFit(val scale: Float, val left: Int, val top: Int) {

    companion object {
        // grows: how much taller the picture gets as the bar goes on, which
        // the size has room for already, so it holds still while the stretch
        // moves. cut: how much of it may be past the card's edge at its
        // tallest.
        fun of(end: HomeEnd, picture: Box, card: Box, grows: Int = 0, cut: Int = 0): EndFit {
            val most = picture.tall + grows - cut
            val scale = if (most <= card.tall) 1f else card.tall.toFloat() / most
            val drawnTall = (picture.tall * scale).roundToInt()
            return EndFit(
                scale = scale,
                left = (card.wide - (picture.wide * scale).roundToInt()) / 2,
                top = if (end == HomeEnd.FOOT) card.tall - drawnTall else 0
            )
        }
    }
}

// Nebula: covers the card with an end of the home screen while the strip under
// it is out of sight: the wallpaper from edge to edge (its background), and
// the end's picture fitted into the strip's own place (EndFit). It asks for no
// height itself, so the card stays as tall as the strip and the bar being
// moved stays under the finger.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class EndFrame(
    context: Context,
    val end: HomeEnd,
    val picture: SettingsPreviewView
) : ViewGroup(context) {

    // Where in it the strip is, set before each layout.
    val strip = Rect()

    // What of the picture's height the fit goes by (EndFit), in px.
    private var grows = 0
    private var cut = 0

    // stretch: how long the one being set is now. Up to ROOM_DP of it the
    // picture keeps its size; a longer one makes it smaller.
    fun hold(stretch: Int, cut: Int) {
        val room = (ROOM_DP * resources.displayMetrics.density).toInt()
        grows = (room - stretch).coerceAtLeast(0)
        this.cut = cut
        requestLayout()
    }

    init {
        addView(picture)
        // A picture: the preview it lies over is the screen reader's stop.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val exact = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY
        picture.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        setMeasuredDimension(width, if (exact) MeasureSpec.getSize(heightMeasureSpec) else 0)
    }

    private fun fit(): EndFit = EndFit.of(
        end, Box(picture.measuredWidth, picture.measuredHeight), Box(strip.width(), strip.height()), grows, cut
    )

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val fit = fit()
        picture.pivotX = 0f
        picture.pivotY = 0f
        picture.scaleX = fit.scale
        picture.scaleY = fit.scale
        val x = strip.left + fit.left
        val y = strip.top + fit.top
        picture.layout(x, y, x + picture.measuredWidth, y + picture.measuredHeight)
    }

    private companion object {
        const val ROOM_DP = GridRoom.MAX_DP
    }
}
