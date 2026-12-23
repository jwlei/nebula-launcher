package com.supernova.launcher.widget

import android.content.Context
import android.graphics.Color
import androidx.core.content.edit
import com.supernova.launcher.ui.GlassPillDrawable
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
// none of it, and is drawn as it always was; a Folder widget is then drawn as
// its folder's card (FolderCard). Set on the widget's own page in Settings
// (ui/settings/WidgetStylePage).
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

    private fun stored(context: Context, source: LookSource): Followed? {
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return store.takeIf { it.contains(key(KEY_SURFACE, source)) }
            ?.let { Followed(it.getInt(key(KEY_SURFACE, source), 0), it.getInt(key(KEY_TEXT, source), Color.WHITE)) }
    }

    // Material's widget plate and ink of the system's or the wallpaper's palette.
    private fun tones(context: Context, source: LookSource): Followed {
        val mode = if (source == LookSource.SYSTEM) PaletteSourceMode.SYSTEM else PaletteSourceMode.WALLPAPER
        val colors = widgetColorsOf(context, mode)
        return Followed(colors.panel, colors.ink)
    }

    private fun followedOf(context: Context, source: LookSource): Followed? = followed[source]
        ?: stored(context, source)?.also { followed[source] = it }
        ?: source.takeIf { it == LookSource.SYSTEM || it == LookSource.WALLPAPER }
            ?.let { tones(context, it).also { made -> keep(context, source, made) } }

    // The look a widget has: the one stored, or without one a panel's or a
    // Folder widget's first look; null for any other, which has none.
    // provider: "package/class".
    fun lookOf(context: Context, id: Int, provider: String?): BlurPanelConfig? = when {
        BlurPanels.isPanel(provider) || BlurPanels.has(context, id) -> BlurPanels.of(context, id)
        FolderWidgetProvider.isFolder(provider) -> FolderCard.DEFAULT_LOOK
        else -> null
    }

    // Widget id's look as it is drawn: its own colours, or its source's (read
    // now, so a theme or wallpaper change carries), or all of its folder's
    // card but what it sets itself. Before that card is known, as stored.
    fun worn(context: Context, id: Int, look: BlurPanelConfig): BlurPanelConfig = when (look.source) {
        LookSource.OWN -> look
        LookSource.FOLDER -> FolderCards.of(id)?.wear(look) ?: look
        else -> worn(look, followedOf(context, look.source))
    }

    // The border widget id's look follows, for WidgetBorder: its folder
    // card's while it wears that, else the Widgets surface's.
    fun followedOutline(id: Int, look: BlurPanelConfig): SurfaceBorder.Outline =
        if (look.source == LookSource.FOLDER) {
            FolderCards.of(id)?.outline ?: SurfaceBorder.Outline.NONE
        } else {
            shared.outline
        }

    // The background takes the source's surface, a Clock's text its text;
    // another widget's content colour stays its own (WidgetLooks.apply and
    // LookInk read it from the look as stored). Without the source known
    // yet, its own.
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
        val content = contentOf(host)
        val panel = content == Content.NONE
        val card = FolderCards.of(id).takeIf { content == Content.FOLDER }
        BlurPanels.track(host, id)
        val provider = host.appWidgetInfo?.provider?.flattenToString()
        val look = lookOf(context, id, provider)
        val worn = look?.let { worn(context, id, it) }
        val density = context.resources.displayMetrics.density
        val glass = worn?.let { card?.pane(it, density) }
        ground(host, worn, glass)
        // Its look's own padding on each side it set, else the Widgets
        // surface's, or a Folder widget's card's, wherever its colours are from.
        val room = card?.padding ?: shared.padding
        pad(host, if (panel) WidgetRoom.NONE else room.over(look?.ownPadding()), density)
        // On a fresh update, which sets a Clock's own colours first (a look
        // taken off gives them back).
        if (content == Content.CLOCK) ClockWidgetProvider.update(context, id)
        if (content == Content.FOLDER) wearText(host, worn, card)
        if (content == Content.WORDS) LookInk.follow(context, id, provider, look)
        onContent(host, look, content, density)
        // A faded border leaves no edge to cast one from, as on a surface;
        // glass has no border.
        val fades = worn != null && glass == null && WidgetBorder.outline(worn, followedOutline(id, worn)).fades
        host.backShadow = look?.takeIf { !panel && !fades && it.castsShadow() }?.backShadow
        host.lookCornerPx = worn?.takeUnless { panel }?.let { it.cornerDp * density }
    }
}

