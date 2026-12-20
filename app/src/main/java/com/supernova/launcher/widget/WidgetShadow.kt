package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.ShadowDirection
import kotlinx.serialization.Serializable

// Nebula: one of a widget look's two shadows (BlurPanelConfig): under its
// content, or under its background. color: "#AARRGGBB", its alpha how dark;
// strength: 0-100, 0 for none. How large a strength is depends on which:
// the content's is a blur, the background's a lift (WidgetLooks).
// direction: a ShadowDirection's name, the way it falls, as a surface's
// shadow has it; none set is down.
@Serializable
data class WidgetShadow(val color: String = DEFAULT_COLOR, val strength: Int = 0, val direction: String? = null) {

    val shown: Boolean get() = strength > 0

    val way: ShadowDirection get() = ShadowDirection.of(direction)

    fun argb(): Int = HexColor.parse(color) ?: DEFAULT_ARGB

    fun bounded(): WidgetShadow = copy(strength = strength.coerceIn(0, MAX))

    // The content's shadow: its blur radius, and how far it drops, in px.
    fun radiusPx(density: Float): Float = strength * CONTENT_MAX_DP * density / MAX

    fun dropPx(density: Float): Float = radiusPx(density) * DROP_OF_RADIUS

    // The background's shadow: how high the panel is lifted, in px.
    fun liftPx(density: Float): Float = strength * BACK_MAX_DP * density / MAX

    companion object {
        const val DEFAULT_COLOR = "#99000000"
        const val MAX = 100
        const val CONTENT_MAX_DP = 8f
        const val BACK_MAX_DP = 16f
        private const val DROP_OF_RADIUS = 0.4f
        private const val DEFAULT_ARGB = 0x99000000.toInt()
    }
}
