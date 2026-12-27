package com.supernova.launcher.ui

import android.graphics.PointF
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DropOutcome
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.math.min

// Nebula: what the grid is to show at one moment of a gesture. itemId: the
// item moved or resized, never lined up with itself; null for a new one.
// outcome: what letting go here does, null for no frame. moves: what the page
// shows pushed aside. steps: the parts of a cell the item moves in; whole
// cells for null. guides: what of it is shown lined up with others. frame: how
// a landing is drawn.
internal class DragScene(
    val itemId: String?,
    val outcome: DropOutcome?,
    val moves: List<WorkspaceGeometry.ReorderMove> = emptyList(),
    steps: WidgetUnits.Steps? = null,
    val guides: AlignmentGuides.Rule = AlignmentGuides.Rule.None,
    val frame: Frame = Frame.FILLED
) {
    // OUTLINED: round the item itself, which stands there already. OWN: not
    // drawn, the item having a frame of its own, which is told of the even
    // room (WidgetResizeFrame.even).
    enum class Frame { FILLED, OUTLINED, OWN }

    val filled: Boolean get() = frame == Frame.FILLED
    val steps: WidgetUnits.Steps = steps ?: WidgetUnits.WHOLES

    // The parts of a cell the grid's lines mark, null for no lines: its
    // steps, unless they are whole cells; set for a plain icon, and where they
    // are too fine to draw (FinePositioning).
    var lines: WidgetUnits.Steps? = steps?.takeIf { it.fine }

    // A plain icon's frame has no lines in it, which would cross behind it.
    val clearLanding: Boolean get() = guides == AlignmentGuides.Rule.None

    // The cells the item will take; null where it lands nowhere of its own.
    val landing: WorkspaceGeometry.CellRect? = when (outcome) {
        is DropOutcome.Place -> outcome.rect
        is DropOutcome.Elsewhere -> outcome.rect
        else -> null
    }
}

// The placement grid on a workspace page: its dots under the page's
// items and the drop's frame over them, the two DragGridViews the page's
// layout carries (view_workspace_page.xml). One of these drives the grid for
// one kind of gesture and remembers the page it is up on, so it can be taken
// down again: a live drag (LiveDragController) has one, a widget resize
// (WidgetController) another and Fine positioning a third, all showing the
// same grid (#377).
internal class DragGridOverlay(private val currentState: () -> LauncherUiState) {

    // The page showing the grid, if any; the grid's two halves are its views.
    private var page: ViewGroup? = null
    private var filled: Filled? = null

    // The page's other items, and the last landing's hints among them.
    private var others: List<AlignmentGuides.Box> = emptyList()
    private var hintsFor: Triple<WorkspaceGeometry.CellRect?, WidgetUnits.Steps, AlignmentGuides.Rule>? = null
    var hints = LandingHints()
        private set
    private val iconBounds = Rect()

    // What it is drawn in, worked out again only when the prefs or the
    // wallpaper's lightness change.
    private var inkFor: Pair<LauncherPrefs, Boolean>? = null
    var ink = GridInk.LIGHT
        private set

    // One frame of the gesture: the grid on the page holding `canvas`, over
    // that canvas's cells. The grid lives in the page, around the canvas, so
    // it slides away with the page on a flip. finger: what the dots are
    // brightest by, in the canvas's pixels.
    fun show(canvas: ViewGroup, scene: DragScene, finger: PointF) {
        val page = canvas.parent as? ViewGroup ?: return hide(animate = true)
        if (page !== this.page) hide(animate = true)
        this.page = page
        val state = currentState()
        val prefs = state.prefs
        // The grid views fill the page, so page coordinates are theirs.
        val layout = GridLayout(
            canvas.left.toFloat(), canvas.top.toFloat(),
            canvas.width / prefs.gridCols.toFloat(), canvas.height / prefs.gridRows.toFloat(),
            prefs.gridCols, prefs.gridRows, page.resources.displayMetrics.density, screenAround(page)
        )
        val timing = DropFrameView.Timing(
            Animations.duration(prefs, SLIDE_MS), Animations.duration(prefs, FADE_MS),
            Animations.duration(prefs, GUIDE_MS), Animations.duration(prefs, PULSE_MS)
        )
        fill(state.model, Filled(canvas.getTag(R.id.tag_page) as? Int ?: 0, layout, scene))
        readInk(page, prefs)
        page.findViewById<DragDotsView>(R.id.dragDots)?.let {
            it.ink = ink
            it.clearLanding = scene.clearLanding
            it.aim(PointF(layout.left + finger.x, layout.top + finger.y), scene.landing)
            it.show(layout, scene.lines, timing.fadeMs)
        }
        page.findViewById<DropFrameView>(R.id.dropFrame)?.let {
            it.ink = ink
            it.show(layout, mark(canvas, page, layout, scene), hints(layout, scene), timing)
        }
    }

