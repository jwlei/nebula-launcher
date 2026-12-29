package com.jwlei.nebula.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.jwlei.nebula.data.RenamedClasses
import com.jwlei.nebula.widget.own.PhotoStore
import com.jwlei.nebula.widget.own.WidgetSettings

// Nebula: what is kept by the ids of widgets Android dropped (their looks,
// styles, settings and pictures), brought to where RenamedWidgets puts each
// widget. All of it is on disk when these return and comes out the same if run
// again; KeptLooks.forget takes the old entries once the layout is written.
internal object MovedLooks {

    // The widgets bound again have all that the old ones had.
    fun copy(context: Context, oldToNew: Map<Int, Int>) {
        val looks = BlurPanels.stored(context)
        // Through BlurPanels too, which draws from what it has read already.
        oldToNew.forEach { (old, new) -> looks[old]?.let { BlurPanels.save(context, new, it) } }
        listOf(BlurPanels.FILE, ClockStyles.FILE, WidgetSettings.FILE).forEach { copy(store(context, it), oldToNew) }
        oldToNew.forEach { (old, new) -> PhotoStore.copy(context, old, new) }
    }

    // Those that can't be bound yet: by the place each waits in (WidgetPlace),
    // beside whatever waits already, for KeptLooks.adopt.
    fun wait(context: Context, places: Map<Int, String>) {
        val looks = BlurPanels.stored(context)
        val clocks = ClockStyles.stored(context)
        val settings = WidgetSettings.stored(context)
        store(context, KeptLooks.WAITING).edit(commit = true) {
            places.forEach { (id, place) ->
                val kept = KeptLook(looks[id], clocks[id], settings[id])
                if (kept != KeptLook()) {
                    putString(place, KeptLooks.json.encodeToString(KeptLook.serializer(), kept))
                }
            }
        }
        places.forEach { (id, place) -> PhotoStore.wait(context, id, place) }
    }

    // A Folder widget's own apps can be Nebula's Settings (RenamedClasses).
    fun renameClasses(context: Context) = listOf(WidgetSettings.FILE, KeptLooks.WAITING).forEach { file ->
        val store = store(context, file)
        val texts = store.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }
        store.edit(commit = true) { texts.forEach { (key, value) -> putString(key, RenamedClasses.text(value)) } }
    }

    // Each entry kept by an old id under its new one too.
    private fun copy(store: SharedPreferences, oldToNew: Map<Int, Int>) = store.edit(commit = true) {
        oldToNew.forEach { (old, new) ->
            store.getString(old.toString(), null)?.let { putString(new.toString(), it) }
        }
    }

    private fun store(context: Context, file: String) = context.getSharedPreferences(file, Context.MODE_PRIVATE)
}
