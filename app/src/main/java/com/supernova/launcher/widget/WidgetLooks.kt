package com.supernova.launcher.widget

import android.content.Context
import android.graphics.Color
import androidx.core.content.edit
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.WidgetRoom

// Nebula: any widget's own look, kept as a Blur panel's is (BlurPanels, by
// widget id): a background of tint and blurred wallpaper behind it, padding
// between that and the widget, a tint, a blur and a shadow on the widget's
// content, and a shadow under the background. A widget with none stored has
// none of it, and is drawn as it always was. Set on the widget's own page in
// Settings (ui/settings/WidgetStylePage).
object WidgetLooks {

    // The colours a look wears that doesn't pick its own (LookSource): the
    // theme's Widgets look as drawn now, or Material's widget tones of the
    // system's or the wallpaper's colours. Kept in shared prefs, for a Clock
    // redrawn with no launcher running to ask (an alarm, midnight).
    data class Followed(val surface: Int, val text: Int)

    private const val FILE = "nebula_widget_follow"
    private const val KEY_SURFACE = "surface"
    private const val KEY_TEXT = "text"

    private val followed = java.util.concurrent.ConcurrentHashMap<LookSource, Followed>()

    // The Widgets surface's border, which a look wearing its colours is
    // drawn with, and its padding, every widget's unless its look has its
    // own. Only the launcher draws them, so they are kept here alone.
    data class Shared(val outline: SurfaceBorder.Outline, val padding: WidgetRoom)

    @Volatile
    var shared = Shared(SurfaceBorder.Outline.NONE, WidgetRoom.NONE)
        private set

    // From WidgetTheme.sync, with each change of settings or wallpaper: the
    // looks that take their colours from elsewhere are drawn again when
    // those moved. The system's and the wallpaper's are worked out only
    // once a look has asked for them (followedOf).
    fun follow(context: Context, widgets: ResolvedSurface, padding: WidgetRoom) {
        val next = Shared(widgets.outline, padding)
        val reshaped = next != shared
        shared = next
        val moved = listOf(reshaped) + listOf(LookSource.THEME, LookSource.SYSTEM, LookSource.WALLPAPER).map { source ->
            when {
                source == LookSource.THEME -> keep(context, source, Followed(widgets.surface, widgets.text))
                followed.containsKey(source) -> keep(context, source, tones(context, source))
                else -> false
            }
        }
        if (moved.none { it }) return
        BlurPanels.redraw()
        ClockWidgetProvider.updateAll(context)
    }

    // Whether the source's colours changed; they are stored when they did.
    private fun keep(context: Context, source: LookSource, next: Followed): Boolean {
        val before = followed[source] ?: stored(context, source)
        followed[source] = next
        if (next != before) {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
                putInt(key(KEY_SURFACE, source), next.surface)
                putInt(key(KEY_TEXT, source), next.text)
            }
        }
        return next != before
    }

    // The theme's keys are the ones from before there were other sources.
    private fun key(name: String, source: LookSource): String =
        if (source == LookSource.THEME) name else "${source.name.lowercase()}_$name"

    private fun stored(context: Context, source: LookSource): Followed? {
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return store.takeIf { it.contains(key(KEY_SURFACE, source)) }
            ?.let { Followed(it.getInt(key(KEY_SURFACE, source), 0), it.getInt(key(KEY_TEXT, source), Color.WHITE)) }
    }

    // Material's widget plate and ink of the system's or the wallpaper's palette.
    private fun tones(context: Context, source: LookSource): Followed {
        val mode = if (source == LookSource.SYSTEM) PaletteSourceMode.SYSTEM else PaletteSourceMode.WALLPAPER
        val colors = MaterialSurfaces.widget(PaletteFactory.resolve(context, mode, ""), ThemedColors.isNight(context))
        return Followed(colors.panel, colors.ink)
    }

    private fun followedOf(context: Context, source: LookSource): Followed? = followed[source]
        ?: stored(context, source)?.also { followed[source] = it }
        ?: source.takeIf { it == LookSource.SYSTEM || it == LookSource.WALLPAPER }
            ?.let { tones(context, it).also { made -> keep(context, source, made) } }

    // The look as it is drawn: its own colours, or its source's (read now,
    // so a theme or wallpaper change carries).
    fun worn(context: Context, look: BlurPanelConfig): BlurPanelConfig =
        if (look.source == LookSource.OWN) look else worn(look, followedOf(context, look.source))

    // The background takes the source's surface, a Clock's text its text;
    // another widget's content tint stays its own (WidgetLooks.apply reads
    // it from the look as stored). Without the source known yet, its own.
    internal fun worn(look: BlurPanelConfig, theme: Followed?): BlurPanelConfig =
        if (look.source == LookSource.OWN || theme == null) {
            look
        } else {
            look.copy(
                color = HexColor.format(theme.surface), gradient = false,
                contentColor = HexColor.format(theme.text), contentGradient = null
            )
        }

    // The look on the host view, again: whenever it changes (BlurPanels
    // redraws the views it tracks) and when the view gets its widget.
    fun apply(host: SupernovaWidgetHostView) {
        val context = host.context
        val id = host.appWidgetId
        val panel = BlurPanels.isPanel(host.appWidgetInfo)
        BlurPanels.track(host, id)
        val look = if (panel || BlurPanels.has(context, id)) BlurPanels.of(context, id) else null
        val background = host.background
        when {
            look == null -> if (background is BlurPanelDrawable) host.background = null
            background is BlurPanelDrawable -> background.refresh()
            else -> host.background = BlurPanelDrawable(host, id)
        }
        val density = context.resources.displayMetrics.density
        // Its look's own padding on each side it set, else the Widgets surface's.
        pad(host, if (panel) WidgetRoom.NONE else shared.padding.over(look?.ownPadding()), density)
        // A Clock takes the content's colour as its text's (ClockDecor), on
        // a fresh update, which sets its own colours first (a look taken off
        // gives them back), and its shadow as its text's; anything else
        // wears them on its content as a whole.
        val clock = ClockDecor.isClock(context, host.appWidgetInfo)
        if (clock) ClockWidgetProvider.update(context, id)
        onContent(host, look, clock || panel, density)
        // A faded border leaves no edge to cast one from, as on a surface.
        val fades = look != null && WidgetBorder.outline(worn(context, look), shared.outline).fades
        host.backShadow = look?.takeIf { !panel && !fades && it.castsShadow() }?.backShadow
        host.lookCornerPx = look?.takeUnless { panel }?.let { it.cornerDp * density }
    }

    // The tint, blur and shadow on the content. ownText: a Clock's or a
    // panel's, whose text takes the colour and shadow (or has none).
    private fun onContent(host: SupernovaWidgetHostView, look: BlurPanelConfig?, ownText: Boolean, density: Float) {
        host.contentTint = look?.contentColor?.let(HexColor::parse)?.takeIf { Color.alpha(it) > 0 && !ownText }
        host.contentBlurPx = (look?.contentBlur ?: 0) * BlurPanelConfig.CONTENT_BLUR_MAX_DP * density /
            BlurPanelConfig.BLUR_MAX
        host.contentShadow = look?.contentShadow?.takeIf { it.shown && !ownText }
    }
}

private fun pad(host: SupernovaWidgetHostView, room: WidgetRoom, density: Float) {
    fun px(dp: Int) = (dp * density).toInt()
    host.setPadding(px(room.side), px(room.top), px(room.side), px(room.bottom))
}
