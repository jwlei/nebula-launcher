package com.supernova.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.View
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Collections
import java.util.WeakHashMap

// Nebula: one Blur panel's look. color: its tint, "#AARRGGBB" over the
// blur; blur: 0-100 as the surfaces' Background blur; the corners and the
// margins inside its cells, in dp. Resizing the widget scales it.
@Serializable
data class BlurPanelConfig(
    val color: String = DEFAULT_COLOR,
    val blur: Int = DEFAULT_BLUR,
    val cornerDp: Int = DEFAULT_CORNER_DP,
    val marginXDp: Int = 0,
    val marginYDp: Int = 0
) {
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
    }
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

    private var cache: MutableMap<Int, BlurPanelConfig>? = null
    private val drawn: MutableMap<View, Int> = Collections.synchronizedMap(WeakHashMap())

    fun isPanel(info: AppWidgetProviderInfo?): Boolean = info?.provider?.className == PROVIDER_CLASS

    fun isPanel(provider: String?): Boolean = provider?.substringAfter('/') == PROVIDER_CLASS

    // Whether any panel blurs, so the wallpaper's picture is wanted
    // (Backdrop.wanted). False until load.
    val anyBlur: Boolean get() = cache?.values?.any { it.blur > 0 } == true

    fun load(context: Context) {
        if (cache != null) return
        val stored = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).all
        cache = stored.mapNotNull { (key, value) ->
            val id = key.toIntOrNull() ?: return@mapNotNull null
            val config = runCatching { json.decodeFromString<BlurPanelConfig>(value as String) }.getOrNull()
            config?.let { id to it }
        }.toMap(mutableMapOf())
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
        val clean = config.copy(
            blur = config.blur.coerceIn(0, BlurPanelConfig.BLUR_MAX),
            cornerDp = config.cornerDp.coerceIn(0, BlurPanelConfig.CORNER_MAX_DP),
            marginXDp = config.marginXDp.coerceIn(0, BlurPanelConfig.MARGIN_MAX_DP),
            marginYDp = config.marginYDp.coerceIn(0, BlurPanelConfig.MARGIN_MAX_DP)
        )
        cache?.set(id, clean)
        if (persist) {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
                putString(id.toString(), json.encodeToString(BlurPanelConfig.serializer(), clean))
            }
        }
        redraw(id)
    }

    fun remove(context: Context, ids: IntArray) {
        load(context)
        ids.forEach { cache?.remove(it) }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            ids.forEach { remove(it.toString()) }
        }
    }

    // A panel's view, to redraw when its look changes.
    fun track(view: View, id: Int) {
        drawn[view] = id
    }

    private fun redraw(id: Int) {
        val views = synchronized(drawn) { drawn.filterValues { it == id }.keys.toList() }
        views.forEach { view ->
            (view.background as? BlurPanelDrawable)?.refresh()
            view.invalidate()
        }
    }
}
