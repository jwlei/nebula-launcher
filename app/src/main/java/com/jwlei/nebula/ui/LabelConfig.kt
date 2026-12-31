package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LastRead
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.runLogged
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Which surface a label is being drawn on. The global label prefs are every
// one's default, and each can override them per field. Nebula: DESKTOP too.
// Nebula: INDEX, a letter's apps in Search by index (IndexApps). SEARCH, the
// results of a search, which are the drawer's until Search has Custom labels
// (LabelConfig.place).
enum class LabelContext { DESKTOP, DOCK, DRAWER, FOLDER, INDEX, SEARCH }

// One context's overrides. Every null field inherits the default, so an
// all-null override renders exactly like before this pref existed.
@Serializable
data class LabelOverride(
    // Label size in sp (9..18); null inherits labelSize.
    val size: Int? = null,
    // LabelFont name; null inherits labelFont.
    val font: String? = null,
    val shadow: Boolean? = null,
    val singleLine: Boolean? = null,
    // Nebula: the shadow's own colour ("" the standard one) and strength;
    // null inherits labelShadowColor and labelShadowStrength.
    val shadowColor: String? = null,
    val shadowStrength: Int? = null,
    // Nebula: Even row spacing, where labels stand in rows (the drawer,
    // folders, Search by index, search); null inherits labelEvenRows.
    val evenRows: Boolean? = null,
    // Customize labels switched off: the values stay for the next time it
    // goes on, but the labels inherit the default meanwhile (#254).
    val off: Boolean = false
) {
    // No values kept, whether or not it is switched on.
    fun isEmpty(): Boolean = size == null && font == null && shadow == null && singleLine == null &&
        shadowColor == null && shadowStrength == null && evenRows == null

    // Whether it changes how labels draw.
    fun active(): Boolean = !off && !isEmpty()
}

// The whole per-context label document behind the labelConfig pref. ""
// decodes to all-inherit.
@Serializable
data class LabelConfig(
    val dock: LabelOverride = LabelOverride(),
    val drawer: LabelOverride = LabelOverride(),
    val folder: LabelOverride = LabelOverride(),
    val index: LabelOverride = LabelOverride(),
    // Nebula: the home screen's own.
    val home: LabelOverride = LabelOverride(),
    // Nebula: the results of a search.
    val search: LabelOverride = LabelOverride()
) {

    // The override labels draw with: an empty one while switched off.
    fun of(context: LabelContext): LabelOverride = stored(context).takeIf { it.active() } ?: EMPTY_OVERRIDE

    // Nebula: whose labels a place draws. The results of a search are the app
    // drawer's, until Search has Custom labels.
    fun place(context: LabelContext): LabelContext =
        if (context == LabelContext.SEARCH && !search.active()) LabelContext.DRAWER else context

    // What a place's labels have of their own; the rest is Icons and labels'.
    fun drawn(context: LabelContext): LabelOverride = of(place(context))

    // The override as kept, values and off flag both: for the settings rows.
    fun stored(context: LabelContext): LabelOverride = when (context) {
        LabelContext.DESKTOP -> home
        LabelContext.DOCK -> dock
        LabelContext.DRAWER -> drawer
        LabelContext.FOLDER -> folder
        LabelContext.INDEX -> index
        LabelContext.SEARCH -> search
    }

    fun with(context: LabelContext, override: LabelOverride): LabelConfig = when (context) {
        LabelContext.DESKTOP -> copy(home = override)
        LabelContext.DOCK -> copy(dock = override)
        LabelContext.DRAWER -> copy(drawer = override)
        LabelContext.FOLDER -> copy(folder = override)
        LabelContext.INDEX -> copy(index = override)
        LabelContext.SEARCH -> copy(search = override)
    }

    // Nebula: every place's shadow in the default colour and strength.
    fun withoutShadowLooks(): LabelConfig {
        fun LabelOverride.plain() = copy(shadowColor = null, shadowStrength = null)
        return LabelConfig(dock.plain(), drawer.plain(), folder.plain(), index.plain(), home.plain(), search.plain())
    }

    fun encode(): String =
        if (listOf(dock, drawer, folder, index, home, search).all(LabelOverride::isEmpty)) {
            ""
        } else {
            json.encodeToString(serializer(), this)
        }

    companion object {
        // Nebula: with the home screen on the default labels, for the preview
        // of the page that sets those.
        fun defaultsOnHome(prefs: LauncherPrefs): LauncherPrefs {
            val config = decode(prefs.labels.labelConfig)
            if (!config.home.active()) return prefs
            return prefs.withLabels { copy(labelConfig = config.copy(home = LabelOverride()).encode()) }
        }

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = false
        }

        val EMPTY = LabelConfig()
        private val EMPTY_OVERRIDE = LabelOverride()

        // Labels decode on every bind, so the last one read is kept. Nebula:
        // text and value as one (LastRead), as an edit in the store reads it
        // off the main thread and must not be handed another text's.
        private val last = LastRead(EMPTY) { raw ->
            runLogged("read label settings") { json.decodeFromString(serializer(), raw) }.getOrDefault(EMPTY)
        }

        fun decode(raw: String): LabelConfig = last.of(raw)
    }
}
