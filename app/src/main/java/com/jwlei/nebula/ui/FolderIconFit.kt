package com.jwlei.nebula.ui

import com.jwlei.nebula.data.CustomShapeSpec
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Nebula: an arrangement whose apps would cross the plate's edge at 100 is
// drawn a little smaller about the icon's middle, just enough for them to fit
// (#13): a round plate cut the corner apps of 3 x 3. Worked out from where the
// apps stand and the outlines of the plate and of the icons, for any shape.
object FolderIconFit {

    // A shape's outline as corners, x and y in turn, from its middle, for a
    // shape one wide. Curves come as short lines.
    class Outline(val points: FloatArray) {

        // The circles about the middle that just hold it and just fit in it.
        internal val outer: Float = points.indices.step(2).maxOf { hypot(points[it], points[it + 1]) }
        internal val inner: Float = points.indices.step(2).minOf { index ->
            val next = (index + 2) % points.size
            val side = hypot(points[next] - points[index], points[next + 1] - points[index + 1])
            if (side < TINY) outer
            else abs(points[index] * points[next + 1] - points[index + 1] * points[next]) / side
        }

        // How many times farther from the middle a point can be and still
        // lie in the shape: under 1 for one outside.
        fun roomFor(x: Float, y: Float): Float {
            var least = Float.MAX_VALUE
            for (index in points.indices step 2) {
                val next = (index + 2) % points.size
                least = minOf(least, crossing(x, y, index, next))
            }
            return least
        }

        // Where the line from the middle through (x, y) meets this side of it.
        private fun crossing(x: Float, y: Float, from: Int, to: Int): Float {
            val sideX = points[to] - points[from]
            val sideY = points[to + 1] - points[from + 1]
            val across = x * sideY - y * sideX
            if (abs(across) < TINY) return Float.MAX_VALUE
            val along = (y * points[from] - x * points[from + 1]) / across
            val atX = points[from] + along * sideX
            val atY = points[from + 1] + along * sideY
            val farther = (atX * x + atY * y) / (x * x + y * y)
            return if (along in -TINY..1f + TINY && farther > 0f) farther else Float.MAX_VALUE
        }
    }

    // What to scale the arrangement by: 1 where the apps lie in the plate.
    // The same for any number of apps, so a folder's icon doesn't resize them
    // as it fills; one alone has a place of its own.
    fun of(style: FolderPreviewStyle, prioritizeFirst: Boolean, count: Int, plate: Outline, icon: Outline): Float {
        if (FolderAppSize.plateless(style, prioritizeFirst)) return 1f
        // Auto grid is 2 x 2 or 3 x 3, each with a fit of its own.
        val drawn = FolderPreviewPick.drawnAs(style, count)
        val counts = if (count <= 1) 1..1 else 2..FolderPreviewPick.limit(drawn, prioritizeFirst)
        val places = counts.flatMapTo(HashSet()) { FolderIconApps.of(drawn, prioritizeFirst, it) }
        val fit = places.minOf { roomFor(it, plate, icon) }
        return if (fit >= 1f - SLACK) 1f else fit
    }

    // For a full folder as prefs draw it, with its own look: what the note
    // under App size goes by.
    fun of(prefs: LauncherPrefs, own: FolderLook? = null): Float {
        if (!FolderPlate.shown(prefs, own)) return 1f
        val icon = FolderLooks.iconPrefs(prefs, own)
        val custom = CustomShapeSpec.decode(prefs.icons.iconShapeCustom)
        return of(
            icon.folders.folderPreviewStyle, icon.folders.folderPrioritizeFirst,
            FolderPreviewPick.limit(icon.folders.folderPreviewStyle, icon.folders.folderPrioritizeFirst),
            IconOutlines.of(FolderIconDrawable.plateShape(prefs.folders.folderIconShape, prefs), custom),
            IconOutlines.of(prefs.icons.iconShape, custom)
        )
    }

    private fun roomFor(app: FolderIconApps.App, plate: Outline, icon: Outline): Float {
        // Well inside, as most are.
        if (hypot(app.x, app.y) + icon.outer * app.side <= plate.inner) return 1f
        val cos = cos(app.turn).toFloat()
        val sin = sin(app.turn).toFloat()
        var least = Float.MAX_VALUE
        for (index in icon.points.indices step 2) {
            val x = icon.points[index] * app.side
            val y = icon.points[index + 1] * app.side
            least = minOf(least, plate.roomFor(app.x + x * cos - y * sin, app.y + x * sin + y * cos))
        }
        return least
    }

    // Under half a pixel of a usual icon: an app that touches the edge fits.
    private const val SLACK = 0.004f
    private const val TINY = 1e-6f
}
