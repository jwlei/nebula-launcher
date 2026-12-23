package com.supernova.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.View
import androidx.core.content.edit
import com.supernova.launcher.data.OwnRoom
import com.supernova.launcher.ui.theme.HexColor
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Collections
import java.util.WeakHashMap

// Nebula: one Blur panel's look, and since every widget can have a look of
// its own (WidgetLooks), any widget's. color: the background's tint,
// "#AARRGGBB" over the blur, or with gradient, its alpha on the wallpaper
// gradient (WallpaperGradient); blur: 0-100 as the surfaces' Background blur;
// the corners and the margins inside its cells, in dp. Resizing the widget
// scales it. For any widget, also: padding between the background and the
// widget's content, and a tint (its alpha the strength) and a blur on the
// content itself.
@Serializable
data class BlurPanelConfig(
    val color: String = DEFAULT_COLOR,
    val blur: Int = DEFAULT_BLUR,
    val cornerDp: Int = DEFAULT_CORNER_DP,
    val marginXDp: Int = 0,
    val marginYDp: Int = 0,
    val paddingDp: Int = 0,
    val contentColor: String? = null,
    val contentBlur: Int = 0,
    val gradient: Boolean = false,
    // Which of the wallpaper gradients, and how bright (GradientPick).
    val gradientIndex: Int = 0,
    val gradientLight: Int = com.supernova.launcher.ui.theme.WallpaperGradient.LIGHT_DEFAULT,
    val gradientFlip: Boolean = false,
    val gradientAngle: Int = com.supernova.launcher.ui.theme.GradientDirection.DEFAULT,
    // A Clock's text as a wallpaper gradient, over contentColor; a Clock
    // takes contentColor as its text's colour (solid: its opacity is the
    // Clock style's, ClockDecor). What it goes on elsewhere: LookText.
    val contentGradient: com.supernova.launcher.ui.theme.GradientPick? = null,
    // Nebula: a shadow under the content (a Clock's text, else the whole
    // content from Android 12) and one under the background.
    val contentShadow: WidgetShadow = WidgetShadow(),
    val backShadow: WidgetShadow = WidgetShadow(),
    // The background, and a Clock's text, in the theme's colours as they are
    // when drawn (WidgetLooks.worn), not in color and contentColor.
    val followStyle: Boolean = false,
    // Nebula: where those colours come from (LookSource), by name; null is
    // a look from before the choice: the theme's with followStyle, else its own.
    val colorsFrom: String? = null,
    // Nebula: its own padding, each side apart (OwnRoom); a side unset is
    // the Widgets surface's. paddingDp is the one amount from before, every
    // side's while this is unset (ownPadding).
    val padding: OwnRoom? = null,
    // Nebula: its own border (WidgetBorder), each part null for the Widgets
    // look's while it wears that, else none: a width in dp (0: none here), a
    // colour "#AARRGGBB", and a line or a fade (BorderType, by name).
    val borderWidth: Int? = null,
    val borderColor: String? = null,
    val borderType: String? = null,
    // Nebula: a Folder widget's corners and blur are its folder card's
    // (LookSource.FOLDER), not cornerDp and blur, until each is set here.
    val cornerFollows: Boolean = false,
    val blurFollows: Boolean = false
) {
    // Its padding of its own: the sides set, else the one amount from before.
    fun ownPadding(): OwnRoom? = padding ?: paddingDp.takeIf { it > 0 }?.let(OwnRoom::all)

    // With these sides its own; the amount from before goes with them.
    fun withPadding(room: OwnRoom?): BlurPanelConfig = copy(padding = room?.orNull(), paddingDp = 0)

    val source: LookSource
        get() = LookSource.of(colorsFrom) ?: if (followStyle) LookSource.THEME else LookSource.OWN

    // followStyle goes along, for a build from before the choice reading
    // this look (a backup restored there). The folder card's look comes
    // whole, its corners and blur too; from any other, they stay its own.
    fun from(source: LookSource): BlurPanelConfig = copy(
        colorsFrom = source.name, followStyle = source == LookSource.THEME,
        cornerFollows = source == LookSource.FOLDER, blurFollows = source == LookSource.FOLDER
    )

    // Whether there is a background for its shadow to fall from.
    fun castsShadow(): Boolean = backShadow.shown && hasBackground

    val hasBackground: Boolean get() = source != LookSource.OWN || showsBackground

    // Nebula: whether these colours and blur draw anything at all; a look
    // that takes its colours from elsewhere is asked as worn.
    val showsBackground: Boolean
        get() = blur > 0 || ((HexColor.parse(color) ?: 0) ushr ALPHA_SHIFT) > 0

    // Its background's gradient, if it is one.
    fun gradientPick(): com.supernova.launcher.ui.theme.GradientPick? =
        if (gradient) {
            com.supernova.launcher.ui.theme.GradientPick(gradientIndex, gradientLight, gradientFlip, gradientAngle)
        } else {
            null
        }

    // With that gradient for its background, at color's opacity; null for
    // none, the last one's index, light and direction kept.
    fun withGradient(pick: com.supernova.launcher.ui.theme.GradientPick?): BlurPanelConfig =
        if (pick == null) {
            copy(gradient = false)
        } else {
            copy(
                gradient = true, gradientIndex = pick.index, gradientLight = pick.light,
                gradientFlip = pick.flip, gradientAngle = pick.angle
            )
        }

    companion object {
        const val DEFAULT_COLOR = "#1FFFFFFF"
        const val DEFAULT_BLUR = 60
        const val DEFAULT_CORNER_DP = 24
        const val CORNER_MAX_DP = 64
        // A panel's blur is whole percents of the widest; the surfaces' are
        // tenths of a dp.
        const val BLUR_MAX = 100

        // blur as a surface's strength (tenths of a dp, BlurTenths).
        fun strength(blur: Int): Int =
            blur.coerceIn(0, BLUR_MAX) * com.supernova.launcher.data.Pref.BG_BLUR_MAX / BLUR_MAX
        const val MARGIN_MAX_DP = 48
        const val PADDING_MAX_DP = 48
        // The content's blur at 100, in dp.
        const val CONTENT_BLUR_MAX_DP = 16f

        // A widget's look before any is set: nothing behind it, nothing on it.
        fun plain(cornerDp: Int) = BlurPanelConfig(color = CLEAR, blur = 0, cornerDp = cornerDp)

        private const val CLEAR = "#00000000"
        private const val ALPHA_SHIFT = 24
    }

    // Brought inside the ranges (a look stored by an older build, an edit).
    fun bounded(): BlurPanelConfig = copy(
        blur = blur.coerceIn(0, BLUR_MAX),
        cornerDp = cornerDp.coerceIn(0, CORNER_MAX_DP),
        marginXDp = marginXDp.coerceIn(0, MARGIN_MAX_DP),
        marginYDp = marginYDp.coerceIn(0, MARGIN_MAX_DP),
        paddingDp = paddingDp.coerceIn(0, PADDING_MAX_DP),
        padding = padding?.bounded(0, PADDING_MAX_DP)?.orNull(),
        borderWidth = borderWidth?.coerceIn(0, com.supernova.launcher.ui.theme.SurfaceBorder.MAX_DP),
        contentBlur = contentBlur.coerceIn(0, BLUR_MAX),
        contentShadow = contentShadow.bounded(),
        backShadow = backShadow.bounded()
    )
}

