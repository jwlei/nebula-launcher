package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.widget.WidgetShadow
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.hypot

// Nebula: a surface's own shadow (StyleConfig.shadows), set on its page
// whether it has a style of its own or follows one, as its own border is
// (OwnBorder). Each part left null is the surface's default: off, but for the
// long-press menu and the home search bar (its old Shadow switch), which
// keep the lift they had; the colour "#AARRGGBB", its alpha how dark; the
// strength 1 to 100; the direction a ShadowDirection's name, the way it
// falls. Its on/off, strength and direction are the surface's, as its room
// is; its colour is a colour, which Reset all colors and a preset take back.
@Serializable
data class SurfaceShadow(
    val on: Boolean? = null,
    val color: String? = null,
    val strength: Int? = null,
    val direction: String? = null
) {
    fun isEmpty(): Boolean = this == NONE

    companion object {
        val NONE = SurfaceShadow()
    }
}

// Nebula: the parts of a shadow, one row each on a surface's page. A row's
// reset takes its part back to the snapshot's (copied): none there is the
// surface's default again.
enum class ShadowPart {
    ON, COLOR, STRENGTH, DIRECTION;

    fun of(shadow: SurfaceShadow?): Any? = when (this) {
        ON -> shadow?.on
        COLOR -> shadow?.color
        STRENGTH -> shadow?.strength
        DIRECTION -> shadow?.direction
    }

    fun copied(into: SurfaceShadow, from: SurfaceShadow?): SurfaceShadow = when (this) {
        ON -> into.copy(on = from?.on)
        COLOR -> into.copy(color = from?.color)
        STRENGTH -> into.copy(strength = from?.strength)
        DIRECTION -> into.copy(direction = from?.direction)
    }
}

// Nebula: the way a surface's shadow falls from it, as if lit from the
// other side: down by default, as a lift's does, to any side or corner, or
// none of them, the same all round. x and y: the way on the screen, each
// -1, 0 or 1. Its row shows them as they point, three by three (COMPASS).
enum class ShadowDirection(val x: Int, val y: Int) {
    DOWN(0, 1),
    DOWN_RIGHT(1, 1),
    RIGHT(1, 0),
    UP_RIGHT(1, -1),
    UP(0, -1),
    UP_LEFT(-1, -1),
    LEFT(-1, 0),
    DOWN_LEFT(-1, 1),
    AROUND(0, 0);

    // How far across and down it lies, this far off the shape: the same
    // distance to a corner as to a side, and nowhere all round.
    fun across(distance: Float): Float = distance * x / far

    fun down(distance: Float): Float = distance * y / far

    private val far: Float get() = hypot(x.toFloat(), y.toFloat()).coerceAtLeast(1f)

    companion object {
        private const val SIDE = 3

        // As they point, in reading order: up and left first, all around
        // in the middle, down and right last.
        val COMPASS: List<ShadowDirection> = entries.sortedBy { (it.y + 1) * SIDE + it.x + 1 }

        // A name stored by a later build, or none: down.
        fun of(name: String?): ShadowDirection = entries.firstOrNull { it.name == name } ?: DOWN
    }
}

// Nebula: what a surface casts: its colour and strength, as a widget look's
// background shadow has them (WidgetShadow), and whether it is still the one
// built in, nothing of it set: drawn as before, the menu's and the home
// bar's lift (elevation). Else it is painted round the surface's shape
// (SurfaceShadows.painted).
data class ShadowCast(
    val look: WidgetShadow,
    val builtIn: Boolean = false,
    val direction: ShadowDirection = ShadowDirection.DOWN
)

// The surface's own shadow, as set; null for none set.
fun StyleConfig.shadowOf(id: SurfaceId): SurfaceShadow? = shadows[id]

fun StyleConfig.withShadow(id: SurfaceId, shadow: SurfaceShadow): StyleConfig =
    copy(shadows = if (shadow.isEmpty()) shadows - id else shadows + (id to shadow))

// The shadow a surface casts, or null for none. Each part is its own once
// set, else that of the surface it is drawn as (Same look as, shownAs), else
// its default. builtIn: whether a surface has a shadow out of the box.
fun StyleConfig.castOf(id: SurfaceId, builtIn: (SurfaceId) -> Boolean): ShadowCast? {
    val chain = generateSequence(id) { shownAs(it) }.take(SurfaceId.entries.size).toList()
    val set = chain.mapNotNull(shadows::get)
    val last = chain.last()
    if (!(set.firstNotNullOfOrNull { it.on } ?: builtIn(last))) return null
    val color = set.firstNotNullOfOrNull { it.color } ?: WidgetShadow.DEFAULT_COLOR
    val strength = set.firstNotNullOfOrNull { it.strength } ?: SurfaceShadows.defaultStrength(last)
    return ShadowCast(
        WidgetShadow(color, strength.coerceIn(1, WidgetShadow.MAX)),
        builtIn = set.isEmpty() && chain.size == 1,
        direction = ShadowDirection.of(set.firstNotNullOfOrNull { it.direction })
    )
}

