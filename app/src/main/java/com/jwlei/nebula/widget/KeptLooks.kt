package com.jwlei.nebula.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.WidgetPlace
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.widget.own.OwnWidget
import com.jwlei.nebula.widget.own.OwnWidgets
import com.jwlei.nebula.widget.own.PhotoStore
import com.jwlei.nebula.widget.own.WidgetSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: what a backup keeps of one widget: its look (BlurPanels) and, for a
// Clock, its style (ClockStyles).
@Serializable
data class KeptLook(
    val look: BlurPanelConfig? = null,
    val clock: ClockStyle? = null,
    // One of Nebula's other widgets' settings, as stored (own/WidgetSettings).
    val settings: String? = null
)

// Nebula: a widget's look and a Clock's style are kept by widget id, which is
// the phone's: a backup read on another phone, or after the widget went, finds
// the widget under a new one. So a backup carries them by the widget's place in
// the layout (its item, and where it is in a stack), and they go back at once
// while it is still bound, else when it is bound again (adopt). Android's own
// restore brings the stores as they were and a map from the old ids to the new
// (moved). A widget that goes for good takes its look with it (forget).
object KeptLooks {

    internal const val WAITING = "nebula_waiting_looks"
    internal val json = Json { ignoreUnknownKeys = true }
    private val main by lazy { Handler(Looper.getMainLooper()) }

    fun key(itemId: String, index: Int): String = WidgetPlace.item(itemId, index)

    // Every look and style the layout's widgets have, for a backup. Off the
    // main thread: read from the stores, not from what the screen holds.
    fun collect(context: Context, items: List<LauncherItem>): Map<String, KeptLook> {
        val looks = BlurPanels.stored(context)
        val clocks = ClockStyles.stored(context)
        return collect(items, looks::get, clocks::get, WidgetSettings.stored(context)::get)
    }

    internal fun collect(
        items: List<LauncherItem>,
        look: (Int) -> BlurPanelConfig?,
        clock: (Int) -> ClockStyle?,
        settings: (Int) -> String? = { null }
    ): Map<String, KeptLook> = buildMap {
        items.forEach { item ->
            WidgetStacks.of(item).forEachIndexed { index, widget ->
                val id = widget.appWidgetId ?: return@forEachIndexed
                val kept = KeptLook(look(id), clock(id), settings(id))
                if (kept != KeptLook()) put(key(item.id, index), kept)
            }
        }
    }

    // A backup's looks, sorted by what its widgets came back as: bound, by
    // the id they have here; waiting to be bound again, by their place.
    internal class Sorted(val bound: Map<Int, KeptLook>, val waiting: Map<String, KeptLook>)

    internal fun sorted(items: List<LauncherItem>, kept: Map<String, KeptLook>): Sorted {
        val bound = mutableMapOf<Int, KeptLook>()
        val waiting = mutableMapOf<String, KeptLook>()
        items.forEach { item ->
            WidgetStacks.of(item).forEachIndexed { index, widget ->
                val look = kept[key(item.id, index)] ?: return@forEachIndexed
                val id = widget.appWidgetId
                if (id == null) waiting[key(item.id, index)] = look else bound[id] = look
            }
        }
        return Sorted(bound, waiting)
    }

    // A backup was read in (off the main thread): its looks go on the widgets
    // still bound, and wait for the others. Looks waiting from a backup read
    // before this one are dropped: their widgets are gone with its layout.
    fun restored(context: Context, items: List<LauncherItem>, kept: Map<String, KeptLook>) {
        PhotoStore.dropWaiting(context)
        val waitingStore = context.getSharedPreferences(WAITING, Context.MODE_PRIVATE)
        if (kept.isEmpty() && waitingStore.all.isEmpty()) return
        val sorted = sorted(items, kept)
        waitingStore.edit(commit = true) {
            clear()
            sorted.waiting.forEach { (key, look) -> putString(key, json.encodeToString(KeptLook.serializer(), look)) }
        }
        if (sorted.bound.isNotEmpty()) main.post { sorted.bound.forEach { (id, look) -> put(context, id, look) } }
    }

    // A restored widget was bound again, under a new id: the look it waited
    // with is its own from here on. place: where it waited (WidgetPlace).
    fun adopt(context: Context, place: String, widgetId: Int) {
        val store = context.getSharedPreferences(WAITING, Context.MODE_PRIVATE)
        val kept = store.getString(place, null)
            ?.let { runCatching { json.decodeFromString(KeptLook.serializer(), it) }.getOrNull() }
        store.edit { remove(place) }
        if (kept != null) put(context, widgetId, kept)
        if (PhotoStore.adopt(context, place, widgetId)) OwnWidget.PHOTO.redraw(context, widgetId)
    }

    private fun put(context: Context, widgetId: Int, kept: KeptLook) {
        kept.clock?.let { ClockStyles.save(context, widgetId, it) }
        kept.look?.let { BlurPanels.save(context, widgetId, it) }
        if (kept.clock != null) ClockWidgetProvider.update(context, widgetId)
        kept.settings?.let {
            WidgetSettings.save(context, widgetId, it)
            OwnWidgets.redrawAll(context)
        }
    }

    // Android's own restore (a new phone, a cloud backup): every id is new.
    fun moved(context: Context, oldToNew: Map<Int, Int>) {
        if (oldToNew.isEmpty()) return
        val looks = BlurPanels.stored(context)
        BlurPanels.remove(context, looks.keys.toIntArray())
        moved(looks, oldToNew).forEach { (id, look) -> BlurPanels.save(context, id, look) }
        val clocks = ClockStyles.stored(context)
        ClockStyles.remove(context, clocks.keys.toIntArray())
        moved(clocks, oldToNew).forEach { (id, style) -> ClockStyles.save(context, id, style) }
        ClockWidgetProvider.updateAll(context)
        val settings = WidgetSettings.stored(context)
        WidgetSettings.remove(context, settings.keys.toIntArray())
        moved(settings, oldToNew).forEach { (id, raw) -> WidgetSettings.save(context, id, raw) }
        OwnWidgets.redrawAll(context)
    }

    // All at once: a new id is often another widget's old one. An entry left
    // under an id that is now some other widget's belongs to a widget that
    // didn't come over, and goes.
    internal fun <T> moved(entries: Map<Int, T>, oldToNew: Map<Int, Int>): Map<Int, T> {
        val taken = oldToNew.values.toSet()
        val stayed = entries.filterKeys { it !in oldToNew && it !in taken }
        val moved = oldToNew.mapNotNull { (old, new) -> entries[old]?.let { new to it } }
        return stayed + moved
    }

    // These widgets are gone for good (removed with no Undo left, or swept as
    // leftovers): another app's widget never tells Nebula, as its own do.
    fun forget(context: Context, widgetIds: Collection<Int>) {
        if (widgetIds.isEmpty()) return
        val ids = widgetIds.toIntArray()
        BlurPanels.remove(context, ids)
        ClockStyles.remove(context, ids)
        WidgetSettings.remove(context, ids)
        PhotoStore.remove(context, ids)
        FolderCards.forget(ids)
    }
}