    fun hide(animate: Boolean) {
        val page = page ?: return
        this.page = null
        val fadeMs = if (animate) Animations.duration(currentState().prefs, FADE_MS) else 0L
        page.findViewById<DragGridView>(R.id.dragDots)?.dismiss(fadeMs)
        page.findViewById<DragGridView>(R.id.dropFrame)?.dismiss(fadeMs)
    }

    private fun readInk(page: View, prefs: LauncherPrefs) {
        val light = LabelShadow.lightWallpaper(page.context)
        if (inkFor?.let { it.first === prefs && it.second == light } == true) return
        inkFor = prefs to light
        ink = GridInk.on(page.context, prefs)
    }

    // What `others` was filled from: the finger moving changes none of it.
    private class Filled(val page: Int, val layout: GridLayout, scene: DragScene) {
        val leaveOut: Set<String> = setOfNotNull(scene.itemId)
        val moves = scene.moves
        var model: LauncherModel? = null

        fun sameAs(other: Filled): Boolean =
            page == other.page && layout == other.layout && leaveOut == other.leaveOut && moves == other.moves
    }

    private fun fill(model: LauncherModel, wanted: Filled) {
        if (filled?.let { it.model === model && it.sameAs(wanted) } == true) return
        val layout = wanted.layout
        others = WorkspaceGeometry.fitted(model, layout.cols, layout.rows).items
            .filter {
                it.container == ContainerType.WORKSPACE && it.page == wanted.page && it.id !in wanted.leaveOut
            }
            .map { item ->
                val rect = WorkspaceGeometry.itemRect(item, layout.cols, layout.rows)
                val move = wanted.moves.firstOrNull { it.itemId == item.id }
                box(layout, if (move == null) rect else WorkspaceGeometry.displaced(rect, move))
            }
        filled = wanted.also { it.model = model }
        hintsFor = null
    }

    private fun box(layout: GridLayout, rect: WorkspaceGeometry.CellRect) = AlignmentGuides.Box(
        layout.x(rect.left), layout.y(rect.top), layout.x(rect.right), layout.y(rect.bottom)
    )

    // What the item's landing is in line with, worked out once for each. The
    // even room is an axis's whose steps are finer than whole cells: on whole
    // ones the grid alone decides it.
    private fun hints(layout: GridLayout, scene: DragScene): LandingHints {
        val landing = scene.landing
        val wanted = Triple(landing, scene.steps, scene.guides)
        if (wanted != hintsFor) hints = if (landing == null) LandingHints() else hintsAt(layout, landing, scene)
        hintsFor = wanted
        return hints
    }

    private fun hintsAt(
        layout: GridLayout,
        landing: WorkspaceGeometry.CellRect,
        scene: DragScene
    ): LandingHints {
        val steps = scene.steps
        val item = box(layout, landing)
        val even = EvenRoom.TOLERANCE_DP * layout.density
        val across = steps.x > 1 && EvenRoom.even(layout.left, layout.right, item.left, item.right, even)
        val down = steps.y > 1 && EvenRoom.even(layout.top, layout.bottom, item.top, item.bottom, even)
        val page = AlignmentGuides.Page(
            AlignmentGuides.Box(layout.left, layout.top, layout.right, layout.bottom),
            AlignmentGuides.TOLERANCE_DP * layout.density, across, down
        )
        val guides = AlignmentGuides.of(item, others, page, scene.guides).map {
            when {
                !it.wholePage -> it
                it.vertical -> it.copy(from = layout.screen.top, to = layout.screen.bottom)
                else -> it.copy(from = layout.screen.left, to = layout.screen.right)
            }
        }
        return LandingHints(guides, across, down)
    }