// The shadow switch on a surface's page: on or off is stored only where it
// differs from the surface's default, so on where it has one built in is
// that one again.
fun StyleConfig.shadowSwitched(id: SurfaceId, on: Boolean, builtIn: (SurfaceId) -> Boolean): SurfaceShadow {
    val shadow = shadowOf(id) ?: SurfaceShadow.NONE
    val unset = withShadow(id, shadow.copy(on = null)).castOf(id, builtIn) != null
    return shadow.copy(on = on.takeIf { it != unset })
}

// The way picked on a surface's page: stored only where it differs from the
// one the surface has unset, so picking that one again changes nothing.
fun StyleConfig.directed(id: SurfaceId, shadow: SurfaceShadow, way: ShadowDirection): SurfaceShadow {
    val unset = withShadow(id, shadow.copy(direction = null)).castOf(id) { true }?.direction
    return shadow.copy(direction = way.name.takeIf { way != unset })
}

// The shadows with no colour picked (ColorReset): on and strength stay.
fun Map<SurfaceId, SurfaceShadow>.withoutShadowColors(): Map<SurfaceId, SurfaceShadow> =
    mapValues { (_, shadow) -> shadow.copy(color = null) }.filterValues { !it.isEmpty() }

// Nebula: which surfaces cast a shadow of their own (SurfaceShadow), what
// each has out of the box, and how a strength is painted.
object SurfaceShadows {

    // The surfaces that draw one: the rows are on their pages
    // (SurfaceTemplate.shadow) and nowhere else.
    val SURFACES = setOf(
        SurfaceId.DOCK, SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.DRAWER_DOCK, SurfaceId.POPUP
    )

    // The strength unset: as large as the lift it had, the home bar's 4dp
    // and the menu's 8dp (WidgetShadow.liftPx), and the menu's for the others.
    fun defaultStrength(id: SurfaceId): Int = if (id == SurfaceId.SEARCH_BAR) BAR_STRENGTH else MENU_STRENGTH

    // Whether it has one out of the box: the menu always, the home bar while
    // its old Shadow switch (DesktopSearchBarConfig.shadow) is on.
    fun builtIn(prefs: LauncherPrefs, id: SurfaceId): Boolean = when (id) {
        SurfaceId.POPUP -> true
        SurfaceId.SEARCH_BAR -> SearchBarConfig.decode(prefs.searchBarConfig).desktop.shadow
        else -> false
    }

    fun of(prefs: LauncherPrefs, id: SurfaceId): ShadowCast? =
        StyleConfig.decode(prefs.styleConfig).castOf(id) { builtIn(prefs, it) }

    // A shadow as painted, in px: its colour, how far it blurs and how far
    // it lies from under the shape, across and down (ShadowDirection).
    data class Painted(val color: Int, val blurPx: Float, val dxPx: Float, val dyPx: Float) {
        // How far past the shape it can show, on the side it reaches
        // furthest: a blur's tail runs well past its radius (BLUR_TAIL).
        val reachPx: Float get() = blurPx * BLUR_TAIL + maxOf(abs(dxPx), abs(dyPx))
    }

    // Stronger is larger and darker: the blur is the widget's lift (16dp at
    // full), which spreads the shade thinner, so its alpha grows with it from
    // half the colour's at the least to all of it at full.
    // It lies DROP_OF_BLUR of its blur off the shape, the same distance to a
    // corner as to a side.
    fun painted(
        look: WidgetShadow,
        density: Float,
        direction: ShadowDirection = ShadowDirection.DOWN
    ): Painted {
        val strength = look.bounded().strength
        val share = DARK_LEAST + (1f - DARK_LEAST) * strength / WidgetShadow.MAX
        val color = look.argb()
        val alpha = ((color ushr ALPHA_SHIFT) * share).toInt().coerceIn(0, OPAQUE)
        val blur = look.liftPx(density)
        val far = hypot(direction.x.toFloat(), direction.y.toFloat()).coerceAtLeast(1f)
        val off = blur * DROP_OF_BLUR / far
        return Painted((alpha shl ALPHA_SHIFT) or (color and RGB), blur, off * direction.x, off * direction.y)
    }

    // What a surface paints: none while it casts none or its built-in lift
    // stands in.
    fun painted(cast: ShadowCast?, density: Float): Painted? =
        cast?.takeUnless { it.builtIn }?.let { painted(it.look, density, it.direction) }

    private const val BAR_STRENGTH = 25
    private const val MENU_STRENGTH = 50
    private const val DARK_LEAST = 0.5f
    private const val DROP_OF_BLUR = 0.35f
    // A blur mask's sigma is about 0.58 of its radius, and it shows to three of them.
    private const val BLUR_TAIL = 1.75f
    private const val ALPHA_SHIFT = 24
    private const val OPAQUE = 0xFF
    private const val RGB = 0x00FFFFFF
}
