package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.LinearLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.data.IconRenderer
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.search.CustomSearchChip
import com.jwlei.nebula.search.SearchChip
import com.jwlei.nebula.search.SearchTarget
import com.jwlei.nebula.search.WebProvider
import com.jwlei.nebula.ui.settings.EnumLabels

// The "Search with" row both search surfaces show when a query matches nothing
// locally: the configured providers as brand marks. Shared so the app drawer
// and the global overlay answer an empty search identically.
object SearchMarks {

    fun label(context: Context, chip: SearchTarget): String = when (chip) {
        is SearchChip -> context.getString(EnumLabels.of(chip))
        is CustomSearchChip -> chip.name
    }

    // False with every provider unticked, or web search off: there is no
    // "Search with" to show.
    fun hasProviders(prefs: LauncherPrefs?): Boolean =
        prefs?.search?.searchWeb != false && SearchTarget.configured(prefs).isNotEmpty() &&
            chipsFor(prefs).isNotEmpty()

    // The web engine leads, so a web search stays reachable even when Google is
    // not one of the chips.
    fun chipsFor(prefs: LauncherPrefs?): List<SearchTarget> {
        val configured = SearchTarget.configured(prefs)
        val engine = when (prefs?.search?.searchWebProvider ?: WebProvider.GOOGLE) {
            WebProvider.GOOGLE -> SearchChip.GOOGLE
            else -> null
        }
        // Nebula: a provider whose app is private stays out with it.
        return (listOfNotNull(engine) + configured).distinct()
            .filterNot { PackageLock.hidesProvider(prefs, (it as? SearchChip)?.iconPackage) }
    }

    // Nebula: whether the web engine is among the marks: Google alone has one,
    // and not while its app is private. Without, a web search needs its row.
    fun marksEngine(prefs: LauncherPrefs?): Boolean =
        (prefs?.search?.searchWebProvider ?: WebProvider.GOOGLE) == WebProvider.GOOGLE &&
        SearchChip.GOOGLE in chipsFor(prefs)

    fun entries(
        context: Context,
        prefs: LauncherPrefs?,
        renderer: IconRenderer,
        accentColor: Int,
        onTap: (SearchTarget) -> Unit
    ): List<FrequentAppsRowView.Entry> = chipsFor(prefs).map { chip ->
        val label = label(context, chip)
        val installed = (chip as? SearchChip)?.let { markFor(context, it, renderer) }
        val icon = installed ?: MonogramDrawable(
            label.substring(0, label.offsetByCodePoints(0, 1)).uppercase(),
            (0x33 shl 24) or (accentColor and 0xFFFFFF),
            accentColor.takeIf { it != 0 } ?: context.getColor(R.color.textPrimary)
        )
        FrequentAppsRowView.Entry(label, icon) { onTap(chip) }
    }

    // Rendered marks, by chip and the renderer's look: the row rebinds on
    // every keystroke, and loading and rendering each provider's icon again
    // was most of a keystroke's main-thread time. A null value is a provider
    // that isn't installed. Cleared when apps change (forget).
    private val rendered = HashMap<String, Drawable.ConstantState?>()

    fun forget() = synchronized(rendered) { rendered.clear() }

    private fun markFor(
        context: Context,
        chip: SearchChip,
        renderer: IconRenderer
    ): Drawable? {
        val key = "${chip.name}|${renderer.iconSizePx}|${renderer.shadow}|${renderer.glass}|" +
            "${renderer.reshapeLegacy}|${renderer.normalizeSize}"
        val known = synchronized(rendered) { key in rendered }
        return if (known) {
            synchronized(rendered) { rendered[key] }?.newDrawable(context.resources)
        } else {
            renderInstalled(context, chip, renderer).also { mark ->
                // A mark that can't be copied is rendered again next time.
                val state = mark?.constantState
                if (mark == null || state != null) synchronized(rendered) { rendered[key] = state }
            }
        }
    }

    // Circles regardless of the icon-shape pref: these read as buttons in a
    // row of their own, not as launcher icons.
    private fun renderInstalled(context: Context, chip: SearchChip, renderer: IconRenderer): Drawable? =
        chip.iconPackage
            ?.let { pkg -> runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull() }
            ?.let { renderer.render(it, shape = IconShape.CIRCLE) }
}

// The same icon rows as before, wrapping instead of dropping providers beyond the first row.
internal class SearchMarksView(context: Context) : LinearLayout(context) {
    init {
        orientation = VERTICAL
    }

    fun bindProviders(entries: List<FrequentAppsRowView.Entry>, alignment: SearchGridAlignment? = null) {
        removeAllViews()
        entries.chunked(FrequentAppsRowView.MAX_ITEMS).forEach { row ->
            addView(FrequentAppsRowView(context).apply { bindProviders(row, alignment) })
        }
    }
}