// Material's widget colours of the system's or the wallpaper's palette, by
// day or by night as the context is.
internal fun widgetColorsOf(context: Context, mode: PaletteSourceMode): MaterialSurfaces.WidgetColors =
    MaterialSurfaces.widget(PaletteFactory.resolve(context, mode, ""), ThemedColors.isNight(context))

// What a widget shows on its background, by what of the look's goes on it as
// a whole: its content colour, as a tint, and its content shadow.
private enum class Content(val tinted: Boolean, val shadowed: Boolean) {
    WHOLE(true, true),

    // Its text takes the colour and the shadow itself (ClockDecor).
    CLOCK(false, false),

    // An open folder: its words take the colour (HostedContent), so its
    // icons keep theirs.
    FOLDER(false, true),

    // One of Nebula's others with words, which take the colour as it is
    // drawn (LookInk), so its pictures and its panel keep theirs.
    WORDS(false, true),

    // A Blur panel has none.
    NONE(false, false)
}

private fun contentOf(host: SupernovaWidgetHostView): Content {
    val info = host.appWidgetInfo
    return when {
        BlurPanels.isPanel(info) -> Content.NONE
        FolderWidgetProvider.isFolder(info) -> Content.FOLDER
        ClockDecor.isClock(host.context, info) -> Content.CLOCK
        LookText.of(info?.provider?.flattenToString(), host.context.packageName) == LookText.OWN -> Content.WORDS
        else -> Content.WHOLE
    }
}

// An open folder's words in the look's text colour as worn, else its card's.
private fun wearText(host: SupernovaWidgetHostView, worn: BlurPanelConfig?, card: FolderCard?) {
    val text = worn?.contentColor?.let(HexColor::parse) ?: card?.text ?: return
    host.hosted?.wear(text)
}

// The theme's keys are the ones from before there were other sources.
private fun key(name: String, source: LookSource): String =
    if (source == LookSource.THEME) name else "${source.name.lowercase()}_$name"

// The look's background: a folder card's glass, else its colour and blur;
// none without a look.
private fun ground(host: SupernovaWidgetHostView, look: BlurPanelConfig?, glass: GlassPillDrawable?) {
    val background = host.background
    when {
        look == null -> if (background is BlurPanelDrawable || background is GlassPillDrawable) host.background = null
        glass != null -> host.background = glass
        background is BlurPanelDrawable -> background.refresh()
        else -> host.background = BlurPanelDrawable(host, host.appWidgetId)
    }
}

// The tint, blur and shadow on the content, as far as it takes them as a whole.
private fun onContent(host: SupernovaWidgetHostView, look: BlurPanelConfig?, content: Content, density: Float) {
    host.contentTint = look?.contentColor?.let(HexColor::parse)?.takeIf { Color.alpha(it) > 0 && content.tinted }
    host.contentBlurPx = (look?.contentBlur ?: 0) * BlurPanelConfig.CONTENT_BLUR_MAX_DP * density /
        BlurPanelConfig.BLUR_MAX
    host.contentShadow = look?.contentShadow?.takeIf { it.shown && content.shadowed }
}

private fun pad(host: SupernovaWidgetHostView, room: WidgetRoom, density: Float) {
    fun px(dp: Int) = (dp * density).toInt()
    host.setPadding(px(room.side), px(room.top), px(room.side), px(room.bottom))
}