    private fun mark(canvas: ViewGroup, page: ViewGroup, layout: GridLayout, scene: DragScene): DropFrameView.Mark? =
        when (val outcome = scene.outcome.takeIf { scene.frame != DragScene.Frame.OWN }) {
            null, DropOutcome.GoesBack -> null
            is DropOutcome.Place -> framed(layout, outcome.rect, DropFrameView.Look.LANDS, scene.filled)
            is DropOutcome.Elsewhere -> framed(layout, outcome.rect, DropFrameView.Look.LANDS, scene.filled)
            is DropOutcome.Refused -> framed(layout, outcome.rect, DropFrameView.Look.REFUSED, filled = true)
            is DropOutcome.Join -> ring(canvas, page, layout, outcome)
        }

    // A little inside the cells. No more than a quarter of it is
    // taken in, for a widget narrower than a cell.
    private fun framed(
        layout: GridLayout,
        rect: WorkspaceGeometry.CellRect,
        look: DropFrameView.Look,
        filled: Boolean
    ): DropFrameView.Mark {
        val insetX = min(layout.inset, (rect.right - rect.left) * layout.cellWidth * MOST_INSET)
        val insetY = min(layout.inset, (rect.bottom - rect.top) * layout.cellHeight * MOST_INSET)
        return DropFrameView.Mark(
            layout.x(rect.left) + insetX, layout.y(rect.top) + insetY,
            layout.x(rect.right) - insetX, layout.y(rect.bottom) - insetY,
            layout.radius, look, filled
        )
    }

    // Round the icon itself, which its label puts above the cell's middle.
    private fun ring(
        canvas: ViewGroup,
        page: ViewGroup,
        layout: GridLayout,
        join: DropOutcome.Join
    ): DropFrameView.Mark {
        val icon = canvas.children.firstOrNull { it.getTag(R.id.tag_item_id) == join.itemId }
            ?.findViewById<View>(R.id.icon)
        val radius: Float
        if (icon != null) {
            iconBounds.set(0, 0, icon.width, icon.height)
            page.offsetDescendantRectToMyCoords(icon, iconBounds)
            radius = min(icon.width, icon.height) * RING_PART / 2f
        } else {
            val (middleX, middleY) = (join.rect.left + join.rect.right) / 2f to (join.rect.top + join.rect.bottom) / 2f
            iconBounds.set(layout.x(middleX).toInt(), layout.y(middleY).toInt(), 0, 0)
            iconBounds.right = iconBounds.left
            iconBounds.bottom = iconBounds.top
            radius = min(layout.cellWidth, layout.cellHeight) / 2f
        }
        val (x, y) = iconBounds.exactCenterX() to iconBounds.exactCenterY()
        return DropFrameView.Mark(x - radius, y - radius, x + radius, y + radius, radius, DropFrameView.Look.JOINS)
    }

    private companion object {
        const val FADE_MS = 150L

        const val SLIDE_MS = 120L

        // A guide fading in, and the frame's one beat as the room is even.
        const val GUIDE_MS = 80L
        const val PULSE_MS = 120L

        // The most of a frame its insets take, each.
        const val MOST_INSET = 0.25f

        // A ring's width, of its icon's.
        const val RING_PART = 1.35f
    }
}

// Nebula: the screen in the page's pixels, the page standing where it was laid
// out: one still zooming or drifting back into place takes its grid along.
private fun screenAround(page: View): AlignmentGuides.Box {
    var (left, top) = 0f to 0f
    var view = page
    while (true) {
        val parent = view.parent as? View ?: break
        left -= view.left - parent.scrollX
        top -= view.top - parent.scrollY
        view = parent
    }
    return AlignmentGuides.Box(left, top, left + view.width, top + view.height)
}
