package com.supernova.launcher.widget

import android.content.Context
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: one Clock widget's look, set from its hold menu (ui/ClockSection).
// The layout, size and opacity go in the widget's own views, so they show in
// any launcher; the font, spacing, gradient and shadow are put on by Nebula's
// host view (ClockDecor), which a widget's views can't ask for.
@Serializable
data class ClockStyle(
    val date: DatePlace = DatePlace.BELOW,
    // How the date reads, in the phone's language.
    val dateStyle: DateStyle = DateStyle.FULL,
    val align: Align = Align.CENTER,
    val showAlarm: Boolean = true,
    val font: Font = Font.REGULAR,
    // Digits drawn closer together, as a lock screen's clock is.
    val tight: Boolean = false,
    // The time in a gradient, from its colour to the wallpaper's.
    val gradient: Boolean = false,
    val opacity: Int = MAX_OPACITY,
    val shadow: Boolean = true,
    // Of the size that fits the widget's box.
    val size: Int = FIT_SIZE
) {
    enum class DatePlace { BELOW, ABOVE, HIDDEN }

    // What the date shows, as a skeleton: the fields, which the language
    // puts in its own order and spelling (DateFormat.getBestDateTimePattern),
    // so "Wednesday, December 16" reads "onsdag 16. desember" in Norwegian.
    enum class DateStyle(val skeleton: String) {
        FULL("EEEEMMMMd"),
        SHORT("EEEMMMd"),
        DAY_MONTH("MMMMd"),
        WEEKDAY("EEEE"),
        NUMERIC("EEEdM"),
        WITH_YEAR("EEEEMMMMdy")
    }

    enum class Align { START, CENTER, END }

    // System families every phone has, so nothing is downloaded or bundled.
    enum class Font(val family: String) {
        REGULAR("sans-serif"),
        LIGHT("sans-serif-light"),
        THIN("sans-serif-thin"),
        MEDIUM("sans-serif-medium"),
        BLACK("sans-serif-black"),
        CONDENSED("sans-serif-condensed"),
        SERIF("serif"),
        MONO("monospace")
    }

    // Out-of-range numbers (a stored style from elsewhere) back in range.
    fun bounded(): ClockStyle = copy(
        opacity = opacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
        size = size.coerceIn(MIN_SIZE, MAX_SIZE)
    )

    companion object {
        const val MIN_OPACITY = 20
        const val MAX_OPACITY = 100
        const val MIN_SIZE = 50
        const val MAX_SIZE = 200
        const val FIT_SIZE = 100
        const val STEP = 5
    }
}

// Each Clock widget's style, by its widget id, in the launcher's own
// preferences: the widget is drawn again (an alarm, midnight) with no
// launcher to ask.
object ClockStyles {

    private const val FILE = "nebula_clock_styles"
    private val json = Json { ignoreUnknownKeys = true }

    fun of(context: Context, widgetId: Int): ClockStyle =
        decode(store(context).getString(widgetId.toString(), null))

    fun save(context: Context, widgetId: Int, style: ClockStyle) =
        store(context).edit { putString(widgetId.toString(), encode(style)) }

    fun remove(context: Context, widgetIds: IntArray) =
        store(context).edit { widgetIds.forEach { remove(it.toString()) } }

    // Every style kept, by widget id: what a backup carries (KeptLooks). A
    // Clock never styled has none.
    fun stored(context: Context): Map<Int, ClockStyle> =
        store(context).all.mapNotNull { (key, value) ->
            val id = key.toIntOrNull() ?: return@mapNotNull null
            (value as? String)?.let { id to decode(it) }
        }.toMap()

    internal fun encode(style: ClockStyle): String = json.encodeToString(ClockStyle.serializer(), style)

    // The default for none, and for anything that can't be read.
    internal fun decode(raw: String?): ClockStyle =
        raw?.let { runCatching { json.decodeFromString(ClockStyle.serializer(), it) }.getOrNull() }?.bounded()
            ?: ClockStyle()

    private fun store(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
