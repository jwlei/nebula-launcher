package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.BorderType
import com.supernova.launcher.ui.theme.SurfaceBorder

// Nebula: the line round a widget look's background, as a surface's own
// border over the one it follows (ui/theme/OwnBorder): a look wearing the
// Widgets look has that surface's border, and one wearing its folder's card
// that card's (WidgetLooks.followedOutline), each part it sets its own over
// it; any other look has only its own. A width of 0 is none, whatever the
// followed one has. Without a colour, the followed border's, else its
// text's (the content colour, or white), faint, as a surface's is. Its type
// (a line, or the background fading into the wallpaper) is its own, else
// the followed border's, else a line.
object WidgetBorder {

    fun outline(look: BlurPanelConfig, shared: SurfaceBorder.Outline): SurfaceBorder.Outline {
        val followed = if (look.source.bordered) shared else SurfaceBorder.Outline.NONE
        val width = (look.borderWidth ?: followed.widthDp).coerceIn(0, SurfaceBorder.MAX_DP)
        if (width == 0) return SurfaceBorder.Outline.NONE
        val color = look.borderColor?.let(HexColor::parse)
            ?: followed.color.takeIf { followed.widthDp > 0 }
            ?: faint(look.contentColor?.let(HexColor::parse) ?: WHITE)
        val type = look.borderType?.let(BorderType::of) ?: followed.type
        return followed.copy(widthDp = width, color = color, type = type)
    }

    // What the border switch reads for this look with no width of its own.
    fun followedWidth(look: BlurPanelConfig, shared: SurfaceBorder.Outline): Int =
        if (look.source.bordered) shared.widthDp else 0

    // The width the switch stores: none of its own where the followed one
    // already is on or off that way, else Thin or 0.
    fun switched(look: BlurPanelConfig, shared: SurfaceBorder.Outline, on: Boolean): BlurPanelConfig {
        val followed = followedWidth(look, shared) > 0
        val width = when {
            on == followed -> null
            on -> SurfaceBorder.THIN_DP
            else -> 0
        }
        return look.copy(borderWidth = width)
    }

    private fun faint(text: Int): Int = (SurfaceBorder.DEFAULT_ALPHA shl ALPHA_SHIFT) or (text and RGB)

    private const val WHITE = -1
    private const val ALPHA_SHIFT = 24
    private const val RGB = 0x00FFFFFF
}