// Nebula: the Blur panels' looks, by widget id, kept apart from the layout
// (the widget ids are the system's). A panel on screen draws through its
// BlurPanelDrawable, which is told here when its look changes.
object BlurPanels {

    // The provider's class, as the end of a placed widget's provider
    // (LauncherItem.widgetProvider is "package/class").
    const val PROVIDER_CLASS = "com.supernova.launcher.widget.BlurPanelProvider"

    private const val FILE = "nebula_blur_panels"
    private val json = Json { ignoreUnknownKeys = true }

    // Read from the thread Nebula's own widgets draw on too (LookInk).
    @Volatile
    private var cache: MutableMap<Int, BlurPanelConfig>? = null
    private val drawn: MutableMap<View, Int> = Collections.synchronizedMap(WeakHashMap())

    fun isPanel(info: AppWidgetProviderInfo?): Boolean = info?.provider?.className == PROVIDER_CLASS

    fun isPanel(provider: String?): Boolean = provider?.substringAfter('/') == PROVIDER_CLASS

    // The widgets the host has, once it has said (WidgetController's
    // start-up sweep); null before, when every look counts. A look left by a
    // widget that went before looks were taken with it (KeptLooks.forget)
    // is not one that blurs anything.
    var live: Set<Int>? = null

    // Whether any panel blurs, so the wallpaper's picture is wanted
    // (Backdrop.wanted). False until load. A blur that is a folder card's is
    // counted with the cards (FolderCards.anyBlur).
    val anyBlur: Boolean
        get() = cache?.any { (id, config) ->
            config.blur > 0 && !config.blurFollows && live?.contains(id) != false
        } == true

    // The looks as stored, read without the ones on screen being touched:
    // for a backup, which reads them off the main thread (KeptLooks).
    fun stored(context: Context): Map<Int, BlurPanelConfig> =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).all.mapNotNull { (key, value) ->
            val id = key.toIntOrNull() ?: return@mapNotNull null
            val config = runCatching { json.decodeFromString<BlurPanelConfig>(value as String) }.getOrNull()
            config?.let { id to it }
        }.toMap()

    @Synchronized
    fun load(context: Context) {
        if (cache != null) return
        cache = java.util.concurrent.ConcurrentHashMap(stored(context))
    }

    fun of(context: Context, id: Int): BlurPanelConfig {
        load(context)
        return cache?.get(id) ?: BlurPanelConfig()
    }

    fun has(context: Context, id: Int): Boolean {
        load(context)
        return cache?.containsKey(id) == true
    }

    // persist false: shown on the panel, not yet written (a drag going on).
    fun save(context: Context, id: Int, config: BlurPanelConfig, persist: Boolean = true) {
        load(context)
        val clean = config.bounded()
        cache?.set(id, clean)
        live = live?.plus(id)
        if (persist) {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
                putString(id.toString(), json.encodeToString(BlurPanelConfig.serializer(), clean))
            }
        }
        redraw(id)
    }

    // Also a widget's look taken off (Default): its views drop it.
    fun remove(context: Context, ids: IntArray) {
        load(context)
        ids.forEach { cache?.remove(it) }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            ids.forEach { remove(it.toString()) }
        }
        ids.forEach(::redraw)
    }

    // A panel's view, to redraw when its look changes.
    fun track(view: View, id: Int) {
        drawn[view] = id
    }

    // One widget's views, or with no id every one (the theme a look may
    // follow changed: WidgetLooks.follow).
    fun redraw(id: Int? = null) {
        val views = synchronized(drawn) { drawn.filterValues { id == null || it == id }.keys.toList() }
        views.forEach { view ->
            if (view is SupernovaWidgetHostView) {
                WidgetLooks.apply(view)
            } else {
                (view.background as? BlurPanelDrawable)?.refresh()
            }
            view.invalidate()
        }
    }
}
