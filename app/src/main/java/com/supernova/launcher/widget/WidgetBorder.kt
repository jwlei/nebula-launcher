package com.supernova.launcher.widget

import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.BorderType
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.switchedBorderWidth

// Nebula: the line round a widget look's background. Each part of it is the
// look's own, else that of the border it follows (as ui/theme/OwnBorder): the
// Widgets surface's for a look wearing that, its folder's card's for one
// wearing that (WidgetLooks.followedOutline), none for any other. A width of
// 0 is none, whatever the followed one has. With no colour from either, its
// text's (the content colour, or white), faint, as a surface's is; with no
// type (a line, or the background fading into the wallpaper), a line.
object WidgetBorder {

    fun outline(look: BlurPanelConfig, shared: SurfaceBorder.Outline): SurfaceBorder.Outline {
        val followed = if (look.source.bordered) shared else SurfaceBorder.Outline.NONE
        val width = (look.borderWidth ?: followed.widthDp).coerceIn(0, SurfaceBorder.MAX_DP)
        if (width == 0) return SurfaceBorder.Outline.NONE
        val text = look.contentColor?.let(HexColor::parse) ?: WHITE
        val color = look.borderColor?.let(HexColor::parse)
            ?: followed.color.takeIf { followed.widthDp > 0 }
            ?: ColorUtils.setAlphaComponent(text, SurfaceBorder.DEFAULT_ALPHA)
        val type = look.borderType?.let(BorderType::of) ?: followed.type
        return followed.copy(widthDp = width, color = color, type = type)
    }

    // What the border switch reads for this look with no width of its own.
    fun followedWidth(look: BlurPanelConfig, shared: SurfaceBorder.Outline): Int =
        if (look.source.bordered) shared.widthDp else 0

    // The look as the border switch leaves it.
    fun switched(look: BlurPanelConfig, shared: SurfaceBorder.Outline, on: Boolean): BlurPanelConfig =
        look.copy(borderWidth = switchedBorderWidth(on, followedWidth(look, shared) > 0))

    private const val WHITE = -1
}
