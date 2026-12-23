package com.supernova.launcher.widget.own

import android.content.Context
import androidx.core.content.edit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: what each of Nebula's own widgets (OwnWidget) is set to, in its
// page in Settings (ui/settings/OwnWidgetRows). Every one can stand on the widgets'
// panel or straight on the wallpaper.

@Serializable
data class MediaSettings(
    val panel: Boolean = true,
    val art: Art = Art.THUMBNAIL,
    // Previous and next, beside play.
    val skip: Boolean = true
) {
    enum class Art { THUMBNAIL, BACKGROUND, HIDDEN }
}

@Serializable
data class BatterySettings(
    val panel: Boolean = true,
    val style: Style = Style.RING,
    // "Charging, 40 min left" under the level.
    val detail: Boolean = true
) {
    enum class Style { RING, BAR, NUMBER }
}

@Serializable
data class GlanceSettings(
    val panel: Boolean = false,
    val align: Align = Align.START,
    val events: Boolean = true,
    val alarm: Boolean = true,
    val media: Boolean = true,
    val battery: Boolean = true
) {
    enum class Align { START, CENTER, END }
}

@Serializable
data class PhotoSettings(
    val shape: Shape = Shape.ROUNDED,
    val every: Every = Every.HOUR,
    val tap: Tap = Tap.NEXT,
    // How many times a tap moved it on (PhotoTurns).
    val skipped: Int = 0
) {
    enum class Shape { ROUNDED, SQUARE, CIRCLE }

    enum class Every(val ms: Long) {
        NEVER(0L),
        HALF_HOUR(HALF_HOUR_MS),
        HOUR(2 * HALF_HOUR_MS),
        DAY(DAY_MS)
    }

    enum class Tap { NEXT, CHOOSE, NOTHING }
}

private const val HALF_HOUR_MS = 1_800_000L
private const val DAY_MS = 86_400_000L

@Serializable
data class ScreenTimeSettings(
    val panel: Boolean = true,
    // The most used apps listed under the total, as many as fit.
    val apps: Int = DEFAULT_APPS
) {
    fun bounded() = copy(apps = apps.coerceIn(0, MAX_APPS))

    companion object {
        const val MAX_APPS = 5
        const val DEFAULT_APPS = 3
    }
}

// One kind of widget's settings, by widget id, as JSON in WidgetSettings: a
// widget is drawn again (a song, the charger) with no launcher to ask.
class SettingsOf<T>(private val serializer: KSerializer<T>, private val default: T, private val bounded: (T) -> T) {

    fun of(context: Context, widgetId: Int): T = decode(WidgetSettings.raw(context, widgetId))

    fun save(context: Context, widgetId: Int, value: T) = WidgetSettings.save(context, widgetId, encode(value))

    fun reset(context: Context, widgetId: Int) = save(context, widgetId, default)

    internal fun encode(value: T): String = json.encodeToString(serializer, value)

    // The default for none, and for anything that can't be read (a backup
    // from elsewhere, a widget id another kind had).
    internal fun decode(raw: String?): T =
        raw?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }?.let(bounded) ?: default

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

object OwnSettings {
    val media = SettingsOf(MediaSettings.serializer(), MediaSettings()) { it }
    val battery = SettingsOf(BatterySettings.serializer(), BatterySettings()) { it }
    val glance = SettingsOf(GlanceSettings.serializer(), GlanceSettings()) { it }
    val photo = SettingsOf(PhotoSettings.serializer(), PhotoSettings()) {
        it.copy(skipped = it.skipped.coerceAtLeast(0))
    }
    val screenTime = SettingsOf(ScreenTimeSettings.serializer(), ScreenTimeSettings(), ScreenTimeSettings::bounded)
}

// The store itself: one string per widget id. A backup carries each as it is
// (KeptLook.settings), since only the widget's kind can read it.
object WidgetSettings {

    private const val FILE = "nebula_widget_settings"

    fun raw(context: Context, widgetId: Int): String? = store(context).getString(widgetId.toString(), null)

    fun save(context: Context, widgetId: Int, raw: String) =
        store(context).edit { putString(widgetId.toString(), raw.take(RAW_MAX)) }

    fun remove(context: Context, widgetIds: IntArray) =
        store(context).edit { widgetIds.forEach { remove(it.toString()) } }

    fun stored(context: Context): Map<Int, String> =
        store(context).all.mapNotNull { (key, value) ->
            val id = key.toIntOrNull() ?: return@mapNotNull null
            (value as? String)?.let { id to it }
        }.toMap()

    // Far past any widget's settings (a Folder widget's own apps, by their
    // full names, are the longest): what a backup hands over is kept only
    // up to this.
    private const val RAW_MAX = 65_536

    private fun store(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
