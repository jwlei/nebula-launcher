package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ViewSearchOverlayBinding
import com.jwlei.nebula.ui.backdrop.BackdropDrawable
import com.jwlei.nebula.ui.backdrop.CastShadow
import com.jwlei.nebula.ui.theme.ResolvedSurface
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceGradients
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceShadows
import kotlin.math.abs
import kotlin.math.ceil

// Nebula: the search window's field, dressed as the home search bar is
// (SearchBarView): its fill or glass, and its shadow, the system's lift
// under an opaque bar and a painted one under a see-through one. Apart from
// SearchWindowLook, which lays the window out and paints the rest of it.
internal object SearchFieldLook {
    private const val WIRE_DP = 2f
    private const val OPAQUE = 255
    private const val MAX_EDGE_DP = 16f

    // The card clips to its rounded edge, and the field's painted shadow
    // with it: the field keeps clear of the edge it is on by as far as the
    // shadow falls that way, within reason.
    fun clearShadow(ui: ViewSearchOverlayBinding) {
        val pill = ui.searchPill
        val shadow = (pill.background as? BackdropDrawable)?.shadow ?: return
        val up = ui.root.indexOfChild(pill) > 0
        val spread = shadow.reachPx - maxOf(abs(shadow.dxPx), abs(shadow.dyPx))
        val falls = spread + (if (up) shadow.dyPx else -shadow.dyPx).coerceAtLeast(0f)
        val room = ceil(falls).toInt().coerceAtMost(ui.root.dp(MAX_EDGE_DP).toInt())
        val params = pill.layoutParams as ViewGroup.MarginLayoutParams
        if (up) {
            params.bottomMargin = maxOf(params.bottomMargin, room)
        } else {
            params.topMargin = maxOf(params.topMargin, room)
        }
        pill.layoutParams = params
    }

    // As tall as the home bar, which it stands in for as the window opens.
    fun heightDp(context: Context, prefs: LauncherPrefs): Int =
        SearchBarHeight.of(context, SearchBarConfig.decode(prefs.search.searchBarConfig).desktop)

    fun size(ui: ViewSearchOverlayBinding, prefs: LauncherPrefs) {
        val height = ui.root.context.dp(heightDp(ui.root.context, prefs))
        val params = ui.searchPill.layoutParams
        if (params.height == height) return
        params.height = height
        ui.searchPill.layoutParams = params
    }

    // Its own opacity, unless the style sets one, as the home bar's is.
    private fun barAlpha(config: DesktopSearchBarConfig, bar: ResolvedSurface): Int =
        ((bar.styledAlpha ?: config.alpha).coerceIn(0f, 1f) * OPAQUE).toInt()

    // The home bar's built-in lift, as SearchBarView draws it: the system's
    // shadow, which an opaque bar casts. None on glass, which would show it
    // through (#324: the window took the bar's shape but not its shadow),
    // and a see-through bar's is painted instead (background).
    private fun lifted(prefs: LauncherPrefs, config: DesktopSearchBarConfig, bar: ResolvedSurface): Boolean =
        SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR)?.builtIn == true && config.pane == null &&
            barAlpha(config, bar) == OPAQUE

    fun elevation(view: View, prefs: LauncherPrefs, bar: ResolvedSurface): Float {
        val config = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return if (lifted(prefs, config, bar)) view.dp(SearchWindowLook.BAR_SHADOW_DP) else 0f
    }

    // The window's bar is the home bar opened up: the same glass or fill,
    // radius, opacity (barAlpha), outline and shadow.
    fun background(view: View, prefs: LauncherPrefs, bar: ResolvedSurface): Drawable {
        val config = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val radius = view.dp(SearchBarHeight.corner(config, SearchBarHeight.of(view.context, config)))
        val alpha = barAlpha(config, bar)
        config.pane?.let { glass -> return GlassPillDrawable(glass, radius).also { it.alpha = alpha } }
        // One that paints the home bar's shadow where it has one that the
        // system's lift isn't drawing.
        val density = view.resources.displayMetrics.density
        val painted = SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR)
            ?.takeUnless { config.wireframe || lifted(prefs, config, bar) }
            ?.let { SurfaceShadows.painted(it.look, density, it.direction) }
        return CastShadow.shape(SurfaceId.SEARCH_BAR, painted).apply {
            cornerRadius = radius
            if (config.wireframe) {
                setStroke((WIRE_DP * density).toInt(), ColorUtils.setAlphaComponent(bar.text, alpha))
            } else {
                SurfaceGradients.fill(this, SurfaceId.SEARCH_BAR, ColorUtils.setAlphaComponent(bar.surface, alpha))
                SurfaceBorder.apply(this, bar.outline, density)
            }
        }
    }
}
