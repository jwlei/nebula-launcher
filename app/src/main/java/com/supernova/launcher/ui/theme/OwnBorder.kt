package com.supernova.launcher.ui.theme

import kotlinx.serialization.Serializable

// Nebula: a surface's own border while it follows another style
// (StyleConfig.borders), set on its page without Custom style and drawn over
// the colours it follows. Each part left null is the followed style's; one
// set is the surface's, a width of 0 none whatever the followed one has, and
// a colour of "" the surface's text, faint. With Custom style on, the border is
// its own style's, and this is kept for when it follows again.
@Serializable
data class OwnBorder(
    val width: Int? = null,
    val color: String? = null,
    val sides: String? = null,
    val type: String? = null
) {
    fun isEmpty(): Boolean = this == NONE

    // The followed style with this border over it, by day and by night.
    fun over(style: SurfaceStyle): SurfaceStyle {
        val picked = color?.ifEmpty { null }
        return style.copy(
            borderWidth = width ?: style.borderWidth,
            borderColor = if (color == null) style.borderColor else picked,
            borderSides = sides ?: style.borderSides,
            borderType = type ?: style.borderType,
            night = style.night?.let { night -> if (color == null) night else night.copy(borderColor = picked) }
        )
    }

    companion object {
        val NONE = OwnBorder()
    }
}

// Nebula: the parts of a border, one row each on a surface's page. A row's
// reset takes its part back to the snapshot's (copied), none there being
// the followed border again.
enum class BorderPart {
    WIDTH, COLOR, SIDES, TYPE;

    fun of(border: OwnBorder?): Any? = when (this) {
        WIDTH -> border?.width
        COLOR -> border?.color
        SIDES -> border?.sides
        TYPE -> border?.type
    }

    fun copied(into: OwnBorder, from: OwnBorder?): OwnBorder = when (this) {
        WIDTH -> into.copy(width = from?.width)
        COLOR -> into.copy(color = from?.color)
        SIDES -> into.copy(sides = from?.sides)
        TYPE -> into.copy(type = from?.type)
    }
}

// The surface's own border while it follows, as set; null for none set.
fun StyleConfig.borderOf(id: SurfaceId): OwnBorder? = borders[id]

fun StyleConfig.withBorder(id: SurfaceId, border: OwnBorder): StyleConfig =
    copy(borders = if (border.isEmpty()) borders - id else borders + (id to border))

// The border colour a following surface's own border sets, or that of the
// surface it follows in turn: it stays over Material You's, which takes the
// rest of the colours (MaterialOverrides.worn). Null for none set.
fun StyleConfig.ownBorderColor(id: SurfaceId): String? =
    if (isOwn(id)) null else borders[id]?.color ?: id.follows?.let(::ownBorderColor)

// The border switch on a following surface's page: on is the followed
// border where that has one, else Thin; off is none here where the followed
// one has one, else nothing set.
fun StyleConfig.borderSwitched(id: SurfaceId, on: Boolean): OwnBorder {
    val border = borderOf(id) ?: OwnBorder.NONE
    val followed = (withBorder(id, border.copy(width = null)).effective(id).borderWidth ?: 0) > 0
    return border.copy(width = switchedBorderWidth(on, followed))
}

// The width a border switch stores, a surface's or a widget look's: none of
// its own where the followed border is on or off that way already.
internal fun switchedBorderWidth(on: Boolean, followed: Boolean): Int? = when {
    on == followed -> null
    on -> SurfaceBorder.THIN_DP
    else -> 0
}
